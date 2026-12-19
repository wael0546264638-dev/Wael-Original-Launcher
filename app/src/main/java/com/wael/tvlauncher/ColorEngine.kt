package com.wael.tvlauncher

import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.LruCache
import android.widget.Button
import android.widget.LinearLayout
import com.wael.tvlauncher.shared.SettingsStore

object ColorEngine {
    private val pillCache = LruCache<String, GradientDrawable>(64)

    fun pillBackground(
        density: Float,
        alpha: Float,
        accentColor: Int,
        focused: Boolean,
        circular: Boolean = false
    ): GradientDrawable {
        val a = (alpha.coerceIn(0.25f, 1f) * 255f).toInt().coerceIn(0, 255)
        val radiusDp = if (circular) 999f else 12f
        val key = "${(density * 10f).toInt()}_${a}_${accentColor}_${focused}_${circular}"
        val cached = pillCache.get(key)
        if (cached != null) {
            val mutated = cached.constantState?.newDrawable()?.mutate() as? GradientDrawable
            if (mutated != null) return mutated
        }
        val created = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = density * radiusDp
            if (focused) {
                val r = Color.red(accentColor)
                val g = Color.green(accentColor)
                val b = Color.blue(accentColor)
                setColor(Color.argb(138, r, g, b))
                setStroke((density * (if (circular) 1.6f else 1.2f)).toInt().coerceAtLeast(1), Color.argb(230, r, g, b))
            } else {
                setColor(Color.argb(a, 16, 22, 36))
                if (circular) {
                    setStroke((density * 1f).toInt().coerceAtLeast(1), Color.argb(72, 255, 255, 255))
                } else {
                    setStroke(0, Color.TRANSPARENT)
                }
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
        val scale = SettingsStore.getFloatSafely(prefs, SettingsStore.KEY_TOPBARSCALE, 1.0f).coerceIn(0.8f, 1.08f)
        val circular = SettingsStore.getBooleanSafely(prefs, SettingsStore.KEY_TOPBARCIRCULARMODE, false)

        // Keep the bar container transparent so only individual glass pills appear (SaudiTV style).
        topBar.background = null
        topBar.alpha = 1f

        styleContainerPills(topBar, density, alpha, scale, accentColor, circular)
    }

    private fun styleContainerPills(
        group: LinearLayout,
        density: Float,
        alpha: Float,
        scale: Float,
        accentColor: Int,
        circular: Boolean
    ) {
        val pillH = (density * (if (circular) 30f else 26f) * scale).toInt()
        val hPad = (density * (if (circular) 13f else 7f)).toInt()
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is LinearLayout) {
                styleContainerPills(child, density, alpha, scale, accentColor, circular)
            } else if (child is Button) {
                val focused = child.hasFocus()
                child.background = pillBackground(density, alpha, accentColor, focused, circular)
                child.elevation = 0f
                child.textSize = 10.5f * scale
                if (circular) {
                    child.setPadding(0, 0, 0, 0)
                    child.minWidth = pillH
                } else {
                    child.setPadding(hPad, 0, hPad, 0)
                    child.minWidth = 0
                }
                child.setTextColor(Color.WHITE)
                val targetScale = if (focused) 1.04f else 1f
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