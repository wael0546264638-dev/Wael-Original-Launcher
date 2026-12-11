package com.wael.tvlauncher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import org.json.JSONArray
import org.json.JSONObject

object AppManager {
    fun listInstalledApps(context: Context): JSONArray {
        val pm = context.packageManager
        val self = context.packageName
        val found = java.util.LinkedHashMap<String, JSONObject>()
        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        for (intent in intents) {
            val resolved = try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M)
                    pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                else pm.queryIntentActivities(intent, 0)
            } catch (t: Throwable) { emptyList() }
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == self || found.containsKey(pkg)) continue
                val label = try { info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg } catch (t: Throwable) { pkg }
                val version = try { pm.getPackageInfo(pkg, 0)?.versionName ?: "" } catch (t: Throwable) { "" }
                found[pkg] = JSONObject().apply {
                    put("name", label)
                    put("packageName", pkg)
                    put("version", version)
                }
            }
        }
        val arr = JSONArray()
        found.values.sortedBy { it.optString("name") }.forEach { arr.put(it) }
        return arr
    }
}
