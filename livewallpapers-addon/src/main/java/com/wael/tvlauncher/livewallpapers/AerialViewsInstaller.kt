package com.wael.tvlauncher.livewallpapers

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageInstaller
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Official GitHub Releases installer & launcher for Aerial Views 4K Screensaver (com.neilturner.aerialviews).
 */
object AerialViewsInstaller {

    const val AERIAL_PKG = "com.neilturner.aerialviews"
    private const val LATEST_API = "https://api.github.com/repos/theothernt/AerialViews/releases/latest"
    private const val FALLBACK_APK_URL = "https://github.com/theothernt/AerialViews/releases/download/1.9.1/aerial-views-1.9.1.apk"
    private const val MAX_REDIRECTS = 5
    private const val MIN_VALID_APK_BYTES = 500_000L

    private val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    private val io = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val inFlight = AtomicBoolean(false)

    fun isInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(AERIAL_PKG, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun openOrInstall(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (isInstalled(activity)) {
            AlertDialog.Builder(activity)
                .setTitle("🎬 Aerial Views 4K (مثبّت)")
                .setMessage("تطبيق Aerial Views الرسمي مثبّت على جهازك. يمكنك فتحه الآن أو الانتقال لإعدادات شاشة التوقف لاختياره كشاشة التوقف الافتراضية للتلفاز.")
                .setPositiveButton("🚀 فتح Aerial Views") { _, _ ->
                    launchApp(activity)
                }
                .setNeutralButton("⚙️ إعدادات شاشة التوقف") { _, _ ->
                    openDreamSettings(activity)
                }
                .setNegativeButton("إغلاق", null)
                .show()
        } else {
            confirmAndInstall(activity)
        }
    }

    private fun launchApp(activity: Activity) {
        val pm = activity.packageManager
        val launch = pm.getLaunchIntentForPackage(AERIAL_PKG)
            ?: pm.getLeanbackLaunchIntentForPackage(AERIAL_PKG)
        if (launch != null) {
            try {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(launch)
                return
            } catch (_: Throwable) { }
        }
        openDreamSettings(activity)
    }

    private fun openDreamSettings(activity: Activity) {
        for (action in listOf(Settings.ACTION_DREAM_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)) {
            try {
                activity.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Throwable) { }
        }
    }

    private fun confirmAndInstall(activity: Activity) {
        AlertDialog.Builder(activity)
            .setTitle("⬇️ تثبيت Aerial Views الرسمي (4K)")
            .setMessage("سيتم جلب أحدث نسخة رسمية من تطبيق Aerial Views المفتوح المصدر من GitHub وتثبيته مباشرة على جهازك لتشغيل مشاهد 4K التلفزيونية الساحرة.")
            .setPositiveButton("تثبيت الآن") { _, _ ->
                startInstallFlow(activity)
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun ensureCanInstallPackages(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return try {
                if (activity.packageManager.canRequestPackageInstalls()) {
                    true
                } else {
                    AlertDialog.Builder(activity)
                        .setTitle("السماح بتثبيت التطبيقات")
                        .setMessage("يرجى تفعيل إذن تثبيت التطبيقات لإضافة الخلفيات الحية ثم الضغط مجدداً على تثبيت Aerial Views.")
                        .setNegativeButton("إلغاء", null)
                        .setPositiveButton("فتح الإعدادات") { _, _ ->
                            try {
                                activity.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:${activity.packageName}")
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Throwable) { }
                        }
                        .show()
                    false
                }
            } catch (_: Throwable) {
                true
            }
        }
        return true
    }

    private fun isAllowedHttpsUrl(rawUrl: String): Boolean {
        return try {
            val parsed = URL(rawUrl)
            parsed.protocol.equals("https", ignoreCase = true) &&
                parsed.host.lowercase(Locale.US) in ALLOWED_HOSTS
        } catch (_: Throwable) {
            false
        }
    }

    private fun openValidatedConnection(rawUrl: String, accept: String, connectTimeoutMs: Int, readTimeoutMs: Int): HttpURLConnection {
        var current = rawUrl
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            if (!isAllowedHttpsUrl(current)) throw SecurityException("Blocked non-GitHub URL")
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", "WaelTVLauncherLiveWallpapers/1.0")
                setRequestProperty("Accept", accept)
            }
            val code = conn.responseCode
            if (code in 301..303 || code == 307 || code == 308) {
                val loc = conn.getHeaderField("Location")?.trim().orEmpty()
                conn.disconnect()
                if (loc.isEmpty()) throw IllegalStateException("Redirect missing Location")
                current = URL(URL(current), loc).toString()
                redirects++
                continue
            }
            return conn
        }
        throw IllegalStateException("Too many redirects")
    }

    private fun startInstallFlow(activity: Activity) {
        if (!ensureCanInstallPackages(activity)) return
        if (!inFlight.compareAndSet(false, true)) {
            Toast.makeText(activity, "جارٍ تحميل Aerial Views بالفعل...", Toast.LENGTH_SHORT).show()
            return
        }

        val density = activity.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(20), dp(24), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.rgb(12, 20, 34))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#0EA5E9"))
            }
        }
        val titleTv = TextView(activity).apply {
            text = "⬇️ جارٍ تحميل Aerial Views الرسمي (4K)..."
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        }
        val statusTv = TextView(activity).apply {
            text = "الاتصال بـ GitHub Releases..."
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6), 0, dp(10))
        }
        val bar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; isIndeterminate = true
        }
        val pctTv = TextView(activity).apply {
            text = "0%"
            setTextColor(Color.parseColor("#38BDF8"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6), 0, 0)
        }
        box.addView(titleTv)
        box.addView(statusTv)
        box.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10)))
        box.addView(pctTv)

        val cancelled = AtomicBoolean(false)
        val dialog = AlertDialog.Builder(activity)
            .setView(box)
            .setCancelable(false)
            .setNegativeButton("إلغاء") { _, _ -> cancelled.set(true) }
            .create()
        dialog.show()

        val appCtx = activity.applicationContext
        io.execute {
            val dir = LiveWallpapersApkProvider.updatesDir(appCtx)
            val partFile = File(dir, "aerial-views-latest.apk.part")
            val finalFile = File(dir, "aerial-views-latest.apk")
            var downloadedOk = false
            var errorMsg = ""
            try {
                // 1) Resolve latest APK download URL from GitHub API
                var apkUrl = FALLBACK_APK_URL
                try {
                    val apiConn = openValidatedConnection(LATEST_API, "application/vnd.github+json", 8000, 10000)
                    try {
                        if (apiConn.responseCode in 200..299) {
                            val body = apiConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                            val assets = JSONObject(body).optJSONArray("assets")
                            if (assets != null) {
                                for (i in 0 until assets.length()) {
                                    val a = assets.optJSONObject(i) ?: continue
                                    val name = a.optString("name", "")
                                    val dl = a.optString("browser_download_url", "")
                                    if (name.endsWith(".apk", ignoreCase = true) && isAllowedHttpsUrl(dl)) {
                                        apkUrl = dl
                                        break
                                    }
                                }
                            }
                        }
                    } finally {
                        apiConn.disconnect()
                    }
                } catch (_: Throwable) { }

                // 2) Download APK
                if (partFile.exists()) partFile.delete()
                val conn = openValidatedConnection(apkUrl, "application/octet-stream", 12000, 25000)
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        errorMsg = "فشل تحميل التطبيق (HTTP $code)"
                    } else {
                        val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) conn.contentLengthLong else conn.contentLength.toLong()
                        var readTotal = 0L
                        var lastPct = -1
                        var lastMs = 0L
                        val buf = ByteArray(16 * 1024)
                        conn.inputStream.use { input ->
                            FileOutputStream(partFile).use { output ->
                                while (true) {
                                    if (cancelled.get()) break
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    output.write(buf, 0, n)
                                    readTotal += n
                                    val now = System.currentTimeMillis()
                                    val pct = if (totalBytes > 0L) ((readTotal * 100L) / totalBytes).toInt().coerceIn(0, 100) else -1
                                    if ((pct != lastPct && now - lastMs > 120L) || pct == 100) {
                                        lastPct = pct
                                        lastMs = now
                                        val mbDone = String.format(Locale.US, "%.1f", readTotal / (1024.0 * 1024.0))
                                        val mbAll = if (totalBytes > 0L) String.format(Locale.US, " / %.1f MB", totalBytes / (1024.0 * 1024.0)) else " MB"
                                        mainHandler.post {
                                            if (pct >= 0) {
                                                bar.isIndeterminate = false
                                                bar.progress = pct
                                                pctTv.text = "$pct%"
                                            }
                                            statusTv.text = "تم تحميل $mbDone$mbAll"
                                        }
                                    }
                                }
                                output.flush()
                            }
                        }
                        if (cancelled.get()) {
                            partFile.delete()
                            errorMsg = "تم إلغاء التحميل"
                        } else if (partFile.length() < MIN_VALID_APK_BYTES) {
                            partFile.delete()
                            errorMsg = "الملف المحمّل غير مكتمل"
                        } else {
                            if (finalFile.exists()) finalFile.delete()
                            if (!partFile.renameTo(finalFile)) {
                                partFile.copyTo(finalFile, overwrite = true)
                                partFile.delete()
                            }
                            downloadedOk = true
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (t: Throwable) {
                try { partFile.delete() } catch (_: Throwable) { }
                errorMsg = "تعذّر التحميل: ${t.message ?: "خطأ بالشبكة"}"
            } finally {
                inFlight.set(false)
                mainHandler.post {
                    try { if (dialog.isShowing) dialog.dismiss() } catch (_: Throwable) { }
                    if (downloadedOk) {
                        try {
                            val installer = appCtx.packageManager.packageInstaller
                            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                            params.setSize(finalFile.length())
                            val sessionId = installer.createSession(params)
                            val session = installer.openSession(sessionId)
                            session.openWrite("aerial", 0, finalFile.length()).use { out ->
                                finalFile.inputStream().use { input -> input.copyTo(out) }
                                session.fsync(out)
                            }
                            val callbackIntent = Intent(appCtx, AerialInstallResultReceiver::class.java)
                            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                            } else {
                                PendingIntent.FLAG_UPDATE_CURRENT
                            }
                            val pendingIntent = PendingIntent.getBroadcast(appCtx, sessionId, callbackIntent, flags)
                            session.commit(pendingIntent.intentSender)
                            session.close()
                        } catch (e: Throwable) {
                            Toast.makeText(activity, "تعذّر فتح المثبّت: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    } else if (!cancelled.get() && errorMsg.isNotEmpty() && !activity.isFinishing) {
                        Toast.makeText(activity, errorMsg, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}
