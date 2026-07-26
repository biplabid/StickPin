package com.biplab.stickpin.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Wraps the "draw over other apps" permission needed to show the floating note bubble. */
object OverlayPermission {
    fun isGranted(context: Context): Boolean = Settings.canDrawOverlays(context)

    /** System settings screen where the user grants the permission for this app. */
    fun requestIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
}
