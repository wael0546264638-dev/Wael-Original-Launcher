package com.wael.tvlauncher.shared

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewPropertyAnimator
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared native resource pool to prevent repeated Typeface/Paint/Drawable allocations
 * during scrolling, slider dragging, ticker animation, and card transitions.
 * Also provides temporary Hardware Layer management to keep VRAM minimal on TV boxes.
 */
object NativeResourcePool {
    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val paintCache = ConcurrentHashMap<String, Paint>()

    /** Font IDs matching SettingsStore KEY_FONTCLOCK / KEY_FONTUI / KEY_FONTSACRED. */
    fun getFont(context: Context, fontId: String?, bold: Boolean = false): Typeface {
        val id = (fontId ?: "tajawal").trim().lowercase()
        val key = "$id|$bold"
        typefaceCache[key]?.let { return it }

        val assetPath = when (id) {
            "thmanyah", "thmanyah-regular" -> if (bold) "fonts/ThmanyahDisplay-Bold.otf" else "fonts/Thmanyah-Regular.otf"
            "thmanyah-medium" -> "fonts/Thmanyah-Medium.otf"
            "thmanyah-light" -> "fonts/Thmanyah-Light.otf"
            "thmanyah-display", "thmanyahdisplay" -> "fonts/ThmanyahDisplay-Bold.otf"
            "amiri", "amiri-regular" -> if (bold) "fonts/Amiri-Bold.ttf" else "fonts/Amiri-Regular.ttf"
            "amiri-bold" -> "fonts/Amiri-Bold.ttf"
            "amiri-quran", "quran" -> "fonts/AmiriQuran-Regular.ttf"
            "ruqaa", "aref-ruqaa", "arefruqaa" -> if (bold) "fonts/ArefRuqaa-Bold.ttf" else "fonts/ArefRuqaa-Regular.ttf"
            "kufi", "reem-kufi", "reemkufi" -> "fonts/ReemKufi.ttf"
            "diwani", "rakkas" -> "fonts/Rakkas-Regular.ttf"
            else -> null
        }

        var resolved: Typeface? = null
        if (assetPath != null) {
            resolved = try {
                Typeface.createFromAsset(context.applicationContext.assets, assetPath)
            } catch (_: Throwable) {
                null
            }
        }
        if (resolved == null) {
            val resId = when (id) {
                "tajawal" -> if (bold) R.font.tajawal_700 else R.font.tajawal_400
                "cairo" -> if (bold) R.font.cairo_700 else R.font.cairo_400
                "almarai" -> if (bold) R.font.almarai_700 else R.font.almarai_400
                "readex", "readex_pro" -> if (bold) R.font.readex_pro_700 else R.font.readex_pro_400
                "ibm", "ibmplex", "ibm_plex_sans_arabic" -> if (bold) R.font.ibm_plex_sans_arabic_700 else R.font.ibm_plex_sans_arabic_400
                "notokufi", "noto_kufi_arabic" -> if (bold) R.font.noto_kufi_arabic_700 else R.font.noto_kufi_arabic_400
                "rubik" -> if (bold) R.font.rubik_700 else R.font.rubik_400
                "scheherazade", "scheherazade_new" -> if (bold) R.font.scheherazade_new_700 else R.font.scheherazade_new_400
                else -> 0
            }
            if (resId != 0 && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                resolved = try {
                    context.applicationContext.resources.getFont(resId)
                } catch (_: Throwable) {
                    null
                }
            }
        }
        val finalTf = resolved ?: if (bold) {
            Typeface.create("sans-serif-medium", Typeface.BOLD)
        } else {
            Typeface.create("sans-serif", Typeface.NORMAL)
        }
        typefaceCache[key] = finalTf
        return finalTf
    }

    /** Convenience helper for Thmanyah font weights across UI, cards, and numerals. */
    fun getThmanyahFont(context: Context, weight: String = "regular"): Typeface {
        return when (weight.trim().lowercase()) {
            "bold", "display" -> getFont(context, "thmanyah-display", bold = true)
            "medium" -> getFont(context, "thmanyah-medium", bold = false)
            "light" -> getFont(context, "thmanyah-light", bold = false)
            else -> getFont(context, "thmanyah", bold = false)
        }
    }

    /** Clock-style-specific typeface mapper (supports all 10 clock styles cleanly). */
    fun getClockFont(context: Context, clockStyle: String?, fontClockPref: String?): Typeface {
        return when ((clockStyle ?: "classic").trim().lowercase()) {
            "amiri" -> getFont(context, "amiri", bold = true)
            "ruqaa" -> getFont(context, "ruqaa", bold = true)
            "kufi" -> getFont(context, "kufi", bold = false)
            "diwani" -> getFont(context, "diwani", bold = false)
            "arabic-thin" -> getFont(context, fontClockPref, bold = false)
            "digital-bold", "classic-balanced", "classic" -> getFont(context, fontClockPref, bold = true)
            else -> getFont(context, fontClockPref, bold = true)
        }
    }

    /** Reusable configured Paint keyed by purpose string (UI thread usage). */
    fun obtainPaint(key: String, configure: Paint.() -> Unit): Paint {
        val existing = paintCache[key]
        if (existing != null) {
            existing.configure()
            return existing
        }
        val created = Paint(Paint.ANTI_ALIAS_FLAG).apply(configure)
        paintCache[key] = created
        return created
    }

    /** Create or mutate a glassmorphic rounded GradientDrawable (minSdk 23 safe). */
    fun applyGlassBackground(
        existing: GradientDrawable?,
        fillTop: Int,
        fillBottom: Int,
        cornerRadiusPx: Float,
        strokeWidthPx: Int = 0,
        strokeColor: Int = Color.TRANSPARENT,
        orientation: GradientDrawable.Orientation = GradientDrawable.Orientation.TOP_BOTTOM
    ): GradientDrawable {
        val gd = existing ?: GradientDrawable()
        gd.shape = GradientDrawable.RECTANGLE
        gd.orientation = orientation
        gd.colors = intArrayOf(fillTop, fillBottom)
        gd.cornerRadius = cornerRadiusPx
        gd.setStroke(strokeWidthPx, strokeColor)
        return gd
    }

    /** Blend two ARGB colors by fraction t in [0..1]. */
    fun mixColor(from: Int, to: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val inv = 1f - f
        val a = (Color.alpha(from) * inv + Color.alpha(to) * f).toInt().coerceIn(0, 255)
        val r = (Color.red(from) * inv + Color.red(to) * f).toInt().coerceIn(0, 255)
        val g = (Color.green(from) * inv + Color.green(to) * f).toInt().coerceIn(0, 255)
        val b = (Color.blue(from) * inv + Color.blue(to) * f).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    /** Return ARGB color with replaced alpha [0..1]. */
    fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    /** Convert Western digits to Eastern Arabic-Indic digits (٠١٢٣٤٥٦٧٨٩) if requested. */
    fun localizeDigits(input: String, eastern: Boolean): String {
        if (!eastern || input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(('٠'.code + (ch - '0')).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Enables LAYER_TYPE_HARDWARE only while the ViewPropertyAnimator is running,
     * then immediately restores LAYER_TYPE_NONE on finish/cancel to save TV GPU VRAM.
     */
    fun runWithTemporaryLayer(view: View, configure: ViewPropertyAnimator.() -> Unit) {
        try {
            view.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        } catch (_: Throwable) { }
        val anim = view.animate()
        anim.configure()
        anim.setListener(object : AnimatorListenerAdapter() {
            private fun reset() {
                try {
                    view.setLayerType(View.LAYER_TYPE_NONE, null)
                } catch (_: Throwable) { }
                anim.setListener(null)
            }

            override fun onAnimationEnd(animation: Animator) = reset()
            override fun onAnimationCancel(animation: Animator) = reset()
        })
        anim.start()
    }

    /** Attaches temporary HW layer lifecycle to any standalone ValueAnimator. */
    fun attachTemporaryLayer(view: View, animator: ValueAnimator) {
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationStart(animation: Animator) {
                try { view.setLayerType(View.LAYER_TYPE_HARDWARE, null) } catch (_: Throwable) { }
            }

            override fun onAnimationEnd(animation: Animator) {
                try { view.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
            }

            override fun onAnimationCancel(animation: Animator) {
                try { view.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
            }
        })
    }

    /**
     * Smoothly transitions a wallpaper ImageView to a new bitmap using one of:
     * "fade", "zoom" (Ken Burns), "slide", "flash" (cross-light), or "none".
     * Automatically cleans up transient overlay views to keep TV memory minimal.
     */
    fun applyWallpaperTransition(
        wallpaperView: ImageView,
        newBitmap: Bitmap,
        transitionMode: String,
        onReady: (() -> Unit)? = null
    ) {
        val mode = transitionMode.trim().lowercase().ifBlank { "fade" }
        try { wallpaperView.animate().cancel() } catch (_: Throwable) { }
        val parent = wallpaperView.parent as? ViewGroup

        // Clean up any stale in-flight transition overlay views
        if (parent != null) {
            for (i in parent.childCount - 1 downTo 0) {
                val child = parent.getChildAt(i)
                val t = child?.tag as? String
                if (t == "wp_transition_overlay" || t == "wp_flash_overlay") {
                    try { child.animate().cancel() } catch (_: Throwable) { }
                    try { parent.removeViewAt(i) } catch (_: Throwable) { }
                }
            }
        }

        val prevDrawable = wallpaperView.drawable
        if (mode == "none" || prevDrawable == null || parent == null || wallpaperView.width <= 0) {
            wallpaperView.alpha = 1f
            wallpaperView.scaleX = 1f
            wallpaperView.scaleY = 1f
            wallpaperView.translationX = 0f
            wallpaperView.setImageBitmap(newBitmap)
            wallpaperView.visibility = View.VISIBLE
            onReady?.invoke()
            return
        }

        val ghostView = ImageView(wallpaperView.context).apply {
            tag = "wp_transition_overlay"
            scaleType = wallpaperView.scaleType
            setImageDrawable(prevDrawable)
            alpha = 1f
            isFocusable = false
            isClickable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val insertIdx = (parent.indexOfChild(wallpaperView) + 1).coerceIn(0, parent.childCount)
        val cloneLp = wallpaperView.layoutParams ?: ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        parent.addView(ghostView, insertIdx, cloneLp)

        // Swap new wallpaper bitmap immediately underneath the ghost layer
        wallpaperView.scaleX = 1f
        wallpaperView.scaleY = 1f
        wallpaperView.translationX = 0f
        wallpaperView.alpha = 1f
        wallpaperView.setImageBitmap(newBitmap)
        wallpaperView.visibility = View.VISIBLE

        fun removeGhost() {
            try { (ghostView.parent as? ViewGroup)?.removeView(ghostView) } catch (_: Throwable) { }
            try { ghostView.setImageDrawable(null) } catch (_: Throwable) { }
        }

        when (mode) {
            "zoom" -> {
                wallpaperView.alpha = 0f
                wallpaperView.scaleX = 1.09f
                wallpaperView.scaleY = 1.09f
                runWithTemporaryLayer(ghostView) {
                    alpha(0f).scaleX(1.11f).scaleY(1.11f).setDuration(820L)
                        .setInterpolator(AccelerateDecelerateInterpolator())
                }
                ghostView.postDelayed({ removeGhost() }, 850L)
                runWithTemporaryLayer(wallpaperView) {
                    alpha(1f).scaleX(1f).scaleY(1f).setDuration(920L)
                        .setInterpolator(DecelerateInterpolator(1.5f))
                }
                onReady?.invoke()
            }

            "slide" -> {
                val dist = (wallpaperView.width.toFloat().coerceAtLeast(320f)) * 0.44f
                wallpaperView.alpha = 0f
                wallpaperView.translationX = dist
                runWithTemporaryLayer(ghostView) {
                    translationX(-dist * 0.55f).alpha(0f).setDuration(600L)
                        .setInterpolator(DecelerateInterpolator(1.6f))
                }
                ghostView.postDelayed({ removeGhost() }, 630L)
                runWithTemporaryLayer(wallpaperView) {
                    translationX(0f).alpha(1f).setDuration(620L)
                        .setInterpolator(DecelerateInterpolator(1.7f))
                }
                onReady?.invoke()
            }

            "flash" -> {
                wallpaperView.alpha = 0f
                val flashView = View(wallpaperView.context).apply {
                    tag = "wp_flash_overlay"
                    setBackgroundColor(Color.WHITE)
                    alpha = 0f
                    isFocusable = false
                    isClickable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
                parent.addView(flashView, (insertIdx + 1).coerceAtMost(parent.childCount), cloneLp)
                flashView.animate().alpha(0.56f).setDuration(170L)
                    .setInterpolator(AccelerateDecelerateInterpolator())
                    .withEndAction {
                        wallpaperView.alpha = 1f
                        removeGhost()
                        flashView.animate().alpha(0f).setDuration(520L)
                            .setInterpolator(DecelerateInterpolator(1.4f))
                            .withEndAction {
                                try { (flashView.parent as? ViewGroup)?.removeView(flashView) } catch (_: Throwable) { }
                            }.start()
                    }.start()
                onReady?.invoke()
            }

            else -> {
                // Default "fade": silky smooth crossfade with zero black gap
                wallpaperView.alpha = 0f
                runWithTemporaryLayer(ghostView) {
                    alpha(0f).setDuration(680L).setInterpolator(AccelerateDecelerateInterpolator())
                }
                ghostView.postDelayed({ removeGhost() }, 710L)
                runWithTemporaryLayer(wallpaperView) {
                    alpha(1f).setDuration(680L).setInterpolator(AccelerateDecelerateInterpolator())
                }
                onReady?.invoke()
            }
        }
    }

    /** Clear cached Paint objects under severe memory pressure. */
    fun trimMemory() {
        paintCache.clear()
    }
}
