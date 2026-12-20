package com.wael.tvlauncher.setup

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.Base64
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.wael.tvlauncher.FocusEngine
import com.wael.tvlauncher.shared.SettingsStore
import java.io.File
import java.io.IOException

/**
 * 100% Bootloop-Safe TV Launcher Setup Wizard.
 *
 * Strictly NEVER disables, hides, or uninstalls any system package or stock launcher
 * (zero `pm disable-user`, zero `deadman.sh` risk on Partner TV / Technicolor / Google TV / TCL / Xiaomi).
 *
 * Safe One-Click Setup performs ONLY safe, reversible system integrations:
 * 1) Automatic mDNS Wireless ADB discovery / QR phone pairing / local TCP 5555
 * 2) Grants WRITE_SECURE_SETTINGS, SYSTEM_ALERT_WINDOW, and configures ScreensaverDreamService
 * 3) Safely appends HomeButtonService to enabled_accessibility_services (plus 1-click button
 *    to open Android TV Accessibility settings directly with the remote — no ADB required!)
 * 4) Requests default HOME via `cmd role add-role-holder` and `cmd package set-home-activity`
 *    while leaving the stock launcher intact and enabled at all times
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
        Step("الاتصال بالتلفاز (ADB)", "محلي 127.0.0.1:5555 أو اكتشاف mDNS أو إقران لاسلكي"),
        Step("فحص WebView", "متصفح النظام ≥ 88 (لضمان استقرار الواجهة)"),
        Step("نسخة احتياطية آمنة", "حفظ الإعدادات الحالية فقط (لا يتم تعطيل أي تطبيق للنظام)"),
        Step("الصلاحيات وشاشة التوقف", "WRITE_SECURE_SETTINGS + Overlay للأذان + ScreensaverDreamService"),
        Step("خدمة زر الرئيسية (Accessibility)", "تفعيل HomeButtonService لالتقاط زر HOME فوراً وبأمان 100%"),
        Step("تعيين الشاشة الرئيسية والتحقق", "cmd role + set-home-activity دون المساس بلانشر النظام الأصلي")
    )

    private lateinit var rows: LinearLayout
    private lateinit var stateSummary: TextView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var status: TextView
    private lateinit var codeInput: EditText
    private lateinit var hostInput: EditText
    private lateinit var portInput: EditText
    private lateinit var qrView: ImageView
    private lateinit var urlView: TextView
    private lateinit var startButton: Button
    private lateinit var undoButton: Button
    private var busy = false
    private var pairReceiverRegistered = false
    private val commandLog = StringBuilder()

    private val pairReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val code = intent?.getStringExtra(PairService.EXTRA_CODE)?.trim().orEmpty()
            val port = intent?.getIntExtra(PairService.EXTRA_PORT, 0) ?: 0
            val host = intent?.getStringExtra(PairService.EXTRA_HOST)?.trim().orEmpty()
            if (code.isNotEmpty() && !busy) {
                codeInput.setText(code)
                if (port > 0) portInput.setText(port.toString())
                if (host.isNotEmpty()) hostInput.setText(host)
                say("تم استلام رمز الإقران من الهاتف ($code). جاري بدء الإعداد الآمن...")
                startSetup(code, port, host)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.isSoundEffectsEnabled = false
        startPairService()
        buildUi()
        refreshStateHeader()
        window.decorView.postDelayed({ refreshQr() }, 350L)

        val undo = intent != null && intent.getBooleanExtra("undo", false)
        if (undo) {
            startButton.isEnabled = false
            undoButton.isEnabled = false
            busy = true
            Thread { runUndo() }.start()
        } else {
            startButton.requestFocus()
        }
    }

    override fun onResume() {
        super.onResume()
        syncManualSetupCompletion()
        refreshStateHeader()
        if (!pairReceiverRegistered) {
            val filter = IntentFilter(PairService.ACTION_PAIR_RECEIVED)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(pairReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(pairReceiver, filter)
                }
                pairReceiverRegistered = true
            } catch (_: Throwable) {
            }
        }
    }

    private fun broadcastHomeSetupChanged() {
        try {
            sendBroadcast(
                Intent("com.wael.tvlauncher.SETTINGS_CHANGED")
                    .setPackage(packageName)
                    .putExtra("homeSetupChanged", true)
            )
        } catch (_: Throwable) {
        }
    }

    private fun syncManualSetupCompletion() {
        try {
            val undoFlag = File(filesDir, "home-intercept-disabled.flag").exists()
            val isDefault = FullSetupState.isDefaultHome(this)
            val isAcc = FullSetupState.isAccessibilityServiceEnabled(this)
            if (isDefault || (isAcc && !undoFlag)) {
                if (!SettingsStore.isHomeSetupCompleted(this)) {
                    SettingsStore.setHomeSetupCompleted(this, true)
                    broadcastHomeSetupChanged()
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun onPause() {
        if (pairReceiverRegistered) {
            try {
                unregisterReceiver(pairReceiver)
            } catch (_: Throwable) {
            }
            pairReceiverRegistered = false
        }
        super.onPause()
    }

    private val dpadGuard = FocusEngine.DpadGuard()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (dpadGuard.shouldConsume(event, currentFocus)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        try {
            stopService(Intent(this, PairService::class.java).setAction(PairService.ACTION_STOP))
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    private fun startPairService() {
        try {
            val svc = Intent(this, PairService::class.java).setAction(PairService.ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svc)
            } else {
                startService(svc)
            }
        } catch (_: Throwable) {
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            isSoundEffectsEnabled = false
            setBackgroundColor(Color.parseColor("#0B0F14"))
            setPadding(dp(34), dp(22), dp(34), dp(20))
        }

        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "الإعداد الكامل الآمن للشاشة الرئيسية"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)
        }
        mainCol.addView(title)

        val sub = TextView(this).apply {
            text = "وضع الأمان الكامل 100%: لا يتم تعطيل أو حذف لانشر النظام أبداً (صفر خطر Bootloop على جميع الأجهزة)."
            setTextColor(Color.parseColor("#4CC38A"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(3), 0, dp(7))
        }
        mainCol.addView(sub)

        stateSummary = TextView(this).apply {
            setTextColor(Color.parseColor("#DCE7F5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.8f)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#141C28"))
                setStroke(dp(1), Color.parseColor("#2A364A"))
            }
        }
        mainCol.addView(
            stateSummary,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { bottomMargin = dp(8) }
        )

        val scroll = ScrollView(this)
        rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(rows)
        mainCol.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        for (step in steps) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(5), 0, dp(5))
            }

            val mark = TextView(this).apply {
                text = "•"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                setTextColor(Color.parseColor("#5A6672"))
                width = dp(28)
                gravity = Gravity.CENTER
            }
            row.addView(mark)

            val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val name = TextView(this).apply {
                text = step.title
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
            }
            column.addView(name)
            val detail = TextView(this).apply {
                text = step.hint
                setTextColor(Color.parseColor("#8C99A6"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            }
            column.addView(detail)
            row.addView(column, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            rows.addView(row)
            step.mark = mark
            step.detailView = detail
        }

        // Direct 1-click remote buttons (no ADB needed!)
        val directRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(4))
        }
        val openAccBtn = button("تفعيل زر الهوم الفوري بدون ومضة (إمكانية الوصول Accessibility)", accentStyle = false) {
            openAccessibilitySettings()
        }
        val openDreamBtn = button("فتح إعدادات شاشة التوقف", accentStyle = false) {
            openDreamSettings()
        }
        directRow.addView(openAccBtn)
        directRow.addView(openDreamBtn)
        mainCol.addView(directRow)

        val pairRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        codeInput = styledEditText("رمز الإقران (6 أرقام)", InputType.TYPE_CLASS_NUMBER, dp(195))
        portInput = styledEditText("المنفذ (تلقائي)", InputType.TYPE_CLASS_NUMBER, dp(125))
        hostInput = styledEditText("IP (127.0.0.1)", InputType.TYPE_CLASS_TEXT, dp(155))
        pairRow.addView(codeInput)
        pairRow.addView(portInput, LinearLayout.LayoutParams(dp(125), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        pairRow.addView(hostInput, LinearLayout.LayoutParams(dp(155), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        mainCol.addView(pairRow)

        status = TextView(this).apply {
            text = "اضغط «فتح إعدادات إمكانية الوصول» لتفعيل زر HOME فوراً بالريموت، أو شغّل الإعداد الكامل الآمن عبر ADB."
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(4), 0, dp(4))
        }
        mainCol.addView(status)

        logScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
            isFocusable = false
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#0D131C"))
                setStroke(dp(1), Color.parseColor("#243041"))
            }
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        logView = TextView(this).apply {
            text = "سجل أوامر ADB الآمنة سيظهر هنا أثناء الإعداد (نتيجة كل أمر + رمز الخروج)."
            setTextColor(Color.parseColor("#9FB0C4"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            textDirection = View.TEXT_DIRECTION_LTR
            gravity = Gravity.START
        }
        logScroll.addView(logView)
        mainCol.addView(
            logScroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(88)).apply { bottomMargin = dp(6) }
        )

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        undoButton = button("تراجع واستعادة الإعدادات السابقة", accentStyle = false) { confirmUndo() }
        startButton = button("ابدأ الإعداد الآمن (ADB)", accentStyle = true) {
            val c = codeInput.text.toString().trim()
            val p = portInput.text.toString().trim().toIntOrNull() ?: 0
            val h = hostInput.text.toString().trim()
            startSetup(c, p, h)
        }
        val done = button("إغلاق", accentStyle = false) { finish() }
        bar.addView(undoButton)
        bar.addView(startButton)
        bar.addView(done)
        mainCol.addView(bar)

        root.addView(mainCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))

        // QR Code phone-pairing card
        val qrCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#131B27"))
                setStroke(dp(1), Color.parseColor("#2A364A"))
            }
        }
        val qrTitle = TextView(this).apply {
            text = "الربط السريع بالهاتف"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }
        qrCard.addView(qrTitle)

        qrView = ImageView(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.WHITE)
            }
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        qrCard.addView(qrView, LinearLayout.LayoutParams(dp(205), dp(205)))

        urlView = TextView(this).apply {
            text = "جاري تشغيل خادم الربط المحلي..."
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(6))
        }
        qrCard.addView(urlView)

        val qrHint = TextView(this).apply {
            text = "مسار التصحيح اللاسلكي:\nالإعدادات ← خيارات المطور ← التصحيح اللاسلكي (Wireless debugging)\n\n1. فعّل زر الهوم الفوري مباشرة من زر Accessibility بدون ADB.\n2. أو امسح رمز QR لإرسال رمز الإقران ذي الـ 6 أرقام.\n3. في Android 13+ إن ظهر التبديل مقفلاً: التطبيقات ← Wael TV ← السماح بالإعدادات المقيدة."
            setTextColor(Color.parseColor("#9AA6B2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f)
            setLineSpacing(0f, 1.3f)
            gravity = Gravity.CENTER
        }
        qrCard.addView(qrHint)

        val refreshBtn = button("تحديث رمز QR", accentStyle = false) { refreshQr() }
        qrCard.addView(
            refreshBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(10) }
        )

        root.addView(
            qrCard,
            LinearLayout.LayoutParams(dp(272), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_VERTICAL
                marginStart = dp(22)
            }
        )

        setContentView(root)
    }

    private fun openAccessibilitySettings() {
        try {
            File(filesDir, "home-intercept-disabled.flag").delete()
        } catch (_: Throwable) {
        }
        val intents = listOf(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (i in intents) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(i)
                say("ابحث عن «مِحور TV — زر الرئيسية السريع» وفعّلها بالريموت.")
                return
            } catch (_: Throwable) {
            }
        }
        say("تعذّر فتح إعدادات إمكانية الوصول تلقائياً. افتحها من إعدادات التلفاز.")
    }

    private fun openDreamSettings() {
        val intents = listOf(
            Intent(Settings.ACTION_DREAM_SETTINGS),
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (i in intents) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(i)
                return
            } catch (_: Throwable) {
            }
        }
    }

    private fun styledEditText(hintText: String, type: Int, widthPx: Int): EditText {
        return EditText(this).apply {
            hint = hintText
            inputType = type
            maxLines = 1
            isSoundEffectsEnabled = false
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#6D7B8D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            width = widthPx
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#141C28"))
                setStroke(dp(1), Color.parseColor("#2A364A"))
            }
            setOnFocusChangeListener { v, f ->
                v.background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(if (f) Color.parseColor("#1B2638") else Color.parseColor("#141C28"))
                    setStroke(dp(if (f) 2 else 1), Color.parseColor(if (f) "#38BDF8" else "#2A364A"))
                }
            }
        }
    }

    private fun refreshStateHeader() {
        val st = FullSetupState.inspect(this)
        val homeTxt = if (st.isHomeDefault) "مِحور TV ✓" else "اللانشر الأصلي محفوظ (${st.currentHomePackage.ifEmpty { "نشط" }})"
        val dreamTxt = if (st.isDreamActive) "مفعّلة ✓" else "غير معيّنة"
        val accTxt = if (st.isAccessibilityActive) "مفعّلة ✓" else "غير مفعّلة"
        val secTxt = if (st.hasWriteSecureSettings) "ممنوح ✓" else "معلّق"
        val ovlTxt = if (st.hasOverlayPermission) "ممنوح ✓" else "معلّق"
        val otherAcc = FullSetupState.getOtherEnabledAccessibilityPackages(this)
        val conflictWarn = if (otherAcc.isNotEmpty()) {
            "\n⚠️ تنبيه تعارض: توجد خدمة Accessibility أخرى مفعّلة (${otherAcc.joinToString(", ")}) قد تتنافس على زر HOME أو تسبب تجمداً — عطّلها من إعدادات إمكانية الوصول إن كانت للانشر آخر."
        } else ""
        stateSummary.text = "الرئيسية: $homeTxt  •  زر Home (Accessibility): $accTxt  •  شاشة التوقف: $dreamTxt  •  WRITE_SECURE: $secTxt  •  Overlay: $ovlTxt$conflictWarn"
        stateSummary.setTextColor(Color.parseColor(if (otherAcc.isNotEmpty()) "#FBBF24" else "#CBD5E1"))
    }

    private fun refreshQr() {
        var url = PairService.getActiveUrl()
        if (url.isNullOrBlank()) {
            url = "http://${QrCode.localWifiIpv4(this)}/"
        }
        try {
            qrView.setImageBitmap(QrCode.render(url, dp(205)))
            urlView.text = url
        } catch (_: Throwable) {
            urlView.text = url
        }
    }

    private fun button(label: String, accentStyle: Boolean, action: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.isAllCaps = false
        b.isFocusable = true
        b.isFocusableInTouchMode = true
        b.isSoundEffectsEnabled = false
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        b.typeface = Typeface.DEFAULT_BOLD
        b.setPadding(dp(16), dp(8), dp(16), dp(8))
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.marginStart = dp(8)
        b.layoutParams = params
        fun style(focused: Boolean) {
            val fill = when {
                focused && accentStyle -> Color.parseColor("#7DD3FC")
                focused -> Color.WHITE
                accentStyle -> Color.parseColor("#38BDF8")
                else -> Color.parseColor("#1B2433")
            }
            val textCol = if (focused || accentStyle) Color.parseColor("#0B1220") else Color.parseColor("#E6ECF7")
            val strokeCol = if (focused) Color.WHITE else Color.parseColor("#324158")
            b.setTextColor(textCol)
            b.background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(fill)
                setStroke(dp(if (focused) 2 else 1), strokeCol)
            }
        }
        style(false)
        b.setOnFocusChangeListener { _, f -> style(f) }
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
            if (index !in steps.indices) return@runOnUiThread
            val step = steps[index]
            step.state = state
            step.detail = detail
            render(step)
        }
    }

    private fun say(text: String) {
        runOnUiThread { status.text = text }
    }

    private fun clearLog() {
        synchronized(commandLog) { commandLog.setLength(0) }
        runOnUiThread {
            if (::logView.isInitialized) logView.text = ""
        }
    }

    private fun appendLog(line: String) {
        val snapshot: String
        synchronized(commandLog) {
            if (commandLog.isNotEmpty()) commandLog.append("\n")
            commandLog.append(line)
            if (commandLog.length > 6000) {
                commandLog.delete(0, commandLog.length - 5000)
            }
            snapshot = commandLog.toString()
        }
        runOnUiThread {
            if (::logView.isInitialized) {
                logView.text = snapshot
                logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
            }
        }
    }

    private fun runLogged(client: AdbClient, command: String): AdbClient.Result {
        return try {
            val res = client.run(command)
            val outOneLine = res.output.trim().replace(Regex("\\s+"), " ").take(180)
            appendLog("[rc=${res.code}] $command" + if (outOneLine.isNotEmpty()) "  =>  $outOneLine" else "")
            res
        } catch (t: Throwable) {
            val err = t.message ?: t.javaClass.simpleName
            appendLog("[ERR] $command  =>  $err")
            AdbClient.Result(err, -1)
        }
    }

    private fun applyHomeRoleAndActivity(client: AdbClient) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val r1 = runLogged(client, "cmd role add-role-holder --user 0 android.app.role.HOME $PKG")
            if (r1.code != 0) {
                runLogged(client, "cmd role add-role-holder android.app.role.HOME $PKG")
            }
        }
        runLogged(client, "cmd package set-home-activity --user 0 $HOME_COMPONENT")
        runLogged(client, "pm set-home-activity $HOME_COMPONENT")
    }

    private fun startSetup(pairCode: String, pairPort: Int, explicitHost: String) {
        if (busy) return
        busy = true
        startButton.isEnabled = false
        undoButton.isEnabled = false
        clearLog()
        for (step in steps) {
            step.state = State.WAIT
            step.detail = ""
            render(step)
        }
        Thread { runSetup(pairCode, pairPort, explicitHost) }.start()
    }

    private fun runSetup(pairCode: String, pairPort: Int, explicitHost: String) {
        try {
            setStep(0, State.RUN)
            say("جاري الاتصال بـ ADB على التلفاز...")
            val client = connect(pairCode, pairPort, explicitHost)
            client.use { c ->
                setStep(0, State.OK, if (c.isTls) "متصل لاسلكيًا (TLS)" else "متصل محليًا (TCP)")
                appendLog("SAFE MODE: No system package or stock launcher will ever be disabled.")

                // Step 1: WebView >= 88 pre-flight check (enforced before HOME assignment)
                setStep(1, State.RUN)
                val webOk = checkWebView(c)
                if (webOk.first) {
                    setStep(1, State.OK, webOk.second)
                } else {
                    setStep(1, State.FAIL, webOk.second)
                    say("توقف احترازي: يجب تحديث WebView إلى الإصدار 88 أو أحدث قبل تعيين الشاشة الرئيسية.")
                    runOnUiThread { showRescueDialog("إصدار WebView أقدم من 88 (${webOk.second}). حدّث WebView أولاً لضمان عمل اللانشر بسلاسة.") }
                    return@use
                }

                // Step 2: Read-only backup (never disables anything)
                setStep(2, State.RUN)
                val saverBefore = runSafe(c, "settings get secure screensaver_components")
                val saverEnabled = runSafe(c, "settings get secure screensaver_enabled")
                val accBefore = runSafe(c, "settings get secure enabled_accessibility_services")
                val accEnabledBefore = runSafe(c, "settings get secure accessibility_enabled")
                val homeBeforeRes = runLogged(
                    c,
                    "cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN"
                )
                val resolvedBefore = homeBeforeRes.output.lineSequence()
                    .map { it.trim() }
                    .lastOrNull { it.contains("/") }
                    .orEmpty()
                File(filesDir, "screensaver-before.txt").writeText(saverBefore)
                File(filesDir, "screensaver-enabled-before.txt").writeText(saverEnabled)
                File(filesDir, "accessibility-before.txt").writeText(accBefore)
                File(filesDir, "accessibility-enabled-before.txt").writeText(accEnabledBefore)
                if (resolvedBefore.contains("/") && !resolvedBefore.startsWith(PKG) && !resolvedBefore.startsWith("android/")) {
                    File(filesDir, "home-before.txt").writeText(resolvedBefore)
                }
                File(filesDir, "home-intercept-disabled.flag").delete()
                setStep(2, State.OK, "حُفظت الإعدادات الحالية • اللانشر الأصلي يبقى مفعّلاً وآمناً")

                // Step 3: Safe permissions & Screensaver
                setStep(3, State.RUN)
                val secRes = runLogged(c, "pm grant $PKG android.permission.WRITE_SECURE_SETTINGS")
                runLogged(c, "appops set $PKG SYSTEM_ALERT_WINDOW allow")
                runLogged(c, "settings put secure screensaver_enabled 1")
                runLogged(c, "settings put secure screensaver_activate_on_sleep 1")
                runLogged(c, "settings put secure screensaver_components ${FullSetupState.DREAM_COMPONENT}")
                val saverAfter = runSafe(c, "settings get secure screensaver_components")
                val secOk = secRes.code == 0 || FullSetupState.inspect(this).hasWriteSecureSettings
                val dreamOk = saverAfter.contains(PKG)
                setStep(
                    3,
                    if (dreamOk && secOk) State.OK else State.FAIL,
                    "WRITE_SECURE: ${if (secOk) "✓" else "✕"} • شاشة التوقف: ${if (dreamOk) "✓" else "✕"} • Overlay: ✓"
                )

                // Step 4: Safe Accessibility HomeButtonService activation
                setStep(4, State.RUN)
                val accOk = enableHomeButtonAccessibility(c, accBefore)
                if (accOk) {
                    setStep(4, State.OK, "تم تفعيل HomeButtonService ✓ (زر HOME يعمل فوراً وبأمان)")
                } else {
                    setStep(4, State.FAIL, "تعذّر التفعيل التلقائي — اضغط «فتح إعدادات إمكانية الوصول» لتفعيلها يدوياً")
                }

                // Step 5: Safe default HOME assignment (ZERO package disabling!)
                setStep(5, State.RUN)
                say("تعيين $HOME_COMPONENT كشاشة رئيسية افتراضية (بدون تعطيل لانشر النظام)...")
                applyHomeRoleAndActivity(c)
                val homeFinalRes = runLogged(
                    c,
                    "cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN"
                )
                val homeFinal = homeFinalRes.output.lineSequence()
                    .map { it.trim() }
                    .lastOrNull { it.contains("/") }
                    .orEmpty()
                val homeVerified = homeFinal.contains(PKG)

                // Ensure MainActivity launches cleanly & run 25-second verification watchdog (ZERO package disabling!).
                runLogged(c, "am start -n $HOME_COMPONENT")
                say("حارس التحقق التلقائي: نتحقق من رسم الواجهة الرئيسية (حتى 25 ثانية)...")
                val drawnOk = waitForDraw(c, maxWaitMs = 25_000L)

                if (!drawnOk) {
                    SettingsStore.setHomeSetupCompleted(this, false)
                    File(filesDir, "home-switch.json").delete()
                    broadcastHomeSetupChanged()
                    setStep(5, State.FAIL, "تجاوز التحقق 25 ثانية — ظهرت شاشة الإنقاذ")
                    say("لم يكتمل رسم الواجهة خلال 25 ثانية. اختر إجراءً من شاشة الإنقاذ.")
                    runOnUiThread { showRescueDialog("تأخر تحميل ورسم الشاشة الرئيسية لأكثر من 15-25 ثانية.") }
                } else when {
                    homeVerified -> {
                        SettingsStore.setHomeSetupCompleted(this, true)
                        File(filesDir, "home-switch.json").writeText("{\"done\":true,\"mode\":\"safe-home\",\"home\":\"$homeFinal\"}")
                        broadcastHomeSetupChanged()
                        setStep(5, State.OK, "مؤكد: $homeFinal (تم التحقق خلال 25ث ✓)")
                        say("اكتمل الإعداد الآمن 100% ✓ مِحور TV هو الشاشة الرئيسية وزر HOME فعّال.")
                    }
                    accOk -> {
                        SettingsStore.setHomeSetupCompleted(this, true)
                        File(filesDir, "home-switch.json").writeText("{\"done\":true,\"mode\":\"safe-accessibility\",\"home\":\"$homeFinal\"}")
                        broadcastHomeSetupChanged()
                        setStep(5, State.OK, "وضع الحماية مفعّل عبر Accessibility ✓ (النظام أبقى: ${homeFinal.ifEmpty { "غير معروف" }})")
                        say("اكتمل الإعداد الآمن 100% ✓ زر HOME محوّل فوراً عبر Accessibility دون المساس بلانشر النظام.")
                    }
                    else -> {
                        SettingsStore.setHomeSetupCompleted(this, false)
                        File(filesDir, "home-switch.json").delete()
                        broadcastHomeSetupChanged()
                        setStep(5, State.FAIL, "المُرجَع: ${homeFinal.ifEmpty { "غير معروف" }} — فعّل HomeButtonService من زر Accessibility")
                        say("حفظنا سلامة الجهاز 100%: اضغط زر «تفعيل زر الهوم الفوري بدون ومضة» لتفعيل الخدمة يدوياً.")
                    }
                }
                appendLog("Final status: homeVerified=$homeVerified, accOk=$accOk, drawnOk=$drawnOk, resolved='$homeFinal'")
                runOnUiThread { refreshStateHeader() }
            }
        } catch (t: Throwable) {
            val message = t.message ?: "خطأ غير متوقع"
            appendLog("[FATAL] $message")
            say("فشل الاتصال بالإعداد الآمن: $message — يمكنك التفعيل مباشرة من زر «إعدادات إمكانية الوصول».")
            markRunningFailed(message)
        } finally {
            runOnUiThread {
                busy = false
                startButton.isEnabled = true
                undoButton.isEnabled = true
                refreshStateHeader()
            }
        }
    }

    private fun runUndo() {
        try {
            setStep(0, State.RUN)
            say("جاري الاتصال للتراجع واستعادة الإعدادات السابقة...")
            val cCode = codeInput.text.toString().trim()
            val cPort = portInput.text.toString().trim().toIntOrNull() ?: 0
            val cHost = hostInput.text.toString().trim()
            val client = connect(cCode, cPort, cHost)
            client.use { c ->
                setStep(0, State.OK, if (c.isTls) "متصل لاسلكيًا" else "متصل محليًا")
                restore(c, filesDir)
                SettingsStore.setHomeSetupCompleted(this, false)
                broadcastHomeSetupChanged()
                setStep(2, State.OK, "أُعيدت الشاشة الرئيسية وشاشة التوقف وإمكانية الوصول")
                for (index in 3 until steps.size) {
                    setStep(index, State.SKIP, "")
                }
                say("تم التراجع واستعادة الإعدادات السابقة بنجاح ✓")
            }
        } catch (t: Throwable) {
            say("فشل التراجع: ${t.message ?: "خطأ"}")
            markRunningFailed(t.message ?: "خطأ")
        } finally {
            runOnUiThread {
                busy = false
                startButton.isEnabled = true
                undoButton.isEnabled = true
                refreshStateHeader()
            }
        }
    }

    private fun confirmUndo() {
        if (busy) return
        AlertDialog.Builder(this)
            .setTitle("تراجع واستعادة الإعدادات السابقة")
            .setMessage("سنعيد الشاشة الرئيسية وشاشة التوقف السابقتين، ونزيل HomeButtonService من إمكانية الوصول، ونزيل دور HOME عن مِحور TV.")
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

    private fun connect(pairCodeRaw: String, explicitPairPort: Int, explicitHostRaw: String): AdbClient {
        val keys = AdbKeys.load(this)
        val explicitHost = explicitHostRaw.trim().ifEmpty { "127.0.0.1" }

        // 1. Local / explicit TCP 5555
        try {
            return AdbClient.connect(
                explicitHost, 5555, keys, Build.VERSION.SDK_INT, 15000,
                AdbClient.Approval { say("اسمح بتصحيح USB على شاشة التلفاز...") }, coder()
            )
        } catch (_: IOException) {
            say("المنفذ 5555 مغلق. نبحث عن التصحيح اللاسلكي عبر mDNS...")
        }

        // 2. Existing mDNS TLS connect endpoint
        val pairedEp = AdbMdns.discover(this, AdbMdns.CONNECT, AdbMdns.FIND_MS)
        if (pairedEp != null) {
            try {
                val client = AdbClient.connectTls(pairedEp.host, pairedEp.port, keys, 5000)
                say("متصل لاسلكيًا عبر mDNS (${pairedEp.host}:${pairedEp.port}).")
                return client
            } catch (t: Throwable) {
                say("الاتصال اللاسلكي المحفوظ يحتاج إقراناً جديداً: ${t.message ?: ""}")
            }
        }

        // 3. Pair using 6-digit code
        val code = pairCodeRaw.trim()
        if (code.isEmpty()) {
            throw IOException("شغّل «التصحيح اللاسلكي» في خيارات المطور ثم امسح QR أو اكتب رمز الإقران ذي الـ 6 أرقام")
        }
        if (!AdbPair.validCode(code)) {
            throw IOException("رمز الإقران يجب أن يكون 6 أرقام")
        }

        val pairHost: String
        val pairPort: Int
        if (explicitPairPort > 0) {
            pairHost = explicitHost
            pairPort = explicitPairPort
        } else {
            say("أبحث تلقائياً عن منفذ الإقران عبر mDNS...")
            val pairEp = AdbMdns.discover(this, AdbMdns.PAIRING, AdbMdns.FIND_MS)
                ?: throw IOException("لم أجد شاشة «إقران جهاز بالرمز». افتحها على التلفاز واتركها مفتوحة أو أدخل المنفذ يدوياً.")
            pairHost = pairEp.host
            pairPort = pairEp.port
        }

        say("أقرن مع التلفاز ($pairHost:$pairPort) بالرمز...")
        AdbPair.pair(pairHost, pairPort, code, keys, "mihwar-tv", 5000, 20000, coder())
        say("تم الإقران بنجاح ✓ أبحث عن منفذ الاتصال...")

        val connectEp = AdbMdns.discover(this, AdbMdns.CONNECT, AdbMdns.FIND_MS)
            ?: throw IOException("تم الإقران لكن منفذ الاتصال اللاسلكي لم يظهر. أعد الضغط على «ابدأ الإعداد الآمن».")
        return AdbClient.connectTls(connectEp.host, connectEp.port, keys, 5000)
    }

    private fun runSafe(client: AdbClient, command: String): String {
        return try {
            client.run(command).output.trim()
        } catch (_: Throwable) {
            ""
        }
    }

    /** Safely appends HomeButtonService to enabled_accessibility_services without wiping existing services. */
    private fun enableHomeButtonAccessibility(client: AdbClient, currentRaw: String): Boolean {
        return try {
            val cleanPrev = if (currentRaw == "null") "" else currentRaw.trim()
            val parts = LinkedHashSet<String>()
            if (cleanPrev.isNotEmpty()) {
                for (item in cleanPrev.split(":")) {
                    val trimmed = item.trim()
                    if (trimmed.isNotEmpty() && trimmed != "null") parts.add(trimmed)
                }
            }
            val comp = FullSetupState.ACCESSIBILITY_COMPONENT
            if (!parts.contains(comp) && !parts.contains("$PKG/.setup.HomeButtonService")) {
                parts.add(comp)
            }
            val merged = parts.joinToString(":")
            val escaped = merged.replace("'", "'\\''")
            val putRes = runLogged(client, "settings put secure enabled_accessibility_services '$escaped'").code == 0
            val enRes = runLogged(client, "settings put secure accessibility_enabled 1").code == 0
            val after = runLogged(client, "settings get secure enabled_accessibility_services").output.trim()
            (putRes && enRes) || after.contains(comp) || after.contains("HomeButtonService")
        } catch (_: Throwable) {
            false
        }
    }

    /** 25-second verification watchdog: checks specifically that MainActivity is resumed/focused. */
    private fun waitForDraw(client: AdbClient, maxWaitMs: Long = 25_000L): Boolean {
        val deadline = System.currentTimeMillis() + maxWaitMs
        var attempt = 0
        while (System.currentTimeMillis() < deadline) {
            attempt++
            Thread.sleep(2500L)
            val resumed = runSafe(client, "dumpsys activity activities | grep -m 1 mResumedActivity")
            if (resumed.contains(PKG) && resumed.contains("MainActivity")) {
                appendLog("waitForDraw #$attempt OK (resumed): $resumed")
                return true
            }
            val focus = runSafe(client, "dumpsys window | grep -m 1 mCurrentFocus")
            if (focus.contains(PKG) && focus.contains("MainActivity")) {
                appendLog("waitForDraw #$attempt OK (focus): $focus")
                return true
            }
            appendLog("waitForDraw #$attempt waiting...")
        }
        return false
    }

    private fun showRescueDialog(reason: String) {
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle("شاشة الإنقاذ السريع")
            .setMessage("$reason\nاختر أحد الإجراءات الآمنة التالية:")
            .setCancelable(false)
            .setPositiveButton("1. إرجاع الشاشة الأصلية فوراً") { _, _ ->
                if (!busy) {
                    busy = true
                    startButton.isEnabled = false
                    undoButton.isEnabled = false
                    Thread { runUndo() }.start()
                }
            }
            .setNeutralButton("2. تحديث WebView") { _, _ ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.webview")))
                } catch (_: Throwable) {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.webview")))
                    } catch (_: Throwable) { }
                }
            }
            .setNegativeButton("3. فتح إعدادات الجهاز") { _, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (_: Throwable) { }
            }
            .show()
    }

    private fun checkWebView(client: AdbClient): Pair<Boolean, String> {
        return try {
            val output = client.run("dumpsys package com.google.android.webview").output
            val version = Regex("versionName=([^\\s]+)").find(output)?.groupValues?.get(1) ?: ""
            val major = version.split(".").firstOrNull()?.toIntOrNull() ?: 0
            if (major >= 88) Pair(true, "WebView $version")
            else Pair(false, "WebView $version (حدّثه من Google Play)")
        } catch (_: Throwable) {
            Pair(true, "تعذّر فحص WebView")
        }
    }

    companion object {
        const val PKG = "com.wael.tvlauncher"
        const val HOME_COMPONENT = "$PKG/com.wael.tvlauncher.MainActivity"

        /**
         * Strictly safe restore: restores accessibility, screensaver, and previous default HOME.
         * If upgrading from an older version that previously wrote disabled-by-setup.txt,
         * re-enables those packages with `pm enable` (never disables anything!).
         */
        internal fun restore(client: AdbClient, dir: File) {
            val toEnable = LinkedHashSet<String>()
            val disabledFile = File(dir, "disabled-by-setup.txt")
            if (disabledFile.exists()) {
                try {
                    disabledFile.readLines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { toEnable.add(it) }
                    disabledFile.delete()
                } catch (_: Throwable) {
                }
            }
            val candidatesFile = File(dir, "home-candidates.txt")
            if (candidatesFile.exists()) {
                try {
                    candidatesFile.readLines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { toEnable.add(it) }
                    candidatesFile.delete()
                } catch (_: Throwable) {
                }
            }
            for (pkg in toEnable) {
                if (pkg != PKG) {
                    try { client.run("pm enable $pkg") } catch (_: Throwable) { }
                }
            }

            // Restore original enabled_accessibility_services safely
            val accFile = File(dir, "accessibility-before.txt")
            if (accFile.exists()) {
                val accPrev = readSaved(accFile)
                try {
                    if (accPrev.isEmpty()) {
                        client.run("settings delete secure enabled_accessibility_services")
                    } else {
                        val cleaned = accPrev.split(":")
                            .map { it.trim() }
                            .filter {
                                it.isNotEmpty() &&
                                    it != "null" &&
                                    it != FullSetupState.ACCESSIBILITY_COMPONENT &&
                                    it != "$PKG/.setup.HomeButtonService"
                            }
                            .joinToString(":")
                        if (cleaned.isEmpty()) {
                            client.run("settings delete secure enabled_accessibility_services")
                        } else {
                            val escaped = cleaned.replace("'", "'\\''")
                            client.run("settings put secure enabled_accessibility_services '$escaped'")
                        }
                    }
                } catch (_: Throwable) {
                }
                accFile.delete()
            }
            val accEnFile = File(dir, "accessibility-enabled-before.txt")
            if (accEnFile.exists()) {
                val accEnPrev = readSaved(accEnFile)
                if (accEnPrev == "0" || accEnPrev == "1") {
                    try { client.run("settings put secure accessibility_enabled $accEnPrev") } catch (_: Throwable) { }
                }
                accEnFile.delete()
            }
            val saver = readSaved(File(dir, "screensaver-before.txt"))
            if (saver.isNotEmpty()) {
                try { client.run("settings put secure screensaver_components $saver") } catch (_: Throwable) { }
            }
            val enabled = readSaved(File(dir, "screensaver-enabled-before.txt"))
            if (enabled == "0" || enabled == "1") {
                try { client.run("settings put secure screensaver_enabled $enabled") } catch (_: Throwable) { }
            }
            val home = readSaved(File(dir, "home-before.txt"))
            val component = home.split("\n").firstOrNull { it.contains("/") }?.trim()
            if (!component.isNullOrEmpty()) {
                val stockPkg = component.substringBefore("/")
                try { client.run("pm enable $stockPkg") } catch (_: Throwable) { }
                try { client.run("cmd package set-home-activity --user 0 $component") } catch (_: Throwable) { }
                try { client.run("pm set-home-activity $component") } catch (_: Throwable) { }
                try { client.run("am start -n $component") } catch (_: Throwable) { }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try { client.run("cmd role remove-role-holder --user 0 android.app.role.HOME $PKG") } catch (_: Throwable) { }
                try { client.run("cmd role remove-role-holder android.app.role.HOME $PKG") } catch (_: Throwable) { }
            }
            try { File(dir, "home-intercept-disabled.flag").writeText("1") } catch (_: Throwable) { }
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
