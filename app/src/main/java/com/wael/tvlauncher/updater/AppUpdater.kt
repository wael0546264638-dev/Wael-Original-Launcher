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
 * - Reads official (non-draft, non-prerelease) releases such as v1.0.0, v1.0.1, ...
 * - Ignores legacy `latest-preview` prereleases so official v1.0.0 never downgrades/falsely alerts.
 * - Matches APK asset name `Wael-Original-vX.Y.Z.apk` (and legacy numeric fallback) using SemVer comparison.
 * - Strictly enforces HTTPS and allowlisted GitHub hosts (including redirects).
 * - Downloads to cacheDir/updates/ and installs via ApkFileProvider + REQUEST_INSTALL_PACKAGES.
 * - Takes a silent backup before launching the installer and auto-clears cached alerts after upgrade.
 */
object AppUpdater {

    const val ACTION_UPDATE_STATE_CHANGED = "com.wael.tvlauncher.UPDATE_STATE_CHANGED"
    const val REPO_OWNER = "wael0546264638-dev"
    const val REPO_NAME = "Wael-Original-Launcher"

    private const val RELEASES_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=20"
    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val DEFAULT_RELEASE_TAG = "v1.0.0"
    private const val CHECK_INTERVAL_MS = 2L * 60L * 1000L // 2 minutes
    private const val MIN_VALID_APK_BYTES = 80_000L
    private const val MAX_REDIRECTS = 5

    private val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    private val SEMVER_REGEX = Regex("""v?(\d+)\.(\d+)\.(\d+)""", RegexOption.IGNORE_CASE)
    private val APK_NAME_REGEX = Regex("""Wael-Original-(\d+)\.apk""", RegexOption.IGNORE_CASE)
    private val TITLE_NUM_REGEX = Regex("""#(\d+)""")
    private val SAFE_APK_FILE_REGEX = Regex("""^[A-Za-z0-9._-]+\.apk$""")

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val checkInFlight = AtomicBoolean(false)
    private val downloadInFlight = AtomicBoolean(false)

    data class UpdateInfo(
        val buildNumber: Int,
        val versionName: String,
        val assetName: String,
        val downloadUrl: String,
        val notes: String
    )

    private fun parseSemVer(raw: String?): IntArray? {
        if (raw.isNullOrBlank()) return null
        val m = SEMVER_REGEX.find(raw) ?: return null
        val major = m.groupValues[1].toIntOrNull() ?: return null
        val minor = m.groupValues[2].toIntOrNull() ?: return null
        val patch = m.groupValues[3].toIntOrNull() ?: return null
        return intArrayOf(major, minor, patch)
    }

    private fun compareSemVer(a: IntArray, b: IntArray): Int {
        for (i in 0..2) {
            if (a[i] != b[i]) return a[i].compareTo(b[i])
        }
        return 0
    }

    private fun semVerToCode(v: IntArray): Int {
        val code = v[0] * 10000 + v[1] * 100 + v[2] + 1 - 10000
        return if (code < 1) 1 else code
    }

    private fun isRemoteNewer(
        remoteVerName: String,
        remoteBuild: Int,
        installedVerName: String,
        installedBuild: Int
    ): Boolean {
        val rSem = parseSemVer(remoteVerName)
        val iSem = parseSemVer(installedVerName)
        if (rSem != null && iSem != null) {
            val cmp = compareSemVer(rSem, iSem)
            if (cmp != 0) return cmp > 0
            return remoteBuild > installedBuild
        }
        return remoteBuild > installedBuild
    }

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
    private fun getInstalledRawVersionName(context: Context): String {
        return try {
            val pi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pi.versionName?.trim()?.takeIf { it.isNotBlank() } ?: "1.0.0"
        } catch (_: Throwable) {
            "1.0.0"
        }
    }

    fun getInstalledVersionName(context: Context): String {
        val raw = getInstalledRawVersionName(context).removePrefix("v").removePrefix("V")
        return "v$raw"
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
        val verName = SettingsStore.getStringSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_VER_NAME, "").trim()
        val url = SettingsStore.getStringSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_URL, "").trim()
        val name = SettingsStore.getStringSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_NAME, "").trim()
        val notes = SettingsStore.getStringSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_NOTES, "").trim()
        if ((ver <= 0 && verName.isEmpty()) || url.isEmpty() || !isAllowedHttpsUrl(url)) return null
        val displayVer = when {
            verName.isNotEmpty() -> if (verName.startsWith("v", true)) verName else "v$verName"
            else -> "v1.0.${(ver - 1).coerceAtLeast(0)}"
        }
        if (!isRemoteNewer(displayVer, ver, getInstalledRawVersionName(context), getInstalledVersionCode(context))) {
            return null
        }
        return UpdateInfo(
            buildNumber = ver.coerceAtLeast(1),
            versionName = displayVer,
            assetName = if (SAFE_APK_FILE_REGEX.matches(name)) name else "Wael-Original-$displayVer.apk",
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
        val cachedName = SettingsStore.getStringSafely(sp, SettingsStore.KEY_UPDATE_AVAILABLE_VER_NAME, "").trim()
        if (cachedVer <= 0 && cachedName.isEmpty()) return false
        val isNewer = isRemoteNewer(
            cachedName,
            cachedVer,
            getInstalledRawVersionName(context),
            getInstalledVersionCode(context)
        )
        if (!isNewer) {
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
                SettingsStore.KEY_UPDATE_AVAILABLE_VER_NAME to "",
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

    /** Smart throttled check (2-minute cache on resume; force=true on cold launch) executed off UI thread. */
    fun checkIfDue(context: Context, force: Boolean = false, onUpdateFound: ((UpdateInfo) -> Unit)? = null) {
        val appCtx = context.applicationContext
        clearIfUpToDate(appCtx)
        if (!isAutoCheckEnabled(appCtx)) return
        if (!force) {
            val lastMs = try {
                SettingsStore.getLongSafely(SettingsStore.prefs(appCtx), SettingsStore.KEY_LAST_UPDATE_CHECK_MS, 0L)
            } catch (_: Throwable) {
                0L
            }
            val now = System.currentTimeMillis()
            if (lastMs > 0L && now >= lastMs && (now - lastMs) < CHECK_INTERVAL_MS) return
        }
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
                        val installedCode = getInstalledVersionCode(appCtx)
                        val installedName = getInstalledRawVersionName(appCtx)
                        var best: UpdateInfo? = null
                        for (i in 0 until releases.length()) {
                            val rel = releases.optJSONObject(i) ?: continue
                            if (rel.optBoolean("draft", false)) continue
                            if (rel.optBoolean("prerelease", false)) continue
                            val tagName = rel.optString("tag_name", "").trim()
                            if (tagName.equals("latest-preview", ignoreCase = true)) continue
                            val title = rel.optString("name", "")
                            val notes = rel.optString("body", "").take(600)
                            val assets = rel.optJSONArray("assets") ?: continue
                            for (j in 0 until assets.length()) {
                                val asset = assets.optJSONObject(j) ?: continue
                                val assetName = asset.optString("name", "").trim()
                                val downloadUrl = asset.optString("browser_download_url", "").trim()
                                if (!SAFE_APK_FILE_REGEX.matches(assetName) || !isAllowedHttpsUrl(downloadUrl)) {
                                    continue
                                }
                                val sem = parseSemVer(assetName)
                                    ?: parseSemVer(tagName)
                                    ?: parseSemVer(title)
                                val verName = if (sem != null) {
                                    "v${sem[0]}.${sem[1]}.${sem[2]}"
                                } else {
                                    val legacy = APK_NAME_REGEX.find(assetName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                        ?: TITLE_NUM_REGEX.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                        ?: continue
                                    "v1.0.${(legacy - 1).coerceAtLeast(0)}"
                                }
                                val buildNum = if (sem != null) {
                                    semVerToCode(sem)
                                } else {
                                    APK_NAME_REGEX.find(assetName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                        ?: TITLE_NUM_REGEX.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                        ?: 1
                                }
                                if (best == null || isRemoteNewer(verName, buildNum, best.versionName, best.buildNumber)) {
                                    best = UpdateInfo(
                                        buildNumber = buildNum,
                                        versionName = verName,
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

                        if (best != null && isRemoteNewer(best.versionName, best.buildNumber, installedName, installedCode)) {
                            found = best
                            SettingsStore.updatePrefs(
                                appCtx,
                                mapOf(
                                    SettingsStore.KEY_UPDATE_AVAILABLE_VER to best.buildNumber,
                                    SettingsStore.KEY_UPDATE_AVAILABLE_VER_NAME to best.versionName,
                                    SettingsStore.KEY_UPDATE_AVAILABLE_URL to best.downloadUrl,
                                    SettingsStore.KEY_UPDATE_AVAILABLE_NAME to best.assetName,
                                    SettingsStore.KEY_UPDATE_AVAILABLE_NOTES to best.notes
                                ),
                                broadcast = false,
                                useApply = false,
                                persist = false
                            )
                            message = "يوجد تحديث جديد: ${best.versionName}"
                            val cbInfo = best
                            if (onUpdateFound != null) {
                                mainHandler.post { onUpdateFound(cbInfo) }
                            }
                        } else {
                            clearCachedUpdate(appCtx)
                            cleanOldApks(appCtx)
                            message = "أنت على أحدث إصدار متاح (${getInstalledVersionName(appCtx)}) ✓"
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

    data class AddonSpec(
        val id: String,
        val pkg: String,
        val apkFileName: String,
        val title: String,
        val shortSubtitle: String,
        val description: String,
        val showKey: String
    )

    val ADDONS: List<AddonSpec> = listOf(
        AddonSpec(
            id = "kids",
            pkg = "com.wael.tvlauncher.kids",
            apkFileName = "Wael-Kids-Addon.apk",
            title = "واحة الأطفال",
            shortSubtitle = "قصص مصورة · كتب · تعلّم · قرآن · ألعاب",
            description = "إضافة مستقلة آمنة 100% نيتف بدون WebView تضم قصص الأنبياء والأخلاق، اقرأ لي يا ماما (المكتبة الخضراء ومكتبة سمير)، فيديوهات عربية مختارة، بطاقات تعليمية بأصوات الحيوانات الحقيقية، مصحف تحفيظ، و12 لعبة للريموت.",
            showKey = SettingsStore.KEY_KIDS_SHOW_IN_APPSGRID
        ),
        AddonSpec(
            id = "islamic",
            pkg = "com.wael.tvlauncher.islamic",
            apkFileName = "Wael-Islamic-Addon.apk",
            title = "المكتبة الإسلامية والتفسير",
            shortSubtitle = "تفسير 114 سورة · حديث · رقية · أسماء الله",
            description = "مكتبة إسلامية متصلة سحابياً تضم التفسير الكامل لكل سور القرآن (الميسّر، السعدي، ابن كثير)، موسوعة الحديث الشريف، الرقية الشرعية الصوتية، أسماء الله الحسنى مع شرحها، وسبحة إلكترونية محفوظة.",
            showKey = SettingsStore.KEY_ADDON_SHOW_ISLAMIC
        ),
        AddonSpec(
            id = "livewallpapers",
            pkg = "com.wael.tvlauncher.livewallpapers",
            apkFileName = "Wael-LiveWallpapers-Addon.apk",
            title = "الخلفيات الحية والطبيعة",
            shortSubtitle = "مشاهد فيديو حلقية وأصوات طبيعة",
            description = "مشغّل خلفيات حية سينمائية بملء الشاشة (مدفأة شتوية، أمواج المحيط، أمطار، شلالات، سماء النجوم) مع أصوات طبيعة مرافقة ومؤقت إيقاف تلقائي.",
            showKey = SettingsStore.KEY_ADDON_SHOW_LIVE_WP
        ),
        AddonSpec(
            id = "cleaner",
            pkg = "com.wael.tvlauncher.cleaner",
            apkFileName = "Wael-Cleaner-Addon.apk",
            title = "أدوات صيانة وتسريع التلفاز",
            shortSubtitle = "قياس السرعة · RAM · الموارد · التطبيقات",
            description = "أداة صيانة نيتف متكاملة تضم اختبار سرعة الإنترنت الحقيقية (Mbps وPing)، تنظيف الذاكرة وإغلاق مهام الخلفية، مراقب موارد الجهاز، ومدير التطبيقات السريع.",
            showKey = SettingsStore.KEY_ADDON_SHOW_CLEANER
        )
    )

    data class AddonUpdateResult(
        val spec: AddonSpec,
        val installedVersionCode: Int,
        val installedVersionName: String,
        val remoteVersionCode: Int,
        val remoteVersionName: String,
        val hasUpdate: Boolean,
        val downloadUrl: String
    )

    private val activeAddonProgress = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val addonProgressListeners = java.util.concurrent.CopyOnWriteArrayList<(String, Int) -> Unit>()

    fun getAddonProgress(apkFileName: String): Int = activeAddonProgress[apkFileName] ?: -1

    fun addAddonProgressListener(listener: (String, Int) -> Unit) {
        addonProgressListeners.addIfAbsent(listener)
    }

    fun removeAddonProgressListener(listener: (String, Int) -> Unit) {
        addonProgressListeners.remove(listener)
    }

    private fun notifyAddonProgress(apkFileName: String, pct: Int) {
        if (pct < 0) activeAddonProgress.remove(apkFileName) else activeAddonProgress[apkFileName] = pct
        mainHandler.post {
            addonProgressListeners.forEach { l ->
                try { l(apkFileName, pct) } catch (_: Throwable) { }
            }
        }
    }

    private fun getInstalledAddonVersion(context: Context, pkg: String): Pair<Int, String> {
        return try {
            val pi = context.packageManager.getPackageInfo(pkg, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode.toInt() else @Suppress("DEPRECATION") pi.versionCode
            Pair(code, pi.versionName ?: "1.0.0")
        } catch (_: Throwable) {
            Pair(0, "")
        }
    }

    /** Compares each installed add-on's versionCode against the latest published GitHub release. */
    fun checkAddonUpdatesAsync(context: Context, onResult: (Map<String, AddonUpdateResult>) -> Unit) {
        val appCtx = context.applicationContext
        executor.execute {
            val results = LinkedHashMap<String, AddonUpdateResult>()
            var releaseJson: org.json.JSONObject? = null
            try {
                val conn = openValidatedConnection(
                    LATEST_RELEASE_API_URL,
                    accept = "application/vnd.github+json",
                    connectTimeoutMs = 7000,
                    readTimeoutMs = 9000
                )
                try {
                    if (conn.responseCode in 200..299) {
                        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        releaseJson = org.json.JSONObject(body)
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Throwable) { }

            for (spec in ADDONS) {
                val (instCode, instName) = getInstalledAddonVersion(appCtx, spec.pkg)
                val info = releaseJson?.let { findAssetInReleaseJson(it, spec.apkFileName) }
                if (info != null) {
                    val hasUpd = instCode > 0 && isRemoteNewer(info.versionName, info.buildNumber, instName, instCode)
                    results[spec.id] = AddonUpdateResult(
                        spec = spec,
                        installedVersionCode = instCode,
                        installedVersionName = instName,
                        remoteVersionCode = info.buildNumber,
                        remoteVersionName = info.versionName,
                        hasUpdate = hasUpd,
                        downloadUrl = info.downloadUrl
                    )
                }
            }
            mainHandler.post { onResult(results) }
        }
    }

    private fun findAssetInReleaseJson(rel: org.json.JSONObject, targetApkName: String): UpdateInfo? {
        if (rel.optBoolean("draft", false)) return null
        val tagName = rel.optString("tag_name", DEFAULT_RELEASE_TAG.removePrefix("v")).trim().removePrefix("v")
        val parsed = parseSemVer(tagName)
        val buildNum = if (parsed != null) semVerToCode(parsed) else 1
        val assets = rel.optJSONArray("assets") ?: return null
        for (j in 0 until assets.length()) {
            val asset = assets.optJSONObject(j) ?: continue
            val assetName = asset.optString("name", "").trim()
            val downloadUrl = asset.optString("browser_download_url", "").trim()
            if (assetName.equals(targetApkName, ignoreCase = true) &&
                SAFE_APK_FILE_REGEX.matches(assetName) &&
                isAllowedHttpsUrl(downloadUrl)
            ) {
                return UpdateInfo(
                    buildNumber = buildNum,
                    versionName = "v$tagName",
                    assetName = assetName,
                    downloadUrl = downloadUrl,
                    notes = ""
                )
            }
        }
        return null
    }

    /**
     * Universal GitHub Releases installer for standalone add-on APKs.
     * Checks releases/latest first, then releases list, then falls back to direct v1.2.0 asset URL.
     */
    fun installAddon(activity: Activity, apkFileName: String, title: String, accentColor: Int) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (!SAFE_APK_FILE_REGEX.matches(apkFileName)) {
            Toast.makeText(activity, "اسم ملف الإضافة غير صالح", Toast.LENGTH_SHORT).show()
            return
        }
        if (!ensureCanInstallPackages(activity)) return
        executor.execute {
            var info: UpdateInfo? = null
            // 1) Try /releases/latest first
            try {
                val conn = openValidatedConnection(
                    LATEST_RELEASE_API_URL,
                    accept = "application/vnd.github+json",
                    connectTimeoutMs = 7000,
                    readTimeoutMs = 9000
                )
                try {
                    if (conn.responseCode in 200..299) {
                        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        info = findAssetInReleaseJson(org.json.JSONObject(body), apkFileName)
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Throwable) { }

            // 2) Scan recent releases if not found in latest
            if (info == null) {
                try {
                    val conn = openValidatedConnection(
                        RELEASES_API_URL,
                        accept = "application/vnd.github+json",
                        connectTimeoutMs = 8000,
                        readTimeoutMs = 10000
                    )
                    try {
                        if (conn.responseCode in 200..299) {
                            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                            val releases = JSONArray(body)
                            for (i in 0 until releases.length()) {
                                val rel = releases.optJSONObject(i) ?: continue
                                info = findAssetInReleaseJson(rel, apkFileName)
                                if (info != null) break
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                } catch (_: Throwable) { }
            }

            // 3) Direct release asset fallback URL
            if (info == null) {
                val fallbackUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$DEFAULT_RELEASE_TAG/$apkFileName"
                if (isAllowedHttpsUrl(fallbackUrl)) {
                    info = UpdateInfo(
                        buildNumber = 1,
                        versionName = DEFAULT_RELEASE_TAG,
                        assetName = apkFileName,
                        downloadUrl = fallbackUrl,
                        notes = title
                    )
                }
            }

            val found = info
            mainHandler.post {
                if (activity.isFinishing || activity.isDestroyed) return@post
                if (found != null) {
                    startDownloadAndInstall(activity, found, accentColor)
                } else {
                    Toast.makeText(activity, "تعذّر العثور على $title في إصدارات GitHub", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /** Backwards-compatible wrapper for Kids Add-on installation. */
    fun installKidsAddon(activity: Activity, accentColor: Int) {
        installAddon(activity, "Wael-Kids-Addon.apk", "واحة الأطفال", accentColor)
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
                    "الإصدار الجديد: ${info.versionName} (${info.assetName})" +
                    notesPart +
                    "\n\nسيتم حفظ نسخة احتياطية صامتة للإعدادات ثم تحميل التحديث وفتح نافذة التثبيت الرسمية."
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
            text = "جاري تحميل التحديث ${info.versionName}..."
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
                "Wael-Original-${info.versionName}.apk"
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
                                        if (pct >= 0) notifyAddonProgress(safeName, pct)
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
                            notifyAddonProgress(safeName, 100)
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
                notifyAddonProgress(safeName, -1)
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
