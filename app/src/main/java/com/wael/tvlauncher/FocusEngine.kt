package com.wael.tvlauncher

import android.view.View
import android.view.ViewGroup

object FocusEngine {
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