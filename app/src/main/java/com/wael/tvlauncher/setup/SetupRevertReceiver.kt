package com.wael.tvlauncher.setup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Base64

/**
 * Legacy safety receiver kept strictly safe (read/restore only).
 * Never disables any system or stock launcher package; if triggered by an older setup alarm,
 * it only restores the previously saved HOME preference, screensaver, and any packages recorded
 * by an older version in disabled-by-setup.txt.
 */
class SetupRevertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            val keys = AdbKeys.load(context)
            val coder = object : AdbClient.Base64Coder {
                override fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
            val client = try {
                AdbClient.connect(
                    "127.0.0.1", 5555, keys, Build.VERSION.SDK_INT, 10000,
                    AdbClient.Approval { }, coder
                )
            } catch (_: Exception) {
                val ep = AdbMdns.discover(context, AdbMdns.CONNECT, 3500L) ?: return
                AdbClient.connectTls(ep.host, ep.port, keys, 5000)
            }
            client.use {
                SetupActivity.restore(it, context.filesDir)
            }
            com.wael.tvlauncher.shared.SettingsStore.setHomeSetupCompleted(context, false)
            context.sendBroadcast(
                Intent("com.wael.tvlauncher.SETTINGS_CHANGED")
                    .setPackage(context.packageName)
                    .putExtra("homeSetupChanged", true)
            )
        } catch (_: Exception) {
            // Best effort only; no system package is ever disabled by SetupActivity now.
        }
    }
}
