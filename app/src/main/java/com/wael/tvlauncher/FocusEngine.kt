package com.wael.tvlauncher

import android.view.View
import android.view.ViewGroup

object FocusEngine {
    /** Wire explicit next-focus paths between a list of views. */
    fun wireChain(views: List<View>) {
        for (i in views.indices) {
            val prev = if (i > 0) views[i - 1].id else View.NO_ID
            val next = if (i < views.size - 1) views[i + 1].id else View.NO_ID
            views[i].nextFocusLeftId = prev
            views[i].nextFocusRightId = next
            views[i].nextFocusUpId = View.NO_ID
            views[i].nextFocusDownId = View.NO_ID
        }
    }

    /** Block focus descent into a container (e.g. dock top overlay). */
    fun blockDescendants(container: ViewGroup) {
        container.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }
}