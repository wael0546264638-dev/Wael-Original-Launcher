package com.wael.tvlauncher.screensaver

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.NativeResourcePool
import com.wael.tvlauncher.shared.SettingsStore
import kotlin.math.roundToInt

/**
 * Native rendering of the screensaver adhkar capsule (1:1 with .adhkar-pill),
 * driven by its own isolated screensaverAdhkarAlpha setting and AdaptivePalette tokens.
 */
class NativeScreensaverAdhkar(private val context: Context) {

    val view: LinearLayout

    private val titleTv: TextView
    private val metaTv: TextView
    private val iconIv: ImageView
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sp: SharedPreferences get() = SettingsStore.prefs(context)
    private var accentColor: Int = SettingsStore.resolveAccentColor(context)

    private fun screenH(): Float = context.resources.displayMetrics.heightPixels / context.resources.displayMetrics.density
    private fun screenW(): Float = context.resources.displayMetrics.widthPixels / context.resources.displayMetrics.density
    private fun clampPx(min: Float, value: Float, max: Float): Int = value.coerceIn(min, max).roundToInt()

    init {
        view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            minimumHeight = dp(52)
            setPadding(
                dp(clampPx(14f, screenW() * 0.015f, 18f)),
                dp(clampPx(8f, screenH() * 0.012f, 11f)),
                dp(clampPx(14f, screenW() * 0.015f, 18f)),
                dp(clampPx(8f, screenH() * 0.012f, 11f))
            )
        }

        iconIv = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(10) }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageDrawable(CrescentIconDrawable(accentColor))
        }

        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }
        titleTv = TextView(context).apply {
            text = "أذكار الصباح والمساء"
            textSize = 14f
            typeface = NativeResourcePool.getThmanyahFont(context, "bold")
            includeFontPadding = true
            setTextColor(Color.parseColor("#F8FAFC"))
            setShadowLayer(dpF(5f), 0f, dpF(1f), Color.argb(140, 0, 0, 0))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        metaTv = TextView(context).apply {
            text = "اضغط موافق"
            textSize = 12f
            typeface = NativeResourcePool.getThmanyahFont(context, "regular")
            includeFontPadding = true
            setTextColor(Color.argb(200, 241, 245, 249))
            setShadowLayer(dpF(4f), 0f, dpF(1f), Color.argb(130, 0, 0, 0))
            setPadding(0, dp(2), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        col.addView(titleTv)
        col.addView(metaTv)
        view.addView(iconIv)
        view.addView(col)
        applySettingsImpl()
    }

    fun setAccentColor(color: Int) {
        mainHandler.post {
            if (accentColor != color) {
                accentColor = color
                applySettingsImpl()
            }
        }
    }

    fun hydrateNow(title: String, meta: String) {
        if (title.isNotBlank()) titleTv.text = title
        if (meta.isNotBlank()) metaTv.text = meta
    }

    fun updateAdhkar(title: String, meta: String) {
        if (title.isNotBlank()) SettingsStore.saveNativeAdhkar(context, title, meta)
        mainHandler.post {
            if (title.isNotBlank() && titleTv.text.toString() != title) titleTv.text = title
            if (meta.isNotBlank() && metaTv.text.toString() != meta) metaTv.text = meta
        }
    }

    fun applySettings() {
        mainHandler.post { applySettingsImpl() }
    }

    private fun applySettingsImpl() {
        accentColor = SettingsStore.resolveAccentColor(context)
        val pal = SettingsStore.resolveAdaptivePalette(context)
        val aAlpha = SettingsStore.getFloatSafely(sp, SettingsStore.KEY_SCREENSAVERADHKARALPHA, 0.78f).coerceIn(0f, 1f)
        val isTransparent = aAlpha <= 0.005f
        iconIv.setImageDrawable(CrescentIconDrawable(pal.accent))
        titleTv.setTextColor(pal.text)
        metaTv.setTextColor(pal.sub)
        view.background = if (isTransparent) {
            null
        } else {
            GradientDrawable().apply {
                cornerRadius = dpF(14f)
                setColor(NativeResourcePool.withAlpha(pal.panel, aAlpha))
                setStroke(dp(1), NativeResourcePool.withAlpha(pal.accent, (aAlpha * 0.30f).coerceIn(0.08f, 0.38f)))
            }
        }
    }

    fun destroy() { }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * context.resources.displayMetrics.density

    private class CrescentIconDrawable(color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            this.color = color
        }
        private val path = Path()

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return
            val s = minOf(b.width(), b.height()) / 24f
            canvas.save()
            canvas.translate(b.left.toFloat(), b.top.toFloat())
            canvas.scale(s, s)
            path.reset()
            // Clean closed crescent matching Home's SvgSlotIconDrawable("islamicEvents")
            path.moveTo(20.3f, 13.8f)
            path.cubicTo(19.1f, 17.9f, 15.3f, 21f, 10.8f, 21f)
            path.cubicTo(5.9f, 21f, 2f, 17.1f, 2f, 12.2f)
            path.cubicTo(2f, 7.6f, 5.1f, 3.8f, 9.2f, 2.7f)
            path.cubicTo(8.3f, 4.1f, 7.8f, 5.8f, 7.8f, 7.6f)
            path.cubicTo(7.8f, 12.4f, 11.7f, 16.3f, 16.5f, 16.3f)
            path.cubicTo(17.9f, 16.3f, 19.2f, 15.9f, 20.3f, 15.2f)
            path.close()
            canvas.drawPath(path, paint)
            canvas.restore()
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
