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
                // Safety check: if our launcher is already the current home, the setup
                // worked. Keep it instead of reverting it after the 5-minute watchdog.
                val home = it.run(
                    "cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN"
                ).output
                if (home.contains(context.packageName)) {
                    File(context.filesDir, "home-switch.json").delete()
                    return@use
                }

                val before = File(context.filesDir, "screensaver-before.txt")
                if (before.exists()) {
                    val saved = before.readText().trim()
                    if (saved.isNotEmpty() && saved != "null") {
                        it.run("settings put secure screensaver_components $saved")
                    }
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
