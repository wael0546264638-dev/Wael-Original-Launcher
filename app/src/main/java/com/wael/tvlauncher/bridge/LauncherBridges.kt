package com.wael.tvlauncher.bridge

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.util.Base64
import android.webkit.JavascriptInterface
import com.wael.tvlauncher.AdhkarActivity
import com.wael.tvlauncher.AppsGridActivity
import com.wael.tvlauncher.DetailActivity
import com.wael.tvlauncher.DuaActivity
import com.wael.tvlauncher.HadithActivity
import com.wael.tvlauncher.QuranActivity
import com.wael.tvlauncher.RadioService
import com.wael.tvlauncher.ScreensaverPreviewActivity
import com.wael.tvlauncher.athan.AdhanAlarmReceiver
import com.wael.tvlauncher.athan.AdhanAudioService
import com.wael.tvlauncher.athan.AthanService
import com.wael.tvlauncher.dock.Dock
import com.wael.tvlauncher.prayer.HijriDate
import com.wael.tvlauncher.setup.SetupActivity
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.math.floor

/** Shared SettingsBridge: integer-preserving JSON sync + broadcast to native listeners. */
class SettingsBridge(private val context: Context) {

    @JavascriptInterface
    fun getPrefs(): String {
        return try {
            SettingsStore.prefs(context).getString("__web_prefs_json", "") ?: ""
        } catch (_: Throwable) {
            ""
        }
    }

    @JavascriptInterface
    fun isLowRamDevice(): Boolean {
        return SettingsStore.isLowRamDevice(context)
    }

    @JavascriptInterface
    fun setPrefs(json: String) {
        try {
            val obj = JSONObject(json)
            val sp = SettingsStore.prefs(context)
            val edit = sp.edit()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.get(k)
                when (v) {
                    is Boolean -> edit.putBoolean(k, v)
                    is Int -> edit.putInt(k, v)
                    is Long -> {
                        if (v in Int.MIN_VALUE..Int.MAX_VALUE) edit.putInt(k, v.toInt())
                        else edit.putLong(k, v)
                    }
                    is Double -> {
                        if (v.isFinite() && v == floor(v) && v >= Int.MIN_VALUE && v <= Int.MAX_VALUE) {
                            edit.putInt(k, v.toInt())
                        } else {
                            edit.putFloat(k, v.toFloat())
                        }
                    }
                    is Float -> edit.putFloat(k, v)
                    is Number -> edit.putFloat(k, v.toFloat())
                    is JSONObject, is JSONArray -> edit.putString(k, v.toString())
                    JSONObject.NULL -> edit.remove(k)
                    is String -> edit.putString(k, v)
                    else -> edit.putString(k, v.toString())
                }
            }
            edit.putString("__web_prefs_json", json).apply()
            SettingsStore.savePersistentState(context)
            context.sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED").setPackage(context.packageName))
        } catch (_: Throwable) {
        }
    }
}

/** Shared SystemBridge: settings intents, permissions, wireless ADB setup, app management, native pages & radio. */
class SystemBridge(private val activity: Activity) {

    companion object {
        const val REQ_LOCATION_PERM = 901
        @Volatile
        private var cachedAppsJson: String = ""
        @Volatile
        private var cachedAppsTs: Long = 0L

        fun invalidateAppCache() {
            cachedAppsJson = ""
            cachedAppsTs = 0L
        }
    }

    private fun startFirstAvailable(intents: List<Intent>): Boolean {
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (intent.resolveActivity(activity.packageManager) != null) {
                    activity.startActivity(intent)
                    return true
                }
            } catch (_: Throwable) {
            }
        }
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(intent)
                return true
            } catch (_: Throwable) {
            }
        }
        return false
    }

    private fun settingsIntents(): List<Intent> {
        val intents = ArrayList<Intent>()
        intents.add(Intent(Settings.ACTION_SETTINGS))
        intents.add(Intent("android.settings.SETTINGS"))
        val components = listOf(
            ComponentName("com.android.tv.settings", "com.android.tv.settings.MainSettings"),
            ComponentName("com.android.tv.settings", "com.android.tv.settings.RootSettings"),
            ComponentName("com.google.android.tv.settings", "com.google.android.tv.settings.MainSettings"),
            ComponentName("com.android.settings", "com.android.settings.MainSettings")
        )
        for (component in components) {
            intents.add(Intent(Settings.ACTION_SETTINGS).setComponent(component))
        }
        return intents
    }

    private fun extendedSettingsIntents(): List<Intent> = listOf(
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_SETTINGS),
        Intent(Settings.ACTION_DEVICE_INFO_SETTINGS),
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    )

    @JavascriptInterface
    fun openDeviceSettings(): String {
        if (startFirstAvailable(settingsIntents())) return "ok"
        if (startFirstAvailable(extendedSettingsIntents())) return "ok"
        return "failed"
    }

    @JavascriptInterface
    fun openHomeSettings(): String {
        try {
            val currentHome = activity.packageManager.resolveActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                PackageManager.MATCH_DEFAULT_ONLY
            )?.activityInfo?.packageName
            if (currentHome == activity.packageName) return "already"
        } catch (_: Throwable) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = activity.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    if (roleManager.isRoleHeld(RoleManager.ROLE_HOME)) return "already"
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    activity.runOnUiThread {
                        try { activity.startActivity(intent) } catch (_: Throwable) { }
                    }
                    return "ok"
                }
            } catch (_: Throwable) {
            }
        }
        val primary = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        )
        if (startFirstAvailable(primary)) return "ok"
        if (startFirstAvailable(settingsIntents())) return "fallback"
        if (startFirstAvailable(extendedSettingsIntents())) return "fallback"
        return "failed"
    }

    @JavascriptInterface
    fun previewScreensaver(): String {
        return try {
            activity.runOnUiThread {
                com.wael.tvlauncher.ScreensaverLauncher.launchLivePreview(activity, android.graphics.Color.rgb(56, 189, 248))
            }
            "ok"
        } catch (_: Throwable) {
            "failed"
        }
    }

    @JavascriptInterface
    fun openDreamSettings(): String {
        if (startFirstAvailable(listOf(Intent(Settings.ACTION_DREAM_SETTINGS)))) return "ok"
        if (startFirstAvailable(listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS)))) return "fallback"
        if (startFirstAvailable(settingsIntents())) return "fallback"
        return "failed"
    }

    @JavascriptInterface
    fun openAccessibilitySettings(): String {
        if (startFirstAvailable(listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))) return "ok"
        if (startFirstAvailable(settingsIntents())) return "fallback"
        return "failed"
    }

    @JavascriptInterface
    fun openDisplaySettings(): String =
        if (startFirstAvailable(listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS)))) "ok" else "failed"

    @JavascriptInterface
    fun openSoundSettings(): String =
        if (startFirstAvailable(listOf(Intent(Settings.ACTION_SOUND_SETTINGS)))) "ok" else "failed"

    @JavascriptInterface
    fun openNetworkSettings(): String =
        if (startFirstAvailable(listOf(Intent(Settings.ACTION_WIFI_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS)))) "ok" else "failed"

    @JavascriptInterface
    fun openLocationSettings(): String =
        if (startFirstAvailable(listOf(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))) "ok" else "failed"

    @JavascriptInterface
    fun getDeviceIp(): String {
        try {
            val wm = activity.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val ip = wm?.connectionInfo?.ipAddress ?: 0
            if (ip != 0) {
                return "${ip and 0xff}.${(ip shr 8) and 0xff}.${(ip shr 16) and 0xff}.${(ip shr 24) and 0xff}"
            }
        } catch (_: Throwable) {
        }
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val s = addr.hostAddress
                        if (!s.isNullOrBlank()) return s
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return ""
    }

    @JavascriptInterface
    fun openOwnAppInfo(): String {
        return try {
            val i = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + activity.packageName)
            )
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(i)
            "ok"
        } catch (_: Throwable) {
            "failed"
        }
    }

    @JavascriptInterface
    fun openAppInfo(pkg: String): Boolean {
        return try {
            val i = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$pkg")
            )
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(i)
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JavascriptInterface
    fun requestLocationPermission(): String {
        val fine = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else true
        val coarse = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else true
        if (fine || coarse) return "granted"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            activity.runOnUiThread {
                try {
                    activity.requestPermissions(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ),
                        REQ_LOCATION_PERM
                    )
                } catch (_: Throwable) {
                }
            }
            return "requested"
        }
        return "granted"
    }

    @JavascriptInterface
    fun runFullSetup(): Boolean {
        return try {
            activity.runOnUiThread {
                val i = Intent(activity, SetupActivity::class.java)
                i.putExtra("undo", false)
                activity.startActivity(i)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JavascriptInterface
    fun undoFullSetup(): Boolean {
        return try {
            activity.runOnUiThread {
                val i = Intent(activity, SetupActivity::class.java)
                i.putExtra("undo", true)
                activity.startActivity(i)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JavascriptInterface
    fun getInstalledApps(): String {
        val now = System.currentTimeMillis()
        if (cachedAppsJson.isNotEmpty() && now - cachedAppsTs < 60_000L) {
            return cachedAppsJson
        }
        return try {
            val pm = activity.packageManager
            val self = activity.packageName
            val map = LinkedHashMap<String, ResolveInfo>()
            val intents = listOf(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            )
            for (intent in intents) {
                val resolved = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                    else pm.queryIntentActivities(intent, 0)
                } catch (_: Throwable) {
                    emptyList()
                }
                for (ri in resolved) {
                    val pkg = ri.activityInfo?.packageName ?: continue
                    if (pkg == self || map.containsKey(pkg)) continue
                    map[pkg] = ri
                }
            }
            val list = map.values.sortedBy {
                try { it.loadLabel(pm).toString() } catch (_: Throwable) { it.activityInfo.packageName }
            }
            val arr = JSONArray()
            for (ri in list) {
                val pkg = ri.activityInfo.packageName
                val name = try { ri.loadLabel(pm).toString().ifBlank { pkg } } catch (_: Throwable) { pkg }
                val version = try { pm.getPackageInfo(pkg, 0)?.versionName ?: "" } catch (_: Throwable) { "" }
                val bannerDrawable = try { ri.activityInfo.loadBanner(pm) } catch (_: Throwable) { null }
                val iconDrawable = try { ri.loadIcon(pm) } catch (_: Throwable) { null }
                val bannerUri = drawableToDataUri(bannerDrawable, 160, 90)
                val iconUri = drawableToDataUri(iconDrawable, 72, 72)
                arr.put(JSONObject().apply {
                    put("name", name)
                    put("packageName", pkg)
                    put("version", version)
                    put("icon", iconUri)
                    put("banner", bannerUri)
                    put("iconType", if (bannerUri.isNotEmpty()) "banner" else "adaptive")
                })
            }
            val out = arr.toString()
            cachedAppsJson = out
            cachedAppsTs = now
            out
        } catch (_: Throwable) {
            "[]"
        }
    }

    private fun drawableToDataUri(d: Drawable?, maxW: Int, maxH: Int): String {
        if (d == null) return ""
        return try {
            val w = (if (d.intrinsicWidth > 0) d.intrinsicWidth else maxW).coerceAtMost(maxW)
            val h = (if (d.intrinsicHeight > 0) d.intrinsicHeight else maxH).coerceAtMost(maxH)
            val bmp = Bitmap.createBitmap(w.coerceAtLeast(16), h.coerceAtLeast(16), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 85, baos)
            if (d !is BitmapDrawable || d.bitmap !== bmp) {
                bmp.recycle()
            }
            "data:image/png;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Throwable) {
            ""
        }
    }

    @JavascriptInterface
    fun launchApp(pkg: String): Boolean {
        return try {
            val pm = activity.packageManager
            val launch = pm.getLaunchIntentForPackage(pkg)
                ?: pm.getLeanbackLaunchIntentForPackage(pkg)
                ?: return false
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(launch)
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JavascriptInterface
    fun uninstallApp(pkg: String): Boolean {
        return try {
            val i = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(i)
            invalidateAppCache()
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JavascriptInterface
    fun openAppsGrid() {
        activity.runOnUiThread {
            try {
                activity.startActivity(Intent(activity, AppsGridActivity::class.java))
            } catch (_: Throwable) {
            }
        }
    }

    @JavascriptInterface
    fun closeModal() {
        activity.runOnUiThread {
            try {
                activity.setResult(Activity.RESULT_OK)
                activity.finish()
            } catch (_: Throwable) {
            }
        }
    }

    @JavascriptInterface
    @JvmOverloads
    fun openQuran(sura: Int = 1, ayah: Int = 1) {
        activity.runOnUiThread {
            try {
                val i = Intent(activity, QuranActivity::class.java)
                if (sura > 0) i.putExtra("sura", sura)
                if (ayah > 0) i.putExtra("ayah", ayah)
                activity.startActivity(i)
            } catch (_: Throwable) {
            }
        }
    }

    @JavascriptInterface
    fun openHadith() {
        activity.runOnUiThread {
            try { activity.startActivity(Intent(activity, HadithActivity::class.java)) } catch (_: Throwable) { }
        }
    }

    @JavascriptInterface
    fun openAdhkar() {
        activity.runOnUiThread {
            try { activity.startActivity(Intent(activity, AdhkarActivity::class.java)) } catch (_: Throwable) { }
        }
    }

    @JavascriptInterface
    fun openDetail(panel: String) {
        activity.runOnUiThread {
            try {
                val i = Intent(activity, DetailActivity::class.java)
                i.putExtra("panel", panel)
                activity.startActivity(i)
            } catch (_: Throwable) {
            }
        }
    }

    @JavascriptInterface
    @JvmOverloads
    fun startRadio(stationId: String, streamUrl: String = "") {
        try {
            val i = Intent(activity, RadioService::class.java).apply {
                action = if (stationId.isNotBlank()) "PLAY" else null
                if (stationId.isNotBlank()) putExtra("stationId", stationId)
                if (streamUrl.isNotBlank()) putExtra("url", streamUrl)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) activity.startForegroundService(i)
            else activity.startService(i)
        } catch (_: Throwable) {
        }
    }

    @JavascriptInterface
    fun stopRadio() {
        try {
            val i = Intent(activity, RadioService::class.java).apply { action = "STOP" }
            activity.startService(i)
        } catch (_: Throwable) {
        }
    }

    @JavascriptInterface
    fun isRadioPlaying(): Boolean = RadioService.isPlaying

    @JavascriptInterface
    fun openUrl(url: String) {
        try {
            val uri = Uri.parse(url.trim())
            val scheme = uri.scheme
            if (!"https".equals(scheme, true) && !"http".equals(scheme, true)) return
            activity.runOnUiThread {
                try {
                    val i = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    activity.startActivity(i)
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }
}

/** Shared AdhanTV bridge: overlay permissions, alarm scheduling, floating overlay, dua & Hijri date. */
class AdhanBridge(private val activity: Activity) {

    @JavascriptInterface
    fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(activity)
        } else true
    }

    @JavascriptInterface
    fun requestOverlayPermission(): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + activity.packageName)),
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (intent.resolveActivity(activity.packageManager) != null) {
                    activity.startActivity(intent)
                    return true
                }
            } catch (_: Throwable) {
            }
        }
        return try {
            val info = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + activity.packageName)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(info)
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JavascriptInterface
    @JvmOverloads
    fun scheduleAdhan(triggerAtMillis: Double, prayer: String, audioUrl: String = "") {
        try {
            val t = triggerAtMillis.toLong()
            if (t > System.currentTimeMillis()) {
                AdhanAlarmReceiver.schedule(activity, t, prayer, audioUrl)
            }
        } catch (_: Throwable) {
        }
    }

    @JavascriptInterface
    @JvmOverloads
    fun scheduleReminder(triggerAtMillis: Double, prayer: String, minutes: Int, audioUrl: String = "") {
        try {
            val t = triggerAtMillis.toLong()
            if (t > System.currentTimeMillis()) {
                AdhanAlarmReceiver.scheduleReminder(activity, t, prayer, minutes, audioUrl)
            }
        } catch (_: Throwable) {
        }
    }

    @JavascriptInterface
    @JvmOverloads
    fun startAthanOverlay(prayer: String, shortMode: Boolean = false): Boolean {
        return startAthanOverlayInfo(prayer, "", "", shortMode, false)
    }

    @JavascriptInterface
    fun startAthanOverlayInfo(
        prayer: String,
        time: String,
        city: String,
        shortMode: Boolean,
        testMode: Boolean
    ): Boolean {
        return try {
            val svc = Intent(activity, AthanService::class.java).apply {
                action = AthanService.ACTION_START
                putExtra(AthanService.EXTRA_PRAYER, prayer)
                putExtra(AthanService.EXTRA_TIME, time)
                putExtra(AthanService.EXTRA_CITY, city)
                putExtra(AthanService.EXTRA_SHORT, shortMode)
                putExtra(AthanService.EXTRA_TEST, testMode)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) activity.startForegroundService(svc)
            else activity.startService(svc)
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JavascriptInterface
    @JvmOverloads
    fun testAdhan(prayer: String = "dhuhr", url: String = "") {
        startAthanOverlayInfo(prayer, "تجربة الأذان", "", true, true)
        if (url.isNotBlank()) {
            try {
                val audio = Intent(activity, AdhanAudioService::class.java).putExtra("url", url)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) activity.startForegroundService(audio)
                else activity.startService(audio)
            } catch (_: Throwable) {
            }
        }
    }

    @JavascriptInterface
    fun stopAdhan() {
        try {
            activity.startService(Intent(activity, AthanService::class.java).setAction(AthanService.ACTION_STOP))
            activity.startService(Intent(activity, AdhanAudioService::class.java).setAction("STOP"))
        } catch (_: Throwable) {
        }
    }

    @JavascriptInterface
    fun getHijriDate(): String {
        return try {
            HijriDate.formatToday()
        } catch (_: Throwable) {
            ""
        }
    }

    @JavascriptInterface
    fun openDua() {
        activity.runOnUiThread {
            try { activity.startActivity(Intent(activity, DuaActivity::class.java)) } catch (_: Throwable) { }
        }
    }

    @JavascriptInterface
    fun getDock(): String = Dock.load(activity).joinToString(",")

    @JavascriptInterface
    fun addDock(pkg: String) {
        Dock.add(activity, pkg)
        activity.sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED").setPackage(activity.packageName))
    }

    @JavascriptInterface
    fun removeDock(pkg: String) {
        Dock.remove(activity, pkg)
        activity.sendBroadcast(Intent("com.wael.tvlauncher.SETTINGS_CHANGED").setPackage(activity.packageName))
    }
}
