package com.wael.tvlauncher

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.NativeEventsHelper
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONArray
import java.util.Calendar
import java.util.Locale

/**
 * 100% Native Glassy Smart Notification Engine for Home screen.
 * Honors all 15 notification preferences:
 * notificationsEnabled, notifTasks, notifBirthdays, notifIslamic, notifNational, notifGlobal,
 * notifLeadDays, notifLeadHours, notifRepeatCount, notifRepeatEveryMinutes,
 * notifTasksReminderHour, notifQuietEnabled, notifQuietStart, notifQuietEnd, notifSound.
 */
class SmartNotificationEngine(
    private val context: Context,
    private val hostRoot: FrameLayout,
    private val accentProvider: () -> Int
) {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var popupView: LinearLayout? = null
    private var dismissRunnable: Runnable? = null

    private val shownCounts = HashMap<String, Int>()
    private val lastShownAt = HashMap<String, Long>()
    private var lastDayKey: Int = -1

    private val checkRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            try {
                evaluateAndNotify()
            } catch (_: Throwable) { }
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    fun start() {
        if (running) return
        running = true
        handler.removeCallbacks(checkRunnable)
        handler.postDelayed(checkRunnable, INITIAL_DELAY_MS)
    }

    fun pause() {
        running = false
        handler.removeCallbacks(checkRunnable)
        dismissNow()
    }

    fun onPrefsChanged() {
        if (!running) return
        handler.removeCallbacks(checkRunnable)
        handler.postDelayed(checkRunnable, 1_500L)
    }

    fun destroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        dismissRunnable = null
        popupView?.let { v ->
            try { v.animate().cancel() } catch (_: Throwable) { }
            try { hostRoot.removeView(v) } catch (_: Throwable) { }
        }
        popupView = null
    }

    private fun isQuietNow(hour: Int, quietEnabled: Boolean, startH: Int, endH: Int): Boolean {
        if (!quietEnabled) return false
        val s = startH.coerceIn(0, 23)
        val e = endH.coerceIn(0, 23)
        if (s == e) return false
        return if (s < e) {
            hour in s until e
        } else {
            hour >= s || hour < e
        }
    }

    private fun evaluateAndNotify() {
        val sp = SettingsStore.prefs(context)
        if (!SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFICATIONSENABLED, true)) {
            dismissNow()
            return
        }
        // Do not fire any notification when the system year is invalid (before NTP sync).
        if (!com.wael.tvlauncher.athan.AdhanGuard.isSystemTimeValid()) return

        val nowCal = Calendar.getInstance()
        val dayKey = nowCal.get(Calendar.YEAR) * 1000 + nowCal.get(Calendar.DAY_OF_YEAR)
        if (dayKey != lastDayKey) {
            lastDayKey = dayKey
            shownCounts.clear()
            lastShownAt.clear()
        }

        val currentHour = nowCal.get(Calendar.HOUR_OF_DAY)
        val quietEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFQUIETENABLED, false)
        val quietStart = SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFQUIETSTART, 23)
        val quietEnd = SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFQUIETEND, 7)
        if (isQuietNow(currentHour, quietEnabled, quietStart, quietEnd)) {
            return
        }

        val leadDays = SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFLEADDAYS, 1).coerceIn(0, 30)
        val leadHours = SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFLEADHOURS, 0).coerceIn(0, 24)
        val repeatCount = SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFREPEATCOUNT, 2).coerceIn(1, 5)
        val repeatEveryMs = SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFREPEATEVERYMINUTES, 30)
            .coerceIn(5, 360) * 60_000L
        val taskHour = SettingsStore.getIntSafely(sp, SettingsStore.KEY_NOTIFTASKSREMINDERHOUR, 20).coerceIn(0, 23)
        val soundOn = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFSOUND, true)
        val nowMs = System.currentTimeMillis()
        val tzId = try {
            org.json.JSONObject(SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "{}"))
                .optString("timeZone", "auto").ifBlank { "auto" }
        } catch (_: Throwable) {
            "auto"
        }
        val hijriOffset = SettingsStore.getIntSafely(sp, SettingsStore.KEY_HIJRIOFFSETDAYS, 0)

        val candidates = ArrayList<NotifCandidate>()

        // 1. Notes & Tasks reminder
        if (SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFTASKS, true) && currentHour >= taskHour) {
            val rawNotes = SettingsStore.getStringSafely(sp, SettingsStore.KEY_NOTESTASKS, "[]")
            val pendingCount = countPendingTasks(rawNotes)
            if (pendingCount > 0) {
                val id = "tasks_$dayKey"
                candidates.add(
                    NotifCandidate(
                        id = id,
                        badge = "تذكير المهام",
                        title = "لديك $pendingCount من المهام أو الملاحظات غير المكتملة",
                        subtitle = "اضغط موافق على البطاقة لمتابعتها"
                    )
                )
            }
        }

        // 2. Birthdays & Memorials
        if (SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFBIRTHDAYS, true)) {
            val items = try { NativeEventsHelper.getBirthdaysAndMemorials(context, tzId) } catch (_: Throwable) { emptyList() }
            for (ev in items) {
                if (ev.daysLeft in 0..leadDays && isWithinLeadHours(ev.daysLeft, currentHour, leadHours)) {
                    candidates.add(
                        NotifCandidate(
                            id = "bd_${ev.id}_$dayKey",
                            badge = if (ev.isMemorial) "ذكرى" else "عيد ميلاد",
                            title = ev.title,
                            subtitle = if (ev.daysLeft == 0) "اليوم" else "بعد ${ev.daysLeft} يوم · ${ev.dateLabel}"
                        )
                    )
                }
            }
        }

        // 3. Islamic Events
        if (SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFISLAMIC, true)) {
            val items = try { NativeEventsHelper.getIslamicEvents(context, tzId, hijriOffset) } catch (_: Throwable) { emptyList() }
            for (ev in items) {
                if (ev.daysLeft in 0..leadDays && isWithinLeadHours(ev.daysLeft, currentHour, leadHours)) {
                    candidates.add(
                        NotifCandidate(
                            id = "isl_${ev.id}_$dayKey",
                            badge = "مناسبة إسلامية",
                            title = ev.title,
                            subtitle = if (ev.daysLeft == 0) "اليوم · ${ev.dateLabel}" else "بعد ${ev.daysLeft} يوم · ${ev.dateLabel}"
                        )
                    )
                }
            }
        }

        // 4. National Events
        if (SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFNATIONAL, true)) {
            val items = try { NativeEventsHelper.getNationalEvents(context, tzId) } catch (_: Throwable) { emptyList() }
            for (ev in items) {
                if (ev.daysLeft in 0..leadDays && isWithinLeadHours(ev.daysLeft, currentHour, leadHours)) {
                    candidates.add(
                        NotifCandidate(
                            id = "nat_${ev.id}_$dayKey",
                            badge = "مناسبة وطنية",
                            title = ev.title,
                            subtitle = if (ev.daysLeft == 0) "اليوم · ${ev.dateLabel}" else "بعد ${ev.daysLeft} يوم · ${ev.dateLabel}"
                        )
                    )
                }
            }
        }

        // 5. Global Events
        if (SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_NOTIFGLOBAL, true)) {
            val items = try { NativeEventsHelper.getGlobalEvents(context, tzId) } catch (_: Throwable) { emptyList() }
            for (ev in items) {
                if (ev.daysLeft in 0..leadDays && isWithinLeadHours(ev.daysLeft, currentHour, leadHours)) {
                    candidates.add(
                        NotifCandidate(
                            id = "glb_${ev.id}_$dayKey",
                            badge = "مناسبة عالمية",
                            title = ev.title,
                            subtitle = if (ev.daysLeft == 0) "اليوم · ${ev.dateLabel}" else "بعد ${ev.daysLeft} يوم · ${ev.dateLabel}"
                        )
                    )
                }
            }
        }

        // Pick first eligible candidate respecting repeat count & interval
        val next = candidates.firstOrNull { c ->
            val count = shownCounts[c.id] ?: 0
            val last = lastShownAt[c.id] ?: 0L
            count < repeatCount && (last == 0L || (nowMs - last) >= repeatEveryMs)
        } ?: return

        shownCounts[next.id] = (shownCounts[next.id] ?: 0) + 1
        lastShownAt[next.id] = nowMs
        showPopup(next, soundOn)
    }

    private fun isWithinLeadHours(daysLeft: Int, currentHour: Int, leadHours: Int): Boolean {
        if (leadHours <= 0 || daysLeft == 0) return true
        // When daysLeft == 1, only alert once within leadHours of midnight.
        return if (daysLeft == 1) (24 - currentHour) <= leadHours else true
    }

    private fun countPendingTasks(rawJson: String): Int {
        return try {
            val arr = JSONArray(rawJson)
            var count = 0
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val done = obj.optBoolean("done", false) || obj.optBoolean("completed", false)
                val text = obj.optString("text", obj.optString("title", "")).trim()
                if (!done && text.isNotEmpty()) count++
            }
            count
        } catch (_: Throwable) {
            0
        }
    }

    private fun showPopup(item: NotifCandidate, playSound: Boolean) {
        if (playSound) {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.play()
            } catch (_: Throwable) { }
        }

        val sp = SettingsStore.prefs(context)
        val accent = accentProvider()
        val uiFont = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal")
        val boldTf = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getFont(context, uiFont, bold = true))
        val normTf = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getFont(context, uiFont, bold = false))

        val container = ensurePopupView()
        container.removeAllViews()

        container.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.argb(235, 10, 14, 24),
                Color.argb(245, 6, 9, 16)
            )
        ).apply {
            cornerRadius = dpF(16f)
            setStroke(dp(1.2f).coerceAtLeast(1), Color.argb(165, Color.red(accent), Color.green(accent), Color.blue(accent)))
        }

        val badgeTv = TextView(context).apply {
            text = "🔔  ${item.badge}"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = boldTf
            setTextColor(accent)
            maxLines = 1
        }
        val titleTv = TextView(context).apply {
            text = item.title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = boldTf
            setTextColor(Color.WHITE)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(2f), 0, 0)
        }
        val subTv = TextView(context).apply {
            text = item.subtitle
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = normTf
            setTextColor(Color.argb(205, 226, 232, 240))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(2f), 0, 0)
            visibility = if (item.subtitle.isNotBlank()) View.VISIBLE else View.GONE
        }

        container.addView(badgeTv)
        container.addView(titleTv)
        container.addView(subTv)

        container.visibility = View.VISIBLE
        container.alpha = 0f
        container.translationY = -dpF(18f)
        container.bringToFront()
        container.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(260L)
            .start()

        dismissRunnable?.let { handler.removeCallbacks(it) }
        val dr = Runnable { dismissNow() }
        dismissRunnable = dr
        handler.postDelayed(dr, AUTO_DISMISS_MS)
    }

    private fun ensurePopupView(): LinearLayout {
        popupView?.let { return it }
        val view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.START
            setPadding(dp(18f), dp(12f), dp(18f), dp(12f))
            elevation = dpF(36f)
            translationZ = dpF(36f)
            isFocusable = false
            isClickable = false
            visibility = View.GONE
        }
        val lp = FrameLayout.LayoutParams(
            dp(360f),
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ).apply {
            topMargin = dp(76f)
            marginEnd = dp(28f)
        }
        hostRoot.addView(view, lp)
        popupView = view
        return view
    }

    private fun dismissNow() {
        dismissRunnable?.let { handler.removeCallbacks(it) }
        dismissRunnable = null
        val v = popupView ?: return
        if (v.visibility != View.VISIBLE) return
        v.animate().cancel()
        v.animate()
            .alpha(0f)
            .translationY(-dpF(14f))
            .setDuration(200L)
            .withEndAction { v.visibility = View.GONE }
            .start()
    }

    private fun dp(v: Float): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density

    private data class NotifCandidate(
        val id: String,
        val badge: String,
        val title: String,
        val subtitle: String
    )

    companion object {
        private const val INITIAL_DELAY_MS = 18_000L
        private const val CHECK_INTERVAL_MS = 180_000L
        private const val AUTO_DISMISS_MS = 9_500L
    }
}
