package com.wael.tvlauncher

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.wael.tvlauncher.shared.SettingsStore

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.ensureDefaults(this)

        val root = FrameLayout(this)
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        val title = TextView(this).apply {
            text = "الإعدادات"
            textSize = 22f
            setPadding(0, 0, 0, dp(12))
        }
        col.addView(title)

        val sections = listOf(
            "المدينة والوقت", "الخلفية والثيم", "الساعة", "التبويبات", "البطاقة",
            "السلاسة والأداء", "الظلال والتوهج", "البطاقة المصورة", "الأصوات",
            "الملاحظات والمواليد", "الأخبار", "المباريات", "القرآن والحديث",
            "الخط", "الإذاعة", "الأذان", "العرض/الماركي"
        )
        for ((i, name) in sections.withIndex()) {
            val tv = TextView(this).apply {
                text = "${i + 1}. $name"
                textSize = 16f
                setPadding(dp(8), dp(10), dp(8), dp(10))
            }
            col.addView(tv)
        }

        scroll.addView(col)
        root.addView(scroll, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}