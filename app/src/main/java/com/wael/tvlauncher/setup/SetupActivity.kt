package com.wael.tvlauncher.setup

import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.io.IOException

/**
 * The full setup screen: one native step list, each step shows its own state.
 * It talks to the TV's own adb daemon at 127.0.0.1:5555, saves what it replaces,
 * checks that the launcher really drew, and puts the old home screen and screen
 * saver back when a step fails or when the user presses «تراجع».
 */
class SetupActivity : Activity() {

    private enum class State { WAIT, RUN, OK, FAIL, SKIP }

    private class Step(val title: String, val hint: String) {
        var state = State.WAIT
        var detail = ""
        var mark: TextView? = null
        var detailView: TextView? = null
    }

    private val steps = arrayListOf(
        Step("الاتصال بالتلفاز", "محلي 127.0.0.1:5555 أو لاسلكي بالرمز"),
        Step("فحص WebView", "متصفح النظام ≥ 88 (للواجهة)"),
        Step("نسخة احتياطية", "نحفظ الشاشة الرئيسية وشاشة التوقف الحالية"),
        Step("شاشة التوقف", "نجعل مِحور TV شاشة التوقف"),
        Step("مفتاح الأمان", "تراجع تلقائي إذا توقف الإعداد في النصف"),
        Step("الشاشة الرئيسية", "نجعل مِحور TV الشاشة الرئيسية"),
        Step("التحقق من الرسم", "نتأكد أن الواجهة ظهرت فعلاً")
    )

    private lateinit var rows: LinearLayout
    private lateinit var status: TextView
    private lateinit var codeInput: EditText
    private lateinit var startButton: Button
    private lateinit var undoButton: Button
    private var deadmanPending: PendingIntent? = null
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.isSoundEffectsEnabled = false
        buildUi()
        val undo = intent != null && intent.getBooleanExtra("undo", false)
        if (undo) {
            startButton.isEnabled = false
            undoButton.isEnabled = false
            Thread { runUndo() }.start()
        } else {
            startButton.requestFocus()
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.isSoundEffectsEnabled = false
        root.setBackgroundColor(Color.parseColor("#0B0F14"))
        root.setPadding(dp(48), dp(36), dp(48), dp(28))

        val title = TextView(this)
        title.text = "الإعداد الكامل"
        title.setTextColor(Color.WHITE)
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
        root.addView(title)

        val sub = TextView(this)
        sub.text = "من التلفاز نفسه، بدون كمبيوتر. كل خطوة تظهر بحالتها."
        sub.setTextColor(Color.parseColor("#9AA6B2"))
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        sub.setPadding(0, dp(6), 0, dp(18))
        root.addView(sub)

        val scroll = ScrollView(this)
        rows = LinearLayout(this)
        rows.orientation = LinearLayout.VERTICAL
        scroll.addView(rows)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        for (step in steps) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(0, dp(10), 0, dp(10))

            val mark = TextView(this)
            mark.text = "•"
            mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            mark.setTextColor(Color.parseColor("#5A6672"))
            mark.width = dp(36)
            row.addView(mark)

            val column = LinearLayout(this)
            column.orientation = LinearLayout.VERTICAL
            val name = TextView(this)
            name.text = step.title
            name.setTextColor(Color.WHITE)
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            column.addView(name)
            val detail = TextView(this)
            detail.text = step.hint
            detail.setTextColor(Color.parseColor("#8C99A6"))
            detail.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            column.addView(detail)
            row.addView(column)

            rows.addView(row)
            step.mark = mark
            step.detailView = detail
        }

        val pairRow = LinearLayout(this)
        pairRow.orientation = LinearLayout.HORIZONTAL
        pairRow.gravity = Gravity.CENTER_VERTICAL
        pairRow.setPadding(0, dp(6), 0, dp(6))
        val pairLabel = TextView(this)
        pairLabel.text = "رمز الإقران"
        pairLabel.setTextColor(Color.parseColor("#C7D2DC"))
        pairLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        pairLabel.setPadding(0, 0, dp(12), 0)
        pairRow.addView(pairLabel)
        codeInput = EditText(this)
        codeInput.isSoundEffectsEnabled = false
        codeInput.hint = "6 أرقام من شاشة «إقران جهاز بالرمز»"
        codeInput.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        codeInput.maxLines = 1
        codeInput.setTextColor(Color.WHITE)
        codeInput.setHintTextColor(Color.parseColor("#5A6672"))
        codeInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        codeInput.width = dp(320)
        pairRow.addView(codeInput)
        root.addView(pairRow)

        status = TextView(this)
        status.setTextColor(Color.parseColor("#C7D2DC"))
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        status.setPadding(0, dp(12), 0, dp(12))
        root.addView(status)

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.END
        undoButton = button("تراجع") { confirmUndo() }
        startButton = button("ابدأ الإعداد") { startSetup() }
        val done = button("تم") { finish() }
        bar.addView(undoButton)
        bar.addView(startButton)
        bar.addView(done)
        root.addView(bar)

        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.isFocusable = true
        b.isFocusableInTouchMode = true
        b.isSoundEffectsEnabled = false
        b.setPadding(dp(22), dp(10), dp(22), dp(10))
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.marginStart = dp(10)
        b.layoutParams = params
        b.setOnClickListener { action() }
        return b
    }

    private fun render(step: Step) {
        val mark = step.mark ?: return
        val detail = step.detailView ?: return
        when (step.state) {
            State.WAIT -> {
                mark.text = "•"
                mark.setTextColor(Color.parseColor("#5A6672"))
            }
            State.RUN -> {
                mark.text = "…"
                mark.setTextColor(Color.parseColor("#E0B341"))
            }
            State.OK -> {
                mark.text = "✓"
                mark.setTextColor(Color.parseColor("#4CC38A"))
            }
            State.FAIL -> {
                mark.text = "✕"
                mark.setTextColor(Color.parseColor("#E5534B"))
            }
            State.SKIP -> {
                mark.text = "–"
                mark.setTextColor(Color.parseColor("#5A6672"))
            }
        }
        detail.text = if (step.detail.isEmpty()) step.hint else step.detail
    }

    private fun setStep(index: Int, state: State, detail: String = "") {
        runOnUiThread {
            val step = steps[index]
            step.state = state
            step.detail = detail
            render(step)
        }
    }

    private fun say(text: String) {
        runOnUiThread { status.text = text }
    }

    private fun startSetup() {
        if (busy) return
        busy = true
        startButton.isEnabled = false
        undoButton.isEnabled = false
        for (step in steps) {
            step.state = State.WAIT
            step.detail = ""
            render(step)
        }
        Thread { runSetup() }.start()
    }

    private fun runSetup() {
        try {
            setStep(0, State.RUN)
            say("جاري الاتصال بـ ADB على التلفاز ...")
            val client = connect()
            client.use { c ->
                setStep(0, State.OK, if (c.isTls) "متصل لاسلكيًا" else "متصل محليًا")

                setStep(1, State.RUN)
                val webOk = checkWebView(c)
                if (webOk.first) {
                    setStep(1, State.OK, webOk.second)
                } else {
                    setStep(1, State.FAIL, webOk.second)
                    say("تحذير: ${webOk.second}. الإعداد يتابع، لكن الواجهة قد لا تعمل.")
                }

                setStep(2, State.RUN)
                val saverBefore = c.run("settings get secure screensaver_components").output.trim()
                val saverEnabled = c.run("settings get secure screensaver_enabled").output.trim()
                val homeBefore = c.run(
                    "cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN"
                ).output.trim()
                File(filesDir, "screensaver-before.txt").writeText(saverBefore)
                File(filesDir, "screensaver-enabled-before.txt").writeText(saverEnabled)
                File(filesDir, "home-before.txt").writeText(homeBefore)
                setStep(2, State.OK, "شاشة التوقف: $saverBefore")

                setStep(3, State.RUN)
                runChecked(c, "settings put secure screensaver_components $PKG/com.wael.tvlauncher.screensaver.ScreensaverDreamService")
                runChecked(c, "settings put secure screensaver_enabled 1")
                val saverAfter = c.run("settings get secure screensaver_components").output.trim()
                if (saverAfter.contains(PKG)) {
                    setStep(3, State.OK, "مِحور TV هو شاشة التوقف")
                } else {
                    setStep(3, State.FAIL, "لم تُضبط شاشة التوقف")
                }

                setStep(4, State.RUN)
                armDeadman()
                armShellDeadman(c, homeBefore)
                setStep(4, State.OK, "تراجع تلقائي بعد 5 دقائق (تطبيق + صدفة)")

                setStep(5, State.RUN)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runChecked(c, "cmd role add-role-holder android.app.role.HOME $PKG")
                }
                runChecked(c, "cmd package set-home-activity $PKG/.MainActivity")
                val homeAfter = c.run(
                    "cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN"
                ).output.trim()
                if (!homeAfter.contains(PKG)) {
                    setStep(5, State.FAIL, "لم تُضبط الشاشة الرئيسية")
                    say("فشل الإعداد: لم تُضبط الشاشة الرئيسية. جاري التراجع ...")
                    disarmDeadman()
                    restore(c, filesDir)
                    setStep(6, State.SKIP, "تم التراجع تلقائيًا")
                    return@use
                }
                setStep(5, State.OK, "مِحور TV هو الشاشة الرئيسية")

                setStep(6, State.RUN)
                say("نتحقق من الرسم ...")
                if (!waitForDraw(c)) {
                    setStep(6, State.FAIL, "لم تظهر الواجهة")
                    say("فشل الإعداد: لم تظهر الواجهة. جاري التراجع ...")
                    disarmDeadman()
                    restore(c, filesDir)
                    return@use
                }
                setStep(6, State.OK, "الواجهة ظهرت")

                try { c.run("touch /data/local/tmp/home_ok") } catch (t: Throwable) { }
                disarmShellDeadman(c)

                // Enable ADB over TCP (5555) for faster local connections later.
                // Done last: restarting adbd may drop the current session (setup is finished).
                try {
                    c.run("setprop service.adb.tcp.port 5555")
                    c.run("stop adbd")
                    c.run("start adbd")
                    say("تم تفعيل ADB TCP (5555) لاتصال أسرع لاحقًا.")
                } catch (t: Throwable) {
                    say("تعذّر تفعيل ADB TCP (5555) — الإعداد اكتمل.")
                }

                File(filesDir, "home-switch.json").writeText("{\"done\":true}")
                say("اكتمل الإعداد. اضغط «تم».")
            }
        } catch (t: Throwable) {
            val message = t.message ?: "خطأ"
            say("فشل: $message")
            markRunningFailed(message)
        } finally {
            runOnUiThread {
                busy = false
                startButton.isEnabled = true
                undoButton.isEnabled = true
            }
        }
    }

    private fun runUndo() {
        try {
            setStep(0, State.RUN)
            say("جاري الاتصال للتراجع ...")
            val client = connect()
            client.use { c ->
                setStep(0, State.OK, if (c.isTls) "متصل لاسلكيًا" else "متصل محليًا")
                disarmDeadman()
                disarmShellDeadman(c)
                restore(c, filesDir)
                setStep(2, State.OK, "أُعيدت الشاشة الرئيسية وشاشة التوقف")
                for (index in 3 until steps.size) {
                    setStep(index, State.SKIP, "")
                }
                say("تم التراجع.")
            }
        } catch (t: Throwable) {
            say("فشل التراجع: ${t.message ?: "خطأ"}")
            markRunningFailed(t.message ?: "خطأ")
        } finally {
            runOnUiThread {
                busy = false
                startButton.isEnabled = true
                undoButton.isEnabled = true
            }
        }
    }

    private fun confirmUndo() {
        if (busy) return
        AlertDialog.Builder(this)
            .setTitle("تراجع")
            .setMessage("نعيد الشاشة الرئيسية وشاشة التوقف السابقتين، ونزيل دور HOME عن مِحور TV.")
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("تراجع") { _, _ ->
                busy = true
                startButton.isEnabled = false
                undoButton.isEnabled = false
                Thread { runUndo() }.start()
            }
            .show()
    }

    private fun markRunningFailed(message: String) {
        runOnUiThread {
            for (step in steps) {
                if (step.state == State.RUN) {
                    step.state = State.FAIL
                    step.detail = message
                    render(step)
                }
            }
        }
    }

    private fun coder(): AdbClient.Base64Coder = object : AdbClient.Base64Coder {
        override fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    /**
     * Three ways to reach the TV's own adbd, in order: the local port (USB debugging over TCP), a port we are
     * already paired with, and pairing with the six-digit code the TV shows.
     */
    private fun connect(): AdbClient {
        val keys = AdbKeys.load(this)
        try {
            return AdbClient.connect(
                "127.0.0.1", 5555, keys, Build.VERSION.SDK_INT, 15000,
                AdbClient.Approval { say("اسمح بتصحيح USB على التلفاز ...") }, coder()
            )
        } catch (e: IOException) {
            say("المنفذ المحلي مغلق. نجرّب الاتصال اللاسلكي ...")
        }

        val paired = AdbMdns.port(this, AdbMdns.CONNECT, AdbMdns.FIND_MS)
        if (paired > 0) {
            try {
                val client = AdbClient.connectTls("127.0.0.1", paired, keys, 5000)
                say("متصل لاسلكيًا.")
                return client
            } catch (t: Throwable) {
                say("الاتصال اللاسلكي لم ينجح: ${t.message ?: "خطأ"}")
            }
        }

        val code = codeInput.text.toString().trim()
        if (code.isEmpty()) {
            throw IOException("المنفذ مغلق. شغّل «التصحيح اللاسلكي» في إعدادات التلفاز واكتب رمز الإقران")
        }
        if (!AdbPair.validCode(code)) throw IOException("رمز الإقران 6 أرقام")

        say("أبحث عن منفذ الإقران ...")
        val pairPort = AdbMdns.port(this, AdbMdns.PAIRING, AdbMdns.FIND_MS)
        if (pairPort == 0) {
            throw IOException("لم أجد «إقران جهاز بالرمز». افتحه على التلفاز واتركه مفتوحًا")
        }
        say("أقرن مع التلفاز بالرمز ...")
        AdbPair.pair("127.0.0.1", pairPort, code, keys, "wael-tv", 5000, 20000, coder())
        say("تم الإقران. أتصل ...")

        val port = AdbMdns.port(this, AdbMdns.CONNECT, AdbMdns.FIND_MS)
        if (port == 0) throw IOException("تم الإقران لكن منفذ الاتصال لم يظهر. أعد المحاولة")
        return AdbClient.connectTls("127.0.0.1", port, keys, 5000)
    }

    private fun runChecked(client: AdbClient, command: String): Boolean {
        return try {
            client.run(command).code == 0
        } catch (t: Throwable) {
            false
        }
    }

    /** Three checks, six seconds apart: the launcher must be the resumed activity. */
    private fun waitForDraw(client: AdbClient): Boolean {
        for (attempt in 1..3) {
            Thread.sleep(6000)
            val resumed = try {
                client.run("dumpsys activity activities | grep -m 1 mResumedActivity").output
            } catch (t: Throwable) {
                ""
            }
            if (resumed.contains(PKG)) return true
            val focus = try {
                client.run("dumpsys window | grep -m 1 mCurrentFocus").output
            } catch (t: Throwable) {
                ""
            }
            if (focus.contains(PKG)) return true
        }
        return false
    }

    private fun armDeadman() {
        val alarm = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, SetupRevertReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        deadmanPending = pending
        val trigger = System.currentTimeMillis() + 300_000L
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                alarm.setExact(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } catch (t: Throwable) {
            try {
                alarm.set(AlarmManager.RTC_WAKEUP, trigger, pending)
            } catch (ignored: Throwable) {
            }
        }
    }

    private fun disarmDeadman() {
        val pending = deadmanPending ?: return
        try {
            val alarm = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.cancel(pending)
        } catch (t: Throwable) {
        }
        deadmanPending = null
    }

    /** Runs the TV's WebView version check over ADB. Returns (ok, detail). */
    private fun checkWebView(client: AdbClient): Pair<Boolean, String> {
        return try {
            val output = client.run("dumpsys package com.google.android.webview").output
            val version = Regex("versionName=([^\\s]+)").find(output)?.groupValues?.get(1) ?: ""
            val major = version.split(".").firstOrNull()?.toIntOrNull() ?: 0
            if (major >= 88) {
                Pair(true, "WebView $version")
            } else {
                Pair(false, "WebView $version (حدّثه من Play Store)")
            }
        } catch (t: Throwable) {
            Pair(true, "تعذّر فحص WebView")
        }
    }

    /** Writes and starts a shell watchdog that restores the stock home if home_ok never appears. */
    private fun armShellDeadman(client: AdbClient, stockHome: String) {
        val script = "#!/system/bin/sh\n" +
            "STOCK=\"$stockHome\"\n" +
            "LIMIT=\"300\"\n" +
            "i=0\n" +
            "while [ \$i -lt \$LIMIT ]; do\n" +
            "  [ -f /data/local/tmp/home_ok ] && exit 0\n" +
            "  sleep 1\n" +
            "  i=\$((i + 1))\n" +
            "done\n" +
            "cmd package set-home-activity --user 0 \"\$STOCK\"\n" +
            "am start -n \"\$STOCK\" 2>/dev/null\n" +
            "input keyevent KEYCODE_HOME\n"
        val command = "cat > /data/local/tmp/deadman.sh <<'DEADMAN_EOF'\n" + script + "DEADMAN_EOF\nchmod 755 /data/local/tmp/deadman.sh\nrm -f /data/local/tmp/home_ok\nnohup sh /data/local/tmp/deadman.sh >/dev/null 2>&1 &"
        try {
            client.run(command)
        } catch (t: Throwable) {
        }
    }

    private fun disarmShellDeadman(client: AdbClient) {
        try {
            client.run("pkill -f /data/local/tmp/deadman.sh")
        } catch (t: Throwable) {
        }
    }

    companion object {
        const val PKG = "com.wael.tvlauncher"

        /** Puts the saved home screen and screen saver back. Used by undo and by the safety timer. */
        internal fun restore(client: AdbClient, dir: File) {
            val saver = readSaved(File(dir, "screensaver-before.txt"))
            if (saver.isNotEmpty()) {
                try {
                    client.run("settings put secure screensaver_components $saver")
                } catch (t: Throwable) {
                }
            }
            val enabled = readSaved(File(dir, "screensaver-enabled-before.txt"))
            if (enabled == "0" || enabled == "1") {
                try {
                    client.run("settings put secure screensaver_enabled $enabled")
                } catch (t: Throwable) {
                }
            }
            val home = readSaved(File(dir, "home-before.txt"))
            val component = home.split("\n").firstOrNull { it.contains("/") }?.trim()
            if (component != null && component.isNotEmpty()) {
                try {
                    client.run("cmd package set-home-activity $component")
                } catch (t: Throwable) {
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    client.run("cmd role remove-role-holder android.app.role.HOME $PKG")
                } catch (t: Throwable) {
                }
            }
            File(dir, "home-switch.json").delete()
        }

        private fun readSaved(file: File): String {
            if (!file.exists()) return ""
            val text = file.readText().trim()
            if (text.isEmpty() || text == "null") return ""
            return text
        }
    }
}
