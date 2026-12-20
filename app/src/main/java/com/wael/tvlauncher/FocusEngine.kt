package com.wael.tvlauncher

import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.SeekBar

object FocusEngine {
    /**
     * Prevents a single remote D-pad press from jumping 3-4 items across TV boxes
     * (blocks rapid same-direction IR/Bluetooth bounce bursts, stray ACTION_UP steps,
     * and fast key repeats while keeping direction changes instant at 0ms).
     */
    class DpadGuard(
        private val bounceWindowMs: Long = 140L,
        private val initialRepeatDelayMs: Long = 300L,
        private val repeatIntervalMs: Long = 150L
    ) {
        private var lastDirKey = 0
        private var lastAcceptedDownMs = 0L
        private var holdStartMs = 0L

        fun isDpadDirection(keyCode: Int): Boolean =
            keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT

        fun shouldConsume(event: KeyEvent, focused: View?): Boolean {
            val keyCode = event.keyCode
            if (!isDpadDirection(keyCode)) return false
            val isHoriz = keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
            if (isHoriz && focused is EditText) return false
            val allowSmoothRepeat = isHoriz && focused is SeekBar

            if (event.action == KeyEvent.ACTION_UP) {
                // Keep lastAcceptedDownMs across ACTION_UP so rapid DOWN+UP+DOWN bounce bursts are filtered,
                // and consume ACTION_UP so ScrollView / FocusFinder never double-steps on release.
                return true
            }
            if (event.action != KeyEvent.ACTION_DOWN) return false

            val now = SystemClock.uptimeMillis()
            if (event.repeatCount > 0) {
                if (allowSmoothRepeat) return false
                if (keyCode != lastDirKey) {
                    lastDirKey = keyCode
                    holdStartMs = now
                    lastAcceptedDownMs = now
                    return false
                }
                if (now - holdStartMs < initialRepeatDelayMs) return true
                if (now - lastAcceptedDownMs < repeatIntervalMs) return true
                lastAcceptedDownMs = now
                return false
            }

            if (keyCode == lastDirKey && (now - lastAcceptedDownMs) < bounceWindowMs) {
                return true
            }
            lastDirKey = keyCode
            holdStartMs = now
            lastAcceptedDownMs = now
            return false
        }
    }

    /** Legacy helper preserved for compatibility; defaults to RTL horizontal ordering. */
    fun wireChain(views: List<View>) {
        wireRow(views, isRtl = true)
    }

    /**
     * Wire explicit horizontal next-focus links respecting RTL vs LTR layout order.
     * In RTL horizontal LinearLayouts, index 0 sits at visual RIGHT, so pressing DPAD_LEFT
     * moves toward index + 1 and DPAD_RIGHT moves toward index - 1.
     */
    fun wireRow(
        views: List<View>,
        isRtl: Boolean,
        upId: Int = View.NO_ID,
        downId: Int = View.NO_ID,
        wrap: Boolean = false
    ) {
        if (views.isEmpty()) return
        for (i in views.indices) {
            val v = views[i]
            val prevId = when {
                i > 0 -> views[i - 1].id
                wrap && views.size > 1 -> views.last().id
                else -> View.NO_ID
            }
            val nextId = when {
                i < views.size - 1 -> views[i + 1].id
                wrap && views.size > 1 -> views.first().id
                else -> View.NO_ID
            }
            if (isRtl) {
                v.nextFocusRightId = prevId
                v.nextFocusLeftId = nextId
            } else {
                v.nextFocusLeftId = prevId
                v.nextFocusRightId = nextId
            }
            v.nextFocusUpId = upId
            v.nextFocusDownId = downId
        }
    }

    /** Block focus descent into a container. */
    fun blockDescendants(container: ViewGroup) {
        container.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }
}