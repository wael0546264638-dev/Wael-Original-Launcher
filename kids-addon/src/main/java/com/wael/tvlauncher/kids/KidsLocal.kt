package com.wael.tvlauncher.kids

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Lightweight local store for the standalone Kids Add-on.
 * The add-on is a separate APK, so it keeps its own preferences and never depends on the launcher module.
 */
object KidsStore {
    private const val PREFS_NAME = "wael_kids_addon_prefs"

    const val KEY_KIDS_PARENTAL_LOCK = "kidsParentalLock"
    const val KEY_KIDS_LOCK_MODE = "kidsLockMode"
    const val KEY_KIDS_PIN = "kidsPin"
    const val KEY_KIDS_TIMER_MINUTES = "kidsTimerMinutes"
    const val KEY_KIDS_STARS = "kidsStarsCount"
    const val KEY_KIDS_ARCHIVE_DISPLAY_MODE = "kidsArchiveDisplayMode"

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getIntSafely(sp: SharedPreferences, key: String, def: Int): Int =
        try { sp.getInt(key, def) } catch (_: Throwable) {
            try { sp.getString(key, null)?.toIntOrNull() ?: def } catch (_: Throwable) { def }
        }

    fun getLongSafely(sp: SharedPreferences, key: String, def: Long): Long =
        try { sp.getLong(key, def) } catch (_: Throwable) { def }

    fun getBooleanSafely(sp: SharedPreferences, key: String, def: Boolean): Boolean =
        try { sp.getBoolean(key, def) } catch (_: Throwable) {
            when (sp.getString(key, null)?.trim()?.lowercase(Locale.US)) {
                "true", "1" -> true
                "false", "0" -> false
                else -> def
            }
        }

    fun getStringSafely(sp: SharedPreferences, key: String, def: String): String =
        try { sp.getString(key, def) ?: def } catch (_: Throwable) { def }

    fun updatePrefs(
        context: Context,
        updates: Map<String, Any?>,
        broadcast: Boolean = false,
        useApply: Boolean = true,
        persist: Boolean = false,
        commitSync: Boolean = false
    ) {
        try {
            val e = prefs(context).edit()
            for ((k, v) in updates) {
                when (v) {
                    null -> e.remove(k)
                    is Boolean -> e.putBoolean(k, v)
                    is Int -> e.putInt(k, v)
                    is Long -> e.putLong(k, v)
                    is Float -> e.putFloat(k, v)
                    is String -> e.putString(k, v)
                    else -> e.putString(k, v.toString())
                }
            }
            if (useApply) e.apply() else e.commit()
        } catch (_: Throwable) { }
    }
}

/** Small native UI helper set (fonts, colors and Arabic digits) with no shared-module dependency. */
object KidsRes {
    fun getFont(context: Context, name: String, bold: Boolean): Typeface {
        return try {
            if (name.equals("amiri", ignoreCase = true)) {
                Typeface.create("serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            } else {
                Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
        } catch (_: Throwable) {
            if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    fun mixColor(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        return Color.argb(
            (Color.alpha(c1) * inv + Color.alpha(c2) * r).toInt(),
            (Color.red(c1) * inv + Color.red(c2) * r).toInt(),
            (Color.green(c1) * inv + Color.green(c2) * r).toInt(),
            (Color.blue(c1) * inv + Color.blue(c2) * r).toInt()
        )
    }

    fun withAlpha(color: Int, alpha: Float): Int =
        Color.argb((alpha.coerceIn(0f, 1f) * 255f).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    fun localizeDigits(input: String, eastern: Boolean): String {
        if (!eastern) return input
        val symbols = DecimalFormatSymbols(Locale("ar", "EG"))
        val fmt = DecimalFormat("0", symbols)
        val sb = StringBuilder()
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(fmt.format((ch - '0').toInt()))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
