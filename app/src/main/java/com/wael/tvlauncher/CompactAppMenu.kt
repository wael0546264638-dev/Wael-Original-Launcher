package com.wael.tvlauncher

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore
import java.lang.ref.WeakReference
import java.util.WeakHashMap

/**
 * In-Activity glass popup overlay used by the dock and the apps grid long-press.
 * Avoids opening a separate Dialog window (which deadlocks D-Pad focus on Android TV
 * while a long-press key release is still in flight) and traps all key events until closed.
 */
object CompactAppMenu {

    private class OverlaySession(
        val hostParent: ViewGroup,
        val overlayView: FrameLayout,
        val blockedTarget: ViewGroup?,
        val prevFocusability: Int,
        val rows: List<TextView>,
        val dangerFlags: BooleanArray,
        val density: Float,
        val accentColor: Int,
        val onSelect: (Int) -> Unit,
        val onDismiss: (() -> Unit)?,
        val anchorRef: WeakReference<View>,
        val openedAtMs: Long = SystemClock.uptimeMillis()
    ) {
        var selectedIdx: Int = 0
        var confirmArmed: Boolean = false
        var dismissed: Boolean = false
    }

    private val activeSessions = WeakHashMap<Activity, OverlaySession>()

    fun isShowing(activity: Activity?): Boolean {
        if (activity == null) return false
        return activeSessions.containsKey(activity)
    }

    fun dismiss(activity: Activity?, invokeDismissCallback: Boolean = true) {
        if (activity == null) return
        val session = activeSessions.remove(activity) ?: return
        if (session.dismissed) return
        session.dismissed = true
        try {
            session.blockedTarget?.descendantFocusability = session.prevFocusability
        } catch (_: Throwable) {
        }
        // Restore focus onto the original anchor BEFORE detaching overlayView so Android
        // never briefly drops focus and snaps to the first focusable header button.
        val anchor = session.anchorRef.get()
        if (anchor != null && anchor.isAttachedToWindow && anchor.visibility == View.VISIBLE) {
            try { anchor.requestFocus() } catch (_: Throwable) { }
        }
        if (invokeDismissCallback) {
            try {
                session.onDismiss?.invoke()
            } catch (_: Throwable) {
            }
        }
        try {
            session.hostParent.removeView(session.overlayView)
        } catch (_: Throwable) {
        }
    }

    /** Route Activity.dispatchKeyEvent through here first so the overlay never freezes or leaks focus. */
    fun handleKeyEvent(activity: Activity, event: KeyEvent): Boolean {
        val session = activeSessions[activity] ?: return false
        val keyCode = event.keyCode
        val now = SystemClock.uptimeMillis()

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                when (keyCode) {
                    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                        dismiss(activity, invokeDismissCallback = true)
                        return true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (session.rows.isNotEmpty() && (event.repeatCount == 0 || now - session.openedAtMs >= 160L)) {
                            val next = (session.selectedIdx - 1 + session.rows.size) % session.rows.size
                            selectRow(session, next)
                        }
                        return true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (session.rows.isNotEmpty() && (event.repeatCount == 0 || now - session.openedAtMs >= 160L)) {
                            val next = (session.selectedIdx + 1) % session.rows.size
                            selectRow(session, next)
                        }
                        return true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        // Ignore lingering long-press hold repeats or immediate bounce right after open.
                        if (event.repeatCount == 0 && now - session.openedAtMs >= 160L) {
                            session.confirmArmed = true
                        }
                        return true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        return true
                    }
                }
                return true
            }
            KeyEvent.ACTION_UP -> {
                if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                    keyCode == KeyEvent.KEYCODE_ENTER ||
                    keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                ) {
                    if (session.confirmArmed) {
                        session.confirmArmed = false
                        val chosen = session.selectedIdx
                        dismiss(activity, invokeDismissCallback = false)
                        try {
                            session.onSelect(chosen)
                        } catch (_: Throwable) {
                        }
                    }
                    return true
                }
                if (keyCode == KeyEvent.KEYCODE_BACK ||
                    keyCode == KeyEvent.KEYCODE_ESCAPE ||
                    keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                    keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                    keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                    keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                ) {
                    return true
                }
            }
        }
        return true
    }

    fun show(
        context: Context,
        anchor: View,
        title: String,
        items: Array<String>,
        onSelect: (Int) -> Unit,
        onDismiss: (() -> Unit)? = null
    ) {
        val activity = context as? Activity ?: return
        if (activity.isFinishing || activity.isDestroyed) return

        // Replace any previously active overlay cleanly without running stale callbacks.
        dismiss(activity, invokeDismissCallback = false)

        val contentParent = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val primaryContent = contentParent.getChildAt(0) as? ViewGroup
        val prevFocusability = primaryContent?.descendantFocusability ?: ViewGroup.FOCUS_BEFORE_DESCENDANTS
        if (primaryContent != null) {
            primaryContent.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        }

        val density = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()
        val accentColor = SettingsStore.resolveAccentColor(context)

        val overlay = FrameLayout(activity).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            isClickable = true
            isFocusable = false
            isSoundEffectsEnabled = false
            setBackgroundColor(Color.argb(115, 4, 8, 16))
            setOnClickListener { dismiss(activity, invokeDismissCallback = true) }
        }

        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            isClickable = true
            isFocusable = false
            isSoundEffectsEnabled = false
            elevation = dp(18).toFloat()
            setPadding(dp(7), dp(7), dp(7), dp(7))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.argb(250, 17, 23, 36))
                setStroke(dp(1), Color.argb(95, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
        }

        val titleView = TextView(activity).apply {
            text = title
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.argb(190, 226, 232, 240))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(10), dp(4), dp(10), dp(6))
            isFocusable = false
        }
        card.addView(
            titleView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        val rows = ArrayList<TextView>(items.size)
        val dangerFlags = BooleanArray(items.size)
        var sessionRef: OverlaySession? = null

        for ((idx, label) in items.withIndex()) {
            val danger = label.contains("إلغاء التثبيت") || label.contains("إزالة من الشريط")
            dangerFlags[idx] = danger
            val row = TextView(activity).apply {
                id = View.generateViewId()
                text = label
                textSize = 13.5f
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(10), 0, dp(10), 0)
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setTextColor(if (danger) Color.rgb(252, 165, 165) else Color.rgb(241, 245, 249))
                background = rowBackground(density, accentColor, idx == 0)
                setOnClickListener {
                    dismiss(activity, invokeDismissCallback = false)
                    try {
                        onSelect(idx)
                    } catch (_: Throwable) {
                    }
                }
                setOnHoverListener { _, _ ->
                    sessionRef?.let { selectRow(it, idx) }
                    false
                }
            }
            rows.add(row)
            card.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38)).apply {
                    topMargin = dp(2)
                }
            )
        }

        for (i in rows.indices) {
            rows[i].nextFocusUpId = rows[(i - 1 + rows.size) % rows.size].id
            rows[i].nextFocusDownId = rows[(i + 1) % rows.size].id
            rows[i].nextFocusLeftId = rows[i].id
            rows[i].nextFocusRightId = rows[i].id
        }

        val menuWidth = dp(224)
        val margin = dp(14)
        card.measure(
            View.MeasureSpec.makeMeasureSpec(menuWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val menuHeight = card.measuredHeight.coerceAtLeast(dp(44))

        val parentW = contentParent.width.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels
        val parentH = contentParent.height.takeIf { it > 0 } ?: context.resources.displayMetrics.heightPixels
        val anchorLoc = IntArray(2)
        val parentLoc = IntArray(2)
        val hasAnchorPos = try {
            if (anchor.isAttachedToWindow && anchor.width > 0 && anchor.height > 0) {
                anchor.getLocationInWindow(anchorLoc)
                contentParent.getLocationInWindow(parentLoc)
                true
            } else false
        } catch (_: Throwable) {
            false
        }

        var x = if (hasAnchorPos) {
            (anchorLoc[0] - parentLoc[0]) + anchor.width / 2 - menuWidth / 2
        } else {
            (parentW - menuWidth) / 2
        }
        x = x.coerceIn(margin, (parentW - menuWidth - margin).coerceAtLeast(margin))

        var y = if (hasAnchorPos) {
            val anchorTop = anchorLoc[1] - parentLoc[1]
            val candidateAbove = anchorTop - menuHeight - dp(8)
            if (candidateAbove >= margin) candidateAbove else anchorTop + anchor.height + dp(8)
        } else {
            (parentH - menuHeight) / 2
        }
        y = y.coerceIn(margin, (parentH - menuHeight - margin).coerceAtLeast(margin))

        overlay.addView(
            card,
            FrameLayout.LayoutParams(menuWidth, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = x
                topMargin = y
            }
        )

        val session = OverlaySession(
            hostParent = contentParent,
            overlayView = overlay,
            blockedTarget = primaryContent,
            prevFocusability = prevFocusability,
            rows = rows,
            dangerFlags = dangerFlags,
            density = density,
            accentColor = accentColor,
            onSelect = onSelect,
            onDismiss = onDismiss,
            anchorRef = WeakReference(anchor)
        )
        sessionRef = session
        activeSessions[activity] = session

        contentParent.addView(
            overlay,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        selectRow(session, 0)
        overlay.post {
            if (!session.dismissed) {
                selectRow(session, session.selectedIdx)
            }
        }
    }

    private fun selectRow(session: OverlaySession, idx: Int) {
        if (session.dismissed || session.rows.isEmpty()) return
        val safeIdx = idx.coerceIn(0, session.rows.lastIndex)
        session.selectedIdx = safeIdx
        for (i in session.rows.indices) {
            val focused = i == safeIdx
            val row = session.rows[i]
            val danger = session.dangerFlags[i]
            row.background = rowBackground(session.density, session.accentColor, focused)
            row.setTextColor(
                when {
                    focused -> Color.WHITE
                    danger -> Color.rgb(252, 165, 165)
                    else -> Color.rgb(241, 245, 249)
                }
            )
            row.typeface = if (focused) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        session.rows[safeIdx].requestFocus()
    }

    private fun rowBackground(density: Float, accentColor: Int, focused: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = density * 9f
            if (focused) {
                val r = Color.red(accentColor)
                val g = Color.green(accentColor)
                val b = Color.blue(accentColor)
                setColor(Color.argb(128, r, g, b))
                setStroke((density * 1.2f).toInt().coerceAtLeast(1), Color.argb(215, r, g, b))
            } else {
                setColor(Color.TRANSPARENT)
                setStroke(0, Color.TRANSPARENT)
            }
        }
    }
}
