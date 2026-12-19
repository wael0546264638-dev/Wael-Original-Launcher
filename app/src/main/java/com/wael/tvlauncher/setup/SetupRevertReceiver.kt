package com.wael.tvlauncher.setup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Base64
import java.io.File

/**
 * The safety timer. If the launcher is not the home screen when it fires, the
 * setup did not finish, so put the saved home screen, disabled packages, and screen saver back.
 * Tries local TCP 5555 first and falls back to discovered wireless ADB (mDNS).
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
                val home = it.run(
                    "cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN"
                ).output
                if (home.contains(context.packageName)) {
                    File(context.filesDir, "home-switch.json").delete()
                    return@use
                }
                SetupActivity.restore(it, context.filesDir)
            }
        } catch (_: Exception) {
            // Best effort: the user can still press «تراجع» in the setup screen.
        }
    }
}
