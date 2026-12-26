package com.wael.tvlauncher.livewallpapers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast

/** Receives PackageInstaller session status for the official Aerial Views APK. */
class AerialInstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                try {
                    val confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT) as? Intent
                    confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirm)
                } catch (_: Throwable) { }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Toast.makeText(context, "✅ تم تثبيت Aerial Views — اختره من إعدادات شاشة التوقف", Toast.LENGTH_LONG).show()
                try {
                    context.startActivity(Intent(android.provider.Settings.ACTION_DREAM_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Throwable) { }
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "تعذّر التثبيت"
                Toast.makeText(context, "فشل تثبيت Aerial Views: $msg", Toast.LENGTH_LONG).show()
            }
        }
    }
}
