package com.wael.tvlauncher.updater

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Smart GitHub Releases Auto-Updater for wael0546264638-dev/Wael-Original-Launcher.
 *
 * - Reads /releases (so both regular releases and CI prerelease `latest-preview` work).
 * - Matches APK asset name `Wael-Original-XX.apk` and compares its build number against
 *   the installed app versionCode.
 * - Strictly enforces HTTPS and allowlisted GitHub hosts (including redirects).
 * - Downloads to cacheDir/updates/ and installs via ApkFileProvider + REQUEST_INSTALL_PACKAGES.
 * - Automatically clears the cached update banner once the newer version is installed.
 */
object AppUpdater {

    const val ACTION_UPDATE_STATE_CHANGED = "com.wael.tvlauncher.UPDATE_STATE_CHANGED"
    const val REPO_OWNER = "wael0546264638-dev"
    const val REPO_NAME = "Wael-Original-Launcher"

    private const val RELEASES_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=10"
    private const val CHECK_INTERVAL_MS = 2L * 60L * 1000L // 2 minutes
    private const val MIN_VALID_APK_BYTES = 1_000_000L
    private const val MAX_REDIRECTS = 5

    private val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    private val APK_NAME_REGEX = Regex("""Wael-Original-(\d+)\.apk""", RegexOption.IGNORE_CASE)
    private val TITLE_NUM_REGEX = Regex("""#(\d+)""")
    private val TAG_NUM_REGEX = Regex("""(?:^|[._-])(\d+)$""")
    private val SAFE_APK_FILE_REGEX = Regex("""^[A-Za-z0-9._-]+\.apk$""")

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val checkInFlight = AtomicBoolean(false)
    private val downloadInFlight = AtomicBoolean(false)

    data class UpdateInfo(
        val buildNumber: Int,
        val assetName: String,
        val downloadUrl: String,
        val notes: String
    )

    @Suppress("DEPRECATION")
    fun getInstalledVersionCode(context: Context): Int {
        return try {
            val pi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pi.longVersionCode.toInt()
            } else {
                pi.versionCode
            }
        } catch (_: Throwable) {
            1
        }
    }

    @Suppress("DEPRECATION")
    fun getInstalledVersionName(context: Context): String {
        return try {
            val pi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode.toInt() else pi.versionCode
            val name = pi.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
            "$name (#$code)"
        } catch (_: Throwable) {
            "1.0"
        }
    }

    fun isAutoCheckEnabled(context: Context): Boolean {
        return SettingsStore.getBooleanSafely(
            SettingsStore.prefs(context),
            SettingsStore.KEY_AUTO_UPDATE_CHECK,
            true
        )
    }

    fun getAvailableUpdate(context: Context): UpdateInfo? {
        val sp = SettingsStore.prefs(context)
        val ver = SettingsStore.getIntSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_VER, 0)
        val url = SettingsStore.getStringSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_URL, "").trim()
        val name = SettingsStore.getStringSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_NAME, "").trim()
        val notes = SettingsStore.getStringSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_NOTES, "").trim()
        if (ver <= 0 || url.isEmpty() || !isAllowedHttpsUrl(url)) return null
        if (ver <= getInstalledVersionCode(context)) return null
        return UpdateInfo(
            buildNumber = ver,
            assetName = if (SAFE_APK_FILE_REGEX.matches(name)) name else "Wael-Original-$ver.apk",
            downloadUrl = url,
            notes = notes
        )
    }

    fun hasAvailableUpdate(context: Context): Boolean = getAvailableUpdate(context) != null

    /**
     * Automatically clears the cached update alert and removes old APK files
     * once the user finishes installing the newer version.
     */
    fun clearIfUpToDate(context: Context): Boolean {
        val sp = SettingsStore.prefs(context)
        val cachedVer = SettingsStore.getIntSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_VER, 0)
        val installed = getInstalledVersionCode(context)
        if (cachedVer > 0 && cachedVer <= installed) {
            clearCachedUpdate(context)
            cleanOldApks(context)
            notifyStateChanged(context)
            return true
        }
        return false
    }

    private fun clearCachedUpdate(context: Context) {
        SettingsStore.updatePrefs(
            context,
            mapOf(
                SettingsStore.KEY_UPDATE_AVAILABLE_VER to 0,
                SettingsStore.KEY_UPDATE_AVAILABLE_URL to "",
                SettingsStore.KEY_UPDATE_AVAILABLE_NAME to "",
                SettingsStore.KEY_UPDATE_AVAILABLE_NOTES to ""
            ),
            broadcast = false,
            useApply = true,
            persist = false
        )
    }

    private fun cleanOldApks(context: Context) {
        try {
            val dir = ApkFileProvider.updatesDir(context)
            dir.listFiles()?.forEach { f ->
                try {
                    if (f.isFile && (f.name.endsWith(".apk", true) || f.name.endsWith(".part", true))) {
                        f.delete()
                    }
                } catch (_: Throwable) { }
            }
        } catch (_: Throwable) { }
    }

    private fun notifyStateChanged(context: Context) {
        try {
            context.sendBroadcast(
                Intent(ACTION_UPDATE_STATE_CHANGED).setPackage(context.packageName)
            )
        } catch (_: Throwable) { }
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
            if (!isAllowedHttpsUrl(current)) {
                throw SecurityException("Blocked non-GitHub update URL")
            }
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", "WaelOriginalLauncher/1.0")
                setRequestProperty("Accept", accept)
            }
            val code = conn.responseCode
            if (code in 301..303 || code == 307 || code == 308) {
                val loc = conn.getHeaderField("Location")?.trim().orEmpty()
                conn.disconnect()
                if (loc.isEmpty()) throw IllegalStateException("Redirect missing Location")
                val resolved = URL(URL(current), loc).toString()
                current = resolved
                redirects++
                continue
            }
            return conn
        }
        throw IllegalStateException("Too many redirects")
    }

    /** Smart throttled check (2-minute cache) executed in the background when Home opens or resumes. */
    fun checkIfDue(context: Context, onUpdateFound: ((UpdateInfo) -> Unit)? = null) {
        val appCtx = context.applicationContext
        clearIfUpToDate(appCtx)
        if (!isAutoCheckEnabled(appCtx)) return
        val lastMs = try {
            SettingsStore.prefs(appCtx).getLong(SettingsStore.KEY_LAST_UPDATE_CHECK_MS, 0L)
        } catch (_: Throwable) {
            0L
        }
        val now = System.currentTimeMillis()
        if (lastMs > 0L && now >= lastMs && (now - lastMs) < CHECK_INTERVAL_MS) return
        checkNow(appCtx, manual = false, onComplete = null, onUpdateFound = onUpdateFound)
    }

    /** Checks GitHub Releases API asynchronously for a newer Wael-Original-XX.apk build. */
    fun checkNow(
        context: Context,
        manual: Boolean = false,
        onComplete: ((UpdateInfo?, String) -> Unit)? = null,
        onUpdateFound: ((UpdateInfo) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        if (!checkInFlight.compareAndSet(false, true)) {
            if (manual && onComplete != null) {
                mainHandler.post { onComplete(null, "جاري التحقق بالفعل...") }
            }
            return
        }
        executor.execute {
            var found: UpdateInfo? = null
            var message = ""
            try {
                val conn = openValidatedConnection(
                    RELEASES_API_URL,
                    accept = "application/vnd.github+json",
                    connectTimeoutMs = 8000,
                    readTimeoutMs = 10000
                )
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        message = "تعذّر الوصول إلى GitHub (رمز $code)"
                    } else {
                        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val releases = JSONArray(body)
                        val installed = getInstalledVersionCode(appCtx)
                        var best: UpdateInfo? = null
                        for (i in 0 until releases.length()) {
                            val rel = releases.optJSONObject(i) ?: continue
                            if (rel.optBoolean("draft", false)) continue
                            val title = rel.optString("name", "")
                            val tagName = rel.optString("tag_name", "")
                            val notes = rel.optString("body", "").take(600)
                            val assets = rel.optJSONArray("assets") ?: continue
                            for (j in 0 until assets.length()) {
                                val asset = assets.optJSONObject(j) ?: continue
                                val assetName = asset.optString("name", "").trim()
                                val downloadUrl = asset.optString("browser_download_url", "").trim()
                                if (!SAFE_APK_FILE_REGEX.matches(assetName) || !isAllowedHttpsUrl(downloadUrl)) {
                                    continue
                                }
                                val matchNum = APK_NAME_REGEX.find(assetName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                    ?: TITLE_NUM_REGEX.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                    ?: TAG_NUM_REGEX.find(tagName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                    ?: continue
                                if (best == null || matchNum > best.buildNumber) {
                                    best = UpdateInfo(
                                        buildNumber = matchNum,
                                        assetName = assetName,
                                        downloadUrl = downloadUrl,
                                        notes = notes
                                    )
                                }
                            }
                        }

                        try {
                            SettingsStore.prefs(appCtx).edit()
                                .putLong(SettingsStore.KEY_LAST_UPDATE_CHECK_MS, System.currentTimeMillis())
                                .apply()
                        } catch (_: Throwable) { }

                        if (best != null && best.buildNumber > installed) {
                            found = best
                            SettingsStore.updatePrefs(
                                appCtx,
                                mapOf(
                                    SettingsStore.KEY_UPDATE_AVAILABLE_VER to best.buildNumber,
                                    SettingsStore.KEY_UPDATE_AVAILABLE_URL to best.downloadUrl,
                                    SettingsStore.KEY_UPDATE_AVAILABLE_NAME to best.assetName,
                                    SettingsStore.KEY_UPDATE_AVAILABLE_NOTES to best.notes
                                ),
                                broadcast = false,
                                useApply = false,
                                persist = false
                            )
                            message = "يوجد تحديث جديد: الإصدار #${best.buildNumber}"
                            val cbInfo = best
                            if (onUpdateFound != null) {
                                mainHandler.post { onUpdateFound(cbInfo) }
                            }
                        } else {
                            clearCachedUpdate(appCtx)
                            cleanOldApks(appCtx)
                            message = "أنت على أحدث إصدار متاح ✓"
                        }
                        notifyStateChanged(appCtx)
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (t: Throwable) {
                message = "تعذّر التحقق من التحديثات: ${t.message ?: "تحقق من الإنترنت"}"
            } finally {
                checkInFlight.set(false)
                if (onComplete != null) {
                    val f = found
                    val m = message
                    mainHandler.post { onComplete(f, m) }
                }
            }
        }
    }

    /** Shows confirmation dialog, then downloads APK with a clear progress bar and opens the Android installer. */
    fun showUpdateDialog(activity: Activity, info: UpdateInfo, accentColor: Int) {
        if (activity.isFinishing || activity.isDestroyed) return
        val currentVer = getInstalledVersionName(activity)
        val notesPart = if (info.notes.isNotBlank()) "\n\n${info.notes.take(260)}" else ""
        AlertDialog.Builder(activity)
            .setTitle("تحديث جديد متاح ⬆️")
            .setMessage(
                "الإصدار الحالي: $currentVer\n" +
                    "الإصدار الجديد: #${info.buildNumber} (${info.assetName})" +
                    notesPart +
                    "\n\nسيتم تحميل ملف التحديث في الخلفية ثم فتح نافذة التثبيت الرسمية للأندرويد."
            )
            .setNegativeButton("لاحقاً", null)
            .setPositiveButton("تحميل وتثبيت الآن") { _, _ ->
                startDownloadAndInstall(activity, info, accentColor)
            }
            .show()
    }

    private fun ensureCanInstallPackages(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return try {
                if (activity.packageManager.canRequestPackageInstalls()) {
                    true
                } else {
                    AlertDialog.Builder(activity)
                        .setTitle("السماح بتثبيت التحديثات")
                        .setMessage("يرجى السماح لتطبيق مِحور TV بتثبيت التحديثات من الإعدادات ثم الضغط مجدداً على زر التحديث.")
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

    fun startDownloadAndInstall(activity: Activity, info: UpdateInfo, accentColor: Int) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (!ensureCanInstallPackages(activity)) return
        if (!downloadInFlight.compareAndSet(false, true)) {
            Toast.makeText(activity, "جاري تحميل التحديث بالفعل...", Toast.LENGTH_SHORT).show()
            return
        }

        val density = activity.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(20), dp(24), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.rgb(16, 22, 34))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.argb(140, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
        }
        val titleTv = TextView(activity).apply {
            text = "جاري تحميل التحديث #${info.buildNumber}..."
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        }
        val statusTv = TextView(activity).apply {
            text = "بدء الاتصال الآمن بـ GitHub..."
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6), 0, dp(10))
        }
        val bar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            isIndeterminate = true
        }
        val pctTv = TextView(activity).apply {
            text = "0%"
            setTextColor(accentColor)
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
        executor.execute {
            val safeName = if (SAFE_APK_FILE_REGEX.matches(info.assetName)) {
                info.assetName
            } else {
                "Wael-Original-${info.buildNumber}.apk"
            }
            val dir = ApkFileProvider.updatesDir(appCtx)
            val partFile = File(dir, "$safeName.part")
            val finalFile = File(dir, safeName)
            var downloadedOk = false
            var errorMsg = ""
            try {
                if (partFile.exists()) partFile.delete()
                val conn = openValidatedConnection(
                    info.downloadUrl,
                    accept = "application/octet-stream",
                    connectTimeoutMs = 12000,
                    readTimeoutMs = 25000
                )
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        errorMsg = "فشل تحميل الملف (HTTP $code)"
                    } else {
                        val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            conn.contentLengthLong
                        } else {
                            conn.contentLength.toLong()
                        }
                        var readTotal = 0L
                        var lastUiPct = -1
                        var lastUiMs = 0L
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
                                    if ((pct != lastUiPct && now - lastUiMs > 120L) || (pct == 100 && lastUiPct != 100)) {
                                        lastUiPct = pct
                                        lastUiMs = now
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
                errorMsg = "تعذّر التحميل: ${t.message ?: "خطأ في الشبكة"}"
            } finally {
                downloadInFlight.set(false)
                mainHandler.post {
                    try {
                        if (dialog.isShowing) dialog.dismiss()
                    } catch (_: Throwable) { }
                    if (downloadedOk) {
                        launchInstaller(activity, finalFile)
                    } else if (!cancelled.get() && errorMsg.isNotEmpty() && !activity.isFinishing) {
                        Toast.makeText(activity, errorMsg, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun launchInstaller(activity: Activity, apkFile: File) {
        try {
            // Take a fresh silent backup in internal + app-external storage before upgrade starts.
            SettingsStore.saveSilentBackup(activity.applicationContext)
            val uri = ApkFileProvider.contentUriFor(activity.packageName, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(intent)
        } catch (t: Throwable) {
            Toast.makeText(
                activity,
                "تعذّر فتح نافذة التثبيت: ${t.message ?: "تحقق من الأذونات"}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
