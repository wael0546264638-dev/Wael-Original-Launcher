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
import android.widget.FrameLayout
import android.widget.GridView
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
            numColumns = 6
            verticalSpacing = dp(12)
            horizontalSpacing = dp(12)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            adapter = object : BaseAdapter() {
                override fun getCount() = apps.size
                override fun getItem(pos: Int) = apps[pos]
                override fun getItemId(pos: Int) = pos.toLong()
                override fun getView(pos: Int, convertView: View?, parent: ViewGroup?): View {
                    val tv = (convertView as? TextView) ?: TextView(this@AppsGridActivity)
                    val ri = apps[pos]
                    tv.text = ri.loadLabel(pm).toString()
                    tv.gravity = Gravity.CENTER
                    tv.setPadding(dp(8), dp(8), dp(8), dp(8))
                    tv.textSize = 12f
                    return tv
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