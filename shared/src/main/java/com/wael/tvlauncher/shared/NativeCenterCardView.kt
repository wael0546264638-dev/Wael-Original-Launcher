package com.wael.tvlauncher.shared

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.transition.ChangeBounds
import android.transition.TransitionManager
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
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
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val insetGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowRect = RectF()
    private val mainHandler = Handler(Looper.getMainLooper())

    // --- Normal Info Card views ---
    private val normalContainer = LinearLayout(context)
    private val headerBox = LinearLayout(context)
    private val titleView = TextView(context)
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
    private var cardFocused: Boolean = false
    private var pausedForBrowse: Boolean = false
    private var isHostPaused: Boolean = false
    private var autoRotateEnabled: Boolean = true
    private var rotateDurationMs: Long = 10_000L

    private var activeTabs: List<String> = DEFAULT_TAB_ORDER
    private var activeTabIdx: Int = 0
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
    private var cardLight: Float = 0.0f
    private var cardFrameDp: Float = 1.0f
    private var cardNoBlur: Boolean = false
    private var cardFocusGlow: Boolean = true
    private var fontScale: Float = 1.0f
    private var maxHeightPx: Int = 0

    private var lastBgDrawable: GradientDrawable? = null
    private var lastProgressDrawable: GradientDrawable? = null
    private var lastDividerDrawable: GradientDrawable? = null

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
        normalContainer.setPadding(dp(18), dp(12), dp(18), dp(9))

        // Header: Title (accent display font) + Subtitle (muted, turns accent on tabs-active)
        headerBox.orientation = LinearLayout.VERTICAL
        headerBox.gravity = Gravity.START
        headerBox.layoutDirection = View.LAYOUT_DIRECTION_RTL

        titleView.setTextColor(accentColor)
        titleView.maxLines = 1
        titleView.ellipsize = TextUtils.TruncateAt.END
        titleView.includeFontPadding = false
        headerBox.addView(titleView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        subtitleView.setTextColor(Color.argb(175, 241, 245, 249))
        subtitleView.maxLines = 1
        subtitleView.ellipsize = TextUtils.TruncateAt.END
        subtitleView.includeFontPadding = false
        headerBox.addView(subtitleView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
        })
        normalContainer.addView(headerBox, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // 2dp adaptive gradient divider bar under header
        normalContainer.addView(headerDivider, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(2)).apply {
            topMargin = dp(7)
            bottomMargin = dp(5)
        })

        // Scrollable content viewport that adapts height cleanly
        bodyScroll.isVerticalScrollBarEnabled = false
        bodyScroll.overScrollMode = View.OVER_SCROLL_NEVER
        bodyScroll.isFillViewport = false
        bodyScroll.isFocusable = false
        rowsContainer.orientation = LinearLayout.VERTICAL
        rowsContainer.layoutDirection = View.LAYOUT_DIRECTION_RTL
        bodyScroll.addView(rowsContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        normalContainer.addView(bodyScroll, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            weight = 1f
        })

        // Persistent footer: Dots + RTL Progress Bar
        footerBox.orientation = LinearLayout.VERTICAL
        footerBox.layoutDirection = View.LAYOUT_DIRECTION_RTL
        footerBox.setPadding(0, dp(6), 0, 0)

        tabDotsRow.orientation = LinearLayout.HORIZONTAL
        tabDotsRow.gravity = Gravity.CENTER
        tabDotsRow.layoutDirection = View.LAYOUT_DIRECTION_RTL
        tabDotsRow.setPadding(0, 0, 0, dp(5))
        footerBox.addView(tabDotsRow, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        progressTrack.layoutDirection = View.LAYOUT_DIRECTION_RTL
        progressTrack.background = GradientDrawable().apply {
            setColor(Color.argb(32, 255, 255, 255))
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
        footerBox.addView(progressTrack, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(2)))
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
        val safeLimit = limitPx.coerceAtLeast(dp(160))
        if (maxHeightPx != safeLimit) {
            maxHeightPx = safeLimit
            requestLayout()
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
            val cap = when {
                maxHeightPx > 0 && hMode != MeasureSpec.UNSPECIFIED -> minOf(maxHeightPx, hSize)
                maxHeightPx > 0 -> maxHeightPx
                else -> hSize
            }
            MeasureSpec.makeMeasureSpec(cap.coerceAtLeast(dp(160)), MeasureSpec.AT_MOST)
        }
        super.onMeasure(widthMeasureSpec, effHeightSpec)
    }

    fun getCurrentTabKey(): String = activeTabs.getOrElse(activeTabIdx) { "prayer" }
    fun getActiveTabListCsv(): String = activeTabs.joinToString(",")
    fun isPhotoCardActive(): Boolean = photoModeActive

    fun setAccentColor(color: Int) {
        if (accentColor != color) {
            accentColor = color
            titleView.setTextColor(color)
            if (pausedForBrowse) subtitleView.setTextColor(color)
            applyCardSurface()
            applyDividerGradient()
            applyProgressGradient()
            renderDots()
            invalidate()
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
        subtitleView.setTextColor(if (paused) accentColor else Color.argb(175, 241, 245, 249))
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
        activeTabIdx = ((activeTabIdx + delta) % size + size) % size
        progressCurrentFraction = 0f
        progressFill.scaleX = 0f
        renderNormalTab(animate = true)
        restartOrFreezeProgress()
    }

    fun applySettings() {
        val sp = SettingsStore.prefs(context)

        // Shared card styling knobs (matches src/styles.css variables)
        cardGlow = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDGLOW, 0.6f).coerceIn(0f, 1.5f)
        cardLight = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDLIGHT, 0.0f).coerceIn(0f, 1.5f)
        cardFrameDp = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDFRAME, 1.0f).coerceIn(0f, 4f)
        cardNoBlur = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDNOBLUR, false)
        cardFocusGlow = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_CARDFOCUSGLOW, true)

        // Strictly isolated Home vs Screensaver card settings
        if (isScreensaver) {
            cardAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERCARDALPHA, 0.80f).coerceIn(0f, 1f)
            cardScale = 1.0f
            photoCardSize = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_PHOTOCARDSIZESS, 1.0f).coerceIn(0.60f, 1.40f)
            fontScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERFONTSIZE, 1.0f).coerceIn(0.75f, 1.35f)
            rotateDurationMs = (SettingsStore.getIntSafely(sp, SettingsStore.KEY_SCREENSAVERROTATESECONDS, 10).coerceIn(4, 120)) * 1000L
            autoRotateEnabled = true
            val ssTabsRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_SCREENSAVERTABS, "")
            activeTabs = parseStringList(ssTabsRaw).ifEmpty { DEFAULT_TAB_ORDER }
            photoModeActive = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PHOTOCARDMODESS, "off") == "replace"
        } else {
            cardAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDALPHA, 0.78f).coerceIn(0f, 1f)
            cardScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_CARDSCALE, 1.0f).coerceIn(0.75f, 1.30f)
            photoCardSize = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_PHOTOCARDSIZE, 1.0f).coerceIn(0.60f, 1.40f)
            fontScale = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_FONTSCALE, 1.0f).coerceIn(0.75f, 1.35f)
            rotateDurationMs = (SettingsStore.getIntSafely(sp, SettingsStore.KEY_CARDROTATESECONDS, 10).coerceIn(4, 120)) * 1000L
            autoRotateEnabled = true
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

        // Scale inner card padding proportionally while respecting TopBar ceiling
        val pv = (dp(12) * cardScale).toInt().coerceIn(dp(8), dp(18))
        val ph = (dp(18) * cardScale).toInt().coerceIn(dp(12), dp(26))
        val pb = (dp(9) * cardScale).toInt().coerceIn(dp(6), dp(14))
        normalContainer.setPadding(ph, pv, ph, pb)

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

        val topFill: Int
        val botFill: Int
        when {
            photoModeActive -> {
                topFill = Color.rgb(12, 16, 26)
                botFill = Color.rgb(10, 14, 24)
            }
            isZeroAlpha -> {
                // LITERAL 0% opacity: hide ONLY background, keep text/titles/border/dividers 100% legible!
                topFill = Color.TRANSPARENT
                botFill = Color.TRANSPARENT
            }
            isFullAlpha -> {
                // LITERAL 100% opacity: solid opaque frosted fill, zero wallpaper bleed!
                val baseDark = NativeResourcePool.mixColor(Color.rgb(15, 20, 32), accentColor, 0.08f)
                val lit = if (cardLight > 0.01f) {
                    NativeResourcePool.mixColor(baseDark, Color.WHITE, (cardLight * 0.19f).coerceIn(0f, 0.30f))
                } else baseDark
                topFill = Color.argb(255, Color.red(lit), Color.green(lit), Color.blue(lit))
                botFill = Color.argb(255, Color.red(baseDark), Color.green(baseDark), Color.blue(baseDark))
            }
            else -> {
                val baseDark = NativeResourcePool.mixColor(Color.rgb(15, 20, 32), accentColor, 0.08f)
                val lit = if (cardLight > 0.01f) {
                    NativeResourcePool.mixColor(baseDark, Color.WHITE, (cardLight * 0.22f).coerceIn(0f, 0.32f))
                } else baseDark
                val topAlpha = (cardAlpha * 255f).toInt().coerceIn(0, 255)
                val botAlpha = (cardAlpha * 255f).toInt().coerceIn(0, 255)
                topFill = Color.argb(topAlpha, Color.red(lit), Color.green(lit), Color.blue(lit))
                botFill = Color.argb(botAlpha, Color.red(baseDark), Color.green(baseDark), Color.blue(baseDark))
            }
        }
        alpha = 1.0f

        val strokeDp = when {
            pausedForBrowse -> (cardFrameDp + 0.8f).coerceAtLeast(1.8f)
            cardFocused && cardFocusGlow -> (cardFrameDp + 0.5f).coerceAtLeast(1.5f)
            else -> cardFrameDp
        }
        // Adaptive glowing focus border (NOT plain white!)
        val strokeAlpha = when {
            pausedForBrowse -> 0.96f
            cardFocused && cardFocusGlow -> 0.82f
            isZeroAlpha -> 0.58f
            else -> if (isScreensaver) 0.58f else 0.42f
        }
        val strokeColor = if (strokeDp > 0.01f) {
            NativeResourcePool.withAlpha(accentColor, strokeAlpha)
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
    }

    private fun applyDividerGradient() {
        val strongA = when {
            pausedForBrowse -> 255
            cardFocused -> 255
            else -> 217
        }
        val midA = when {
            pausedForBrowse || cardFocused -> 158
            else -> 97
        }
        val whiteA = if (pausedForBrowse || cardFocused) 72 else 46
        val gd = (lastDividerDrawable ?: GradientDrawable()).apply {
            orientation = GradientDrawable.Orientation.RIGHT_LEFT
            colors = intArrayOf(
                Color.argb(strongA, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                Color.argb(midA, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                Color.argb(whiteA, 255, 255, 255),
                Color.TRANSPARENT
            )
            cornerRadius = dpF(999f)
        }
        lastDividerDrawable = gd
        headerDivider.background = gd
    }

    private fun applyProgressGradient() {
        val gd = (lastProgressDrawable ?: GradientDrawable()).apply {
            orientation = GradientDrawable.Orientation.RIGHT_LEFT
            colors = intArrayOf(
                NativeResourcePool.withAlpha(accentColor, 0.55f),
                accentColor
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
            (cardShell.layoutParams as? LayoutParams)?.height = LayoutParams.WRAP_CONTENT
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
        visibility == View.VISIBLE && !photoModeActive && !isHostPaused && !pausedForBrowse && autoRotateEnabled && activeTabs.size > 1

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
        if (count <= 1) return
        for (i in 0 until count) {
            val active = i == activeTabIdx
            val dot = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (active) accentColor else Color.argb(95, 255, 255, 255))
                }
            }
            tabDotsRow.addView(dot, LinearLayout.LayoutParams(dp(if (active) 7 else 5), dp(if (active) 7 else 5)).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            })
        }
    }

    private fun currentSubtitleText(tab: String): String {
        if (pausedForBrowse) return "وضع التصفح · ◀ ▶ لتبديل التبويب · OK للتفاصيل"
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
        "sacred" -> "تذكير يومي"
        "notes" -> "المهام الشخصية"
        "birthdays" -> "أعياد الميلاد والوفاة"
        "islamicEvents" -> "التقويم الهجري"
        "nationalEvents" -> "المناسبات الوطنية"
        "globalEvents" -> "المناسبات العالمية"
        else -> "أحدث العناوين"
    }

    private fun renderNormalTab(animate: Boolean) {
        val tab = getCurrentTabKey()
        val snap = snapshot ?: NativeDataEngine.getCachedSnapshotOrNull()
        val sp = SettingsStore.prefs(context)
        val uiFont = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTUI, "tajawal")
        val sacredFont = SettingsStore.getStringSafely(sp, SettingsStore.KEY_FONTSACRED, "amiri")
        val tfDisplay = NativeResourcePool.getFont(context, uiFont, bold = true)
        val tfBold = NativeResourcePool.getFont(context, uiFont, bold = true)
        val tfNorm = NativeResourcePool.getFont(context, uiFont, bold = false)
        val tfSacred = NativeResourcePool.getFont(context, sacredFont, bold = false)
        val eastern = SettingsStore.getStringSafely(sp, SettingsStore.KEY_CLOCKNUMERALS, "western") == "eastern"
        val use24 = SettingsStore.getBooleanSafely(sp, SettingsStore.KEY_USE24HOURCLOCK, false)

        // Header styled identically to .card-title / .card-subtitle in src/styles.css
        titleView.typeface = tfDisplay
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f * fontScale)
        titleView.setTextColor(accentColor)
        titleView.setShadowLayer(dpF(8f), 0f, dpF(2f), Color.argb(190, 0, 0, 0))
        titleView.text = tabTitle(tab)

        subtitleView.typeface = tfNorm
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f * fontScale)
        subtitleView.setTextColor(if (pausedForBrowse) accentColor else Color.argb(175, 241, 245, 249))
        subtitleView.setShadowLayer(dpF(6f), 0f, dpF(1f), Color.argb(175, 0, 0, 0))
        subtitleView.text = currentSubtitleText(tab)

        val locRaw = SettingsStore.getStringSafely(sp, SettingsStore.KEY_LOCATION, "")
        val loc = try { JSONObject(locRaw) } catch (_: Throwable) { JSONObject() }
        val lat = loc.optDouble("lat", 31.8667)
        val lon = loc.optDouble("lon", 35.45)
        val tz = loc.optString("timeZone", "auto")
        val method = SettingsStore.getIntSafely(sp, SettingsStore.KEY_PRAYERMETHOD, 4)
        val offsets = SettingsStore.getStringSafely(sp, SettingsStore.KEY_PRAYEROFFSETS, "{}")
        val hijriOffset = SettingsStore.getIntSafely(sp, SettingsStore.KEY_HIJRIOFFSETDAYS, 0)

        if (animate && isAttachedToWindow) {
            try {
                TransitionManager.beginDelayedTransition(
                    this,
                    ChangeBounds().setDuration(250L).setInterpolator(DecelerateInterpolator())
                )
            } catch (_: Throwable) { }
        }
        rowsContainer.removeAllViews()
        val rowTextShadowAlpha = if (cardNoBlur || cardAlpha <= 0.12f) 245 else 170
        val dividerColor = Color.argb(48, 255, 255, 255) // sharper 1dp horizontal row divider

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
                val w = snap?.weather
                if (w != null) {
                    entries.add(RowEntry("${w.cityName} — ${w.condition}", w.tempText, highlight = true))
                    entries.add(RowEntry(w.highLowText, "رطوبة ${w.humidity}% · رياح ${w.windKmh} كم/س"))
                    if (w.forecastDays.isNotEmpty()) {
                        for (fd in w.forecastDays.take(4)) {
                            entries.add(RowEntry("${fd.dayLabel} · ${fd.condition}", "${fd.highC}° / ${fd.lowC}°"))
                        }
                    } else {
                        entries.add(RowEntry("الرطوبة النسبية", "${w.humidity}%"))
                        entries.add(RowEntry("سرعة الرياح", "${w.windKmh} كم/س"))
                    }
                } else {
                    entries.add(RowEntry("جاري تحديث الطقس…", ""))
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
                for (n in list.take(4)) entries.add(RowEntry(n.headline, n.timeLabel, isNews = true))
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
                val item = snap?.sacred?.takeIf { it.isNotEmpty() }?.let { list ->
                    list[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % list.size]
                }
                if (item != null) {
                    entries.add(RowEntry(item.text, "", sacred = true))
                    if (item.reference.isNotBlank()) entries.add(RowEntry("— ${item.reference}", ""))
                } else {
                    entries.add(RowEntry("﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾", "", sacred = true))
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
                        if (txt.isNotBlank()) entries.add(RowEntry(txt, kind))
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

        // Render rows with thin 1dp bottom dividers and NO colored box around accented rows (exact web parity)
        for ((idx, item) in entries.withIndex()) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(2), (dp(6) * cardScale).toInt().coerceAtLeast(dp(4)), dp(2), (dp(6) * cardScale).toInt().coerceAtLeast(dp(4)))
            }
            val textColor = when {
                item.memorial -> Color.rgb(203, 213, 225) // #cbd5e1 calm slate silver
                item.highlight -> accentColor
                else -> Color.argb(242, 248, 250, 252)
            }
            val valueColor = when {
                item.memorial -> Color.rgb(203, 213, 225)
                item.highlight -> accentColor
                else -> Color.argb(228, 248, 250, 252)
            }
            val lTv = TextView(context).apply {
                text = NativeResourcePool.localizeDigits(item.left, eastern)
                typeface = if (item.sacred) tfSacred else if (item.highlight || item.memorial) tfBold else tfNorm
                setTextSize(TypedValue.COMPLEX_UNIT_SP, (if (item.sacred) 15.5f else if (item.isNews) 13.5f else 14f) * fontScale * cardScale.coerceIn(0.85f, 1.15f))
                setTextColor(textColor)
                setShadowLayer(dpF(8f), 0f, dpF(2f), Color.argb(rowTextShadowAlpha, 0, 0, 0))
                maxLines = if (item.sacred) 4 else if (item.isNews) 2 else 1
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
                setLineSpacing(dpF(2f), 1.0f)
            }
            row.addView(lTv, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            if (item.right.isNotBlank()) {
                val rTv = TextView(context).apply {
                    text = NativeResourcePool.localizeDigits(item.right, eastern)
                    typeface = if (item.highlight || item.memorial) tfBold else tfNorm
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f * fontScale * cardScale.coerceIn(0.85f, 1.15f))
                    setTextColor(valueColor)
                    setShadowLayer(dpF(8f), 0f, dpF(2f), Color.argb(rowTextShadowAlpha, 0, 0, 0))
                    maxLines = 1
                    includeFontPadding = false
                    setPadding(dp(10), 0, 0, 0)
                }
                row.addView(rTv, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
            }
            rowsContainer.addView(row, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

            // Thin 1dp divider between rows (none after last row)
            if (idx < entries.lastIndex) {
                val div = View(context).apply { setBackgroundColor(dividerColor) }
                rowsContainer.addView(div, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(1).coerceAtLeast(1)))
            }
        }

        renderDots()
        if (animate) {
            rowsContainer.alpha = 0f
            rowsContainer.translationY = dpF(12f)
            NativeResourcePool.runWithTemporaryLayer(rowsContainer) {
                alpha(1f).translationY(0f).setDuration(260L).setInterpolator(DecelerateInterpolator())
            }
        }
        requestLayout()
    }

    private data class RowEntry(
        val left: String,
        val right: String,
        val highlight: Boolean = false,
        val memorial: Boolean = false,
        val sacred: Boolean = false,
        val isNews: Boolean = false
    )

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

    private fun fetchRemoteBitmap(urlStr: String): Bitmap? {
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
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: Throwable) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Throwable) { }
        }
    }

    fun destroy() {
        try { progressAnim?.cancel() } catch (_: Throwable) { }
        try { photoAnim?.cancel() } catch (_: Throwable) { }
        progressAnim = null
        photoAnim = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncProgressPlayback()
    }

    override fun onDetachedFromWindow() {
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
