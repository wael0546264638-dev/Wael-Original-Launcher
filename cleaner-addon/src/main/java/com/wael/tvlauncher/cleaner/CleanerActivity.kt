package com.wael.tvlauncher.cleaner

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Standalone Native TV Maintenance & Speed Utility Add-on
 * (100% Native Kotlin, ZERO WebView, zero external dependencies).
 *
 * Tabs:
 * 1) Real Internet Speed Test (Download Mbps + Ping ms)
 * 2) RAM Cleaner & Background Task Killer
 * 3) Device Resource Monitor (Storage, CPU, Thermal, System Info)
 * 4) Quick App Manager (Open / App Info / Uninstall)
 */
class CleanerActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val speedRunning = AtomicBoolean(false)

    private lateinit var contentHost: FrameLayout
    private lateinit var tabBtns: MutableMap<Tab, TextView>
    private var activeTab = Tab.SPEED

    private enum class Tab(val label: String) {
        SPEED("🚀 قياس السرعة"),
        RAM("⚡ تنظيف الذاكرة"),
        SYSTEM("📊 موارد الجهاز"),
        APPS("📦 مدير التطبيقات")
    }

    private var lastPingMs = -1L
    private var lastDownMbps = 0.0
    private var lastSpeedStatus = "اضغط «بدء القياس الحقيقي» لاختبار سرعة الإنترنت والاستجابة"

    private var lastCleanSummary = ""

    private val ramPollRunnable = object : Runnable {
        override fun run() {
            if (!isFinishing && activeTab == Tab.RAM) {
                refreshRamGaugeOnly()
            }
            handler.postDelayed(this, 2500L)
        }
    }
    private var ramGaugeView: GaugeView? = null
    private var ramStatsTv: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Guard: this addon runs only inside Wael Original Launcher.
        run {
            val launcherPkg = "com.wael.tvlauncher"
            val launcherInfo = try { packageManager.getPackageInfo(launcherPkg, android.content.pm.PackageManager.GET_SIGNATURES) } catch (_: Throwable) { null }
            val selfInfo = try { packageManager.getPackageInfo(packageName, android.content.pm.PackageManager.GET_SIGNATURES) } catch (_: Throwable) { null }
            val launcherSig = launcherInfo?.signatures?.firstOrNull()?.toByteArray()
            val selfSig = selfInfo?.signatures?.firstOrNull()?.toByteArray()
            if (launcherInfo == null || launcherSig == null || selfSig == null || !launcherSig.contentEquals(selfSig)) {
                android.app.AlertDialog.Builder(this)
                    .setTitle("إضافة لانشر وائل")
                    .setMessage("هذه الإضافة تعمل حصرياً داخل لانشر وائل الأصلي (Wael Original Launcher)")
                    .setCancelable(false)
                    .setPositiveButton("إغلاق") { _, _ -> finish() }
                    .show()
                return
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        buildShell()
        showTab(Tab.SPEED)
        handler.postDelayed(ramPollRunnable, 2500L)
    }

    override fun onDestroy() {
        speedRunning.set(false)
        handler.removeCallbacksAndMessages(null)
        io.shutdownNow()
        super.onDestroy()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun cardBg(c1: Int, c2: Int, radiusDp: Int = 20, stroke: Int = 0x38FFFFFF, strokeDp: Int = 1): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2)).apply {
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), stroke)
        }
    }

    private fun styleBtn(v: View, normal: Int, focused: Int, selected: Boolean = false, radiusDp: Int = 16) {
        v.isFocusable = true
        v.background = cardBg(
            if (selected) focused else normal,
            if (selected) Color.parseColor("#0284C7") else darken(normal),
            radiusDp,
            if (selected) Color.parseColor("#7DD3FC") else 0x45FFFFFF,
            if (selected) 2 else 1
        )
        v.setOnFocusChangeListener { view, hasFocus ->
            view.background = if (hasFocus) {
                cardBg(Color.parseColor("#0EA5E9"), Color.parseColor("#0369A1"), radiusDp, Color.parseColor("#FFD54F"), 3)
            } else {
                cardBg(
                    if (selected) focused else normal,
                    if (selected) Color.parseColor("#0284C7") else darken(normal),
                    radiusDp,
                    if (selected) Color.parseColor("#7DD3FC") else 0x45FFFFFF,
                    if (selected) 2 else 1
                )
            }
            view.animate().scaleX(if (hasFocus) 1.05f else 1f).scaleY(if (hasFocus) 1.05f else 1f).setDuration(110).start()
        }
    }

    private fun darken(c: Int): Int = Color.rgb(
        (Color.red(c) * 0.72f).toInt(),
        (Color.green(c) * 0.72f).toInt(),
        (Color.blue(c) * 0.72f).toInt()
    )

    private fun buildShell() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(26), dp(20), dp(26), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#06111F"),
                    Color.parseColor("#0B2038"),
                    Color.parseColor("#071525")
                )
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54))
        }

        val backBtn = TextView(this).apply {
            text = "↩ خروج"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(9), dp(18), dp(9))
            styleBtn(this, Color.parseColor("#1E293B"), Color.parseColor("#0369A1"))
            setOnClickListener { finish() }
        }
        header.addView(backBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(46)))

        header.addView(TextView(this).apply {
            text = "⚡ أدوات صيانة وتسريع التلفاز"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(18), 0, dp(18), 0)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        root.addView(header)

        val tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12)
                bottomMargin = dp(14)
            }
        }
        tabBtns = LinkedHashMap()
        Tab.values().forEach { tab ->
            val tv = TextView(this).apply {
                text = tab.label
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(22), dp(10), dp(22), dp(10))
                setOnClickListener { showTab(tab) }
            }
            tabBtns[tab] = tv
            tabRow.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(10)
            })
        }
        root.addView(tabRow)

        contentHost = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(contentHost)

        setContentView(root)
    }

    private fun refreshTabStyles() {
        tabBtns.forEach { (tab, tv) ->
            styleBtn(tv, Color.parseColor("#162840"), Color.parseColor("#0284C7"), selected = (tab == activeTab), radiusDp = 16)
        }
    }

    private fun showTab(tab: Tab) {
        activeTab = tab
        ramGaugeView = null
        ramStatsTv = null
        refreshTabStyles()
        contentHost.removeAllViews()
        when (tab) {
            Tab.SPEED -> renderSpeedTab()
            Tab.RAM -> renderRamTab()
            Tab.SYSTEM -> renderSystemTab()
            Tab.APPS -> renderAppsTab()
        }
    }

    // ------------------------------------------------------------------
    // 1. REAL SPEED TEST
    // ------------------------------------------------------------------
    private fun renderSpeedTab() {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        val gauge = GaugeView(this).apply {
            maxValue = 150f
            value = lastDownMbps.toFloat().coerceIn(0f, 150f)
            unit = "Mbps"
            label = "سرعة التحميل"
            accentHex = Color.parseColor("#38BDF8")
        }
        wrap.addView(gauge, LinearLayout.LayoutParams(dp(330), dp(330)).apply { marginEnd = dp(34) })

        val infoCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(26), dp(22), dp(26), dp(22))
            background = cardBg(0xD80E2238.toInt(), 0xE80A192B.toInt(), 24)
        }

        val downTv = TextView(this).apply {
            text = if (lastDownMbps > 0.0) String.format(Locale.US, "التحميل: %.2f Mbps", lastDownMbps) else "التحميل: —"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val pingTv = TextView(this).apply {
            text = if (lastPingMs >= 0) "زمن الاستجابة (Ping): $lastPingMs ms" else "زمن الاستجابة (Ping): —"
            setTextColor(Color.parseColor("#7DD3FC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(10), 0, dp(10))
        }
        val qualityTv = TextView(this).apply {
            text = lastSpeedStatus
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setLineSpacing(dp(5).toFloat(), 1.1f)
            setPadding(0, 0, 0, dp(18))
        }
        infoCol.addView(downTv)
        infoCol.addView(pingTv)
        infoCol.addView(qualityTv)

        val startBtn = TextView(this).apply {
            text = if (speedRunning.get()) "⏳ جارٍ القياس..." else "🚀 بدء القياس الحقيقي"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(14), dp(28), dp(14))
            styleBtn(this, Color.parseColor("#0284C7"), Color.parseColor("#0369A1"), selected = true, radiusDp = 18)
            setOnClickListener {
                if (speedRunning.compareAndSet(false, true)) {
                    text = "⏳ جارٍ اختبار الاستجابة..."
                    qualityTv.text = "يتم الآن قياس Ping ثم تحميل حزمة اختبار حقيقية لحساب Mbps بدقة..."
                    runRealSpeedTest(
                        onPing = { ping ->
                            lastPingMs = ping
                            pingTv.text = if (ping >= 0) "زمن الاستجابة (Ping): $ping ms" else "زمن الاستجابة: تعذّر القياس"
                            text = "⏳ جارٍ قياس سرعة التحميل..."
                        },
                        onProgress = { mbps ->
                            lastDownMbps = mbps
                            gauge.value = mbps.toFloat().coerceIn(0f, 150f)
                            gauge.invalidate()
                            downTv.text = String.format(Locale.US, "التحميل: %.2f Mbps", mbps)
                        },
                        onDone = { mbps, ping, err ->
                            speedRunning.set(false)
                            text = "🔄 إعادة القياس"
                            if (err != null && mbps <= 0.0) {
                                lastSpeedStatus = err
                                qualityTv.text = err
                            } else {
                                lastDownMbps = mbps
                                lastPingMs = ping
                                val verdict = when {
                                    mbps >= 40.0 -> "ممتازة جداً — مثالية لبث 4K بدون تقطيع."
                                    mbps >= 15.0 -> "جيدة جداً — مناسبة لبث Full HD بسلاسة."
                                    mbps >= 5.0 -> "متوسطة — مناسبة لبث HD والمحتوى الخفيف."
                                    else -> "بطيئة نسبياً — يُنصح بالاقتراب من الراوتر أو استخدام إيثرنت."
                                }
                                lastSpeedStatus = verdict
                                qualityTv.text = verdict
                                gauge.value = mbps.toFloat().coerceIn(0f, 150f)
                                gauge.invalidate()
                                downTv.text = String.format(Locale.US, "التحميل: %.2f Mbps", mbps)
                            }
                        }
                    )
                }
            }
        }
        infoCol.addView(startBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        wrap.addView(infoCol, LinearLayout.LayoutParams(dp(470), ViewGroup.LayoutParams.WRAP_CONTENT))

        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        startBtn.post { startBtn.requestFocus() }
    }

    private fun runRealSpeedTest(
        onPing: (Long) -> Unit,
        onProgress: (Double) -> Unit,
        onDone: (Double, Long, String?) -> Unit
    ) {
        io.execute {
            // 1) Measure real HTTP HEAD latency across 3 samples
            val pingEndpoints = listOf(
                "https://speed.cloudflare.com/__down?bytes=0",
                "https://www.google.com/generate_204",
                "https://connectivitycheck.gstatic.com/generate_204"
            )
            val samples = mutableListOf<Long>()
            for (url in pingEndpoints) {
                var c: HttpURLConnection? = null
                try {
                    val t0 = SystemClock.elapsedRealtime()
                    c = (URL(url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "HEAD"
                        connectTimeout = 5000
                        readTimeout = 5000
                        useCaches = false
                    }
                    c.responseCode
                    val dt = SystemClock.elapsedRealtime() - t0
                    if (dt in 1..4999) samples.add(dt)
                } catch (_: Throwable) {
                } finally {
                    c?.disconnect()
                }
            }
            val avgPing = if (samples.isNotEmpty()) samples.sorted()[samples.size / 2] else -1L
            handler.post { if (!isFinishing) onPing(avgPing) }

            // 2) Real download test (~8 MB cap or 7 seconds)
            val testUrls = listOf(
                "https://speed.cloudflare.com/__down?bytes=10000000",
                "https://proof.ovh.net/files/10Mb.dat"
            )
            var measuredMbps = 0.0
            var succeeded = false
            var lastError: String? = null
            for (url in testUrls) {
                if (!speedRunning.get()) break
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 7000
                        readTimeout = 10_000
                        useCaches = false
                        setRequestProperty("Cache-Control", "no-cache")
                    }
                    if (conn.responseCode !in 200..299) {
                        lastError = "تعذّر الاتصال بخادم القياس (HTTP ${conn.responseCode})"
                        continue
                    }
                    val buf = ByteArray(32 * 1024)
                    var totalBytes = 0L
                    val startNs = System.nanoTime()
                    var lastReportMs = 0L
                    conn.inputStream.use { input ->
                        while (speedRunning.get()) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            totalBytes += n
                            val elapsedSec = (System.nanoTime() - startNs) / 1_000_000_000.0
                            val nowMs = SystemClock.elapsedRealtime()
                            if (elapsedSec > 0.25 && nowMs - lastReportMs > 180L) {
                                lastReportMs = nowMs
                                val mbps = (totalBytes * 8.0) / (elapsedSec * 1_000_000.0)
                                measuredMbps = mbps
                                handler.post { if (!isFinishing) onProgress(mbps) }
                            }
                            if (elapsedSec >= 7.0 || totalBytes >= 10L * 1024L * 1024L) break
                        }
                    }
                    val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                    if (totalBytes > 50_000L) {
                        measuredMbps = (totalBytes * 8.0) / (totalSec * 1_000_000.0)
                        succeeded = true
                        break
                    }
                } catch (t: Throwable) {
                    lastError = "تعذّر القياس: تحقق من اتصال الإنترنت"
                } finally {
                    conn?.disconnect()
                }
            }
            handler.post {
                if (!isFinishing) {
                    onDone(measuredMbps, avgPing, if (succeeded) null else (lastError ?: "لا يوجد اتصال بالإنترنت"))
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // 2. RAM CLEANER & TASK KILLER
    // ------------------------------------------------------------------
    private fun readMemInfo(): ActivityManager.MemoryInfo {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    }

    private fun refreshRamGaugeOnly() {
        val mi = readMemInfo()
        val totalMb = (mi.totalMem / (1024 * 1024)).coerceAtLeast(1)
        val availMb = (mi.availMem / (1024 * 1024))
        val usedMb = (totalMb - availMb).coerceAtLeast(0)
        val pct = (usedMb * 100f / totalMb).coerceIn(0f, 100f)
        ramGaugeView?.apply {
            value = pct
            accentHex = when {
                pct >= 85f -> Color.parseColor("#EF4444")
                pct >= 70f -> Color.parseColor("#F59E0B")
                else -> Color.parseColor("#22C55E")
            }
            invalidate()
        }
        ramStatsTv?.text = "المستخدم: $usedMb MB  ·  المتاح: $availMb MB  ·  الإجمالي: $totalMb MB"
    }

    private fun renderRamTab() {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        val gauge = GaugeView(this).apply {
            maxValue = 100f
            unit = "%"
            label = "استهلاك الذاكرة RAM"
            accentHex = Color.parseColor("#22C55E")
        }
        ramGaugeView = gauge
        wrap.addView(gauge, LinearLayout.LayoutParams(dp(330), dp(330)).apply { marginEnd = dp(34) })

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(26), dp(22), dp(26), dp(22))
            background = cardBg(0xD80E2238.toInt(), 0xE80A192B.toInt(), 24)
        }
        col.addView(TextView(this).apply {
            text = "تنظيف الذاكرة وإغلاق مهام الخلفية"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            typeface = Typeface.DEFAULT_BOLD
        })
        val statsTv = TextView(this).apply {
            setTextColor(Color.parseColor("#7DD3FC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(10), 0, dp(10))
        }
        ramStatsTv = statsTv
        col.addView(statsTv)

        val resultTv = TextView(this).apply {
            text = lastCleanSummary.ifBlank { "اضغط زر التنظيف لتحرير الذاكرة من التطبيقات غير النشطة وتسريع استجابة التلفاز." }
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setLineSpacing(dp(5).toFloat(), 1.1f)
            setPadding(0, 0, 0, dp(18))
        }
        col.addView(resultTv)

        val cleanBtn = TextView(this).apply {
            text = "⚡ تنظيف الذاكرة الآن"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(14), dp(28), dp(14))
            styleBtn(this, Color.parseColor("#16A34A"), Color.parseColor("#15803D"), selected = true, radiusDp = 18)
            setOnClickListener {
                text = "⏳ جارٍ التنظيف..."
                io.execute {
                    val beforeAvail = readMemInfo().availMem
                    val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                    var killed = 0
                    val selfPkg = packageName
                    try {
                        val pkgs = packageManager.getInstalledApplications(0)
                        for (app in pkgs) {
                            val isSys = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                            if (!isSys && app.packageName != selfPkg && !app.packageName.startsWith("com.wael.tvlauncher")) {
                                try {
                                    am.killBackgroundProcesses(app.packageName)
                                    killed++
                                } catch (_: Throwable) { }
                            }
                        }
                    } catch (_: Throwable) { }
                    try { Runtime.getRuntime().gc() } catch (_: Throwable) { }
                    try { Thread.sleep(600L) } catch (_: Throwable) { }
                    val afterAvail = readMemInfo().availMem
                    val freedMb = ((afterAvail - beforeAvail) / (1024 * 1024)).coerceAtLeast(0)
                    val msg = "✔ تم إرسال إشارة إيقاف لـ $killed تطبيق خلفي وتحرير حوالي $freedMb MB من الذاكرة!"
                    handler.post {
                        if (isFinishing) return@post
                        lastCleanSummary = msg
                        resultTv.text = msg
                        resultTv.setTextColor(Color.parseColor("#86EFAC"))
                        text = "⚡ تنظيف الذاكرة الآن"
                        refreshRamGaugeOnly()
                        Toast.makeText(this@CleanerActivity, "تم تحرير $freedMb MB", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        col.addView(cleanBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        wrap.addView(col, LinearLayout.LayoutParams(dp(470), ViewGroup.LayoutParams.WRAP_CONTENT))

        contentHost.addView(wrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        refreshRamGaugeOnly()
        cleanBtn.post { cleanBtn.requestFocus() }
    }

    // ------------------------------------------------------------------
    // 3. SYSTEM & HARDWARE MONITOR
    // ------------------------------------------------------------------
    private fun renderSystemTab() {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(8), dp(6), dp(8), dp(22))
        }

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalGb = (stat.totalBytes / (1024.0 * 1024.0 * 1024.0))
        val freeGb = (stat.availableBytes / (1024.0 * 1024.0 * 1024.0))
        val usedGb = (totalGb - freeGb).coerceAtLeast(0.0)
        val storagePct = if (totalGb > 0) ((usedGb / totalGb) * 100).toInt() else 0

        val mi = readMemInfo()
        val ramTotalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val ramFreeMb = mi.availMem / (1024 * 1024)

        val tempText = readCpuTemp()
        val uptimeMin = SystemClock.elapsedRealtime() / 60_000L
        val upH = uptimeMin / 60L
        val upM = uptimeMin % 60L

        val dm = resources.displayMetrics
        val rows = listOf(
            Triple("💾 المساحة الداخلية", String.format(Locale.US, "المستخدم: %.1f GB من %.1f GB (%d%%)", usedGb, totalGb, storagePct), String.format(Locale.US, "المتاح الآن: %.1f GB", freeGb)),
            Triple("🧠 الذاكرة العشوائية RAM", String.format(Locale.US, "الإجمالي: %.2f GB", ramTotalGb), "المتاح الآن: $ramFreeMb MB"),
            Triple("🌡️ المعالج والحرارة", "عدد الأنوية: ${Runtime.getRuntime().availableProcessors()} · المعمارية: ${Build.SUPPORTED_ABIS.firstOrNull() ?: "غير معروف"}", tempText),
            Triple("📺 نظام Android TV", "${Build.MANUFACTURER} ${Build.MODEL}", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"),
            Triple("🖥️ الشاشة وزمن التشغيل", "${dm.widthPixels} × ${dm.heightPixels} (${dm.densityDpi} dpi)", "مدة التشغيل: ${upH} ساعة و ${upM} دقيقة")
        )

        var first: View? = null
        rows.forEach { (title, line1, line2) ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(22), dp(16), dp(22), dp(16))
                isFocusable = true
                background = cardBg(0xD80E2238.toInt(), 0xE80A192B.toInt(), 18)
                setOnFocusChangeListener { v, f ->
                    v.background = if (f) cardBg(0xF0153150.toInt(), 0xF00E243C.toInt(), 18, Color.parseColor("#FFD54F"), 3)
                    else cardBg(0xD80E2238.toInt(), 0xE80A192B.toInt(), 18)
                }
            }
            card.addView(TextView(this).apply {
                text = title
                setTextColor(Color.parseColor("#7DD3FC"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            card.addView(TextView(this).apply {
                text = line1
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setPadding(0, dp(6), 0, dp(2))
            })
            card.addView(TextView(this).apply {
                text = line2
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            })
            col.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            })
            if (first == null) first = card
        }

        scroll.addView(col)
        contentHost.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        first?.post { first?.requestFocus() }
    }

    private fun readCpuTemp(): String {
        val candidates = listOf(
            "/sys/class/thermal/thermal_zone0/temp",
            "/sys/class/thermal/thermal_zone1/temp",
            "/sys/devices/virtual/thermal/thermal_zone0/temp"
        )
        for (path in candidates) {
            try {
                val f = File(path)
                if (f.exists() && f.canRead()) {
                    val raw = f.readText().trim().toDoubleOrNull() ?: continue
                    val celsius = if (raw > 1000) raw / 1000.0 else raw
                    if (celsius in 10.0..120.0) {
                        return String.format(Locale.US, "حرارة المعالج التقريبية: %.1f°C", celsius)
                    }
                }
            } catch (_: Throwable) { }
        }
        return "حرارة المعالج: محمية من النظام"
    }

    // ------------------------------------------------------------------
    // 4. QUICK APP MANAGER
    // ------------------------------------------------------------------
    private fun renderAppsTab() {
        val loading = TextView(this).apply {
            text = "⏳ جارٍ جلب التطبيقات المثبتة..."
            setTextColor(Color.parseColor("#7DD3FC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            gravity = Gravity.CENTER
        }
        contentHost.addView(loading, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        io.execute {
            val pm = packageManager
            val apps = try {
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName != packageName }
                    .map { Triple(it.packageName, it.loadLabel(pm).toString(), it.sourceDir) }
                    .sortedBy { it.second.lowercase(Locale.ROOT) }
            } catch (_: Throwable) { emptyList() }

            handler.post {
                if (isFinishing || activeTab != Tab.APPS) return@post
                contentHost.removeAllViews()
                if (apps.isEmpty()) {
                    contentHost.addView(TextView(this).apply {
                        text = "لا توجد تطبيقات مستخدم إضافية ظاهرها النظام."
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                        gravity = Gravity.CENTER
                    }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                    return@post
                }
                val scroll = ScrollView(this)
                val list = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    setPadding(dp(8), dp(4), dp(8), dp(22))
                }
                var first: View? = null
                apps.forEach { (pkg, label, srcDir) ->
                    val sizeMb = try { File(srcDir).length() / (1024.0 * 1024.0) } catch (_: Throwable) { 0.0 }
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        setPadding(dp(18), dp(12), dp(18), dp(12))
                        background = cardBg(0xD80E2238.toInt(), 0xE80A192B.toInt(), 16)
                    }
                    val meta = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                    meta.addView(TextView(this).apply {
                        text = label
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    })
                    meta.addView(TextView(this).apply {
                        text = String.format(Locale.US, "%s  ·  %.1f MB", pkg, sizeMb)
                        setTextColor(Color.parseColor("#94A3B8"))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    })
                    row.addView(meta, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                    val openBtn = TextView(this).apply {
                        text = "فتح"
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(16), dp(8), dp(16), dp(8))
                        styleBtn(this, Color.parseColor("#0284C7"), Color.parseColor("#0369A1"), radiusDp = 12)
                        setOnClickListener {
                            try {
                                val li = pm.getLaunchIntentForPackage(pkg) ?: pm.getLeanbackLaunchIntentForPackage(pkg)
                                if (li != null) startActivity(li)
                            } catch (_: Throwable) { }
                        }
                    }
                    val infoBtn = TextView(this).apply {
                        text = "معلومات"
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(16), dp(8), dp(16), dp(8))
                        styleBtn(this, Color.parseColor("#334155"), Color.parseColor("#475569"), radiusDp = 12)
                        setOnClickListener {
                            try {
                                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                            } catch (_: Throwable) { }
                        }
                    }
                    val delBtn = TextView(this).apply {
                        text = "حذف"
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(16), dp(8), dp(16), dp(8))
                        styleBtn(this, Color.parseColor("#991B1B"), Color.parseColor("#DC2626"), radiusDp = 12)
                        setOnClickListener {
                            try {
                                startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
                            } catch (_: Throwable) { }
                        }
                    }
                    row.addView(openBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
                    row.addView(infoBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
                    row.addView(delBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })

                    list.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })
                    if (first == null) first = openBtn
                }
                scroll.addView(list)
                contentHost.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                first?.post { first?.requestFocus() }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_BACK) {
            finish()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private class GaugeView(context: Context) : View(context) {
        var maxValue = 100f
        var value = 0f
        var unit = "%"
        var label = ""
        var accentHex = Color.parseColor("#38BDF8")

        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 28f
            strokeCap = Paint.Cap.ROUND
            color = 0x33FFFFFF
        }
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 28f
            strokeCap = Paint.Cap.ROUND
        }
        private val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        private val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7DD3FC.toInt()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        private val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textAlign = Paint.Align.CENTER
        }
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val s = minOf(width, height).toFloat()
            val pad = s * 0.12f
            rect.set(pad, pad, width - pad, height - pad)
            val cx = width / 2f
            val cy = height / 2f

            canvas.drawArc(rect, 135f, 270f, false, trackPaint)
            arcPaint.color = accentHex
            val sweep = ((value / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f)) * 270f
            canvas.drawArc(rect, 135f, sweep, false, arcPaint)

            valPaint.textSize = s * 0.21f
            unitPaint.textSize = s * 0.08f
            lblPaint.textSize = s * 0.068f

            val formatted = if (value >= 100f || unit == "%") "${value.toInt()}" else String.format(Locale.US, "%.1f", value)
            canvas.drawText(formatted, cx, cy + s * 0.04f, valPaint)
            canvas.drawText(unit, cx, cy + s * 0.14f, unitPaint)
            canvas.drawText(label, cx, height - s * 0.11f, lblPaint)
        }
    }
}
