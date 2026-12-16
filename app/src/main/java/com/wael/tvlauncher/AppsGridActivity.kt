package com.wael.tvlauncher

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.AbsListView
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class AppsGridActivity : Activity() {
    private val apps = mutableListOf<ResolveInfo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        apps.addAll(pm.queryIntentActivities(intent, 0))

        val root = FrameLayout(this)
        val grid = GridView(this).apply {
            numColumns = 4
            verticalSpacing = dp(12)
            horizontalSpacing = dp(12)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            adapter = object : BaseAdapter() {
                override fun getCount() = apps.size
                override fun getItem(pos: Int) = apps[pos]
                override fun getItemId(pos: Int) = pos.toLong()
                override fun getView(pos: Int, convertView: View?, parent: ViewGroup?): View {
                    val container = (convertView as? LinearLayout) ?: LinearLayout(this@AppsGridActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                    }
                    container.removeAllViews()
                    val ri = apps[pos]
                    val pm = this@AppsGridActivity.packageManager
                    val icon = try { ri.activityInfo.loadIcon(pm) } catch (_: Throwable) { null }
                    val iv = ImageView(this@AppsGridActivity).apply {
                        setImageDrawable(icon)
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
                    }
                    val tv = TextView(this@AppsGridActivity).apply {
                        text = ri.loadLabel(pm).toString()
                        gravity = Gravity.CENTER
                        textSize = 12f
                        maxLines = 1
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    }
                    container.addView(iv)
                    container.addView(tv)
                    container.layoutParams = AbsListView.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(92)
                    )
                    // rounded corners background
                    val bg = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(12).toFloat()
                        setColor(Color.argb(60, 22, 28, 42))
                    }
                    container.background = bg
                    return container
                }
            }
            setOnItemClickListener { _, _, pos, _ ->
                val ri = apps[pos]
                try {
                    val launch = pm.getLaunchIntentForPackage(ri.activityInfo.packageName)
                    if (launch != null) startActivity(launch)
                } catch (_: Throwable) { }
            }
            setOnItemLongClickListener { _, _, pos, _ ->
                val ri = apps[pos]
                val pkg = ri.activityInfo.packageName
                val labels = arrayOf("إضافة/إزالة مفضلة", "فتح", "معلومات", "إلغاء تثبيت")
                android.app.AlertDialog.Builder(this@AppsGridActivity)
                    .setTitle(ri.loadLabel(pm))
                    .setItems(labels) { _, which ->
                        when (which) {
                            0 -> Toast.makeText(this@AppsGridActivity, "مفضلة", Toast.LENGTH_SHORT).show()
                            1 -> {
                                try {
                                    val launch = pm.getLaunchIntentForPackage(pkg)
                                    if (launch != null) startActivity(launch)
                                } catch (_: Throwable) { }
                            }
                            2 -> {
                                try {
                                    startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:$pkg")
                                    })
                                } catch (_: Throwable) { }
                            }
                            3 -> {
                                try {
                                    startActivity(Intent(Intent.ACTION_DELETE).apply {
                                        data = Uri.parse("package:$pkg")
                                    })
                                } catch (_: Throwable) { }
                            }
                        }
                    }
                    .show()
                true
            }
        }
        root.addView(grid, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}