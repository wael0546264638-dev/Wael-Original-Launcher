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
            cornerRadius = density * 13f
            if (focused) {
                val r = Color.red(accentColor)
                val g = Color.green(accentColor)
                val b = Color.blue(accentColor)
                // Borderless, soft focus: only a calm accent tint, no ring and no glow.
                setColor(Color.argb(112, r, g, b))
            } else {
                setColor(Color.argb(a, 16, 22, 36))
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
        val pillH = (density * 26f * scale).toInt()
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is LinearLayout) {
                styleContainerPills(child, density, alpha, scale, accentColor)
            } else if (child is Button) {
                val focused = child.hasFocus()
                child.background = pillBackground(density, alpha, accentColor, focused)
                child.elevation = 0f
                child.textSize = 10.5f * scale
                child.setTextColor(Color.WHITE)
                val targetScale = if (focused) 1.03f else 1f
                if (child.scaleX != targetScale) {
                    child.animate().scaleX(targetScale).scaleY(targetScale).setDuration(70L).start()
                } else {
                    child.scaleX = targetScale
                    child.scaleY = targetScale
                }
                val lp = child.layoutParams as? LinearLayout.LayoutParams
                if (lp != null && lp.height != pillH) {
                    lp.height = pillH
                    child.layoutParams = lp
                }
            }
        }
    }
}