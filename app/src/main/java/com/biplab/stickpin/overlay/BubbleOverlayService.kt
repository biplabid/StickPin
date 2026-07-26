package com.biplab.stickpin.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import com.biplab.stickpin.MainActivity
import com.biplab.stickpin.R
import com.biplab.stickpin.data.NotesRepository
import com.biplab.stickpin.domain.Note
import com.biplab.stickpin.domain.NoteSortOrder
import com.biplab.stickpin.ui.theme.StickPinTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

/**
 * Always-on floating launcher bubble (system-wide overlay) plus its Sticky-Notes-style quick
 * drawer. Requires [OverlayPermission] to be granted before this service is started.
 */
@AndroidEntryPoint
class BubbleOverlayService : Service() {

    @Inject lateinit var notesRepository: NotesRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager

    private var bubbleView: View? = null
    private var scrimView: View? = null
    private var drawerView: View? = null
    private var bubbleLifecycleOwner: OverlayLifecycleOwner? = null
    private var scrimLifecycleOwner: OverlayLifecycleOwner? = null
    private var drawerLifecycleOwner: OverlayLifecycleOwner? = null
    private var notesJob: Job? = null

    private var drawerVisible by mutableStateOf(false)
    private var searchQuery by mutableStateOf("")
    private var notes by mutableStateOf<List<Note>>(emptyList())

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForeground(NOTIFICATION_ID, buildNotification())
        addBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        removeDrawerViews()
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleLifecycleOwner?.onWindowRemoved()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Floating note bubble", NotificationManager.IMPORTANCE_LOW),
            )
        }
        val stopIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, BubbleOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_pin)
            .setContentTitle("StickPin bubble is active")
            .setContentText("Tap the floating icon to jot a quick note.")
            .setOngoing(true)
            .addAction(0, "Turn off", stopIntent)
            .build()
    }

    private fun addBubble() {
        // Every overlay window below needs FLAG_NOT_TOUCH_MODAL: without it, a window is "touch
        // modal" and swallows touches everywhere on screen, not just inside its own bounds --
        // which would silently break input for the home screen and every other app.
        val density = resources.displayMetrics.density
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = (BUBBLE_MARGIN_END_DP * density).toInt()
            y = (BUBBLE_MARGIN_BOTTOM_DP * density).toInt()
        }

        val owner = OverlayLifecycleOwner()
        val view = ComposeView(this).apply {
            owner.attachToView(this)
            setContent {
                StickPinTheme {
                    BubbleIcon(onClick = ::toggleDrawer)
                }
            }
        }
        windowManager.addView(view, params)
        owner.onWindowAdded()
        bubbleView = view
        bubbleLifecycleOwner = owner
    }

    private fun toggleDrawer() {
        if (drawerView != null) closeDrawer() else openDrawer()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun openDrawer() {
        if (drawerView != null) return
        val density = resources.displayMetrics.density

        val scrimOwner = OverlayLifecycleOwner()
        val scrimParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        val scrim = ComposeView(this).apply {
            scrimOwner.attachToView(this)
            setContent { DrawerScrim(visible = drawerVisible, onDismiss = ::closeDrawer) }
        }
        windowManager.addView(scrim, scrimParams)
        scrimOwner.onWindowAdded()
        scrimView = scrim
        scrimLifecycleOwner = scrimOwner

        val drawerOwner = OverlayLifecycleOwner()
        val drawerParams = WindowManager.LayoutParams(
            (DRAWER_WIDTH_DP * density).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = ((BUBBLE_MARGIN_END_DP + BUBBLE_SIZE_DP) * density).toInt()
            y = (BUBBLE_MARGIN_BOTTOM_DP * density).toInt()
        }
        val drawer = ComposeView(this).apply {
            drawerOwner.attachToView(this)
            setContent {
                StickPinTheme {
                    DrawerPanel(
                        visible = drawerVisible,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        notes = notes,
                        onNewNote = ::onNewNoteClicked,
                        onOpenNote = ::onNoteClicked,
                        onQuickInk = ::onQuickInkClicked,
                        onSync = ::onSyncClicked,
                        onDismiss = ::closeDrawer,
                    )
                }
            }
        }
        windowManager.addView(drawer, drawerParams)
        drawerOwner.onWindowAdded()
        drawerView = drawer
        drawerLifecycleOwner = drawerOwner

        startObservingNotes()
        // Let the initial (collapsed) frame commit before animating in.
        serviceScope.launch {
            delay(16)
            drawerVisible = true
        }
    }

    private fun closeDrawer() {
        if (drawerView == null) return
        drawerVisible = false
        notesJob?.cancel()
        serviceScope.launch {
            delay(ANIMATION_DURATION_MS)
            removeDrawerViews()
        }
    }

    private fun removeDrawerViews() {
        drawerView?.let { runCatching { windowManager.removeView(it) } }
        scrimView?.let { runCatching { windowManager.removeView(it) } }
        drawerLifecycleOwner?.onWindowRemoved()
        scrimLifecycleOwner?.onWindowRemoved()
        drawerView = null
        scrimView = null
        drawerLifecycleOwner = null
        scrimLifecycleOwner = null
        searchQuery = ""
        notes = emptyList()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startObservingNotes() {
        notesJob = serviceScope.launch {
            snapshotFlow { searchQuery }
                .flatMapLatest { query -> notesRepository.observeActiveNotes(NoteSortOrder.MODIFIED_DESC, query) }
                .collect { notes = it }
        }
    }

    private fun onNewNoteClicked() {
        serviceScope.launch {
            val id = notesRepository.createNote()
            openNoteInApp(id)
        }
        closeDrawer()
    }

    private fun onNoteClicked(id: Long) {
        openNoteInApp(id)
        closeDrawer()
    }

    private fun onQuickInkClicked() {
        Toast.makeText(this, "Quick ink canvas is coming in a future milestone", Toast.LENGTH_SHORT).show()
    }

    private fun onSyncClicked() {
        Toast.makeText(this, "Google Drive sync is coming in a future milestone", Toast.LENGTH_SHORT).show()
    }

    private fun openNoteInApp(id: Long) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(EXTRA_NOTE_ID, id)
        }
        startActivity(intent)
    }

    companion object {
        const val EXTRA_NOTE_ID = "com.biplab.stickpin.extra.NOTE_ID"

        private const val ACTION_STOP = "com.biplab.stickpin.action.STOP_BUBBLE"
        private const val CHANNEL_ID = "stickpin_bubble"
        private const val NOTIFICATION_ID = 4201
        private const val BUBBLE_SIZE_DP = 56
        private const val BUBBLE_MARGIN_END_DP = 16
        private const val BUBBLE_MARGIN_BOTTOM_DP = 60
        private const val DRAWER_WIDTH_DP = 320
        private const val ANIMATION_DURATION_MS = 240L

        fun start(context: Context) {
            context.startForegroundService(Intent(context, BubbleOverlayService::class.java))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, BubbleOverlayService::class.java).setAction(ACTION_STOP))
        }

        var isRunning: Boolean = false
            private set
    }
}
