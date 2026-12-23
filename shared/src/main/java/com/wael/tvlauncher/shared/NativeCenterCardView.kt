package com.wael.tvlauncher.shared

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.Executors

/**
 * 100% Native Kotlin Center Card matching the original Web reference (index.html + styles.css + main.js)
 * for ALL 4 cards:
 *   1. Home Normal Info Card (15 tabs)
 *   2. Home Photo Card (KEY_PHOTOCARDMODEHOME == "replace")
 *   3. Screensaver Normal Info Card (15 tabs, strictly isolated settings)
 *   4. Screensaver Photo Card (KEY_PHOTOCARDMODESS == "replace")
 *
 * Parity details:
 *  - Corner radius 12dp, adaptive glow halo, adaptive border & focus frame (NOT plain white).
 *  - 0% alpha = completely transparent background (text, titles, border & dividers stay crisp).
 *  - 100% alpha = solid opaque fill (zero wallpaper bleed).
 *  - Title in adaptive accent color + display font; subtitle muted (accent when tabs-active).
 *  - 2dp adaptive gradient header divider (to left) brightening on focus/tabs-active.
 *  - Thin 1dp row dividers, NO box fill on accented rows (accent bold text only), calm memorial styling.
 *  - Bottom progress bar fills RIGHT-to-LEFT matching CSS direction:rtl + transform-origin:right.
 *  - Immediate pause on setPausedForBrowse(true) (OK / manual browse) and resume on false (BACK).
 *  - Hard maxHeightPx ceiling enforced below TopBar so card expands smoothly downward only.
 */
class NativeCenterCardView(
    private val context: Context,
    private val isScreensaver: Boolean = false
) : FrameLayout(context) {

    // Soft outer glow halo container wrapping the actual card shell
    private val cardShell = FrameLayout(context)
    private val readabilityScrimView: View = object : View(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val w = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(widthMeasureSpec) else 0
            val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(heightMeasureSpec) else 0
            setMeasuredDimension(w, h)
        }
    }
    private val glassSpecularView: View = object : View(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val w = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(widthMeasureSpec) else 0
            val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(heightMeasureSpec) else 0
            setMeasuredDimension(w, h)
        }
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val insetGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowRect = RectF()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var heightAnimator: ValueAnimator? = null
    private val weatherIconAnimators = ArrayList<Animator>()

    // --- Normal Info Card views ---
    private val normalContainer = LinearLayout(context)
    private val headerBox = LinearLayout(context)
    private val titleView = TextView(context)
    private val inlineHeaderDivider = View(context)
    private val subtitleView = TextView(context)
    private val headerDivider = View(context)
    private val bodyScroll = ScrollView(context)
    private val rowsContainer = LinearLayout(context)
    private val footerBox = LinearLayout(context)
    private val tabDotsRow = LinearLayout(context)
    private val progressTrack = FrameLayout(context)
    private val progressFill = View(context)

    // --- Photo Card views ---
    private val photoContainer = FrameLayout(context)
    private val photoImageView = ImageView(context)
    private val photoPlaceholder = TextView(context)
    private val photoFooter = LinearLayout(context)
    private val photoDotsRow = LinearLayout(context)
    private val photoProgressTrack = FrameLayout(context)
    private val photoProgressFill = View(context)

    // --- State ---
    private var accentColor: Int = Color.rgb(56, 189, 248)
    private var palette: SettingsStore.AdaptivePalette = SettingsStore.resolveAdaptivePalette(context)
    private var featuredMode: Boolean = true
    private var cardFocused: Boolean = false
    private var pausedForBrowse: Boolean = false
    private var isHostPaused: Boolean = false
    private var autoRotateEnabled: Boolean = true
    private var rotateDurationMs: Long = 10_000L

    private var activeTabs: List<String> = DEFAULT_TAB_ORDER
    private var activeTabIdx: Int = 0
    private var sacredCycleIdx: Int = if (isScreensaver) 1 else 0
    private var snapshot: NativeDataEngine.LiveSnapshot? = null

    private var progressAnim: ValueAnimator? = null
    private var progressCurrentFraction: Float = 0f

    private var photoAnim: ValueAnimator? = null
    private var photoModeActive: Boolean = false
    private var photoImages: List<String> = emptyList()
    private var photoIndex: Int = 0
    private var photoIntervalSec: Int = 5
    private var photoFit: String = "cover"
    private var photoTransition: String = "fade"
    private var photoShowDots: Boolean = true
    private var photoShowProgress: Boolean = true
    private var lastLoadedPhotoUrl: String = ""
    private var photoChangeToken: Int = 0

    // --- Visual settings ---
    private var cardAlpha: Float = 0.78f
    private var cardScale: Float = 1.0f
    private var photoCardSize: Float = 1.0f
    private var cardGlow: Float = 0.6f
    private var cardLight: Float = 1.0f
    private var cardFrameDp: Float = 1.0f
    private var cardNoBlur: Boolean = false
    private var cardFocusGlow: Boolean = true
    private var cardGlassMode: Boolean = true
    private var fontScale: Float = 1.0f
    private var maxHeightPx: Int = 0
    private var lastMeasuredParentCapPx: Int = 0

    private var lastBgDrawable: GradientDrawable? = null
    private var lastProgressDrawable: GradientDrawable? = null
    private var lastDividerDrawable: GradientDrawable? = null
    private var lastInlineDividerDrawable: GradientDrawable? = null
    private var currentVeilAlpha: Float = 0f

    init {
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        clipChildren = false
        clipToPadding = false
        setWillNotDraw(false)
        isFocusable = false
        isClickable = false

        // Card shell fills this container cleanly inside a tiny halo padding
        cardShell.layoutDirection = View.LAYOUT_DIRECTION_RTL
        cardShell.clipChildren = true
        cardShell.clipToPadding = true
        cardShell.clipToOutline = true

        buildNormalCardViews()
        buildPhotoCardViews()

        // Z-Order:
        // (1) cardShell background
        // (2) readabilityScrimView: subtle dark protective scrim (rgba 6,10,18,0.42) for 100% legibility on 0% alpha / light wallpapers
        // (3) glassSpecularView: inner lighting & sheen (active in BOTH Glass Mode and Normal Mode)
        // (4) normalContainer / photoContainer: razor-sharp text & content
        readabilityScrimView.isFocusable = false
        readabilityScrimView.isClickable = false
        readabilityScrimView.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO

        glassSpecularView.isFocusable = false
        glassSpecularView.isClickable = false
        glassSpecularView.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO

        cardShell.addView(readabilityScrimView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        cardShell.addView(glassSpecularView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        cardShell.addView(normalContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        cardShell.addView(photoContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(cardShell, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // Defer asset JSON parsing off frame 0 by reading already-cached snapshot only.
        snapshot = NativeDataEngine.getCachedSnapshotOrNull()

        applySettings()
        renderCurrentMode(animate = false)
    }

    private fun buildNormalCardViews() {
        normalContainer.orientation = LinearLayout.VERTICAL
        normalContainer.layoutDirection = View.LAYOUT_DIRECTION_RTL
        normalContainer.setPadding(dp(18), dp(10), dp(18), 0)

        // Header: Single horizontal RTL row -> Title on far right (START), small hint on far left (END)
        headerBox.orientation = LinearLayout.HORIZONTAL
        headerBox.gravity = Gravity.CENTER_VERTICAL
        headerBox.layoutDirection = View.LAYOUT_DIRECTION_RTL

        titleView.setTextColor(crispHeaderTitleColor(accentColor))
        titleView.maxLines = 1
        titleView.ellipsize = TextUtils.TruncateAt.END
        titleView.includeFontPadding = false
        titleView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        titleView.paint.isAntiAlias = true
        titleView.paint.isSubpixelText = true
        titleView.paint.isDither = false
        titleView.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        headerBox.addView(titleView, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        inlineHeaderDivider.visibility = View.GONE
        headerBox.addView(
            inlineHeaderDivider,
            LinearLayout.LayoutParams(0, dp(1).coerceAtLeast(1), 1f).apply {
                marginStart = dp(10)
                marginEnd = dp(10)
                gravity = Gravity.CENTER_VERTICAL
            }
        )

        subtitleView.setTextColor(Color.rgb(226, 232, 240))
        subtitleView.maxLines = 1
        subtitleView.ellipsize = TextUtils.TruncateAt.END
        subtitleView.includeFontPadding = false
        subtitleView.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        headerBox.addView(subtitleView, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        normalContainer.addView(headerBox, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // 2dp adaptive gradient divider bar under header (used in Classic mode; hidden in Featured Mode inline header)
        normalContainer.addView(headerDivider, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(2)).apply {
            topMargin = dp(6)
            bottomMargin = dp(4)
        })

        // Scrollable content viewport sized dynamically to exact content height (no stretch weight)
        bodyScroll.isVerticalScrollBarEnabled = false
        bodyScroll.overScrollMode = View.OVER_SCROLL_NEVER
        bodyScroll.isFillViewport = false
        bodyScroll.isFocusable = false
        rowsContainer.orientation = LinearLayout.VERTICAL
        rowsContainer.layoutDirection = View.LAYOUT_DIRECTION_RTL
        rowsContainer.clipChildren = false
        rowsContainer.clipToPadding = false
        rowsContainer.setPadding(0, dp(1), 0, dp(4))
        bodyScroll.addView(rowsContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        normalContainer.addView(bodyScroll, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // Persistent footer: Dots + RTL Progress Bar flush at the very bottom (paddingBottom = 0dp)
        footerBox.orientation = LinearLayout.VERTICAL
        footerBox.layoutDirection = View.LAYOUT_DIRECTION_RTL
        footerBox.setPadding(0, dp(4), 0, 0)

        tabDotsRow.orientation = LinearLayout.HORIZONTAL
        tabDotsRow.gravity = Gravity.CENTER
        tabDotsRow.layoutDirection = View.LAYOUT_DIRECTION_RTL
        tabDotsRow.setPadding(0, 0, 0, dp(4))
        footerBox.addView(tabDotsRow, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        progressTrack.layoutDirection = View.LAYOUT_DIRECTION_RTL
        progressTrack.background = GradientDrawable().apply {
            setColor(Color.argb(48, 255, 255, 255))
            cornerRadius = dpF(999f)
        }
        progressTrack.clipToOutline = true

        // CRITICAL: Progress fill grows from RIGHT to LEFT matching CSS direction:rtl + transform-origin:right!
        progressFill.scaleX = 0f
        progressFill.addOnLayoutChangeListener { v, left, _, right, _, _, _, _, _ ->
            val w = (right - left).toFloat()
            if (w > 0f) v.pivotX = w
        }
        progressTrack.addView(progressFill, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        footerBox.addView(progressTrack, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(2.5f).coerceAtLeast(3)))
        normalContainer.addView(footerBox, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    private fun buildPhotoCardViews() {
        photoContainer.visibility = View.GONE
        photoContainer.layoutDirection = View.LAYOUT_DIRECTION_RTL

        photoImageView.scaleType = ImageView.ScaleType.CENTER_CROP
        photoImageView.setBackgroundColor(Color.argb(36, 0, 0, 0))
        photoContainer.addView(photoImageView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        photoPlaceholder.text = "لا توجد صور مضافة في بطاقة الصور\nأضف روابط الصور من الإعدادات ← البطاقة والتبويبات"
        photoPlaceholder.gravity = Gravity.CENTER
        photoPlaceholder.setTextColor(Color.argb(200, 226, 232, 240))
        photoPlaceholder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        photoPlaceholder.setPadding(dp(20), dp(20), dp(20), dp(20))
        photoPlaceholder.visibility = View.GONE
        photoContainer.addView(photoPlaceholder, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // Overlay footer matching .photo-card .card-footer in src/styles.css
        photoFooter.orientation = LinearLayout.VERTICAL
        photoFooter.layoutDirection = View.LAYOUT_DIRECTION_LTR
        photoFooter.gravity = Gravity.BOTTOM

        photoDotsRow.orientation = LinearLayout.HORIZONTAL
        photoDotsRow.gravity = Gravity.CENTER
        photoDotsRow.setPadding(0, 0, 0, dp(4))
        photoFooter.addView(photoDotsRow, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        photoProgressTrack.background = GradientDrawable().apply {
            setColor(Color.argb(90, 0, 0, 0))
            cornerRadius = dpF(999f)
        }
        photoProgressTrack.clipToOutline = true
        photoProgressFill.setBackgroundColor(Color.WHITE)
        photoProgressFill.pivotX = 0f
        photoProgressFill.scaleX = 0f
        photoProgressTrack.addView(photoProgressFill, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        photoFooter.addView(photoProgressTrack, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(3)))

        photoContainer.addView(photoFooter, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.BOTTOM
            leftMargin = dp(10)
            rightMargin = dp(10)
            bottomMargin = dp(8)
        })
    }

    /** Enforces strict top ceiling below TopBar / Weather so card never overlaps header chrome. */
    fun setMaxHeightPx(limitPx: Int) {
        val safeLimit = limitPx.coerceAtLeast(dp(120))
        if (maxHeightPx != safeLimit) {
            maxHeightPx = safeLimit
            if (!photoModeActive && width > 0 && heightAnimator?.isRunning != true) {
                pinExactNormalHeight(width)
            } else {
                requestLayout()
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!photoModeActive && w > 0 && w != oldw && heightAnimator?.isRunning != true) {
            post {
                if (!photoModeActive && isAttachedToWindow && width > 0 && heightAnimator?.isRunning != true) {
                    pinExactNormalHeight(width)
                }
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val targetMax = if (maxHeightPx > 0) maxHeightPx else MeasureSpec.getSize(heightMeasureSpec)
        val effHeightSpec = if (photoModeActive) {
            val baseFill = targetMax.coerceAtLeast(dp(180))
            val desiredH = (baseFill * photoCardSize).toInt()
            val photoH = desiredH.coerceIn(dp(180), baseFill)
            MeasureSpec.makeMeasureSpec(photoH, MeasureSpec.EXACTLY)
        } else {
            val hMode = MeasureSpec.getMode(heightMeasureSpec)
            val hSize = MeasureSpec.getSize(heightMeasureSpec)
            // Record ONLY AT_MOST parent bounds so our own pinned EXACTLY height from a shorter tab NEVER poisons effectiveCapPx()
            if (hMode == MeasureSpec.AT_MOST && hSize > dp(120)) {
                lastMeasuredParentCapPx = hSize
            }
            val effCap = effectiveCapPx()
            when (hMode) {
                MeasureSpec.EXACTLY -> {
                    val pinnedH = hSize.coerceIn(dp(60), effCap.coerceAtLeast(dp(60)))
                    MeasureSpec.makeMeasureSpec(pinnedH, MeasureSpec.EXACTLY)
                }
                MeasureSpec.AT_MOST -> {
                    MeasureSpec.makeMeasureSpec(minOf(effCap, hSize).coerceAtLeast(dp(60)), MeasureSpec.AT_MOST)
                }
                else -> {
                    MeasureSpec.makeMeasureSpec(effCap.coerceAtLeast(dp(60)), MeasureSpec.AT_MOST)
                }
            }
        }
        super.onMeasure(widthMeasureSpec, effHeightSpec)
    }

    private fun effectiveCapPx(): Int {
        return when {
            maxHeightPx > 0 -> maxHeightPx
            lastMeasuredParentCapPx > 0 -> lastMeasuredParentCapPx
            else -> (context.resources.displayMetrics.heightPixels * (if (isScreensaver) 0.66f else 0.56f))
                .toInt()
                .coerceAtLeast(dp(220))
        }
    }

    fun getCurrentTabKey(): String = activeTabs.getOrElse(activeTabIdx) { "prayer" }
    fun getActiveTabListCsv(): String = activeTabs.joinToString(",")
    fun isPhotoCardActive(): Boolean = photoModeActive

    /**
     * Unified rich adaptive color locked to Saturation >= 65% and Lightness 58%..70%
     * matching InfoBar & Ticker uniformly across all wallpaper colors (never fading to pale white).
     */
    private fun unifiedAdaptiveAccent(baseColor: Int = if (featuredMode) palette.accent else accentColor): Int {
        return SettingsStore.normalizeAdaptiveAccent(baseColor, minSat = 0.65f, minL = 0.58f, maxL = 0.70f)
    }

    /** Preserves rich saturation & locked lightness bounds across all wallpapers. */
    private fun highContrastAccent(baseColor: Int): Int = unifiedAdaptiveAccent(baseColor)

    private fun lowAlphaFactor(): Float {
        val effAlpha = if (cardNoBlur) 0f else cardAlpha
        return ((0.48f - effAlpha) / 0.48f).coerceIn(0f, 1f)
    }

    private fun effectiveCardBgColor(): Int {
        val effAlpha = if (cardNoBlur) 0f else cardAlpha
        val wpLuma = SettingsStore.estimateCardWallpaperLuma(context)
        val wpByte = (wpLuma * 255f).toInt().coerceIn(20, 245)
        val wpApprox = Color.rgb(wpByte, wpByte, wpByte)
        val panelBase = if (featuredMode) palette.panel else Color.rgb(6, 10, 18)
        val cover = (effAlpha + currentVeilAlpha * (1f - effAlpha)).coerceIn(0f, 1f)
        return NativeResourcePool.mixColor(wpApprox, panelBase, cover)
    }

    private fun applyContrastColor(color: Int, minContrast: Double = 4.5, preserveSaturation: Boolean = false): Int {
        if (preserveSaturation) {
            return unifiedAdaptiveAccent(color)
        }
        val f = lowAlphaFactor()
        if (f <= 0.05f) return color
        return SettingsStore.ensureContrastOnBg(color, effectiveCardBgColor(), minContrast)
    }

    /** Unified adaptive title color matching InfoBar & Ticker without washing out into white. */
    private fun crispHeaderTitleColor(baseColor: Int): Int = unifiedAdaptiveAccent(baseColor)

    fun setAccentColor(color: Int) {
        val nextPal = SettingsStore.resolveAdaptivePalette(context)
        if (accentColor != color || palette != nextPal) {
            accentColor = color
            palette = nextPal
            applyCardSurface()
            val vivid = unifiedAdaptiveAccent()
            titleView.setTextColor(vivid)
            applyTitleContrastShadow()
            applySubtitleStyling(vivid)
            applyDividerGradient()
            applyProgressGradient()
            renderDots()
            if (!photoModeActive) {
                renderNormalTab(animate = false)
            }
            invalidate()
        }
    }

    private fun richAdaptiveAccent(): Int = unifiedAdaptiveAccent()

    private fun featuredHeaderAccent(): Int = unifiedAdaptiveAccent(palette.accent)

    private fun applyTitleContrastShadow() {
        val f = lowAlphaFactor()
        val wpLuma = SettingsStore.estimateCardWallpaperLuma(context)
        if (f > 0.08f) {
            val baseA = if (wpLuma > 0.50f) 145f else 95f
            val a = (baseA * f).toInt().coerceIn(0, 160)
            titleView.setShadowLayer(dpF(0.95f), 0f, dpF(0.7f), Color.argb(a, 2, 5, 10))
        } else {
            titleView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        }
    }

    fun setFocusedVisual(focused: Boolean) {
        if (cardFocused != focused) {
            cardFocused = focused
            applyFocusTransform()
            applyCardSurface()
            applyDividerGradient()
            invalidate()
        }
    }

    /**
     * Immediately pauses both auto-rotation AND the bottom progress bar on OK / manual browse,
     * and only resumes when released with BACK.
     */
    fun setPausedForBrowse(paused: Boolean) {
        if (pausedForBrowse == paused) return
        pausedForBrowse = paused
        applyFocusTransform()
        applyCardSurface()
        applyDividerGradient()
        subtitleView.text = currentSubtitleText(getCurrentTabKey())
        applySubtitleStyling(unifiedAdaptiveAccent())
        syncProgressPlayback()
        invalidate()
    }

    fun setHostPaused(paused: Boolean) {
        isHostPaused = paused
        syncProgressPlayback()
    }

    fun updateData(newSnapshot: NativeDataEngine.LiveSnapshot) {
        snapshot = newSnapshot
        if (!photoModeActive) {
            renderNormalTab(animate = false)
        }
    }

    fun stepTab(delta: Int) {
        if (photoModeActive) {
            advancePhoto(delta)
            return
        }
        if (activeTabs.isEmpty()) return
        val size = activeTabs.size
        val prevTab = activeTabs[activeTabIdx.coerceIn(0, activeTabs.lastIndex)]
        activeTabIdx = ((activeTabIdx + delta) % size + size) % size
        val nextTab = activeTabs[activeTabIdx]
        if (nextTab == "sacred" || (prevTab == "sacred" && size == 1)) {
            sacredCycleIdx += if (delta < 0) -1 else 1
        }
        progressCurrentFraction = 0f
        progressFill.scaleX = 0f
        renderNormalTab(animate = true)
        restartOrFreezeProgress()
    }

    fun applySettings() {
        val sp = SettingsStore.prefs(context)

        // Shared card styling knobs (matches src/styles.css variables)
        cardGlow = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDGLOW, 0.25f).coerceIn(0f, 1.5f)
        cardLight = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDLIGHT, 0.35f).coerceIn(0f, 1.5f)
        cardFrameDp = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDFRAME, 1.0f).coerceIn(0f, 4f)
        cardNoBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDNOBLUR, false)
        cardFocusGlow = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDFOCUSGLOW, true)

        palette = SettingsStore.resolveAdaptivePalette(context)

        // Strictly isolated Home vs Screensaver card settings
        if (isScreensaver) {
            featuredMode = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SSCARDFEATUREDMODE, true)
            cardGlassMode = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SSCARDGLASSMODE, true)
            cardAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.50f).coerceIn(0f, 1f)
            cardScale = 1.0f
            photoCardSize = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_PHOTOCARDSIZESS, 1.0f).coerceIn(0.60f, 1.40f)
            fontScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERFONTSIZE, 1.0f).coerceIn(0.75f, 1.35f)
            rotateDurationMs = (SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 10).coerceIn(4, 120)) * 1000L
            autoRotateEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_AUTOROTATE, true)
            val ssTabsRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTABS, "")
            activeTabs = parseStringList(ssTabsRaw).ifEmpty { DEFAULT_TAB_ORDER }
            photoModeActive = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDMODESS, "off") == "replace"
        } else {
            featuredMode = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDFEATUREDMODE, true)
            cardGlassMode = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDGLASSMODE, true)
            cardAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDALPHA, 0.50f).coerceIn(0f, 1f)
            cardScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDSCALE, 1.0f).coerceIn(0.75f, 1.30f)
            photoCardSize = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_PHOTOCARDSIZE, 1.0f).coerceIn(0.60f, 1.40f)
            fontScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_FONTSCALE, 1.0f).coerceIn(0.75f, 1.35f)
            rotateDurationMs = (SettingsStore.getIntSafely(sp, SettingsStore.KEY_CARDROTATESECONDS, 10).coerceIn(4, 120)) * 1000L
            autoRotateEnabled = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_AUTOROTATE, true)
            val orderRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_TABORDER, "")
            val enabledRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_ENABLEDTABS, "")
            val order = parseStringList(orderRaw).ifEmpty { DEFAULT_TAB_ORDER }
            val enabled = parseStringList(enabledRaw).toSet()
            activeTabs = if (enabled.isNotEmpty()) {
                order.filter { it in enabled }.ifEmpty { listOf("prayer") }
            } else {
                order
            }
            photoModeActive = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDMODEHOME, "off") == "replace"
        }

        // Photo card settings
        photoIntervalSec = SettingsStore.getIntSafely(sp, SettingsStore.KEY_PHOTOCARDINTERVALSEC, 5).coerceIn(2, 60)
        photoFit = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDFIT, "cover").lowercase(Locale.US)
        photoTransition = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDTRANSITION, "fade").lowercase(Locale.US)
        photoShowDots = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_PHOTOCARDSHOWDOTS, true)
        photoShowProgress = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_PHOTOCARDSHOWPROGRESS, true)
        val rawImgs = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDIMAGES, "[]")
        photoImages = parseStringList(rawImgs).filter { it.startsWith("http", ignoreCase = true) }
        if (photoIndex >= photoImages.size) photoIndex = 0

        if (activeTabIdx >= activeTabs.size) activeTabIdx = 0

        val show = if (isScreensaver) true else SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_SHOWMAINCARD, true)
        visibility = if (show) View.VISIBLE else View.GONE

        // Scale inner card padding proportionally while keeping 0dp bottom padding so the progress bar hugs the bottom edge
        val pv = (dp(10) * cardScale).toInt().coerceIn(dp(7), dp(14))
        val ph = (dp(18) * cardScale).toInt().coerceIn(dp(12), dp(24))
        normalContainer.setPadding(ph, pv, ph, 0)

        photoImageView.scaleType = if (photoFit == "contain") {
            ImageView.ScaleType.FIT_CENTER
        } else {
            ImageView.ScaleType.CENTER_CROP
        }

        applyFocusTransform()
        applyCardSurface()
        applyDividerGradient()
        applyProgressGradient()
        renderCurrentMode(animate = false)
        syncProgressPlayback()
        requestLayout()
        invalidate()
    }

    private fun applyFocusTransform() {
        val wantScale = when {
            !cardFocusGlow -> 1.0f
            pausedForBrowse -> 1.014f
            cardFocused -> 1.008f
            else -> 1.0f
        }
        val wantTy = when {
            !cardFocusGlow -> 0f
            pausedForBrowse -> -dpF(2f)
            cardFocused -> -dpF(1f)
            else -> 0f
        }
        if (scaleX != wantScale || scaleY != wantScale || translationY != wantTy) {
            animate().scaleX(wantScale).scaleY(wantScale).translationY(wantTy).setDuration(120L).start()
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        // Draw adaptive soft outer glow halo behind cardShell matching CSS box-shadow
        val l = cardShell.left.toFloat()
        val t = cardShell.top.toFloat()
        val r = cardShell.right.toFloat()
        val b = cardShell.bottom.toFloat()
        if (r - l > 4f && b - t > 4f) {
            val radius = dpF(12f)
            val baseGlowAlpha = (0.16f + cardGlow * 0.14f).coerceIn(0f, 0.55f)
            val focusMult = when {
                !cardFocusGlow -> if (pausedForBrowse) 1.15f else 0.75f
                pausedForBrowse -> 2.15f
                cardFocused -> 1.55f
                else -> 1.0f
            }
            val effGlowAlpha = (baseGlowAlpha * focusMult).coerceIn(0f, 0.62f)
            val spreadPx = dpF((8f + cardGlow * 8f) * if (pausedForBrowse && cardFocusGlow) 1.35f else if (cardFocused && cardFocusGlow) 1.15f else 0.9f)
            if (effGlowAlpha > 0.01f && spreadPx > 1f) {
                glowPaint.style = Paint.Style.STROKE
                val layers = 3
                for (i in layers downTo 1) {
                    val frac = i.toFloat() / layers.toFloat()
                    val strokeW = spreadPx * frac
                    val a = ((effGlowAlpha * (1f - frac * 0.62f)) * 255f).toInt().coerceIn(0, 140)
                    glowPaint.strokeWidth = strokeW
                    glowPaint.color = Color.argb(a, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                    glowRect.set(l - strokeW * 0.22f, t - strokeW * 0.22f, r + strokeW * 0.22f, b + strokeW * 0.22f)
                    canvas.drawRoundRect(glowRect, radius + strokeW * 0.18f, radius + strokeW * 0.18f, glowPaint)
                }
            }
        }
        super.dispatchDraw(canvas)
    }

    private fun applyCardSurface() {
        val radiusPx = dpF(12f)
        val isZeroAlpha = cardNoBlur || cardAlpha <= 0.005f
        val isFullAlpha = !cardNoBlur && cardAlpha >= 0.995f

        val activeAccent = if (featuredMode) richAdaptiveAccent() else accentColor
        val panelBase = if (featuredMode) palette.panel else Color.rgb(6, 10, 18)

        // Uniform Contrast Veil: WCAG-aware uniform protective scrim across 100% of cardShell at low/0% alpha
        val lowF = lowAlphaFactor()
        if (lowF > 0.01f && !photoModeActive) {
            val wpLuma = SettingsStore.estimateCardWallpaperLuma(context)
            val veilA = ((0.22f + wpLuma * 0.22f) * lowF).coerceIn(0.06f, 0.44f)
            currentVeilAlpha = veilA
            readabilityScrimView.visibility = View.VISIBLE
            readabilityScrimView.alpha = 1.0f
            val pr = Color.red(panelBase); val pg = Color.green(panelBase); val pb = Color.blue(panelBase)
            readabilityScrimView.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(((veilA * 1.04f).coerceAtMost(0.46f) * 255f).toInt(), pr, pg, pb),
                    Color.argb(((veilA * 0.98f) * 255f).toInt(), pr, pg, pb),
                    Color.argb(((veilA * 1.02f).coerceAtMost(0.45f) * 255f).toInt(), pr, pg, pb)
                )
            ).apply {
                cornerRadius = radiusPx
            }
        } else {
            currentVeilAlpha = 0f
            readabilityScrimView.visibility = View.GONE
        }

        val topFill: Int
        val botFill: Int
        when {
            photoModeActive -> {
                topFill = Color.rgb(12, 16, 26)
                botFill = Color.rgb(10, 14, 24)
            }
            isZeroAlpha -> {
                // LITERAL 0% opacity: hide background fill; text protected by readability scrim
                topFill = Color.TRANSPARENT
                botFill = Color.TRANSPARENT
            }
            featuredMode && cardGlassMode -> {
                // Featured Mode (SaudiTV Adaptive Panel + rich adaptive tint matching InfoBar/Ticker)
                val baseDark = NativeResourcePool.mixColor(palette.panel, activeAccent, 0.06f)
                val topTint = NativeResourcePool.mixColor(palette.panel, activeAccent, 0.16f)
                val lit = if (cardLight > 0.01f) {
                    NativeResourcePool.mixColor(topTint, Color.WHITE, (cardLight * 0.12f).coerceIn(0f, 0.22f))
                } else topTint
                val fillA = (cardAlpha * 255f).toInt().coerceIn(0, 255)
                topFill = Color.argb(fillA, Color.red(lit), Color.green(lit), Color.blue(lit))
                botFill = Color.argb(fillA, Color.red(baseDark), Color.green(baseDark), Color.blue(baseDark))
            }
            featuredMode && !cardGlassMode -> {
                // Featured Mode Dark / Solid Adaptive Panel
                val baseDark = NativeResourcePool.mixColor(palette.panel, activeAccent, 0.05f)
                val topTint = NativeResourcePool.mixColor(palette.panel, activeAccent, 0.12f)
                val lit = if (cardLight > 0.01f) {
                    NativeResourcePool.mixColor(topTint, Color.WHITE, (cardLight * 0.09f).coerceIn(0f, 0.16f))
                } else topTint
                val fillA = (cardAlpha * 255f).toInt().coerceIn(0, 255)
                topFill = Color.argb(fillA, Color.red(lit), Color.green(lit), Color.blue(lit))
                botFill = Color.argb(fillA, Color.red(baseDark), Color.green(baseDark), Color.blue(baseDark))
            }
            cardGlassMode -> {
                // Classic Frosted Glass Mode: crystalline glass gradient with subtle accent infusion
                val baseDark = NativeResourcePool.mixColor(Color.rgb(15, 21, 35), accentColor, 0.12f)
                val lit = if (cardLight > 0.01f) {
                    NativeResourcePool.mixColor(baseDark, Color.WHITE, (cardLight * 0.24f).coerceIn(0f, 0.36f))
                } else baseDark
                val fillA = (cardAlpha * 255f).toInt().coerceIn(0, 255)
                topFill = Color.argb(fillA, Color.red(lit), Color.green(lit), Color.blue(lit))
                botFill = Color.argb(fillA, Color.red(baseDark), Color.green(baseDark), Color.blue(baseDark))
            }
            else -> {
                // Classic Normal / Dark Mode: sleek deep slate translucent appearance
                val baseDark = Color.rgb(10, 14, 22)
                val lit = if (cardLight > 0.01f) {
                    NativeResourcePool.mixColor(baseDark, Color.WHITE, (cardLight * 0.18f).coerceIn(0f, 0.30f))
                } else baseDark
                val fillA = (cardAlpha * 255f).toInt().coerceIn(0, 255)
                topFill = Color.argb(fillA, Color.red(lit), Color.green(lit), Color.blue(lit))
                botFill = Color.argb(fillA, Color.red(baseDark), Color.green(baseDark), Color.blue(baseDark))
            }
        }
        // Strictly lock view & content hierarchy alpha at 1.0f so 0% bg NEVER fades text or dividers!
        alpha = 1.0f
        cardShell.alpha = 1.0f
        normalContainer.alpha = 1.0f
        headerBox.alpha = 1.0f
        titleView.alpha = 1.0f
        subtitleView.alpha = 1.0f
        headerDivider.alpha = 1.0f
        rowsContainer.alpha = 1.0f

        val strokeDp = when {
            pausedForBrowse -> (cardFrameDp + 0.9f).coerceAtLeast(1.8f)
            cardFocused && cardFocusGlow -> (cardFrameDp + 0.6f).coerceAtLeast(1.6f)
            else -> cardFrameDp
        }
        // Adaptive glowing focus border (calmer harmony in Featured Mode)
        val strokeAlpha = when {
            pausedForBrowse -> 0.96f
            cardFocused && cardFocusGlow -> 0.88f
            featuredMode && isZeroAlpha -> 0.62f
            featuredMode && cardGlassMode -> if (isScreensaver) 0.54f else 0.46f
            featuredMode -> if (isScreensaver) 0.46f else 0.38f
            isZeroAlpha -> 0.68f
            cardGlassMode -> if (isScreensaver) 0.62f else 0.48f
            else -> if (isScreensaver) 0.52f else 0.40f
        }
        val strokeColor = if (strokeDp > 0.01f) {
            NativeResourcePool.withAlpha(activeAccent, strokeAlpha)
        } else {
            Color.TRANSPARENT
        }

        val gd = NativeResourcePool.applyGlassBackground(
            existing = lastBgDrawable,
            fillTop = topFill,
            fillBottom = botFill,
            cornerRadiusPx = radiusPx,
            strokeWidthPx = if (strokeDp > 0.01f) dp(strokeDp).coerceAtLeast(1) else 0,
            strokeColor = strokeColor,
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
        )
        lastBgDrawable = gd
        cardShell.background = gd

        // Inner Lighting Layer: Active in BOTH Glass Mode and Normal Mode!
        // Driven visibly by KEY_CARDLIGHT, KEY_CARDGLOW, and KEY_CARDFOCUSGLOW
        val hasLighting = !photoModeActive && (cardLight > 0.02f || (cardFocusGlow && (cardFocused || pausedForBrowse)))
        if (!hasLighting) {
            glassSpecularView.visibility = View.GONE
        } else {
            glassSpecularView.visibility = View.VISIBLE
            glassSpecularView.alpha = 1.0f
            val isActiveHover = cardFocusGlow && (cardFocused || pausedForBrowse)
            val focusBoost = when {
                pausedForBrowse && cardFocusGlow -> 1.55f
                cardFocused && cardFocusGlow -> 1.32f
                else -> 1.0f
            }
            val lightStrength = if (isZeroAlpha) (cardLight * 0.42f) else cardLight
            val ar = Color.red(activeAccent)
            val ag = Color.green(activeAccent)
            val ab = Color.blue(activeAccent)

            if (cardGlassMode) {
                // Frosted Glass Mode: Full specular reflection + corner radial glow + inner luminous rim
                val topSheenA = (lightStrength * 58f * focusBoost).toInt().coerceIn(0, 128)
                val midSheenA = (lightStrength * 20f * focusBoost).toInt().coerceIn(0, 56)
                val cornerGlowA = ((lightStrength * 44f + cardGlow * 28f) * focusBoost).toInt().coerceIn(0, 130)
                val innerRimA = ((lightStrength * 48f + cardGlow * 32f) * focusBoost).toInt().coerceIn(0, 185)

                val topSheen = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(
                        Color.argb(topSheenA, 255, 255, 255),
                        Color.argb(midSheenA, ar, ag, ab),
                        Color.TRANSPARENT
                    )
                ).apply { cornerRadius = radiusPx }

                val cornerGlow = GradientDrawable().apply {
                    gradientType = GradientDrawable.RADIAL_GRADIENT
                    gradientRadius = dpF(360f)
                    setGradientCenter(0.82f, 0.08f)
                    colors = intArrayOf(
                        Color.argb(cornerGlowA, if (isActiveHover) ar else 255, if (isActiveHover) ag else 255, if (isActiveHover) ab else 255),
                        Color.argb((cornerGlowA * 0.35f).toInt(), ar, ag, ab),
                        Color.TRANSPARENT
                    )
                    cornerRadius = radiusPx
                }

                val innerRim = GradientDrawable().apply {
                    setColor(Color.TRANSPARENT)
                    cornerRadius = radiusPx
                    setStroke(
                        dp(if (isActiveHover) 1.5f else 1.0f).coerceAtLeast(1),
                        if (isActiveHover) Color.argb(innerRimA, ar, ag, ab) else Color.argb(innerRimA, 255, 255, 255)
                    )
                }
                glassSpecularView.background = LayerDrawable(arrayOf(topSheen, cornerGlow, innerRim))
            } else {
                // Normal / Dark Mode: Ambient interior lighting tinted with accentColor + hover illumination
                val topAmbientA = (lightStrength * 46f * focusBoost).toInt().coerceIn(0, 105)
                val midAmbientA = (lightStrength * 16f * focusBoost).toInt().coerceIn(0, 42)
                val rimStrokeA = ((lightStrength * 36f + cardGlow * 28f) * focusBoost).toInt().coerceIn(0, 145)

                val topAmbient = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(
                        Color.argb(topAmbientA, ar, ag, ab),
                        Color.argb(midAmbientA, ar, ag, ab),
                        Color.TRANSPARENT
                    )
                ).apply { cornerRadius = radiusPx }

                val ambientRim = GradientDrawable().apply {
                    setColor(Color.TRANSPARENT)
                    cornerRadius = radiusPx
                    setStroke(
                        dp(if (isActiveHover) 1.5f else 1.0f).coerceAtLeast(1),
                        Color.argb(rimStrokeA, ar, ag, ab)
                    )
                }
                glassSpecularView.background = LayerDrawable(arrayOf(topAmbient, ambientRim))
            }
        }
    }

    private fun applyDividerGradient() {
        val lowF = lowAlphaFactor()
        val activeAccent = if (featuredMode) richAdaptiveAccent() else accentColor
        val strongA = when {
            pausedForBrowse || cardFocused -> 255
            lowF > 0.08f -> (215f + 40f * lowF).toInt().coerceIn(215, 255)
            featuredMode -> 225
            else -> 217
        }
        val midA = when {
            pausedForBrowse || cardFocused -> 165
            lowF > 0.08f -> (108f + 56f * lowF).toInt().coerceIn(108, 175)
            featuredMode -> 112
            else -> 97
        }

        if (featuredMode) {
            // Inline Micro Header: hairline sits on the same horizontal row between title and hint, saving vertical space
            headerDivider.visibility = View.GONE
            inlineHeaderDivider.visibility = View.VISIBLE
            (titleView.layoutParams as? LinearLayout.LayoutParams)?.let { tlp ->
                if (tlp.width != LinearLayout.LayoutParams.WRAP_CONTENT || tlp.weight != 0f) {
                    tlp.width = LinearLayout.LayoutParams.WRAP_CONTENT
                    tlp.weight = 0f
                    titleView.layoutParams = tlp
                }
            }
            titleView.maxWidth = (dp(230) * cardScale).toInt().coerceAtLeast(dp(150))
            (headerBox.layoutParams as? MarginLayoutParams)?.let { hlp ->
                val wantBot = dp(4)
                if (hlp.bottomMargin != wantBot) {
                    hlp.bottomMargin = wantBot
                    headerBox.layoutParams = hlp
                }
            }
            val needContrastHalo = lowF > 0.08f
            (inlineHeaderDivider.layoutParams as? LinearLayout.LayoutParams)?.let { ilp ->
                val h = if (needContrastHalo) dp(2).coerceAtLeast(2) else dp(1).coerceAtLeast(1)
                if (ilp.height != h) {
                    ilp.height = h
                    inlineHeaderDivider.layoutParams = ilp
                }
            }
            val inlineCol = if (lowF > 0.1f) {
                NativeResourcePool.mixColor(activeAccent, Color.WHITE, 0.22f * lowF)
            } else activeAccent
            val inlineGd = (lastInlineDividerDrawable ?: GradientDrawable()).apply {
                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                colors = intArrayOf(
                    Color.argb(strongA, Color.red(inlineCol), Color.green(inlineCol), Color.blue(inlineCol)),
                    Color.argb(midA, Color.red(inlineCol), Color.green(inlineCol), Color.blue(inlineCol)),
                    Color.TRANSPARENT
                )
                cornerRadius = dpF(999f)
            }
            lastInlineDividerDrawable = inlineGd
            if (needContrastHalo) {
                val shadowA = (115f * lowF).toInt().coerceIn(0, 125)
                val shadowGd = GradientDrawable(
                    GradientDrawable.Orientation.RIGHT_LEFT,
                    intArrayOf(
                        Color.argb(shadowA, 2, 5, 10),
                        Color.argb((shadowA * 0.55f).toInt(), 2, 5, 10),
                        Color.TRANSPARENT
                    )
                ).apply { cornerRadius = dpF(999f) }
                val ld = LayerDrawable(arrayOf(shadowGd, inlineGd))
                ld.setLayerInset(0, 0, dp(1).coerceAtLeast(1), 0, 0)
                ld.setLayerInset(1, 0, 0, 0, dp(1).coerceAtLeast(1))
                inlineHeaderDivider.background = ld
            } else {
                inlineHeaderDivider.background = inlineGd
            }
        } else {
            // Classic Header: title spans full width and 2dp gradient bar sits underneath
            inlineHeaderDivider.visibility = View.GONE
            headerDivider.visibility = View.VISIBLE
            (titleView.layoutParams as? LinearLayout.LayoutParams)?.let { tlp ->
                if (tlp.width != 0 || tlp.weight != 1f) {
                    tlp.width = 0
                    tlp.weight = 1f
                    titleView.layoutParams = tlp
                }
            }
            titleView.maxWidth = Int.MAX_VALUE
            (headerBox.layoutParams as? MarginLayoutParams)?.let { hlp ->
                if (hlp.bottomMargin != 0) {
                    hlp.bottomMargin = 0
                    headerBox.layoutParams = hlp
                }
            }
            (headerDivider.layoutParams as? MarginLayoutParams)?.let { lp ->
                val targetH = dp(2)
                val targetTop = dp(6)
                val targetBot = dp(4)
                if (lp.height != targetH || lp.topMargin != targetTop || lp.bottomMargin != targetBot) {
                    lp.height = targetH
                    lp.topMargin = targetTop
                    lp.bottomMargin = targetBot
                    headerDivider.layoutParams = lp
                }
            }
            val whiteA = if (pausedForBrowse || cardFocused) 72 else 46
            val gd = (lastDividerDrawable ?: GradientDrawable()).apply {
                orientation = GradientDrawable.Orientation.RIGHT_LEFT
                colors = intArrayOf(
                    Color.argb(strongA, Color.red(activeAccent), Color.green(activeAccent), Color.blue(activeAccent)),
                    Color.argb(midA, Color.red(activeAccent), Color.green(activeAccent), Color.blue(activeAccent)),
                    Color.argb(whiteA, 255, 255, 255),
                    Color.TRANSPARENT
                )
                cornerRadius = dpF(999f)
            }
            lastDividerDrawable = gd
            headerDivider.background = gd
        }
    }

    private fun applyProgressGradient() {
        val activeAccent = if (featuredMode) richAdaptiveAccent() else accentColor
        val gd = (lastProgressDrawable ?: GradientDrawable()).apply {
            orientation = GradientDrawable.Orientation.RIGHT_LEFT
            colors = intArrayOf(
                NativeResourcePool.withAlpha(activeAccent, 0.55f),
                activeAccent
            )
            cornerRadius = dpF(999f)
        }
        lastProgressDrawable = gd
        progressFill.background = gd
    }

    private fun renderCurrentMode(animate: Boolean) {
        if (photoModeActive) {
            normalContainer.visibility = View.GONE
            photoContainer.visibility = View.VISIBLE
            (cardShell.layoutParams as? LayoutParams)?.height = LayoutParams.MATCH_PARENT
            renderPhotoCard(animate = animate)
        } else {
            photoContainer.visibility = View.GONE
            normalContainer.visibility = View.VISIBLE
            renderNormalTab(animate = animate)
        }
    }

    private fun renderPhotoCard(animate: Boolean) {
        photoFooter.visibility = if (photoShowDots || photoShowProgress) View.VISIBLE else View.GONE
        photoDotsRow.visibility = if (photoShowDots && photoImages.size > 1) View.VISIBLE else View.GONE
        photoProgressTrack.visibility = if (photoShowProgress && photoImages.size > 1) View.VISIBLE else View.GONE

        if (photoImages.isEmpty()) {
            photoImageView.visibility = View.GONE
            photoPlaceholder.visibility = View.VISIBLE
            photoDotsRow.removeAllViews()
            return
        }
        photoImageView.visibility = View.VISIBLE
        photoPlaceholder.visibility = View.GONE

        // Update dots
        photoDotsRow.removeAllViews()
        for (i in photoImages.indices) {
            val active = i == photoIndex
            val dot = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (active) Color.WHITE else Color.argb(185, 255, 255, 255))
                }
            }
            photoDotsRow.addView(dot, LinearLayout.LayoutParams(dp(if (active) 7 else 5), dp(if (active) 7 else 5)).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            })
        }

        val url = photoImages[photoIndex.coerceIn(0, photoImages.lastIndex)]
        loadPhotoIntoView(url, animate = animate)

        // Preload next photo in background to avoid flash on transition
        if (photoImages.size > 1) {
            val nextUrl = photoImages[(photoIndex + 1) % photoImages.size]
            preloadPhotoUrl(nextUrl)
        }
    }

    private fun loadPhotoIntoView(url: String, animate: Boolean) {
        val cached = photoCache.get(url)
        if (cached != null && !cached.isRecycled) {
            applyPhotoBitmap(cached, url, animate)
            return
        }
        val reqToken = ++photoChangeToken
        photoExecutor.execute {
            val bmp = fetchRemoteBitmap(url)
            if (bmp != null) {
                photoCache.put(url, bmp)
                mainHandler.post {
                    if (reqToken == photoChangeToken && photoModeActive) {
                        applyPhotoBitmap(bmp, url, animate)
                    }
                }
            }
        }
    }

    private fun applyPhotoBitmap(bmp: Bitmap, url: String, animate: Boolean) {
        val changed = url != lastLoadedPhotoUrl
        lastLoadedPhotoUrl = url
        if (!animate || !changed || photoTransition == "none") {
            photoImageView.alpha = 1f
            photoImageView.translationX = 0f
            photoImageView.scaleX = 1f
            photoImageView.scaleY = 1f
            photoImageView.setImageBitmap(bmp)
            return
        }
        photoImageView.setImageBitmap(bmp)
        when (photoTransition) {
            "slide" -> {
                photoImageView.alpha = 0f
                photoImageView.translationX = dpF(24f)
                photoImageView.scaleX = 1f
                photoImageView.scaleY = 1f
                photoImageView.animate().alpha(1f).translationX(0f).setDuration(240L).setInterpolator(DecelerateInterpolator()).start()
            }
            "zoom" -> {
                photoImageView.alpha = 0f
                photoImageView.translationX = 0f
                photoImageView.scaleX = 1.06f
                photoImageView.scaleY = 1.06f
                photoImageView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260L).setInterpolator(DecelerateInterpolator()).start()
            }
            else -> { // fade
                photoImageView.alpha = 0f
                photoImageView.translationX = 0f
                photoImageView.scaleX = 1f
                photoImageView.scaleY = 1f
                photoImageView.animate().alpha(1f).setDuration(240L).start()
            }
        }
    }

    private fun advancePhoto(delta: Int) {
        if (photoImages.isEmpty()) return
        val n = photoImages.size
        photoIndex = ((photoIndex + delta) % n + n) % n
        renderPhotoCard(animate = true)
        restartOrFreezeProgress()
    }

    private fun canAutoRotateNormal(): Boolean =
        visibility == View.VISIBLE && !photoModeActive && !isHostPaused && !pausedForBrowse && autoRotateEnabled &&
            (activeTabs.size > 1 || activeTabs.firstOrNull() == "sacred")

    private fun canAutoRotatePhoto(): Boolean =
        visibility == View.VISIBLE && photoModeActive && !isHostPaused && !pausedForBrowse && photoImages.size > 1

    private fun ensureProgressAnim(): ValueAnimator {
        progressAnim?.let { return it }
        return ValueAnimator.ofFloat(0f, 1f).apply {
            interpolator = LinearInterpolator()
            duration = rotateDurationMs
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                progressCurrentFraction = f
                if (progressFill.width > 0) progressFill.pivotX = progressFill.width.toFloat()
                progressFill.scaleX = f
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationStart(animation: Animator) { cancelled = false }
                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled && canAutoRotateNormal()) {
                        stepTab(1)
                    }
                }
            })
        }.also { progressAnim = it }
    }

    private fun ensurePhotoAnim(): ValueAnimator {
        photoAnim?.let { return it }
        return ValueAnimator.ofFloat(0f, 1f).apply {
            interpolator = LinearInterpolator()
            duration = photoIntervalSec * 1000L
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                photoProgressFill.pivotX = 0f
                photoProgressFill.scaleX = f
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationStart(animation: Animator) { cancelled = false }
                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled && canAutoRotatePhoto()) {
                        advancePhoto(1)
                    }
                }
            })
        }.also { photoAnim = it }
    }

    private fun syncProgressPlayback() {
        if (photoModeActive) {
            progressAnim?.cancel()
            val pa = ensurePhotoAnim()
            if (canAutoRotatePhoto()) {
                val dur = photoIntervalSec * 1000L
                if (pa.duration != dur) pa.duration = dur
                if (!pa.isRunning) {
                    pa.currentPlayTime = 0L
                    pa.start()
                }
            } else {
                if (pa.isRunning) pa.cancel()
            }
        } else {
            photoAnim?.cancel()
            val anim = ensureProgressAnim()
            if (canAutoRotateNormal()) {
                if (anim.duration != rotateDurationMs) anim.duration = rotateDurationMs
                if (!anim.isRunning) {
                    anim.currentPlayTime = (progressCurrentFraction.coerceIn(0f, 0.99f) * rotateDurationMs).toLong()
                    anim.start()
                }
            } else {
                // Freeze IMMEDIATELY at exact position on OK / manual browse
                if (anim.isRunning) {
                    anim.cancel()
                    if (progressFill.width > 0) progressFill.pivotX = progressFill.width.toFloat()
                    progressFill.scaleX = progressCurrentFraction
                }
            }
        }
    }

    private fun restartOrFreezeProgress() {
        if (photoModeActive) {
            val pa = ensurePhotoAnim()
            if (pa.isRunning) pa.cancel()
            photoProgressFill.scaleX = 0f
            if (canAutoRotatePhoto()) {
                pa.duration = photoIntervalSec * 1000L
                pa.currentPlayTime = 0L
                pa.start()
            }
        } else {
            val anim = ensureProgressAnim()
            if (anim.isRunning) anim.cancel()
            progressCurrentFraction = 0f
            progressFill.scaleX = 0f
            if (canAutoRotateNormal()) {
                anim.duration = rotateDurationMs
                anim.currentPlayTime = 0L
                anim.start()
            }
        }
    }

    private fun renderDots() {
        tabDotsRow.removeAllViews()
        val count = activeTabs.size.coerceAtMost(15)
        tabDotsRow.visibility = if (count > 1) View.VISIBLE else View.GONE
        progressTrack.visibility = View.VISIBLE
        if (count <= 1) return
        val activeCol = unifiedAdaptiveAccent()
        val lowF = lowAlphaFactor()
        val inactiveBase = if (featuredMode) {
            NativeResourcePool.mixColor(palette.sub, Color.WHITE, 0.70f * lowF)
        } else {
            Color.rgb(200, 210, 224)
        }
        val inactiveCol = NativeResourcePool.withAlpha(inactiveBase, if (lowF > 0.2f) 0.72f else 0.55f)
        for (i in 0 until count) {
            val active = i == activeTabIdx
            val dot = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (active) activeCol else inactiveCol)
                }
            }
            tabDotsRow.addView(dot, LinearLayout.LayoutParams(dp(if (active) 7 else 5), dp(if (active) 7 else 5)).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            })
        }
    }

    private fun applySubtitleStyling(vividAccent: Int) {
        val lowF = lowAlphaFactor()
        if (lowF > 0.05f) {
            subtitleView.setShadowLayer(dpF(1.0f), 0f, dpF(0.75f), Color.argb((200f * lowF).toInt().coerceIn(0, 210), 2, 5, 10))
        } else {
            subtitleView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        }
        subtitleView.alpha = 1.0f
        subtitleView.background = null
        subtitleView.setPadding(0, 0, 0, 0)
        val rawSub = if (featuredMode) {
            NativeResourcePool.mixColor(palette.sub, Color.WHITE, 0.78f * lowF)
        } else {
            Color.rgb(226, 232, 240)
        }
        val idleSub = applyContrastColor(rawSub, 4.5)
        subtitleView.setTextColor(if (pausedForBrowse) unifiedAdaptiveAccent(vividAccent) else idleSub)
    }

    private fun currentSubtitleText(tab: String): String {
        if (pausedForBrowse) return "وضع التصفح · ◀ ▶ للتبديل · OK للتفاصيل"
        val sp = SettingsStore.prefs(context)
        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val city = try { JSONObject(locRaw).optString("cityName", "أريحا") } catch (_: Throwable) { "أريحا" }
        return if (isScreensaver) {
            "$city · ${tabSubtitleHint(tab)}"
        } else {
            "$city · اضغط OK للتفاصيل"
        }
    }

    private fun tabSubtitleHint(key: String): String = when (key) {
        "prayer" -> "مواقيت اليوم"
        "imsakiyyah" -> "إمساكية الشهر الفضيل"
        "weather" -> "توقعات الطقس"
        "standings" -> "جدول الترتيب"
        "matches" -> "نتائج ومواعيد"
        "sacred" -> {
            val list = snapshot?.sacred
            if (!list.isNullOrEmpty()) {
                val n = list.size
                val cur = list[((sacredCycleIdx % n) + n) % n]
                if (cur.kind.equals("quran", ignoreCase = true)) "آية قرآنية" else "حديث شريف"
            } else {
                "آية وحديث"
            }
        }
        "notes" -> "المهام الشخصية"
        "birthdays" -> "أعياد الميلاد والوفاة"
        "islamicEvents" -> "التقويم الهجري"
        "nationalEvents" -> "المناسبات الوطنية"
        "globalEvents" -> "المناسبات العالمية"
        else -> "أحدث العناوين"
    }

    private fun stopWeatherIconAnimations() {
        for (a in weatherIconAnimators) {
            try { a.cancel() } catch (_: Throwable) { }
        }
        weatherIconAnimators.clear()
    }

    private fun animateWeatherGlyph(iconView: View, iconKey: String, condText: String) {
        val sp = SettingsStore.prefs(context)
        val screenMotionOn = if (isScreensaver) {
            SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONSS, true)
        } else {
            SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_ICONMOTIONCARD, true)
        }
        val mode = SettingsStore.getStringSafely(sp, SettingsStore.KEY_WEATHERICONMOTION, "default")
        if (!screenMotionOn || mode == "static" || mode == "off") return

        val anim: Animator = when (mode) {
            "pulse" -> AnimatorSet().apply {
                playTogether(
                    ObjectAnimator.ofFloat(iconView, "scaleX", 0.94f, 1.12f).apply {
                        duration = 980L; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; interpolator = AccelerateDecelerateInterpolator()
                    },
                    ObjectAnimator.ofFloat(iconView, "scaleY", 0.94f, 1.12f).apply {
                        duration = 980L; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; interpolator = AccelerateDecelerateInterpolator()
                    }
                )
            }
            "float" -> ObjectAnimator.ofFloat(iconView, "translationY", dpF(1.5f), -dpF(2.5f)).apply {
                duration = 1750L; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; interpolator = AccelerateDecelerateInterpolator()
            }
            else -> {
                val ik = iconKey.lowercase(Locale.US)
                val ct = condText.lowercase(Locale.US)
                when {
                    (ik.contains("sun") && !ik.contains("partly")) || ct.contains("صافي") || ct.contains("صاف") ->
                        ObjectAnimator.ofFloat(iconView, "rotation", 0f, 360f).apply {
                            duration = 9500L; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.RESTART; interpolator = LinearInterpolator()
                        }
                    ik.contains("rain") || ik.contains("storm") || ct.contains("مطر") || ct.contains("عاصف") ->
                        ObjectAnimator.ofFloat(iconView, "translationY", -dpF(1.2f), dpF(2.2f)).apply {
                            duration = 920L; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; interpolator = AccelerateDecelerateInterpolator()
                        }
                    else -> ObjectAnimator.ofFloat(iconView, "translationY", 0f, -dpF(2.2f)).apply {
                        duration = 2100L; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; interpolator = AccelerateDecelerateInterpolator()
                    }
                }
            }
        }
        weatherIconAnimators.add(anim)
        anim.start()
    }

    private fun applyRowScale(scale: Float) {
        val minTextPx = 8.6f * context.resources.displayMetrics.scaledDensity
        val minPadV = dp(2)
        val minIconPx = dp(13)
        for (i in 0 until rowsContainer.childCount) {
            val row = rowsContainer.getChildAt(i) as? LinearLayout ?: continue
            val basePadV = (row.tag as? Int) ?: row.paddingTop
            val padV = (basePadV * scale).toInt().coerceAtLeast(minPadV)
            row.setPadding(row.paddingLeft, padV, row.paddingRight, padV)
            for (c in 0 until row.childCount) {
                val child = row.getChildAt(c)
                if (child is TextView) {
                    val basePx = (child.tag as? Float) ?: child.textSize
                    val targetPx = (basePx * scale).coerceAtLeast(minTextPx)
                    if (kotlin.math.abs(child.textSize - targetPx) > 0.25f) {
                        child.setTextSize(TypedValue.COMPLEX_UNIT_PX, targetPx)
                    }
                    val isSacredRow = getCurrentTabKey() == "sacred"
                    val baseLs = if (isSacredRow) 2.8f else if (scale < 0.85f) 1.0f else 1.5f
                    child.setLineSpacing(dpF(baseLs * scale), 1.0f)
                } else if (child is WeatherGlyphView) {
                    val baseIcon = (child.tag as? Int) ?: child.layoutParams.width
                    val sz = (baseIcon * scale).toInt().coerceAtLeast(minIconPx)
                    (child.layoutParams as? LinearLayout.LayoutParams)?.let { wlp ->
                        if (wlp.width != sz || wlp.height != sz) {
                            wlp.width = sz
                            wlp.height = sz
                            wlp.marginEnd = dp(8f * scale).coerceAtLeast(dp(5))
                            child.layoutParams = wlp
                        }
                    }
                }
            }
        }
    }

    private fun computeExactNormalHeight(widthPx: Int): Int {
        val cap = effectiveCapPx()
        val innerW = (widthPx - paddingLeft - paddingRight - normalContainer.paddingLeft - normalContainer.paddingRight).coerceAtLeast(dp(120))
        val wExact = MeasureSpec.makeMeasureSpec(innerW, MeasureSpec.EXACTLY)
        val hUnsp = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)

        headerBox.measure(wExact, hUnsp)
        footerBox.measure(wExact, hUnsp)

        val headerLp = headerBox.layoutParams as? MarginLayoutParams
        val headerBot = headerLp?.bottomMargin ?: 0
        val divH = if (headerDivider.visibility == View.GONE) {
            0
        } else {
            val divLp = headerDivider.layoutParams as? MarginLayoutParams
            val rawDivH = divLp?.height?.takeIf { it > 0 } ?: dp(2)
            rawDivH + (divLp?.topMargin ?: dp(6)) + (divLp?.bottomMargin ?: dp(4))
        }
        val nonBodyH = normalContainer.paddingTop + normalContainer.paddingBottom +
            headerBox.measuredHeight + headerBot + divH + footerBox.measuredHeight

        // Auto-fit rows progressively inside effective card height cap so the last row/line never clips across any of the 15 tabs
        val fitScales = floatArrayOf(1.0f, 0.94f, 0.88f, 0.82f, 0.76f, 0.70f, 0.65f, 0.60f)
        for (s in fitScales) {
            applyRowScale(s)
            rowsContainer.measure(wExact, hUnsp)
            if (nonBodyH + rowsContainer.measuredHeight <= cap) {
                break
            }
        }
        val naturalH = nonBodyH + rowsContainer.measuredHeight

        // Only constrain bodyScroll if content still exceeds the minimum legible floor cap
        val bLp = bodyScroll.layoutParams
        val wantBodyH = if (naturalH > cap) {
            (cap - nonBodyH).coerceAtLeast(dp(40))
        } else {
            LayoutParams.WRAP_CONTENT
        }
        if (bLp != null && bLp.height != wantBodyH) {
            bLp.height = wantBodyH
            bodyScroll.layoutParams = bLp
        }
        return naturalH.coerceAtMost(cap).coerceAtLeast(nonBodyH + dp(12))
    }

    private fun pinExactNormalHeight(widthPx: Int) {
        if (photoModeActive || widthPx <= 0) return
        val targetH = computeExactNormalHeight(widthPx)
        (cardShell.layoutParams as? LayoutParams)?.let { slp ->
            if (slp.height != LayoutParams.MATCH_PARENT) {
                slp.height = LayoutParams.MATCH_PARENT
                cardShell.layoutParams = slp
            }
        }
        val lp = layoutParams
        if (lp != null && lp.height != targetH) {
            lp.height = targetH
            layoutParams = lp
        }
        requestLayout()
    }

    private fun animateCardHeightToTarget(startHeightPx: Int) {
        if (photoModeActive || !isAttachedToWindow) return
        val w = width
        if (w <= 0) {
            requestLayout()
            return
        }
        val cap = effectiveCapPx()
        val targetH = computeExactNormalHeight(w)
        val safeStart = startHeightPx.coerceIn(dp(60), cap.coerceAtLeast(dp(60)))

        heightAnimator?.cancel()
        if (kotlin.math.abs(targetH - safeStart) <= 2) {
            pinExactNormalHeight(w)
            return
        }

        // Pin exact start height immediately so ViewRootImpl NEVER snaps to the new height for even 1 frame
        val startLp = layoutParams
        if (startLp != null) {
            startLp.height = safeStart
            layoutParams = startLp
        }
        (cardShell.layoutParams as? LayoutParams)?.let { slp ->
            if (slp.height != LayoutParams.MATCH_PARENT) {
                slp.height = LayoutParams.MATCH_PARENT
                cardShell.layoutParams = slp
            }
        }

        // Promote cardShell to a temporary hardware layer during the 380ms expand/collapse animation
        try { cardShell.setLayerType(View.LAYER_TYPE_HARDWARE, null) } catch (_: Throwable) { }
        val va = ValueAnimator.ofInt(safeStart, targetH).apply {
            duration = 380L
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { anim ->
                val h = anim.animatedValue as Int
                val lp = layoutParams
                if (lp != null && lp.height != h) {
                    lp.height = h
                    layoutParams = lp
                    requestLayout()
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                    try { cardShell.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
                }
                override fun onAnimationEnd(animation: Animator) {
                    try { cardShell.setLayerType(View.LAYER_TYPE_NONE, null) } catch (_: Throwable) { }
                    heightAnimator = null
                    // CRITICAL: Keep exact targetH pinned after animation ends (never reset to WRAP_CONTENT -> zero bounce!)
                    if (!cancelled && !photoModeActive) {
                        (cardShell.layoutParams as? LayoutParams)?.let { slp ->
                            if (slp.height != LayoutParams.MATCH_PARENT) {
                                slp.height = LayoutParams.MATCH_PARENT
                                cardShell.layoutParams = slp
                            }
                        }
                        val lp = layoutParams
                        if (lp != null && lp.height != targetH) {
                            lp.height = targetH
                            layoutParams = lp
                        }
                        requestLayout()
                    }
                }
            })
        }
        heightAnimator = va
        va.start()
    }

    private fun formatSacredSpannable(rawText: String, accent: Int, isRef: Boolean = false): CharSequence {
        val sb = SpannableStringBuilder(rawText)
        val ornamentSoft = NativeResourcePool.mixColor(accent, Color.WHITE, 0.14f)
        for (prefix in listOf("التفسير الميسّر:", "التفسير:", "الشرح:")) {
            if (rawText.startsWith(prefix)) {
                sb.setSpan(ForegroundColorSpan(accent), 0, prefix.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), 0, prefix.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                break
            }
        }
        if (isRef) {
            val dotIdx = rawText.indexOf('·')
            val refEnd = if (dotIdx > 0) dotIdx else rawText.length
            sb.setSpan(ForegroundColorSpan(accent), 0, refEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), 0, refEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        for (i in rawText.indices) {
            val ch = rawText[i]
            if (ch == '﴿' || ch == '﴾' || ch == '«' || ch == '»' || ch == '۞' || ch == '“' || ch == '”') {
                sb.setSpan(ForegroundColorSpan(accent), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (ch == '—' || ch == '·') {
                sb.setSpan(ForegroundColorSpan(if (isRef) accent else ornamentSoft), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return sb
    }

    private fun colorSubstring(sb: SpannableStringBuilder, raw: String, token: String, color: Int, bold: Boolean = false) {
        var idx = raw.indexOf(token)
        while (idx >= 0) {
            sb.setSpan(ForegroundColorSpan(color), idx, idx + token.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (bold) {
                sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), idx, idx + token.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            idx = raw.indexOf(token, idx + token.length)
        }
    }

    private fun formatLeftRowSpannable(
        localized: String,
        tab: String,
        item: RowEntry,
        accent: Int,
        subAccent: Int
    ): CharSequence {
        if (item.sacred || item.sacredRef || item.sacredExp) {
            return formatSacredSpannable(localized, accent, isRef = item.sacredRef)
        }
        return when (tab) {
            "prayer" -> {
                if (item.highlight) {
                    val sb = SpannableStringBuilder("● $localized")
                    sb.setSpan(ForegroundColorSpan(accent), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb
                } else {
                    localized
                }
            }
            "weather" -> {
                val sb = SpannableStringBuilder(localized)
                val sepIdx = localized.indexOf('·')
                if (sepIdx >= 0) {
                    if (!item.highlight && sepIdx > 0) {
                        sb.setSpan(ForegroundColorSpan(subAccent), 0, sepIdx, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    sb.setSpan(ForegroundColorSpan(accent), sepIdx, sepIdx + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), sepIdx, sepIdx + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                sb
            }
            "imsakiyyah" -> {
                val sb = SpannableStringBuilder(localized)
                colorSubstring(sb, localized, "(", accent, bold = true)
                colorSubstring(sb, localized, ")", accent, bold = true)
                colorSubstring(sb, localized, "·", accent, bold = true)
                sb
            }
            "standings" -> {
                val sb = SpannableStringBuilder(localized)
                val dotIdx = localized.indexOf('.')
                if (dotIdx in 1..3) {
                    sb.setSpan(ForegroundColorSpan(accent), 0, dotIdx + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), 0, dotIdx + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                sb
            }
            "matches" -> {
                val sb = SpannableStringBuilder(localized)
                colorSubstring(sb, localized, "×", accent, bold = true)
                colorSubstring(sb, localized, "·", accent, bold = true)
                sb
            }
            "news", "worldNews", "localNews", "techNews" -> {
                val prefixed = if (localized.startsWith("•") || localized.startsWith("◆") || localized.startsWith("جاري")) {
                    localized
                } else {
                    "• $localized"
                }
                val sb = SpannableStringBuilder(prefixed)
                if (prefixed.startsWith("•") || prefixed.startsWith("◆")) {
                    sb.setSpan(ForegroundColorSpan(accent), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                colorSubstring(sb, prefixed, ":", accent, bold = true)
                colorSubstring(sb, prefixed, "—", accent, bold = false)
                colorSubstring(sb, prefixed, "|", accent, bold = true)
                sb
            }
            "notes" -> {
                val isDone = item.right.trim() == "منجز"
                val bullet = if (isDone) "✓ " else "• "
                val prefixed = if (localized.startsWith("لا توجد")) localized else "$bullet$localized"
                val sb = SpannableStringBuilder(prefixed)
                if (!localized.startsWith("لا توجد")) {
                    sb.setSpan(ForegroundColorSpan(accent), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                sb
            }
            "birthdays", "islamicEvents", "nationalEvents", "globalEvents" -> {
                val hasLead = localized.startsWith("🕯") || localized.startsWith("★") || localized.startsWith("✦") || localized.startsWith("لا توجد") || localized.startsWith("جاري")
                val textOut = if (!hasLead && item.highlight) "★ $localized" else localized
                val sb = SpannableStringBuilder(textOut)
                for (sym in listOf("🕯", "★", "✦", "·", "(", ")")) {
                    colorSubstring(sb, textOut, sym, accent, bold = true)
                }
                sb
            }
            else -> localized
        }
    }

    private fun formatRightRowSpannable(
        localized: String,
        tab: String,
        item: RowEntry,
        accent: Int
    ): CharSequence {
        if (localized.isBlank()) return localized
        val sb = SpannableStringBuilder(localized)
        when (tab) {
            "prayer" -> {
                colorSubstring(sb, localized, ":", accent, bold = true)
            }
            "imsakiyyah" -> {
                colorSubstring(sb, localized, "إمساك", accent, bold = true)
                colorSubstring(sb, localized, "مغرب", accent, bold = true)
                colorSubstring(sb, localized, "·", accent, bold = true)
            }
            "weather" -> {
                colorSubstring(sb, localized, "°", accent, bold = true)
                colorSubstring(sb, localized, "/", accent, bold = true)
            }
            "standings" -> {
                colorSubstring(sb, localized, "ن", accent, bold = true)
                colorSubstring(sb, localized, "(", accent, bold = true)
                colorSubstring(sb, localized, ")", accent, bold = true)
            }
            "matches" -> {
                colorSubstring(sb, localized, "مباشر", accent, bold = true)
                colorSubstring(sb, localized, ":", accent, bold = true)
                colorSubstring(sb, localized, "-", accent, bold = true)
            }
            "notes" -> {
                sb.setSpan(ForegroundColorSpan(accent), 0, localized.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (localized == "مهمة") {
                    sb.setSpan(StyleSpan(android.graphics.Typeface.BOLD), 0, localized.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            "news", "worldNews", "localNews", "techNews", "birthdays", "islamicEvents", "nationalEvents", "globalEvents" -> {
                sb.setSpan(ForegroundColorSpan(accent), 0, localized.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return sb
    }

    private fun renderNormalTab(animate: Boolean) {
        // Capture current rendered height BEFORE mutating rowsContainer to prevent 1-frame snap/jump
        val preSwitchHeight = if (animate && isAttachedToWindow && height > 0) {
            height.also { currentH ->
                val lp = layoutParams
                if (lp != null && lp.height != currentH) {
                    lp.height = currentH
                    layoutParams = lp
                }
            }
        } else 0
        stopWeatherIconAnimations()
        val tab = getCurrentTabKey()
        val snap = snapshot ?: NativeDataEngine.getCachedSnapshotOrNull()
        val sp = SettingsStore.prefs(context)
        val uiFont = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal")
        val effectiveUiFont = if (featuredMode && uiFont.equals("tajawal", ignoreCase = true)) "thmanyah" else uiFont
        val sacredFont = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri")
        val tfTitleAmiri = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getFont(context, "amiri", bold = true))
        val tfFeaturedHeader = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getThmanyahFont(context, "bold"))
        val tfBold = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getFont(context, effectiveUiFont, bold = true))
        val tfNorm = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getFont(context, effectiveUiFont, bold = false))
        val tfNumeral = if (featuredMode) tfFeaturedHeader else tfBold
        val tfSacred = SettingsStore.resolveFontWeightTypeface(sp, NativeResourcePool.getFont(context, sacredFont, bold = false))
        val eastern = SettingsStore.isEasternNumerals(sp)
        val use24 = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)

        // Unified saturated adaptive accent (Saturation >= 65%, Lightness 58%..70%) across ALL wallpapers
        val vividAccent = unifiedAdaptiveAccent()
        val crispTitleColor = vividAccent

        // Header title: Featured Mode -> Inline Micro Header (ThmanyahDisplay-Bold ~14sp); Classic -> Amiri Bold 19sp
        titleView.typeface = if (featuredMode) tfFeaturedHeader else tfTitleAmiri
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (if (featuredMode) 14.0f else 19.0f) * fontScale)
        titleView.setTextColor(crispTitleColor)
        applyTitleContrastShadow()
        titleView.paint.isAntiAlias = true
        titleView.paint.isSubpixelText = true
        titleView.paint.isDither = false
        titleView.alpha = 1.0f
        titleView.text = tabTitle(tab)

        subtitleView.typeface = if (featuredMode) NativeResourcePool.getThmanyahFont(context, "regular") else tfNorm
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (if (featuredMode) 10.2f else 10.8f) * fontScale)
        subtitleView.text = currentSubtitleText(tab)
        applySubtitleStyling(vividAccent)

        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val loc = try { JSONObject(locRaw) } catch (_: Throwable) { JSONObject() }
        val lat = loc.optDouble("lat", 31.8667)
        val lon = loc.optDouble("lon", 35.45)
        val tz = loc.optString("timeZone", "auto")
        val method = SettingsStore.getIntSafely(sp, SettingsStore.KEY_PRAYERMETHOD, 4)
        val offsets = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val hijriOffset = SettingsStore.getIntSafely(sp, SettingsStore.KEY_HIJRIOFFSETDAYS, 0)

        rowsContainer.removeAllViews()
        rowsContainer.alpha = 1.0f
        bodyScroll.scrollTo(0, 0)

        val entries = ArrayList<RowEntry>()
        when (tab) {
            "prayer" -> {
                val prayers = PrayerTimeCalculator.calculate(lat, lon, tz, method, System.currentTimeMillis(), offsets)
                val cal = Calendar.getInstance(PrayerTimeCalculator.resolveTimeZone(tz))
                val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                val nextId = prayers.firstOrNull { it.id != "sunrise" && it.minutes > nowMin }?.id ?: "fajr"
                for (p in prayers) {
                    entries.add(RowEntry(p.name, PrayerTimeCalculator.formatTime(p.minutes, use24), highlight = (p.id == nextId)))
                }
            }
            "imsakiyyah" -> {
                val imsakOff = SettingsStore.getIntSafely(sp, SettingsStore.KEY_IMSAKOFFSETMINUTES, 10)
                val days = PrayerTimeCalculator.calculateImsakiyyah30Days(lat, lon, tz, method, offsets, imsakOff, hijriOffset, use24)
                val todayIdx = days.indexOfFirst { it.isToday }.coerceAtLeast(0)
                for (d in days.drop(todayIdx).take(5)) {
                    entries.add(RowEntry("${d.hijriDate} (${d.weekdayAr})", "إمساك ${d.imsak} · مغرب ${d.maghrib}", highlight = d.isToday))
                }
            }
            "weather" -> {
                // Show ONLY upcoming days forecast (no duplicated current temp/humidity/wind from weather capsule)
                val forecast = snap?.weather?.forecastDays ?: emptyList()
                if (forecast.isEmpty()) {
                    entries.add(RowEntry("جاري تحديث توقعات الأيام القادمة…", ""))
                } else {
                    for ((idx, fd) in forecast.take(5).withIndex()) {
                        entries.add(
                            RowEntry(
                                left = "${fd.dayLabel} · ${fd.condition}",
                                right = "${fd.highC}° / ${fd.lowC}°",
                                highlight = idx == 0,
                                weatherIconKey = fd.iconKey,
                                weatherCond = fd.condition
                            )
                        )
                    }
                }
            }
            "news", "worldNews", "localNews", "techNews" -> {
                val list = when (tab) {
                    "worldNews" -> snap?.newsByCategory?.get("worldNews")
                    "localNews" -> snap?.newsByCategory?.get("localNews")
                    "techNews" -> snap?.newsByCategory?.get("techNews")
                    else -> snap?.newsByCategory?.get("sports") ?: snap?.newsByCategory?.values?.firstOrNull()
                } ?: emptyList()
                if (list.isEmpty()) entries.add(RowEntry("جاري تحديث الأخبار…", ""))
                for (n in list.take(5)) entries.add(RowEntry(n.headline, n.timeLabel, isNews = true))
            }
            "standings" -> {
                val lid = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LEAGUEID, "laliga")
                val rows = snap?.standings?.get(lid) ?: snap?.standings?.values?.firstOrNull() ?: emptyList()
                if (rows.isEmpty()) entries.add(RowEntry("جاري تحميل جدول الترتيب…", ""))
                for (r in rows.take(6)) {
                    entries.add(RowEntry("${r.rank}. ${r.team}", "${r.points} ن (${r.gd})", highlight = r.rank == 1))
                }
            }
            "matches" -> {
                val ms = snap?.matches ?: emptyList()
                if (ms.isEmpty()) entries.add(RowEntry("لا توجد مباريات حالياً", ""))
                for (m in ms.take(5)) {
                    entries.add(RowEntry("${m.home} × ${m.away}", m.timeOrScore, highlight = m.status == "live" || m.status == "مباشر"))
                }
            }
            "sacred" -> {
                val list = snap?.sacred?.takeIf { it.isNotEmpty() }
                val item = if (list != null) {
                    val n = list.size
                    list[((sacredCycleIdx % n) + n) % n]
                } else null
                if (item != null) {
                    val raw = item.text.trim()
                    val isQuran = item.kind.equals("quran", ignoreCase = true) || raw.contains("قال تعالى")
                    val decorated = when {
                        raw.contains("﴿") || raw.contains("«") -> raw
                        isQuran -> "﴿$raw﴾"
                        else -> "«$raw»"
                    }
                    entries.add(RowEntry(decorated, "", sacred = true))
                    if (item.reference.isNotBlank()) {
                        entries.add(RowEntry("۞ ${item.reference}", "", highlight = true, sacredRef = true))
                    }
                } else {
                    entries.add(RowEntry("﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾", "", sacred = true))
                    entries.add(RowEntry("۞ سورة الرعد · الآية ٢٨", "", highlight = true, sacredRef = true))
                }
            }
            "notes" -> {
                val raw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_NOTESTASKS, "[]")
                val arr = try { JSONArray(raw) } catch (_: Throwable) { JSONArray() }
                if (arr.length() == 0) {
                    entries.add(RowEntry("لا توجد ملاحظات أو مهام حالياً", ""))
                } else {
                    for (i in 0 until arr.length().coerceAtMost(5)) {
                        val o = arr.optJSONObject(i) ?: continue
                        val txt = o.optString("text", o.optString("title", ""))
                        val kind = if (o.optBoolean("done", false)) "منجز" else "مهمة"
                        if (txt.isNotBlank()) entries.add(RowEntry(txt, kind, highlight = !o.optBoolean("done", false) && i == 0))
                    }
                }
            }
            "birthdays" -> {
                val list = NativeEventsHelper.getBirthdaysAndMemorials(context, tz)
                if (list.isEmpty()) entries.add(RowEntry("لا توجد مناسبات شخصية مسجلة", ""))
                for (ev in list.take(5)) {
                    val label = if (ev.isMemorial) "🕯 ${ev.title}" else ev.title
                    entries.add(RowEntry(label, ev.subtitle, highlight = ev.isToday && !ev.isMemorial, memorial = ev.isMemorial))
                }
            }
            "islamicEvents" -> {
                val list = NativeEventsHelper.getIslamicEvents(context, tz, hijriOffset)
                if (list.isEmpty()) entries.add(RowEntry("جاري حساب المناسبات الهجرية…", ""))
                for (ev in list.take(5)) {
                    entries.add(RowEntry(ev.title, ev.subtitle, highlight = ev.isToday))
                }
            }
            "nationalEvents" -> {
                for (ev in NativeEventsHelper.getNationalEvents(context, tz).take(5)) {
                    entries.add(RowEntry(ev.title, ev.subtitle, highlight = ev.isToday))
                }
            }
            "globalEvents" -> {
                for (ev in NativeEventsHelper.getGlobalEvents(context, tz).take(5)) {
                    entries.add(RowEntry(ev.title, ev.subtitle, highlight = ev.isToday))
                }
            }
            else -> entries.add(RowEntry("جاري عرض البيانات", ""))
        }

        // Compact row padding with base size tags for automatic zero-clip fitting across all 15 tabs
        val basePadDp = if (tab == "standings" || tab == "prayer") 3.4f else 4.0f
        val rowPadV = (dp(basePadDp) * cardScale).toInt().coerceAtLeast(dp(2.5f))
        val sacredTotalChars = if (tab == "sacred") entries.sumOf { it.left.length } else 0
        val lowF = lowAlphaFactor()
        val subAccent = SettingsStore.normalizeAdaptiveAccent(
            NativeResourcePool.mixColor(vividAccent, Color.WHITE, 0.12f),
            minSat = 0.65f,
            minL = 0.60f,
            maxL = 0.70f
        )
        for ((idx, item) in entries.withIndex()) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                alpha = 1.0f
                background = null
                setPadding(dp(2), rowPadV, dp(2), rowPadV)
                tag = rowPadV
            }
            if (item.weatherIconKey.isNotBlank()) {
                val wView = WeatherGlyphView(context, item.weatherIconKey, item.weatherCond)
                val iconSz = (dp(19) * cardScale.coerceIn(0.85f, 1.12f)).toInt()
                wView.tag = iconSz
                row.addView(wView, LinearLayout.LayoutParams(iconSz, iconSz).apply { marginEnd = dp(8) })
                animateWeatherGlyph(wView, item.weatherIconKey, item.weatherCond)
            }
            val textColorRaw = if (featuredMode) {
                when {
                    item.memorial -> NativeResourcePool.mixColor(palette.sub, Color.WHITE, 0.78f * lowF)
                    item.sacredExp -> NativeResourcePool.mixColor(NativeResourcePool.mixColor(palette.text, palette.sub, 0.30f), Color.WHITE, 0.70f * lowF)
                    item.highlight || item.sacredRef -> vividAccent
                    else -> if (lowF > 0.2f) NativeResourcePool.mixColor(palette.text, Color.WHITE, lowF) else palette.text
                }
            } else {
                when {
                    item.memorial -> NativeResourcePool.mixColor(Color.rgb(218, 226, 236), Color.WHITE, 0.75f * lowF)
                    item.sacredExp -> NativeResourcePool.mixColor(Color.rgb(214, 224, 240), Color.WHITE, 0.75f * lowF)
                    item.highlight || item.sacredRef -> vividAccent
                    else -> if (lowF > 0.2f) Color.WHITE else Color.rgb(248, 250, 252)
                }
            }
            val valueColorRaw = when {
                item.memorial -> NativeResourcePool.mixColor(Color.rgb(218, 226, 236), Color.WHITE, 0.75f * lowF)
                item.highlight -> vividAccent
                else -> if (lowF > 0.2f) Color.WHITE else Color.rgb(244, 247, 252)
            }
            val isHighlightedLeft = item.highlight || item.sacredRef
            val textColor = if (isHighlightedLeft) vividAccent else applyContrastColor(textColorRaw, 5.0)
            val valueColor = if (item.highlight) vividAccent else applyContrastColor(valueColorRaw, 4.8)
            val contourAlpha = if (lowF > 0.05f) (205f * lowF).toInt().coerceIn(0, 210) else 0
            val isLongWrapTab = item.sacred || item.sacredExp || item.sacredRef || tab == "notes"
            val isEventWrapTab = tab == "matches" || tab == "birthdays" || tab == "islamicEvents" || tab == "nationalEvents" || tab == "globalEvents"
            val lTv = TextView(context).apply {
                val localized = NativeResourcePool.localizeDigits(item.left, eastern)
                text = formatLeftRowSpannable(localized, tab, item, vividAccent, subAccent)
                typeface = if (item.sacred) tfSacred else if (item.highlight || item.memorial || item.sacredRef) tfBold else tfNorm
                val baseSp = when {
                    item.sacred -> when {
                        sacredTotalChars > 320 -> 12.6f
                        sacredTotalChars > 220 -> 14.0f
                        sacredTotalChars > 140 -> 15.4f
                        sacredTotalChars > 75 -> 17.2f
                        else -> 19.0f
                    }
                    item.sacredRef -> if (sacredTotalChars > 260) 11.8f else 13.0f
                    item.sacredExp -> 11.2f
                    item.isNews -> 12.0f
                    tab == "notes" -> 12.0f
                    tab == "standings" -> 12.2f
                    tab == "prayer" && item.highlight -> 13.0f
                    else -> 12.5f
                }
                setTextSize(
                    TypedValue.COMPLEX_UNIT_SP,
                    baseSp * fontScale * cardScale.coerceIn(0.85f, 1.12f)
                )
                tag = textSize
                setTextColor(textColor)
                if (contourAlpha > 0) {
                    setShadowLayer(dpF(1.05f), 0f, dpF(0.75f), Color.argb(contourAlpha, 2, 5, 10))
                } else {
                    setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
                }
                if (item.sacred || item.sacredRef) {
                    gravity = Gravity.CENTER
                }
                maxLines = when {
                    item.sacred || item.sacredExp || item.sacredRef -> Int.MAX_VALUE
                    tab == "notes" -> 3
                    item.isNews -> 3
                    isEventWrapTab -> 2
                    else -> 1
                }
                ellipsize = if (isLongWrapTab) null else TextUtils.TruncateAt.END
                includeFontPadding = true
                alpha = 1.0f
                setLineSpacing(dpF(if (item.sacred) 3.0f else 1.5f), 1.0f)
            }
            row.addView(lTv, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            if (item.right.isNotBlank()) {
                val rTv = TextView(context).apply {
                    val locRight = NativeResourcePool.localizeDigits(item.right, eastern)
                    text = formatRightRowSpannable(locRight, tab, item, if (item.highlight) vividAccent else subAccent)
                    typeface = when {
                        tab == "prayer" && item.highlight -> tfBold
                        tab == "prayer" -> tfNorm
                        else -> tfNumeral
                    }
                    val rightBaseSp = when {
                        tab == "standings" -> 11.8f
                        tab == "prayer" && item.highlight -> 12.7f
                        else -> 12.0f
                    }
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, rightBaseSp * fontScale * cardScale.coerceIn(0.85f, 1.12f))
                    tag = textSize
                    setTextColor(valueColor)
                    if (contourAlpha > 0) {
                        setShadowLayer(dpF(1.05f), 0f, dpF(0.75f), Color.argb(contourAlpha, 2, 5, 10))
                    } else {
                        setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
                    }
                    maxLines = 1
                    includeFontPadding = true
                    alpha = 1.0f
                    background = null
                    setPaddingRelative(dp(8), 0, 0, 0)
                }
                row.addView(rTv, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    marginStart = dp(6)
                })
            }
            rowsContainer.addView(row, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

            // Horizontal gradient glass hairline — stays crisp even at 0% transparency over bright wallpapers (SaudiTV contrast pattern)
            if (idx < entries.lastIndex) {
                val richAccent = if (featuredMode) richAdaptiveAccent() else accentColor
                val hairlineBase = if (featuredMode) {
                    if (lowF > 0.08f) NativeResourcePool.mixColor(richAccent, Color.WHITE, 0.26f * lowF) else richAccent
                } else {
                    if (lowF > 0.08f) Color.WHITE else NativeResourcePool.mixColor(Color.WHITE, richAccent, 0.20f)
                }
                val midAlpha = (0.34f + 0.38f * lowF).coerceIn(0.30f, 0.74f)
                val edgeAlpha = (midAlpha * 0.48f).coerceIn(0.14f, 0.38f)
                val hairlineEdge = NativeResourcePool.withAlpha(hairlineBase, edgeAlpha)
                val hairlineMid = NativeResourcePool.withAlpha(hairlineBase, midAlpha)
                val topLine = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(
                        Color.TRANSPARENT,
                        hairlineEdge,
                        hairlineMid,
                        hairlineEdge,
                        Color.TRANSPARENT
                    )
                )
                val needContrastShadow = lowF > 0.08f
                val dividerBg = if (needContrastShadow) {
                    val darkA = (118f * lowF).toInt().coerceIn(0, 125)
                    val darkEdge = Color.argb((darkA * 0.45f).toInt(), 2, 5, 10)
                    val darkMid = Color.argb(darkA, 2, 5, 10)
                    val shadowLine = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(Color.TRANSPARENT, darkEdge, darkMid, darkEdge, Color.TRANSPARENT)
                    )
                    LayerDrawable(arrayOf(shadowLine, topLine)).apply {
                        val px1 = dp(1).coerceAtLeast(1)
                        setLayerInset(0, 0, px1, 0, 0)
                        setLayerInset(1, 0, 0, 0, px1)
                    }
                } else {
                    topLine
                }
                val lineHeightPx = if (needContrastShadow) dp(2).coerceAtLeast(2) else dp(1).coerceAtLeast(1)
                rowsContainer.addView(
                    View(context).apply {
                        background = dividerBg
                    },
                    LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, lineHeightPx)
                )
            }
        }

        renderDots()
        if (animate && preSwitchHeight > 0) {
            animateCardHeightToTarget(preSwitchHeight)
            rowsContainer.alpha = 0f
            rowsContainer.translationY = dpF(8f)
            NativeResourcePool.runWithTemporaryLayer(rowsContainer) {
                alpha(1f).translationY(0f).setDuration(280L).setInterpolator(DecelerateInterpolator(1.4f))
            }
        } else {
            heightAnimator?.cancel()
            heightAnimator = null
            rowsContainer.alpha = 1f
            rowsContainer.translationY = 0f
            if (width > 0) {
                pinExactNormalHeight(width)
            } else {
                (cardShell.layoutParams as? LayoutParams)?.let { slp ->
                    if (!photoModeActive && slp.height != LayoutParams.WRAP_CONTENT) {
                        slp.height = LayoutParams.WRAP_CONTENT
                        cardShell.layoutParams = slp
                    }
                }
                val lp = layoutParams
                if (lp != null && !photoModeActive && lp.height != ViewGroup.LayoutParams.WRAP_CONTENT) {
                    lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                    layoutParams = lp
                }
                requestLayout()
            }
        }
    }

    private data class RowEntry(
        val left: String,
        val right: String,
        val highlight: Boolean = false,
        val memorial: Boolean = false,
        val sacred: Boolean = false,
        val sacredRef: Boolean = false,
        val sacredExp: Boolean = false,
        val isNews: Boolean = false,
        val weatherIconKey: String = "",
        val weatherCond: String = ""
    )

    private class WeatherGlyphView(
        context: Context,
        private val iconKey: String,
        private val condText: String
    ) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val path = Path()
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 2f || h <= 2f) return
            val s = minOf(w, h) / 24f
            canvas.save()
            canvas.scale(s, s)
            val ik = iconKey.lowercase(Locale.US)
            val ct = condText.lowercase(Locale.US)
            when {
                ik.contains("storm") || ct.contains("عاصف") || ct.contains("رعد") -> {
                    paint.color = Color.parseColor("#CBD5E1")
                    canvas.drawCircle(9.5f, 10f, 4.5f, paint)
                    canvas.drawCircle(14.5f, 9.5f, 4.2f, paint)
                    rect.set(5f, 10f, 19f, 14.5f)
                    canvas.drawRoundRect(rect, 2.2f, 2.2f, paint)
                    paint.color = Color.parseColor("#FBBF24")
                    path.reset()
                    path.moveTo(13f, 14.5f); path.lineTo(9.8f, 19f); path.lineTo(12.2f, 19f); path.lineTo(10.8f, 22.8f)
                    path.lineTo(14.8f, 17.6f); path.lineTo(12.3f, 17.6f); path.close()
                    canvas.drawPath(path, paint)
                }
                ik.contains("rain") || ct.contains("مطر") -> {
                    paint.color = Color.parseColor("#CBD5E1")
                    canvas.drawCircle(9.5f, 10f, 4.5f, paint)
                    canvas.drawCircle(14.5f, 9.5f, 4.2f, paint)
                    rect.set(5f, 10f, 19f, 14.5f)
                    canvas.drawRoundRect(rect, 2.2f, 2.2f, paint)
                    strokePaint.color = Color.parseColor("#60A5FA")
                    strokePaint.strokeWidth = 2f
                    canvas.drawLine(8.5f, 17f, 7.5f, 20.5f, strokePaint)
                    canvas.drawLine(12.5f, 17f, 11.5f, 21f, strokePaint)
                    canvas.drawLine(16.5f, 17f, 15.5f, 20.5f, strokePaint)
                }
                ik.contains("partly") || ct.contains("جزئ") -> {
                    paint.color = Color.parseColor("#FBBF24")
                    canvas.drawCircle(16f, 8.2f, 4f, paint)
                    paint.color = Color.parseColor("#E2E8F0")
                    canvas.drawCircle(8.8f, 13.5f, 4.2f, paint)
                    canvas.drawCircle(13.6f, 13.0f, 3.8f, paint)
                    rect.set(4.6f, 13.5f, 17.6f, 17.8f)
                    canvas.drawRoundRect(rect, 2.1f, 2.1f, paint)
                }
                ik.contains("sun") || ct.contains("صافي") || ct.contains("صاف") -> {
                    paint.color = Color.parseColor("#FBBF24")
                    canvas.drawCircle(12f, 12f, 5f, paint)
                    strokePaint.color = Color.parseColor("#FBBF24")
                    strokePaint.strokeWidth = 2f
                    canvas.drawLine(12f, 2f, 12f, 4.5f, strokePaint)
                    canvas.drawLine(12f, 19.5f, 12f, 22f, strokePaint)
                    canvas.drawLine(2f, 12f, 4.5f, 12f, strokePaint)
                    canvas.drawLine(19.5f, 12f, 22f, 12f, strokePaint)
                    canvas.drawLine(4.9f, 4.9f, 6.8f, 6.8f, strokePaint)
                    canvas.drawLine(17.2f, 17.2f, 19.1f, 19.1f, strokePaint)
                    canvas.drawLine(4.9f, 19.1f, 6.8f, 17.2f, strokePaint)
                    canvas.drawLine(17.2f, 6.8f, 19.1f, 4.9f, strokePaint)
                }
                ik.contains("fog") || ct.contains("ضباب") -> {
                    strokePaint.color = Color.parseColor("#CBD5E1")
                    strokePaint.strokeWidth = 2.1f
                    canvas.drawLine(4f, 9f, 20f, 9f, strokePaint)
                    canvas.drawLine(6f, 13f, 18f, 13f, strokePaint)
                    canvas.drawLine(4.5f, 17f, 19.5f, 17f, strokePaint)
                }
                else -> {
                    paint.color = Color.parseColor("#E2E8F0")
                    canvas.drawCircle(9.5f, 12f, 4.6f, paint)
                    canvas.drawCircle(14.8f, 11.4f, 4.3f, paint)
                    rect.set(4.8f, 12f, 19.2f, 16.8f)
                    canvas.drawRoundRect(rect, 2.4f, 2.4f, paint)
                }
            }
            canvas.restore()
        }
    }

    private fun tabTitle(key: String): String = when (key) {
        "prayer" -> "مواقيت اليوم"
        "imsakiyyah" -> "إمساكية رمضان"
        "weather" -> "حالة الطقس"
        "news" -> "أهم الأخبار"
        "worldNews" -> "أخبار العالم"
        "localNews" -> "الأخبار المحلية"
        "techNews" -> "أخبار التقنية"
        "standings" -> "ترتيب الدوري"
        "matches" -> "المباريات"
        "sacred" -> "آية وحديث"
        "notes" -> "الملاحظات والمهام"
        "birthdays" -> "أعياد الميلاد والوفاة"
        "islamicEvents" -> "المناسبات الإسلامية"
        "nationalEvents" -> "المناسبات الوطنية"
        "globalEvents" -> "المناسبات العالمية"
        else -> "لوحة المعلومات"
    }

    private fun parseStringList(raw: String): List<String> {
        val t = raw.trim()
        if (!t.startsWith("[")) return emptyList()
        return try {
            val arr = JSONArray(t)
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun preloadPhotoUrl(url: String) {
        if (photoCache.get(url) != null) return
        photoExecutor.execute {
            val bmp = fetchRemoteBitmap(url)
            if (bmp != null) photoCache.put(url, bmp)
        }
    }

    private fun photoDiskCacheFile(urlStr: String): File {
        val dir = File(context.applicationContext.cacheDir, "photo_card")
        if (!dir.exists()) try { dir.mkdirs() } catch (_: Throwable) { }
        val hash = try {
            MessageDigest.getInstance("SHA-256")
                .digest(urlStr.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
                .take(32)
        } catch (_: Throwable) {
            urlStr.hashCode().toUInt().toString(16)
        }
        return File(dir, "$hash.img")
    }

    private fun decodeDownsampled(bytes: ByteArray): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxDim = 960
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxDim || bounds.outHeight / (sample * 2) >= maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun fetchRemoteBitmap(urlStr: String): Bitmap? {
        // 1) Instant persistent Disk Cache check (cacheDir/photo_card) — survives TV reboots!
        val diskFile = photoDiskCacheFile(urlStr)
        if (diskFile.exists() && diskFile.length() > 128L) {
            try {
                val cachedBytes = diskFile.readBytes()
                val bmp = decodeDownsampled(cachedBytes)
                if (bmp != null) return bmp
            } catch (_: Throwable) { }
        }
        // 2) Fallback to network fetch and persist bytes to disk cache
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 WaelTVLauncher")
            }
            if (conn.responseCode !in 200..299) return null
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) return null
            val bmp = decodeDownsampled(bytes)
            if (bmp != null) {
                try { diskFile.writeBytes(bytes) } catch (_: Throwable) { }
            }
            bmp
        } catch (_: Throwable) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Throwable) { }
        }
    }

    fun destroy() {
        stopWeatherIconAnimations()
        try { heightAnimator?.cancel() } catch (_: Throwable) { }
        try { progressAnim?.cancel() } catch (_: Throwable) { }
        try { photoAnim?.cancel() } catch (_: Throwable) { }
        heightAnimator = null
        progressAnim = null
        photoAnim = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncProgressPlayback()
        post {
            if (!photoModeActive && isAttachedToWindow && width > 0 && heightAnimator?.isRunning != true) {
                pinExactNormalHeight(width)
            }
        }
    }

    override fun onDetachedFromWindow() {
        stopWeatherIconAnimations()
        try { heightAnimator?.cancel() } catch (_: Throwable) { }
        try { progressAnim?.cancel() } catch (_: Throwable) { }
        try { photoAnim?.cancel() } catch (_: Throwable) { }
        super.onDetachedFromWindow()
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dp(v: Float): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density

    companion object {
        val DEFAULT_TAB_ORDER = listOf(
            "prayer", "imsakiyyah", "weather", "news", "worldNews", "localNews",
            "techNews", "standings", "matches", "sacred", "notes", "birthdays",
            "islamicEvents", "nationalEvents", "globalEvents"
        )
        private val photoExecutor = Executors.newSingleThreadExecutor()
        private val photoCache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
        }
    }
}
