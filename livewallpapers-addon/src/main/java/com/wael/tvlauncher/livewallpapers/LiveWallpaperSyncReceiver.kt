package com.wael.tvlauncher.livewallpapers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Persists live wallpaper settings pushed from the launcher Settings tab. */
class LiveWallpaperSyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        LiveWallpaperSettings.applySyncIntent(context, intent)
    }
}
