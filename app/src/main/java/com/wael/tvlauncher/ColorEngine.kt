package com.wael.tvlauncher

import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.SettingsStore
import java.util.WeakHashMap

object ColorEngine {
    data class PillMeta(
        val iconRes: Int,
        val iconFallback: String,
        val label: String
    )

    private val pillCache = LruCache<String, GradientDrawable>(64)
    private val pillMeta = WeakHashMap<Button, PillMeta>()
    private val pillLayoutSig = WeakHashMap<Button, String>()
    private val pillIconSig = WeakHashMap<Button, String>()

    fun registerPill(button: Button, iconRes: Int, label: String) {
        pillMeta[button] = PillMeta(iconRes = iconRes, iconFallback = "", label = label)
    }

    fun registerPill(button: Button, icon: String, label: String) {
        pillMeta[button] = PillMeta(iconRes = 0, iconFallback = icon, label = label)
    }

    fun pillBackground(
        density: Float,
        alpha: Float,
        accentColor: Int,
        focused: Boolean,
        circular: Boolean = false,
        palette: SettingsStore.AdaptivePalette? = null
    ): GradientDrawable {
        val pal = palette ?: SettingsStore.computeAdaptivePaletteForColor(accentColor)
        val effPanelA = (alpha.coerceIn(0.25f, 1f) * 0.72f).coerceIn(0.42f, 0.88f)
        val a = (effPanelA * 255f).toInt().coerceIn(0, 255)
        val radiusDp = if (circular) 999f else 13f
        val key = "${(density * 10f).toInt()}_${a}_${pal.panel}_${pal.pill}_${pal.accent}_${focused}_${circular}"
        val cached = pillCache.get(key)
        if (cached != null) {
            val mutated = cached.constantState?.newDrawable()?.mutate() as? GradientDrawable
            if (mutated != null) return mutated
        }
        val created = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = density * radiusDp
            if (focused) {
                setColor(NativeResourcePool.withAlpha(pal.pill, 0.96f))
                setStroke(
                    (density * (if (circular) 1.5f else 1.2f)).toInt().coerceAtLeast(1),
                    NativeResourcePool.withAlpha(pal.pill, 1.0f)
                )
            } else {
                setColor(Color.argb(a, Color.red(pal.panel), Color.green(pal.panel), Color.blue(pal.panel)))
                val strokeAlpha = if (circular) 0.34f else 0.22f
                setStroke(
                    (density * 1f).toInt().coerceAtLeast(1),
                    NativeResourcePool.withAlpha(pal.accent, strokeAlpha)
                )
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
        focused: Boolean,
        palette: SettingsStore.AdaptivePalette? = null
    ) {
        val pal = palette ?: SettingsStore.resolveAdaptivePalette(button.context)
        val pillH = (density * (if (circular) 30f else 26f) * scale).toInt().coerceAtLeast(24)
        val hPad = (density * (if (circular) 12f else 9.5f)).toInt()
        val meta = pillMeta[button]
        val iconOnly = circular && !focused

        button.background = pillBackground(density, alpha, accentColor, focused, circular, pal)
        if (button.elevation != 0f) button.elevation = 0f

        val textTint = if (focused) pal.onPill else NativeResourcePool.withAlpha(pal.text, 0.92f)
        val iconTint = if (focused) pal.onPill else pal.accent
        button.setTextColor(textTint)

        val nextLayoutSig = "$circular|$iconOnly|$pillH|$hPad|${(scale * 100).toInt()}|${meta?.label ?: ""}"
        val layoutChanged = pillLayoutSig[button] != nextLayoutSig
        if (layoutChanged) {
            pillLayoutSig[button] = nextLayoutSig
            button.gravity = Gravity.CENTER
            button.isSingleLine = true
            button.maxLines = 1
            button.ellipsize = null
            button.setIncludeFontPadding(false)
            // Constant font weight prevents pill width jump / topBar relayout on every focus switch.
            button.typeface = NativeResourcePool.getThmanyahFont(button.context, "bold")
            button.textSize = if (iconOnly) (12.5f * scale) else (10.5f * scale)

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
        }

        if (meta != null) {
            val nextIconSig = "${meta.iconRes}|${meta.iconFallback}|${meta.label}|$iconOnly|$iconTint|${(scale * 100).toInt()}"
            if (pillIconSig[button] != nextIconSig) {
                pillIconSig[button] = nextIconSig
                if (meta.iconRes != 0) {
                    val iconPx = (density * (if (iconOnly) 14f else 12.5f) * scale).toInt().coerceAtLeast(12)
                    val drawable = try {
                        button.context.getDrawable(meta.iconRes)?.mutate()?.apply {
                            setBounds(0, 0, iconPx, iconPx)
                            setTint(iconTint)
                        }
                    } catch (_: Throwable) {
                        null
                    }
                    if (iconOnly) {
                        if (button.text.isNotEmpty()) button.text = ""
                        button.compoundDrawablePadding = 0
                        button.setCompoundDrawables(null, drawable, null, null)
                    } else {
                        if (button.text.toString() != meta.label) button.text = meta.label
                        val pad = (density * 5.5f).toInt()
                        if (button.compoundDrawablePadding != pad) button.compoundDrawablePadding = pad
                        button.setCompoundDrawablesRelative(drawable, null, null, null)
                    }
                } else {
                    button.setCompoundDrawablesRelative(null, null, null, null)
                    val nextText = if (iconOnly) meta.iconFallback else "${meta.iconFallback}  ${meta.label}"
                    if (button.text.toString() != nextText) button.text = nextText
                }
                if (button.contentDescription != meta.label) {
                    button.contentDescription = meta.label
                }
            }
        }

        val targetScale = if (focused) 1.04f else 1f
        button.animate().cancel()
        button.pivotX = button.width / 2f
        button.pivotY = button.height / 2f
        if (kotlin.math.abs(button.scaleX - targetScale) > 0.002f) {
            button.animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .setDuration(50L)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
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
        val palette = SettingsStore.resolveAdaptivePalette(topBar.context)

        // Keep the bar container transparent so only individual adaptive pills appear (SaudiTV style).
        topBar.background = null
        topBar.alpha = 1f

        styleContainerPills(topBar, density, alpha, scale, accentColor, circular, palette)
    }

    private fun styleContainerPills(
        group: LinearLayout,
        density: Float,
        alpha: Float,
        scale: Float,
        accentColor: Int,
        circular: Boolean,
        palette: SettingsStore.AdaptivePalette
    ) {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is LinearLayout) {
                styleContainerPills(child, density, alpha, scale, accentColor, circular, palette)
            } else if (child is Button) {
                applyPillState(child, density, alpha, scale, accentColor, circular, child.hasFocus(), palette)
            }
        }
    }

    /** 1dp thin horizontal divider above Home clock: transparent at both ends, adaptive ColorEngine tint in center. */
    fun applyClockTopDivider(divider: View?, accentColor: Int) {
        val v = divider ?: return
        val pal = SettingsStore.resolveAdaptivePalette(v.context)
        val base = if (accentColor != 0) pal.accent else pal.accent
        val midCol = NativeResourcePool.withAlpha(base, 0.88f)
        val edgeCol = NativeResourcePool.withAlpha(base, 0.28f)
        val d = v.resources.displayMetrics.density
        v.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                Color.TRANSPARENT,
                edgeCol,
                midCol,
                edgeCol,
                Color.TRANSPARENT
            )
        ).apply {
            cornerRadius = d * 999f
        }
    }
}