package com.wael.tvlauncher

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Launches the real Android TV System Dream (ScreensaverDreamService via SystemUI Somnambulator)
 * when configured as the active system screensaver, with seamless fallback to the shared-host
 * ScreensaverPreviewActivity.
 */
object ScreensaverLauncher {
    private const val DREAM_SERVICE_CLASS = "com.wael.tvlauncher.screensaver.ScreensaverDreamService"

    fun isDreamActive(context: Context): Boolean {
        return try {
            val comp = Settings.Secure.getString(context.contentResolver, "screensaver_components") ?: return false
            val expected = "${context.packageName}/$DREAM_SERVICE_CLASS"
            val shortName = "${context.packageName}/.ScreensaverDreamService"
            comp.split(',').any { it.trim() == expected || it.trim() == shortName || it.contains(DREAM_SERVICE_CLASS) }
        } catch (_: Throwable) {
            false
        }
    }

    fun launchLivePreview(context: Context, accentColor: Int): Boolean {
        if (isDreamActive(context)) {
            val somnambulator = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName("com.android.systemui", "com.android.systemui.Somnambulator")
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                if (somnambulator.resolveActivity(context.packageManager) != null) {
                    context.startActivity(somnambulator)
                    if (context is Activity) try { context.overridePendingTransition(0, 0) } catch (_: Throwable) { }
                    return true
                }
            } catch (_: Throwable) {
            }
        }
        return try {
            val fallback = Intent(context, ScreensaverPreviewActivity::class.java).apply {
                putExtra("accentColor", accentColor)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            if (context is Activity) try { context.overridePendingTransition(0, 0) } catch (_: Throwable) { }
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun openDreamSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_DREAM_SETTINGS),
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (i in candidates) {
            try {
                if (context !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
                return true
            } catch (_: Throwable) {
            }
        }
        return false
    }
}
