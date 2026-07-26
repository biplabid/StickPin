package com.biplab.stickpin.ui.notes.list

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.biplab.stickpin.domain.Note
import com.biplab.stickpin.domain.NoteSortOrder
import com.biplab.stickpin.overlay.BubbleOverlayService
import com.biplab.stickpin.overlay.BubblePreferences
import com.biplab.stickpin.overlay.OverlayPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    onOpenNote: (Long) -> Unit,
    viewModel: NotesListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var searchExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var bubbleEnabled by remember {
        mutableStateOf(BubblePreferences.isEnabled(context) && OverlayPermission.isGranted(context))
    }
    // Re-sync after returning from the "draw over other apps" settings screen.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val stillWanted = BubblePreferences.isEnabled(context)
                val granted = OverlayPermission.isGranted(context)
                bubbleEnabled = stillWanted && granted
                if (stillWanted && granted && !BubbleOverlayService.isRunning) {
                    BubbleOverlayService.start(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (searchExpanded) {
                        TextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchQueryChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search notes") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        )
                    } else {
                        Text("StickPin")
                    }
                },
                actions = {
                    if (searchExpanded) {
                        IconButton(onClick = {
                            searchExpanded = false
                            viewModel.onSearchQueryChange("")
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close search")
                        }
                    } else {
                        IconButton(onClick = { searchExpanded = true }) {
                            Icon(Icons.Default.Search, contentDescription = "Search notes")
                        }
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Sort notes")
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                            ) {
                                SortMenuItem("Last modified", NoteSortOrder.MODIFIED_DESC, uiState.sortOrder) {
                                    viewModel.onSortOrderChange(it)
                                    sortMenuExpanded = false
                                }
                                SortMenuItem("Date created", NoteSortOrder.CREATED_DESC, uiState.sortOrder) {
                                    viewModel.onSortOrderChange(it)
                                    sortMenuExpanded = false
                                }
                                SortMenuItem("Color", NoteSortOrder.COLOR, uiState.sortOrder) {
                                    viewModel.onSortOrderChange(it)
                                    sortMenuExpanded = false
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(if (bubbleEnabled) "Disable floating bubble" else "Enable floating bubble")
                                    },
                                    onClick = {
                                        sortMenuExpanded = false
                                        if (!OverlayPermission.isGranted(context)) {
                                            context.startActivity(OverlayPermission.requestIntent(context))
                                        } else {
                                            val enable = !bubbleEnabled
                                            BubblePreferences.setEnabled(context, enable)
                                            if (enable) {
                                                BubbleOverlayService.start(context)
                                            } else {
                                                BubbleOverlayService.stop(context)
                                            }
                                            bubbleEnabled = enable
                                        }
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.createNote(onCreated = onOpenNote) }) {
                Icon(Icons.Default.Add, contentDescription = "New note")
            }
        },
    ) { innerPadding ->
        if (uiState.notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No notes yet — tap + to create one.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(minSize = 160.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(12.dp),
                verticalItemSpacing = 12.dp,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.notes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        onClick = { onOpenNote(note.id) },
                        onTogglePin = { viewModel.togglePinned(note) },
                        onArchive = { viewModel.archiveNote(note) },
                        onTrash = { viewModel.moveToTrash(note) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SortMenuItem(
    label: String,
    order: NoteSortOrder,
    current: NoteSortOrder,
    onSelect: (NoteSortOrder) -> Unit,
) {
    DropdownMenuItem(
        text = { Text(if (order == current) "• $label" else label) },
        onClick = { onSelect(order) },
    )
}

@Composable
private fun NoteCard(
    note: Note,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = note.color.background(darkTheme)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = note.displayTitle.ifBlank { "Untitled note" },
                    style = MaterialTheme.typography.titleMedium,
                    color = note.color.onBackground(darkTheme),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(end = 64.dp),
                    maxLines = 2,
                )
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                            tint = if (note.isPinned) {
                                note.color.onBackground(darkTheme)
                            } else {
                                note.color.onBackground(darkTheme).copy(alpha = 0.35f)
                            },
                        )
                    }
                }
            }
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = note.color.onBackground(darkTheme),
                maxLines = 6,
                modifier = Modifier.padding(top = 4.dp),
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint = note.color.onBackground(darkTheme),
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Archive") }, onClick = { menuExpanded = false; onArchive() })
                    DropdownMenuItem(text = { Text("Move to trash") }, onClick = { menuExpanded = false; onTrash() })
                }
            }
        }
    }
}
