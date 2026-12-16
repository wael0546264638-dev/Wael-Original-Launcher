package com.wael.tvlauncher

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView

class DetailActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val type = intent.getStringExtra("type") ?: ""
        val root = FrameLayout(this)
        root.setBackgroundColor(android.graphics.Color.BLACK)
        val tv = TextView(this).apply {
            text = "التفاصيل: $type"
            textSize = 20f
            gravity = Gravity.CENTER
        }
        root.addView(tv, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)
    }

    override fun onBackPressed() {
        finish()
    }
}