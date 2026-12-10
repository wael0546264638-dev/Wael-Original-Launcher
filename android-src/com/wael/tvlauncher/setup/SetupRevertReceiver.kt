package com.wael.tvlauncher.setup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Base64
import java.io.File

class SetupRevertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            val keys = AdbKeys.load(context)
            val client = AdbClient.connect(
                "127.0.0.1", 5555, keys, Build.VERSION.SDK_INT, 15000,
                AdbClient.Approval { },
                object : AdbClient.Base64Coder { override fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP) }
            )
            client.use {
                val before = File(context.filesDir, "screensaver-before.txt")
                if (before.exists()) {
                    it.run("settings put secure screensaver_components ${before.readText().trim()}")
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    it.run("cmd role remove-role-holder android.app.role.HOME com.wael.tvlauncher")
                }
            }
            File(context.filesDir, "home-switch.json").delete()
        } catch (e: Exception) {
            // Best effort.
        }
    }
}
