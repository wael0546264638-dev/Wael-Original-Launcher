package com.wael.tvlauncher.athan

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore

/**
 * Shared native builder for Adhan floating overlays (4 designs) and
 * button-free Reminder notification overlays (3 designs).
 * Used identically by AthanService, AthanActivity, and SettingsActivity live previews.
 */
object OverlayDesignBuilder {

    @JvmField
    val ADHAN_STYLES: List<Pair<String, String>> = listOf(
        "islamic-glass" to "البطاقة الإسلامية الزجاجية المزخرفة",
        "royal-gold" to "الإطار الذهبي الملكي",
        "modern-compact" to "البطاقة العصرية المدمجة",
        "top-bar" to "الشريط العائم العلوي الأنيق"
    )

    @JvmField
    val REMINDER_STYLES: List<Pair<String, String>> = listOf(
        "top-capsule" to "الكبسولة الزجاجية العلوية",
        "side-card" to "البطاقة الجانبية الهادئة",
        "adaptive-strip" to "الشريط الشفاف المتكيف"
    )

    @JvmStatic
    fun prayerArabic(prayer: String?): String {
        val p = prayer?.trim()?.lowercase() ?: return "الأذان"
        return when (p) {
            "fajr" -> "الفجر"
            "sunrise" -> "الشروق"
            "dhuhr", "zuhr" -> "الظهر"
            "asr" -> "العصر"
            "maghrib" -> "المغرب"
            "isha" -> "العشاء"
            else -> if (prayer.isBlank()) "الأذان" else prayer
        }
    }

    @JvmStatic
    fun getSelectedAdhanStyle(context: Context): String {
        val raw = SettingsStore.getStringSafely(
            SettingsStore.prefs(context),
            SettingsStore.KEY_ADHANOVERLAYSTYLE,
            "islamic-glass"
        )
        return if (ADHAN_STYLES.any { it.first == raw }) raw else "islamic-glass"
    }

    @JvmStatic
    fun getSelectedReminderStyle(context: Context): String {
        val raw = SettingsStore.getStringSafely(
            SettingsStore.prefs(context),
            SettingsStore.KEY_REMINDEROVERLAYSTYLE,
            "top-capsule"
        )
        return if (REMINDER_STYLES.any { it.first == raw }) raw else "top-capsule"
    }

    @JvmStatic
    fun windowGravityForAdhan(styleId: String): Int = Gravity.TOP or Gravity.CENTER_HORIZONTAL

    @JvmStatic
    fun windowTopOffsetDpForAdhan(styleId: String): Int = when (styleId) {
        "top-bar" -> 18
        "modern-compact" -> 28
        else -> 40
    }

    @JvmStatic
    fun windowGravityForReminder(styleId: String): Int = when (styleId) {
        "side-card" -> Gravity.TOP or Gravity.END
        else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
    }

    @JvmStatic
    fun windowTopOffsetDpForReminder(styleId: String): Int = when (styleId) {
        "adaptive-strip" -> 16
        "side-card" -> 26
        else -> 22
    }

    /**
     * Build one of the 4 Adhan floating card views.
     * Collects any looping wave animators into [animOut] so callers cancel them cleanly on hide.
     */
    @JvmStatic
    fun buildAdhanCard(
        context: Context,
        styleId: String,
        prayer: String?,
        time: String?,
        city: String?,
        accentColor: Int,
        animOut: MutableList<ObjectAnimator>? = null
    ): View {
        val d = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)
        val gold = Color.rgb(212, 175, 55)
        val arabicName = prayerArabic(prayer)
        val amiri = try {
            Typeface.createFromAsset(context.assets, "fonts/AmiriQuran-Regular.ttf")
        } catch (_: Throwable) {
            null
        }
        val metaText = listOfNotNull(
            time?.takeIf { it.isNotBlank() },
            city?.takeIf { it.isNotBlank() }
        ).joinToString("   ·   ")

        fun buildWave(barColor: Int, count: Int, hDp: Int): LinearLayout {
            return LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                for (i in 0 until count) {
                    val bar = View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(3), dp(hDp)).apply {
                            setMargins(dp(2), 0, dp(2), 0)
                        }
                        background = GradientDrawable().apply {
                            setColor(barColor)
                            cornerRadius = dp(2).toFloat()
                        }
                    }
                    addView(bar)
                    val anim = ObjectAnimator.ofFloat(bar, "scaleY", 0.35f, 1.35f, 0.35f).apply {
                        duration = 900L
                        repeatCount = ValueAnimator.INFINITE
                        startDelay = i * 85L
                        start()
                    }
                    animOut?.add(anim)
                }
            }
        }

        return when (styleId) {
            "royal-gold" -> {
                val outer = FrameLayout(context).apply {
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(Color.argb(248, 28, 22, 10), Color.argb(250, 12, 16, 14))
                    ).apply {
                        cornerRadius = dp(26).toFloat()
                        setStroke(dp(2), gold)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) elevation = dp(18).toFloat()
                }
                val inner = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    minimumWidth = dp(400)
                    setPadding(dp(36), dp(18), dp(36), dp(16))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(Color.argb(235, 18, 28, 22), Color.argb(245, 9, 14, 12))
                    ).apply {
                        cornerRadius = dp(22).toFloat()
                        setStroke(dp(1), Color.argb(145, 229, 193, 88))
                    }
                }
                inner.addView(TextView(context).apply {
                    text = "✦  ۞  ✦"
                    textSize = 18f
                    setTextColor(gold)
                    gravity = Gravity.CENTER
                })
                inner.addView(TextView(context).apply {
                    text = "حان الآن موعد الأذان"
                    textSize = 13.5f
                    setTextColor(Color.rgb(240, 210, 118))
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, dp(4), 0, dp(2))
                })
                inner.addView(TextView(context).apply {
                    text = "صلاة $arabicName"
                    textSize = 32f
                    setTextColor(Color.WHITE)
                    typeface = amiri ?: Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                })
                if (metaText.isNotBlank()) {
                    inner.addView(TextView(context).apply {
                        text = metaText
                        textSize = 14.5f
                        setTextColor(Color.rgb(228, 216, 178))
                        gravity = Gravity.CENTER
                        setPadding(0, dp(2), 0, 0)
                    })
                }
                inner.addView(buildWave(gold, 11, 14), LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) })
                inner.addView(TextView(context).apply {
                    text = "اضغط OK أو BACK للإغلاق"
                    textSize = 11.5f
                    setTextColor(Color.argb(180, 232, 220, 185))
                    gravity = Gravity.CENTER
                    setPadding(0, dp(8), 0, 0)
                })
                outer.addView(inner)
                outer
            }

            "modern-compact" -> {
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    setPadding(dp(22), dp(14), dp(22), dp(14))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(Color.argb(238, 16, 23, 38), Color.argb(242, (ar * 0.16 + 12).toInt(), (ag * 0.16 + 18).toInt(), (ab * 0.16 + 32).toInt()))
                    ).apply {
                        cornerRadius = dp(999).toFloat()
                        setStroke(dp(2), Color.argb(215, ar, ag, ab))
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) elevation = dp(14).toFloat()

                    val iconBadge = TextView(context).apply {
                        text = "🕌"
                        textSize = 26f
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(Color.argb(58, ar, ag, ab))
                            setStroke(dp(1), Color.argb(150, ar, ag, ab))
                        }
                        layoutParams = LinearLayout.LayoutParams(dp(54), dp(54)).apply { marginEnd = dp(16) }
                    }
                    addView(iconBadge)

                    val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                    col.addView(TextView(context).apply {
                        text = "حان الآن وقت صلاة $arabicName"
                        textSize = 20f
                        setTextColor(Color.WHITE)
                        typeface = Typeface.DEFAULT_BOLD
                    })
                    col.addView(TextView(context).apply {
                        text = if (metaText.isNotBlank()) "$metaText  ·  BACK للإغلاق" else "اضغط OK أو BACK للإغلاق"
                        textSize = 12.5f
                        setTextColor(Color.rgb(203, 213, 225))
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    })
                    addView(col, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        marginEnd = dp(18)
                    })
                    addView(buildWave(accentColor, 6, 18))
                }
            }

            "top-bar" -> {
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    minimumWidth = dp(620)
                    setPadding(dp(28), dp(12), dp(28), dp(12))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.RIGHT_LEFT,
                        intArrayOf(Color.argb(232, 10, 15, 28), Color.argb(242, 16, 22, 38), Color.argb(232, 10, 15, 28))
                    ).apply {
                        cornerRadius = dp(18).toFloat()
                        setStroke(dp(1), Color.argb(210, 212, 175, 55))
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) elevation = dp(12).toFloat()

                    addView(TextView(context).apply {
                        text = "۞"
                        textSize = 22f
                        setTextColor(gold)
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = dp(12)
                        }
                    })
                    addView(TextView(context).apply {
                        text = "صلاة $arabicName"
                        textSize = 22f
                        setTextColor(Color.WHITE)
                        typeface = amiri ?: Typeface.DEFAULT_BOLD
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = dp(14)
                        }
                    })
                    addView(TextView(context).apply {
                        text = if (metaText.isNotBlank()) "حيّ على الصلاة  ·  $metaText" else "حيّ على الصلاة"
                        textSize = 14f
                        setTextColor(Color.rgb(229, 193, 88))
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    addView(buildWave(gold, 7, 16), LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(14) })
                    addView(TextView(context).apply {
                        text = "OK / BACK"
                        textSize = 11.5f
                        setTextColor(Color.argb(190, 203, 213, 225))
                    })
                }
            }

            else -> { // "islamic-glass"
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    minimumWidth = dp(380)
                    setPadding(dp(36), dp(22), dp(36), dp(18))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(Color.argb(232, 19, 28, 48), Color.argb(242, 8, 14, 27))
                    ).apply {
                        cornerRadius = dp(26).toFloat()
                        setStroke(dp(2), Color.argb(230, 212, 175, 55))
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) elevation = dp(14).toFloat()

                    addView(TextView(context).apply {
                        text = "۞"
                        textSize = 24f
                        setTextColor(gold)
                        gravity = Gravity.CENTER
                    })
                    addView(TextView(context).apply {
                        text = "حان الآن وقت الصلاة"
                        textSize = 13.5f
                        setTextColor(Color.rgb(229, 193, 88))
                        letterSpacing = 0.05f
                        gravity = Gravity.CENTER
                    })
                    addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(76), dp(2)).apply { topMargin = dp(8) }
                        setBackgroundColor(Color.argb(110, 212, 175, 55))
                    })
                    addView(TextView(context).apply {
                        text = "صلاة $arabicName"
                        textSize = 31f
                        setTextColor(Color.WHITE)
                        typeface = amiri ?: Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        setPadding(0, dp(4), 0, dp(2))
                    })
                    if (metaText.isNotBlank()) {
                        addView(TextView(context).apply {
                            text = metaText
                            textSize = 15f
                            setTextColor(Color.rgb(214, 224, 236))
                            gravity = Gravity.CENTER
                        })
                    }
                    addView(buildWave(gold, 9, 14), LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(10) })
                    addView(TextView(context).apply {
                        text = "اضغط OK أو BACK للإغلاق"
                        textSize = 11.5f
                        setTextColor(Color.argb(180, 203, 213, 225))
                        gravity = Gravity.CENTER
                        setPadding(0, dp(10), 0, 0)
                    })
                }
            }
        }
    }

    /**
     * Build one of the 3 Reminder notification views.
     * STRICT: Zero internal buttons — closes immediately with KEYCODE_BACK.
     */
    @JvmStatic
    fun buildReminderCard(
        context: Context,
        styleId: String,
        title: String,
        body: String,
        meta: String?,
        accentColor: Int
    ): View {
        val d = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val ar = Color.red(accentColor)
        val ag = Color.green(accentColor)
        val ab = Color.blue(accentColor)

        return when (styleId) {
            "side-card" -> {
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    minimumWidth = dp(300)
                    setPadding(dp(22), dp(14), dp(22), dp(14))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(Color.argb(236, 15, 22, 36), Color.argb(242, 10, 15, 26))
                    ).apply {
                        cornerRadius = dp(18).toFloat()
                        setStroke(dp(2), Color.argb(175, ar, ag, ab))
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) elevation = dp(12).toFloat()

                    addView(TextView(context).apply {
                        text = "🔔  $title"
                        textSize = 13.5f
                        setTextColor(accentColor)
                        typeface = Typeface.DEFAULT_BOLD
                    })
                    addView(TextView(context).apply {
                        text = body
                        textSize = 18f
                        setTextColor(Color.WHITE)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(0, dp(4), 0, dp(2))
                    })
                    if (!meta.isNullOrBlank()) {
                        addView(TextView(context).apply {
                            text = meta
                            textSize = 12.5f
                            setTextColor(Color.rgb(186, 200, 220))
                        })
                    }
                }
            }

            "adaptive-strip" -> {
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    minimumWidth = dp(480)
                    setPadding(dp(24), dp(10), dp(24), dp(10))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.RIGHT_LEFT,
                        intArrayOf(
                            Color.argb(185, (ar * 0.22 + 12).toInt(), (ag * 0.22 + 16).toInt(), (ab * 0.22 + 28).toInt()),
                            Color.argb(215, 10, 15, 26),
                            Color.argb(185, (ar * 0.22 + 12).toInt(), (ag * 0.22 + 16).toInt(), (ab * 0.22 + 28).toInt())
                        )
                    ).apply {
                        cornerRadius = dp(16).toFloat()
                        setStroke(dp(1), Color.argb(190, ar, ag, ab))
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) elevation = dp(8).toFloat()

                    addView(TextView(context).apply {
                        text = "🔔"
                        textSize = 18f
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = dp(10)
                        }
                    })
                    addView(TextView(context).apply {
                        text = "$title — $body"
                        textSize = 15.5f
                        setTextColor(Color.WHITE)
                        typeface = Typeface.DEFAULT_BOLD
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    if (!meta.isNullOrBlank()) {
                        addView(TextView(context).apply {
                            text = meta
                            textSize = 12.5f
                            setTextColor(accentColor)
                            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                marginStart = dp(12)
                            }
                        })
                    }
                }
            }

            else -> { // "top-capsule"
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    setPadding(dp(22), dp(11), dp(22), dp(11))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(Color.argb(228, 18, 26, 44), Color.argb(236, 11, 17, 30))
                    ).apply {
                        cornerRadius = dp(999).toFloat()
                        setStroke(dp(2), Color.argb(200, ar, ag, ab))
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) elevation = dp(12).toFloat()

                    addView(TextView(context).apply {
                        text = "🔔"
                        textSize = 20f
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = dp(12)
                        }
                    })
                    val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                    col.addView(TextView(context).apply {
                        text = title
                        textSize = 12.5f
                        setTextColor(accentColor)
                        typeface = Typeface.DEFAULT_BOLD
                    })
                    col.addView(TextView(context).apply {
                        text = if (!meta.isNullOrBlank()) "$body  ·  $meta" else body
                        textSize = 16f
                        setTextColor(Color.WHITE)
                        typeface = Typeface.DEFAULT_BOLD
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    })
                    addView(col)
                }
            }
        }
    }
}
