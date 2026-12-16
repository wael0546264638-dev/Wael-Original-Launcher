package com.wael.tvlauncher

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import android.webkit.WebView
import com.wael.tvlauncher.home.HomeModule
import com.wael.tvlauncher.shared.SettingsStore
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var root: FrameLayout
    private lateinit var topBar: LinearLayout
    private lateinit var toolsPopup: LinearLayout
    private lateinit var dock: LinearLayout

    private var arrowLeft: Button? = null
    private var arrowRight: Button? = null

    private var cardGhost: View? = null
    private var adhkarGhost: View? = null

    private val dockApps = mutableListOf<ResolveInfo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.ensureDefaults(this)

        window.decorView.setBackgroundColor(Color.BLACK)

        root = FrameLayout(this)

        webView = HomeModule.createWebView(
            this,
            { json -> runOnUiThread { applyRect(json, true) } },
            { json -> runOnUiThread { applyRect(json, false) } }
        )
        root.addView(webView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        // Top bar (visual right fixed).
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        topBar.addView(pill("التطبيقات") { startActivity(Intent(this, AppsGridActivity::class.java)) })
        topBar.addView(pill("الإعدادات") { startActivity(Intent(this, SettingsActivity::class.java)) })
        topBar.addView(pill("إعدادات الجهاز") { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) })
        val toolsBtn = pill("الأدوات") { toggleTools() }
        topBar.addView(toolsBtn)

        root.addView(topBar, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.TOP })

        // Tools popup (horizontal).
        toolsPopup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding(dp(12), dp(4), dp(12), dp(4))
        }
        toolsPopup.addView(pill("المصحف") { openDetail("quran") })
        toolsPopup.addView(pill("الحديث") { openDetail("hadith") })
        toolsPopup.addView(pill("الإذاعة") { openDetail("radio") })
        toolsPopup.addView(pill("الواي فاي") { startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) })

        root.addView(toolsPopup, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.TOP; topMargin = dp(56) })

        // Dock.
        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        root.addView(dock, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.BOTTOM; bottomMargin = dp(96) })

        // Card tab flip arrows.
        arrowLeft = Button(this).apply {
            text = "◄"
            isAllCaps = false
            setOnClickListener { flipCard("prev") }
        }
        arrowRight = Button(this).apply {
            text = "►"
            isAllCaps = false
            setOnClickListener { flipCard("next") }
        }
        root.addView(arrowLeft, FrameLayout.LayoutParams(dp(48), dp(48)))
        root.addView(arrowRight, FrameLayout.LayoutParams(dp(48), dp(48)))

        // Ghost focus overlays.
        cardGhost = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isFocusable = true
            isFocusableInTouchMode = true
        }
        root.addView(cardGhost, FrameLayout.LayoutParams(1, 1))
        adhkarGhost = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isFocusable = true
            isFocusableInTouchMode = true
        }
        root.addView(adhkarGhost, FrameLayout.LayoutParams(1, 1))

        setContentView(root)

        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")

        buildDock()
        ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this))

        FocusEngine.wireChain((0 until topBar.childCount).map { topBar.getChildAt(it) })
        FocusEngine.wireChain((0 until toolsPopup.childCount).map { toolsPopup.getChildAt(it) })
        FocusEngine.wireChain((0 until dock.childCount).map { dock.getChildAt(it) })

        // Initial focus: first top bar button.
        topBar.getChildAt(0)?.requestFocus()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun pill(label: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.id = View.generateViewId()
        b.text = label
        b.isAllCaps = false
        b.setOnClickListener { onClick() }
        b.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(6), dp(2), dp(6), dp(2)) }
        return b
    }

    private fun toggleTools() {
        if (toolsPopup.visibility == View.VISIBLE) {
            toolsPopup.visibility = View.GONE
        } else {
            toolsPopup.visibility = View.VISIBLE
            toolsPopup.getChildAt(0)?.requestFocus()
        }
    }

    private fun openDetail(type: String) {
        val i = Intent(this, DetailActivity::class.java)
        i.putExtra("type", type)
        startActivity(i)
    }

    private fun buildDock() {
        dock.removeAllViews()
        dockApps.clear()
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val list = pm.queryIntentActivities(intent, 0)
        val chosen = list.take(8)
        dockApps.addAll(chosen)
        for (ri in chosen) {
            val btn = ImageButton(this)
            btn.setImageDrawable(ri.loadIcon(pm))
            btn.contentDescription = ri.loadLabel(pm).toString()
            btn.setOnClickListener {
                try {
                    val launch = pm.getLaunchIntentForPackage(ri.activityInfo.packageName)
                    if (launch != null) startActivity(launch)
                } catch (_: Throwable) { }
            }
            btn.setOnLongClickListener {
                showDockMenu(ri)
                true
            }
            btn.id = View.generateViewId()
            btn.layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply {
                setMargins(dp(4), dp(2), dp(4), dp(2))
            }
            dock.addView(btn)
        }
    }

    private fun showDockMenu(ri: ResolveInfo) {
        val pm = packageManager
        val pkg = ri.activityInfo.packageName
        val labels = arrayOf("تحريك", "إزالة", "معلومات", "إلغاء تثبيت")
        android.app.AlertDialog.Builder(this)
            .setTitle(ri.loadLabel(pm))
            .setItems(labels) { _, which ->
                when (which) {
                    0 -> Toast.makeText(this, "تحريك غير مفعل", Toast.LENGTH_SHORT).show()
                    1 -> {
                        // remove from dock view
                        for (i in 0 until dock.childCount) {
                            val v = dock.getChildAt(i)
                            if (v is ImageButton && v.contentDescription == ri.loadLabel(pm).toString()) {
                                dock.removeViewAt(i)
                                break
                            }
                        }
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
    }

    private fun applyRect(json: String, isCard: Boolean) {
        try {
            val o = JSONObject(json)
            val x = o.optDouble("x", 0.0).toInt()
            val y = o.optDouble("y", 0.0).toInt()
            val w = o.optDouble("w", 1.0).coerceAtLeast(1.0).toInt()
            val h = o.optDouble("h", 1.0).coerceAtLeast(1.0).toInt()
            val v = if (isCard) cardGhost else adhkarGhost
            val lp = FrameLayout.LayoutParams(w, h)
            lp.leftMargin = x
            lp.topMargin = y
            v?.layoutParams = lp
            v?.requestLayout()
            if (isCard) {
                val alp = FrameLayout.LayoutParams(dp(48), dp(48))
                alp.leftMargin = (x - dp(52)).coerceAtLeast(0)
                alp.topMargin = y + (h / 2) - dp(24)
                arrowLeft?.layoutParams = alp
                arrowLeft?.requestLayout()
                val rlp = FrameLayout.LayoutParams(dp(48), dp(48))
                rlp.leftMargin = x + w + dp(4)
                rlp.topMargin = y + (h / 2) - dp(24)
                arrowRight?.layoutParams = rlp
                arrowRight?.requestLayout()
            }
        } catch (_: Throwable) { }
    }

    private fun flipCard(dir: String) {
        try {
            webView.evaluateJavascript(
                "window.__onHomeFlip && window.__onHomeFlip('$dir');",
                null
            )
        } catch (_: Throwable) { }
    }

    override fun onResume() {
        super.onResume()
        // Keep the WebView passive: do not request focus.
    }
}