package com.wael.tvlauncher.setup

import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.util.Base64
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * Full TV Launcher + Screensaver setup wizard upgraded with Saudi TV's complete architecture:
 * - Live system status header (FullSetupState)
 * - Automatic mDNS Wireless ADB discovery (Endpoint host + port)
 * - Phone-browser QR code pairing via PairService + PhonePair + QrCode
 * - Manual 6-digit pairing code & optional IP/port input
 * - WRITE_SECURE_SETTINGS + SYSTEM_ALERT_WINDOW + ScreensaverDreamService grants
 * - assets/setup/deadman.sh 180s watchdog (plus AlarmManager SetupRevertReceiver)
 * - Safe default Home replacement + draw verification + home_ok confirmation
 * - Post-verify disabling of home-replaced.txt & optional tcl-safe.txt debloat (with full Undo restore)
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
        Step("نسخة احتياطية كاملة", "حفظ الشاشة الرئيسية وشاشة التوقف وإمكانية الوصول"),
        Step("الصلاحيات وشاشة التوقف", "WRITE_SECURE_SETTINGS + Overlay + Dream + زر الرئيسية (Accessibility)"),
        Step("حارس الأمان (deadman.sh)", "تراجع تلقائي خلال 180 ثانية إذا لم تُرسم الشاشة"),
        Step("تعيين الشاشة الرئيسية", "تثبيت مِحور TV كـ HOME افتراضي للنظام"),
        Step("التحقق من الرسم", "تأكيد ظهور الواجهة وتفعيل home_ok"),
        Step("تعطيل القديم وتحسين الذاكرة", "تعطيل اللانشر القديم بأمان + home-replaced و tcl-safe (قابل للتراجع)")
    )

    private lateinit var rows: LinearLayout
    private lateinit var stateSummary: TextView
    private lateinit var status: TextView
    private lateinit var codeInput: EditText
    private lateinit var hostInput: EditText
    private lateinit var portInput: EditText
    private lateinit var qrView: ImageView
    private lateinit var urlView: TextView
    private lateinit var tclToggleBtn: Button
    private lateinit var homeHelpersToggleBtn: Button
    private lateinit var startButton: Button
    private lateinit var undoButton: Button
    private var deadmanPending: PendingIntent? = null
    private var busy = false
    private var optimizeTcl = true
    private var disableHomeHelpers = true
    private var pairReceiverRegistered = false
    private var activePairCode = ""
    private var activePairPort = 0
    private var activePairHost = ""

    private val pairReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val code = intent?.getStringExtra(PairService.EXTRA_CODE)?.trim().orEmpty()
            val port = intent?.getIntExtra(PairService.EXTRA_PORT, 0) ?: 0
            val host = intent?.getStringExtra(PairService.EXTRA_HOST)?.trim().orEmpty()
            if (code.isNotEmpty() && !busy) {
                codeInput.setText(code)
                if (port > 0) portInput.setText(port.toString())
                if (host.isNotEmpty()) hostInput.setText(host)
                activePairCode = code
                activePairPort = port
                activePairHost = host
                say("تم استلام رمز الإقران من الهاتف ($code). جاري بدء التثبيت الكامل...")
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
            setPadding(dp(34), dp(24), dp(34), dp(22))
        }

        // Right column (RTL Start): Title, live status, steps, inputs, toggles, action buttons
        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "الإعداد الكامل للشاشة الرئيسية"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
        }
        mainCol.addView(title)

        val sub = TextView(this).apply {
            text = "من التلفاز مباشرةً أو بالمسح السريع عبر الجوال — مع حارس أمان تلقائي (deadman.sh 180ث)."
            setTextColor(Color.parseColor("#9AA6B2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setPadding(0, dp(4), 0, dp(8))
        }
        mainCol.addView(sub)

        stateSummary = TextView(this).apply {
            setTextColor(Color.parseColor("#DCE7F5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(14), dp(9), dp(14), dp(9))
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
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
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

        // Inputs row: Pairing code + optional host IP + optional pairing port
        val pairRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(4))
        }
        codeInput = styledEditText("رمز الإقران (6 أرقام)", InputType.TYPE_CLASS_NUMBER, dp(195))
        portInput = styledEditText("المنفذ (تلقائي)", InputType.TYPE_CLASS_NUMBER, dp(125))
        hostInput = styledEditText("IP (127.0.0.1)", InputType.TYPE_CLASS_TEXT, dp(155))
        pairRow.addView(codeInput)
        pairRow.addView(portInput, LinearLayout.LayoutParams(dp(125), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        pairRow.addView(hostInput, LinearLayout.LayoutParams(dp(155), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        mainCol.addView(pairRow)

        // Optimization toggles row (Saudi TV tcl-safe & home-replaced)
        val toggleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        tclToggleBtn = button("تحسين الذاكرة (tcl-safe): مفعّل", accentStyle = false) {
            optimizeTcl = !optimizeTcl
            tclToggleBtn.text = "تحسين الذاكرة (tcl-safe): " + if (optimizeTcl) "مفعّل" else "معطّل"
        }
        homeHelpersToggleBtn = button("تعطيل مساعدات اللانشر القديم: مفعّل", accentStyle = false) {
            disableHomeHelpers = !disableHomeHelpers
            homeHelpersToggleBtn.text = "تعطيل مساعدات اللانشر القديم: " + if (disableHomeHelpers) "مفعّل" else "معطّل"
        }
        toggleRow.addView(tclToggleBtn)
        toggleRow.addView(homeHelpersToggleBtn)
        mainCol.addView(toggleRow)

        status = TextView(this).apply {
            text = "جاهز. شغّل «تصحيح الأخطاء اللاسلكي» أو امسح رمز QR من هاتفك."
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setPadding(0, dp(6), 0, dp(8))
        }
        mainCol.addView(status)

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        undoButton = button("تراجع واستعادة اللانشر الأصلي", accentStyle = false) { confirmUndo() }
        startButton = button("ابدأ الإعداد الكامل", accentStyle = true) {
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

        // Left column (RTL End): Saudi TV-style QR Code phone-pairing card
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
        qrCard.addView(qrView, LinearLayout.LayoutParams(dp(210), dp(210)))

        urlView = TextView(this).apply {
            text = "جاري تشغيل خادم الربط المحلي..."
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(6))
        }
        qrCard.addView(urlView)

        val qrHint = TextView(this).apply {
            text = "1. وصّل الهاتف بنفس شبكة Wi-Fi.\n2. امسح الرمز وأدخل رمز الإقران ذي الـ 6 أرقام من خيارات المطور.\n3. يبدأ التثبيت تلقائياً على التلفاز!"
            setTextColor(Color.parseColor("#9AA6B2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setLineSpacing(0f, 1.35f)
            gravity = Gravity.CENTER
        }
        qrCard.addView(qrHint)

        val refreshBtn = button("تحديث رمز QR", accentStyle = false) { refreshQr() }
        qrCard.addView(refreshBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })

        root.addView(
            qrCard,
            LinearLayout.LayoutParams(dp(270), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_VERTICAL
                marginStart = dp(22)
            }
        )

        setContentView(root)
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
        val homeTxt = if (st.isHomeDefault) "مِحور TV ✓" else "اللانشر الأصلي (${st.currentHomePackage.ifEmpty { "غير معروف" }})"
        val dreamTxt = if (st.isDreamActive) "مفعّلة ✓" else "غير معيّنة"
        val accTxt = if (st.isAccessibilityActive) "مفعّلة ✓" else "معلّقة"
        val secTxt = if (st.hasWriteSecureSettings) "ممنوح ✓" else "معلّق"
        val ovlTxt = if (st.hasOverlayPermission) "ممنوح ✓" else "معلّق"
        stateSummary.text = "الرئيسية: $homeTxt  •  شاشة التوقف: $dreamTxt  •  زر Home (إمكانية الوصول): $accTxt  •  WRITE_SECURE: $secTxt  •  Overlay: $ovlTxt"
    }

    private fun refreshQr() {
        var url = PairService.getActiveUrl()
        if (url.isNullOrBlank()) {
            url = "http://${QrCode.localWifiIpv4(this)}/"
        }
        try {
            qrView.setImageBitmap(QrCode.render(url, dp(210)))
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
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        b.typeface = Typeface.DEFAULT_BOLD
        b.setPadding(dp(18), dp(9), dp(18), dp(9))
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

    private fun startSetup(pairCode: String, pairPort: Int, explicitHost: String) {
        if (busy) return
        busy = true
        activePairCode = pairCode
        activePairPort = pairPort
        activePairHost = explicitHost
        startButton.isEnabled = false
        undoButton.isEnabled = false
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
            say("جاري الاتصال بـ ADB على التلفاز ...")
            val client = connect(pairCode, pairPort, explicitHost)
            client.use { c ->
                setStep(0, State.OK, if (c.isTls) "متصل لاسلكيًا (TLS)" else "متصل محليًا (TCP)")

                setStep(1, State.RUN)
                val webOk = checkWebView(c)
                if (webOk.first) {
                    setStep(1, State.OK, webOk.second)
                } else {
                    setStep(1, State.FAIL, webOk.second)
                    say("تحذير: ${webOk.second}. نكمل الإعداد لكن قد تحتاج لتحديث WebView.")
                }

                setStep(2, State.RUN)
                val saverBefore = c.run("settings get secure screensaver_components").output.trim()
                val saverEnabled = c.run("settings get secure screensaver_enabled").output.trim()
                val accBefore = c.run("settings get secure enabled_accessibility_services").output.trim()
                val accEnabledBefore = c.run("settings get secure accessibility_enabled").output.trim()
                val homeBeforeRaw = c.run(
                    "cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN"
                ).output.trim()
                val stockComponent = homeBeforeRaw.lineSequence().firstOrNull { it.contains("/") }?.trim()
                    ?.takeIf { !it.contains(PKG) }
                    ?: "com.google.android.apps.tv.launcherx/com.google.android.apps.tv.launcherx.home.HomeActivity"
                val stockPkg = stockComponent.substringBefore("/").trim()
                File(filesDir, "screensaver-before.txt").writeText(saverBefore)
                File(filesDir, "screensaver-enabled-before.txt").writeText(saverEnabled)
                File(filesDir, "accessibility-before.txt").writeText(accBefore)
                File(filesDir, "accessibility-enabled-before.txt").writeText(accEnabledBefore)
                File(filesDir, "home-before.txt").writeText(stockComponent)
                setStep(2, State.OK, "حُفظت الرئيسية ($stockPkg) وشاشة التوقف وإمكانية الوصول")

                setStep(3, State.RUN)
                runChecked(c, "pm grant $PKG android.permission.WRITE_SECURE_SETTINGS")
                runChecked(c, "appops set $PKG SYSTEM_ALERT_WINDOW allow")
                runChecked(c, "settings put secure screensaver_enabled 1")
                runChecked(c, "settings put secure screensaver_activate_on_sleep 1")
                runChecked(c, "settings put secure screensaver_components ${FullSetupState.DREAM_COMPONENT}")
                val accOk = enableHomeButtonAccessibility(c, accBefore)
                val saverAfter = c.run("settings get secure screensaver_components").output.trim()
                if (saverAfter.contains(PKG) && accOk) {
                    setStep(3, State.OK, "مُنحت الصلاحيات وعُيّنت شاشة التوقف وخدمة زر الرئيسية")
                } else if (saverAfter.contains(PKG)) {
                    setStep(3, State.OK, "مُنحت الصلاحيات وشاشة التوقف (تحقّق يدوياً من إمكانية الوصول)")
                } else {
                    setStep(3, State.FAIL, "مُنحت الصلاحيات لكن تعذّر تثبيت شاشة التوقف")
                }

                setStep(4, State.RUN)
                armDeadman()
                armShellDeadman(c, stockComponent, 180)
                setStep(4, State.OK, "حارس deadman.sh فعّال (180 ثانية أمان)")

                setStep(5, State.RUN)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runChecked(c, "cmd role add-role-holder android.app.role.HOME $PKG")
                }
                runChecked(c, "cmd package set-home-activity --user 0 $PKG/.MainActivity")
                runChecked(c, "pm set-home-activity $PKG/.MainActivity")
                runChecked(c, "am start -n $PKG/.MainActivity")
                val homeAfter = c.run(
                    "cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN"
                ).output.trim()
                if (!homeAfter.contains(PKG)) {
                    setStep(5, State.FAIL, "لم تُضبط الشاشة الرئيسية")
                    say("فشل الإعداد: لم تُضبط الشاشة الرئيسية. جاري التراجع الآمن...")
                    disarmDeadman()
                    disarmShellDeadman(c)
                    restore(c, filesDir)
                    setStep(6, State.SKIP, "تم التراجع تلقائيًا")
                    setStep(7, State.SKIP, "أُلغي التحسين")
                    return@use
                }
                setStep(5, State.OK, "مِحور TV هو الشاشة الرئيسية")

                setStep(6, State.RUN)
                say("نتحقق من رسم الواجهة الرئيسية على الشاشة...")
                if (!waitForDraw(c)) {
                    setStep(6, State.FAIL, "لم تظهر الواجهة")
                    say("فشل التحقق من الرسم. جاري التراجع الآمن...")
                    disarmDeadman()
                    disarmShellDeadman(c)
                    restore(c, filesDir)
                    setStep(7, State.SKIP, "تم التراجع تلقائيًا")
                    return@use
                }
                setStep(6, State.OK, "الواجهة ظهرت فعلاً وتم تثبيت home_ok")

                try { c.run("touch /data/local/tmp/home_ok") } catch (_: Throwable) { }
                disarmDeadman()
                disarmShellDeadman(c)

                // Step 8: Disable stock launcher package safely (ONLY after waitForDraw passed!) + home-replaced.txt + optional tcl-safe.txt
                setStep(7, State.RUN)
                val disabled = LinkedHashSet<String>()
                var count = 0
                val prevFile = File(filesDir, "disabled-by-setup.txt")
                if (stockPkg.isNotEmpty() && stockPkg != PKG && stockPkg != "android" && stockPkg != "com.android.settings") {
                    say("تعطيل اللانشر القديم ($stockPkg) بأمان...")
                    val resStock = runSafe(c, "pm disable-user --user 0 $stockPkg")
                    if (resStock.contains("disabled", ignoreCase = true) || resStock.contains("new state", ignoreCase = true)) {
                        disabled.add(stockPkg)
                        count++
                        // Re-apply HOME role & launch our activity so system stays anchored cleanly.
                        runChecked(c, "cmd package set-home-activity --user 0 $PKG/.MainActivity")
                        runChecked(c, "pm set-home-activity $PKG/.MainActivity")
                    }
                }
                if (disableHomeHelpers) {
                    say("تعطيل مساعدات الشاشة الرئيسية القديمة...")
                    for (pkg in readAssetPackages("setup/home-replaced.txt")) {
                        if (pkg == PKG) continue
                        val res = runSafe(c, "pm disable-user --user 0 $pkg")
                        if (res.contains("disabled", ignoreCase = true) || res.contains("new state", ignoreCase = true)) {
                            disabled.add(pkg)
                            count++
                        }
                    }
                }
                if (optimizeTcl) {
                    say("تعطيل تطبيقات الإعلانات والقياس (tcl-safe)...")
                    for (pkg in readAssetPackages("setup/tcl-safe.txt")) {
                        if (pkg == PKG) continue
                        val res = runSafe(c, "pm disable-user --user 0 $pkg")
                        if (res.contains("disabled", ignoreCase = true) || res.contains("new state", ignoreCase = true)) {
                            disabled.add(pkg)
                            count++
                        }
                    }
                }
                if (disabled.isNotEmpty()) {
                    val existing = if (prevFile.exists()) prevFile.readLines().map { it.trim() }.filter { it.isNotEmpty() } else emptyList()
                    val merged = LinkedHashSet<String>()
                    merged.addAll(existing)
                    merged.addAll(disabled)
                    prevFile.writeText(merged.joinToString("\n"))
                }
                val stockNote = if (disabled.contains(stockPkg)) "تم تعطيل اللانشر القديم + " else ""
                if (disabled.isNotEmpty()) {
                    setStep(7, State.OK, "${stockNote}تعطيل $count حزمة بأمان (مسجّلة للتراجع)")
                } else if (disableHomeHelpers || optimizeTcl) {
                    setStep(7, State.OK, "لم تُعطّل حزم إضافية")
                } else {
                    setStep(7, State.SKIP, "تم تخطي تعطيل الحزم الاختياري")
                }

                // Enable ADB TCP 5555 last (restarting adbd drops the current connection cleanly after setup finishes).
                try {
                    c.run("setprop service.adb.tcp.port 5555")
                    c.run("stop adbd")
                    c.run("start adbd")
                } catch (_: Throwable) {
                }

                File(filesDir, "home-switch.json").writeText("{\"done\":true}")
                say("اكتمل الإعداد الكامل بنجاح ✓ سيختفي زر «الشاشة الرئيسية» تلقائياً عند العودة للرئيسية.")
                runOnUiThread { refreshStateHeader() }
            }
        } catch (t: Throwable) {
            val message = t.message ?: "خطأ غير متوقع"
            say("فشل الإعداد: $message")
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
            say("جاري الاتصال للتراجع واستعادة اللانشر الأصلي...")
            val cCode = codeInput.text.toString().trim()
            val cPort = portInput.text.toString().trim().toIntOrNull() ?: 0
            val cHost = hostInput.text.toString().trim()
            val client = connect(cCode, cPort, cHost)
            client.use { c ->
                setStep(0, State.OK, if (c.isTls) "متصل لاسلكيًا" else "متصل محليًا")
                disarmDeadman()
                disarmShellDeadman(c)
                restore(c, filesDir)
                setStep(2, State.OK, "أُعيدت الشاشة الرئيسية وشاشة التوقف والحزم المعطلة")
                for (index in 3 until steps.size) {
                    setStep(index, State.SKIP, "")
                }
                say("تم التراجع الكامل واستعادة اللانشر الأصلي بنجاح ✓")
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
            .setTitle("تراجع واستعادة اللانشر الأصلي")
            .setMessage("سنعيد الشاشة الرئيسية وشاشة التوقف السابقتين، ونفعّل جميع الحزم التي عُطّلت أثناء الإعداد، ونزيل دور HOME عن مِحور TV.")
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
     * Four ways to reach the TV's adbd, in order:
     * 1) Local TCP 5555 (or explicit host:5555)
     * 2) Existing paired wireless TLS port discovered via mDNS (host + port)
     * 3) Pairing with the 6-digit code (from QR phone browser or TV remote input) + explicit/mDNS pairing port
     * 4) Re-discovering wireless TLS connect port after pairing
     */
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

        // 2. Existing mDNS TLS connect endpoint (if no fresh pairing code is forcing re-pair)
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

        // 3. Pair using 6-digit code (phone QR or remote input)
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
            ?: throw IOException("تم الإقران لكن منفذ الاتصال اللاسلكي لم يظهر. أعد الضغط على «ابدأ الإعداد الكامل».")
        return AdbClient.connectTls(connectEp.host, connectEp.port, keys, 5000)
    }

    private fun runChecked(client: AdbClient, command: String): Boolean {
        return try {
            client.run(command).code == 0
        } catch (_: Throwable) {
            false
        }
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
            val putRes = runChecked(client, "settings put secure enabled_accessibility_services '$escaped'")
            val enRes = runChecked(client, "settings put secure accessibility_enabled 1")
            val after = runSafe(client, "settings get secure enabled_accessibility_services")
            (putRes && enRes) || after.contains(comp) || after.contains("HomeButtonService")
        } catch (_: Throwable) {
            false
        }
    }

    private fun readAssetPackages(assetPath: String): List<String> {
        val out = ArrayList<String>()
        try {
            assets.open(assetPath).use { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { br ->
                    while (true) {
                        val line = br.readLine() ?: break
                        val hash = line.indexOf('#')
                        val clean = (if (hash >= 0) line.substring(0, hash) else line).trim()
                        if (clean.isNotEmpty()) out.add(clean)
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return out
    }

    private fun readAssetString(assetPath: String): String {
        return try {
            assets.open(assetPath).use { input ->
                input.bufferedReader(StandardCharsets.UTF_8).readText()
            }
        } catch (_: Throwable) {
            ""
        }
    }

    /** Four checks, five seconds apart: the launcher must be resumed/focused. */
    private fun waitForDraw(client: AdbClient): Boolean {
        for (attempt in 1..4) {
            Thread.sleep(5000)
            val resumed = runSafe(client, "dumpsys activity activities | grep -m 1 mResumedActivity")
            if (resumed.contains(PKG)) return true
            val focus = runSafe(client, "dumpsys window | grep -m 1 mCurrentFocus")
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
        val trigger = System.currentTimeMillis() + 190_000L
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                alarm.setExact(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } catch (_: Throwable) {
            try {
                alarm.set(AlarmManager.RTC_WAKEUP, trigger, pending)
            } catch (_: Throwable) {
            }
        }
    }

    private fun disarmDeadman() {
        val pending = deadmanPending ?: return
        try {
            val alarm = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.cancel(pending)
        } catch (_: Throwable) {
        }
        deadmanPending = null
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

    /** Deploys Saudi TV's deadman.sh from assets/setup/deadman.sh (or fallback) and starts it for [limitSeconds]. */
    private fun armShellDeadman(client: AdbClient, stockHome: String, limitSeconds: Int) {
        val assetScript = readAssetString("setup/deadman.sh")
        val script = if (assetScript.isNotBlank()) {
            assetScript.replace("\r\n", "\n")
        } else {
            "#!/system/bin/sh\n" +
                "STOCK=\"\${1:-$stockHome}\"\n" +
                "LIMIT=\"\${2:-$limitSeconds}\"\n" +
                "i=0\n" +
                "while [ \$i -lt \"\$LIMIT\" ]; do\n" +
                "  [ -f /data/local/tmp/home_ok ] && exit 0\n" +
                "  sleep 1\n" +
                "  i=\$((i + 1))\n" +
                "done\n" +
                "pm enable \"\${STOCK%%/*}\"\n" +
                "pm enable com.google.android.tungsten.setupwraith\n" +
                "cmd package set-home-activity --user 0 \"\$STOCK\"\n" +
                "am start -n \"\$STOCK\" 2>/dev/null\n" +
                "input keyevent KEYCODE_HOME\n"
        }
        val b64 = Base64.encodeToString(script.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
        try {
            client.run(
                "echo '$b64' | base64 -d > /data/local/tmp/deadman.sh && " +
                    "chmod 755 /data/local/tmp/deadman.sh && " +
                    "rm -f /data/local/tmp/home_ok && " +
                    "nohup sh /data/local/tmp/deadman.sh '$stockHome' $limitSeconds >/dev/null 2>&1 &"
            )
        } catch (_: Throwable) {
        }
    }

    private fun disarmShellDeadman(client: AdbClient) {
        try {
            client.run("pkill -f /data/local/tmp/deadman.sh")
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val PKG = "com.wael.tvlauncher"

        /** Full restore: re-enables disabled packages (including stock launcher), accessibility, setupwraith, and previous screensaver. */
        internal fun restore(client: AdbClient, dir: File) {
            // Re-enable packages disabled by setup (includes stock launcher & helpers)
            val disabledFile = File(dir, "disabled-by-setup.txt")
            if (disabledFile.exists()) {
                try {
                    disabledFile.readLines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { pkg ->
                        try { client.run("pm enable $pkg") } catch (_: Throwable) { }
                    }
                    disabledFile.delete()
                } catch (_: Throwable) {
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
                try { client.run("pm enable com.google.android.tungsten.setupwraith") } catch (_: Throwable) { }
                try { client.run("cmd package set-home-activity --user 0 $component") } catch (_: Throwable) { }
                try { client.run("pm set-home-activity $component") } catch (_: Throwable) { }
                try { client.run("am start -n $component") } catch (_: Throwable) { }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try { client.run("cmd role remove-role-holder android.app.role.HOME $PKG") } catch (_: Throwable) { }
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
