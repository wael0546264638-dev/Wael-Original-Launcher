package com.wael.tvlauncher.setup

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.security.KeyPair

class SetupActivity : Activity() {
    private lateinit var status: TextView
    private var deadmanPending: PendingIntent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        status = TextView(this).apply { textSize = 16f; setPadding(32, 32, 32, 32) }
        layout.addView(status)
        scroll.addView(layout)
        setContentView(scroll)
        Thread { runSetup() }.start()
    }

    private fun log(s: String) {
        runOnUiThread { status.append(s + "\n") }
    }

    private fun runSetup() {
        try {
            log("جاري الاتصال بـ ADB المحلي 127.0.0.1:5555 ...")
            val keys = AdbKeys.load(this)
            val client = AdbClient.connect(
                "127.0.0.1", 5555, keys, Build.VERSION.SDK_INT, 15000,
                AdbClient.Approval { log("السماح بتصحيح USB على التلفاز...") },
                object : AdbClient.Base64Coder { override fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP) }
            )
            client.use {
                // Backup screensaver
                val before = it.run("settings get secure screensaver_components").output.trim()
                File(filesDir, "screensaver-before.txt").writeText(before)
                log("النسخة الاحتياطية: $before")

                // Backup home resolution
                val homeBefore = it.run("cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN").output.trim()
                File(filesDir, "home-before.txt").writeText(homeBefore)
                log("Home before: $homeBefore")

                log("تفعيل شاشة التوقف...")
                it.run("settings put secure screensaver_components com.wael.tvlauncher/.ScreensaverDreamService")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    log("تعيين كواجهة رئيسية (role)...")
                    it.run("cmd role add-role-holder android.app.role.HOME com.wael.tvlauncher")
                }
                log("تعيين نشاط Home...")
                it.run("cmd package set-home-activity com.wael.tvlauncher/.MainActivity")

                armDeadman()
                File(filesDir, "home-switch.json").writeText("{\"done\":true}")
                log("اكتمل الإعداد. ( undo متاح )")
            }
        } catch (e: Exception) {
            log("فشل: ${e.message}")
        }
    }

    private fun armDeadman() {
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, SetupRevertReceiver::class.java)
        val pi = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        deadmanPending = pi
        val trigger = System.currentTimeMillis() + 300_000L
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, trigger, pi)
            }
        } catch (t: Throwable) {
            try { am.set(AlarmManager.RTC_WAKEUP, trigger, pi) } catch (e: Throwable) { }
        }
    }

    fun disarmDeadman() {
        deadmanPending?.let {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(it)
        }
        deadmanPending = null
    }
}
