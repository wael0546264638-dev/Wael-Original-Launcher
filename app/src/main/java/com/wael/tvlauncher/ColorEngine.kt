package com.wael.tvlauncher

import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.LruCache
import android.widget.Button
import android.widget.LinearLayout
import com.wael.tvlauncher.shared.SettingsStore

object ColorEngine {
    private val pillCache = LruCache<String, GradientDrawable>(48)

    fun pillBackground(
        density: Float,
        alpha: Float,
        accentColor: Int,
        focused: Boolean
    ): GradientDrawable {
        val a = (alpha.coerceIn(0.25f, 1f) * 255f).toInt().coerceIn(0, 255)
        val key = "${(density * 10f).toInt()}_${a}_${accentColor}_${focused}"
        val cached = pillCache.get(key)
        if (cached != null) {
            val mutated = cached.constantState?.newDrawable()?.mutate() as? GradientDrawable
            if (mutated != null) return mutated
        }
        val created = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = density * 17f
            if (focused) {
                val r = Color.red(accentColor)
                val g = Color.green(accentColor)
                val b = Color.blue(accentColor)
                setColor(Color.argb(128, r, g, b))
                setStroke((density * 2.5f).toInt().coerceAtLeast(2), accentColor)
            } else {
                setColor(Color.argb(a, 18, 24, 38))
                setStroke((density * 1f).toInt().coerceAtLeast(1), Color.argb(54, 255, 255, 255))
            }
        }
        pillCache.put(key, created)
        return (created.constantState?.newDrawable()?.mutate() as? GradientDrawable) ?: created
    }

    fun applyTopBar(
        topBar: LinearLayout,
        prefs: SharedPreferences,
        accentColor: Int = Color.rgb(56, 189, 248)
    ) {
        val density = topBar.resources.displayMetrics.density
        val alpha = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_TOPBARALPHA, 0.78f)
        val scale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.25f)

        // Keep the bar container transparent so only individual glass pills appear (SaudiTV style).
        topBar.background = null
        topBar.alpha = 1f

        styleContainerPills(topBar, density, alpha, scale, accentColor)
    }

    private fun styleContainerPills(
        group: LinearLayout,
        density: Float,
        alpha: Float,
        scale: Float,
        accentColor: Int
    ) {
        val pillH = (density * 36f * scale).toInt()
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is LinearLayout) {
                styleContainerPills(child, density, alpha, scale, accentColor)
            } else if (child is Button) {
                val focused = child.hasFocus()
                child.background = pillBackground(density, alpha, accentColor, focused)
                child.elevation = if (focused) density * 7f else density * 3f
                child.textSize = 13f * scale
                child.setTextColor(Color.WHITE)
                child.scaleX = if (focused) 1.06f else 1f
                child.scaleY = if (focused) 1.06f else 1f
                val lp = child.layoutParams as? LinearLayout.LayoutParams
                if (lp != null && lp.height != pillH) {
                    lp.height = pillH
                    child.layoutParams = lp
                }
            }
        }
    }
}