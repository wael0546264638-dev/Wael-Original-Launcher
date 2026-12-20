package com.wael.tvlauncher

import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.LruCache
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import com.wael.tvlauncher.shared.SettingsStore
import java.util.WeakHashMap

object ColorEngine {
    private val pillCache = LruCache<String, GradientDrawable>(64)
    private val pillMeta = WeakHashMap<Button, Pair<String, String>>()

    fun registerPill(button: Button, icon: String, label: String) {
        pillMeta[button] = icon to label
    }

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
                setColor(Color.argb(148, r, g, b))
                setStroke((density * (if (circular) 1.6f else 1.2f)).toInt().coerceAtLeast(1), Color.argb(235, r, g, b))
            } else {
                setColor(Color.argb(a, 16, 22, 36))
                if (circular) {
                    setStroke((density * 1f).toInt().coerceAtLeast(1), Color.argb(78, 255, 255, 255))
                } else {
                    setStroke(0, Color.TRANSPARENT)
                }
            }
        }
        pillCache.put(key, created)
        return (created.constantState?.newDrawable()?.mutate() as? GradientDrawable) ?: created
    }

    /** Apply circular (1:1 icon-only circle when unfocused, expanded pill on focus) or pill mode immediately. */
    fun applyPillState(
        button: Button,
        density: Float,
        alpha: Float,
        scale: Float,
        accentColor: Int,
        circular: Boolean,
        focused: Boolean
    ) {
        val pillH = (density * (if (circular) 32f else 28f) * scale).toInt().coerceAtLeast(24)
        val hPad = (density * (if (circular) 13f else 9f)).toInt()
        val meta = pillMeta[button]
        val iconOnly = circular && !focused

        button.background = pillBackground(density, alpha, accentColor, focused, circular)
        button.elevation = 0f
        button.gravity = Gravity.CENTER
        button.isSingleLine = true
        button.maxLines = 1
        button.ellipsize = null
        button.setIncludeFontPadding(false)
        button.textSize = if (iconOnly) (13f * scale) else (10.5f * scale)
        button.setTextColor(Color.WHITE)

        if (meta != null) {
            val (icon, label) = meta
            val nextText = if (iconOnly) icon else "$icon  $label"
            if (button.text.toString() != nextText) button.text = nextText
            button.contentDescription = label
        }

        if (iconOnly) {
            button.setPadding(0, 0, 0, 0)
            button.minWidth = pillH
            button.minimumWidth = pillH
        } else {
            button.setPadding(hPad, 0, hPad, 0)
            button.minWidth = if (circular) pillH else 0
            button.minimumWidth = if (circular) pillH else 0
        }

        val lp = button.layoutParams as? LinearLayout.LayoutParams
        if (lp != null) {
            val targetW = if (iconOnly) pillH else LinearLayout.LayoutParams.WRAP_CONTENT
            if (lp.width != targetW || lp.height != pillH) {
                lp.width = targetW
                lp.height = pillH
                button.layoutParams = lp
            }
        }

        val targetScale = if (focused) 1.04f else 1f
        if (button.scaleX != targetScale) {
            button.animate().scaleX(targetScale).scaleY(targetScale).setDuration(80L).start()
        } else {
            button.scaleX = targetScale
            button.scaleY = targetScale
        }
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
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is LinearLayout) {
                styleContainerPills(child, density, alpha, scale, accentColor, circular)
            } else if (child is Button) {
                applyPillState(child, density, alpha, scale, accentColor, circular, child.hasFocus())
            }
        }
    }
}