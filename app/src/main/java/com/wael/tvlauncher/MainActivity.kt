package com.wael.tvlauncher

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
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

    private var cardRectReady = false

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

        // Top bar (visual right in RTL).
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        topBar.addView(glassPill("التطبيقات", "\uD83D\uDCF1") { startActivity(Intent(this@MainActivity, AppsGridActivity::class.java)) })
        topBar.addView(glassPill("الإعدادات", "\u2699\uFE0F") { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) })
        topBar.addView(glassPill("إعدادات الجهاز", "\uD83D\uDCFA") { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) })
        val toolsBtn = glassPill("الأدوات", "\uD83E\uDDF0") { toggleTools() }
        topBar.addView(toolsBtn)

        root.addView(topBar, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.TOP or Gravity.START })

        // Tools popup (horizontal, opens leftward visually).
        toolsPopup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding(dp(12), dp(4), dp(12), dp(4))
        }
        toolsPopup.addView(glassPill("المصحف", "\uD83D\uDCD6") { openDetail("quran") })
        toolsPopup.addView(glassPill("الحديث", "\uD83D\uDCDC") { openDetail("hadith") })
        toolsPopup.addView(glassPill("الإذاعة", "\uD83D\uDCFB") { openDetail("radio") })
        toolsPopup.addView(glassPill("الواي فاي", "\uD83D\uDCF6") { startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) })

        root.addView(toolsPopup, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.TOP or Gravity.START; topMargin = dp(56) })

        // Dock (glass container, above bottom chrome).
        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.argb(70, 20, 24, 40))
                setStroke(dp(1), Color.argb(90, 255, 255, 255))
            }
        }
        root.addView(dock, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; bottomMargin = dp(80) })

        // Card tab flip arrows.
        arrowLeft = Button(this).apply {
            text = "\u25C4"
            isAllCaps = false
            setOnClickListener { flipCard("prev") }
        }
        arrowRight = Button(this).apply {
            text = "\u25BA"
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
            setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    val first = firstDockChild()
                    if (first != null) {
                        dock.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                        first.requestFocus()
                        return@setOnKeyListener true
                    }
                }
                false
            }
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

        // Initial focus.
        topBar.getChildAt(0)?.requestFocus()

        // D-Pad down handlers on top bar buttons (fallback before card rect arrives).
        for (i in 0 until topBar.childCount) {
            val btn = topBar.getChildAt(i)
            btn.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    if (!cardRectReady) {
                        val first = firstDockChild()
                        if (first != null) {
                            dock.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                            first.requestFocus()
                            return@setOnKeyListener true
                        }
                    }
                }
                false
            }
        }

        updateFocusChains()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun firstDockChild(): View? = if (dock.childCount > 0) dock.getChildAt(0) else null

    private fun glassPill(label: String, icon: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.id = View.generateViewId()
        b.text = "$icon  $label"
        b.isAllCaps = false
        b.setOnClickListener { onClick() }
        b.gravity = Gravity.CENTER
        b.setPadding(dp(14), dp(8), dp(14), dp(8))
        b.textSize = 13f
        b.setTextColor(Color.WHITE)
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
            setColor(Color.argb(80, 255, 255, 255))
            setStroke(dp(1), Color.argb(110, 255, 255, 255))
        }
        b.background = bg
        b.elevation = dp(3).toFloat()
        b.setOnFocusChangeListener { v, hasFocus ->
            val d = v.background as? GradientDrawable ?: return@setOnFocusChangeListener
            if (hasFocus) {
                d.setColor(Color.argb(170, 100, 180, 255))
                d.setStroke(dp(2), Color.argb(230, 100, 180, 255))
                v.scaleX = 1.06f
                v.scaleY = 1.06f
            } else {
                d.setColor(Color.argb(80, 255, 255, 255))
                d.setStroke(dp(1), Color.argb(110, 255, 255, 255))
                v.scaleX = 1f
                v.scaleY = 1f
            }
        }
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
            val icon = ri.loadIcon(pm)
            btn.setImageDrawable(icon)
            btn.contentDescription = ri.loadLabel(pm).toString()
            btn.scaleType = ImageView.ScaleType.CENTER_CROP
            btn.setPadding(dp(6), dp(6), dp(6), dp(6))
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
            btn.layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply {
                setMargins(dp(4), dp(2), dp(4), dp(2))
            }
            btn.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    val color = dominantColor(icon)
                    val glow = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.argb(150, Color.red(color), Color.green(color), Color.blue(color)))
                    }
                    v.background = glow
                    v.scaleX = 1.12f
                    v.scaleY = 1.12f
                    v.elevation = dp(6).toFloat()
                } else {
                    v.background = null
                    v.scaleX = 1f
                    v.scaleY = 1f
                    v.elevation = 0f
                }
            }
            dock.addView(btn)
        }
        updateFocusChains()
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
                        for (i in 0 until dock.childCount) {
                            val v = dock.getChildAt(i)
                            if (v is ImageButton && v.contentDescription == ri.loadLabel(pm).toString()) {
                                dock.removeViewAt(i)
                                break
                            }
                        }
                        updateFocusChains()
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
                if (!cardRectReady && w > 4 && h > 4) {
                    cardRectReady = true
                    updateFocusChains()
                }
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

    private fun updateFocusChains() {
        val topCount = topBar.childCount
        val lastTop = if (topCount > 0) topBar.getChildAt(topCount - 1) else null
        val firstDock = firstDockChild()
        val cardId = cardGhost?.id ?: View.NO_ID
        val dockId = firstDock?.id ?: View.NO_ID

        // Top bar buttons: down -> card (if ready) else dock.
        for (i in 0 until topCount) {
            val btn = topBar.getChildAt(i)
            btn.nextFocusDownId = if (cardRectReady) cardId else dockId
            btn.nextFocusUpId = View.NO_ID
            if (i > 0) btn.nextFocusLeftId = topBar.getChildAt(i - 1).id else btn.nextFocusLeftId = View.NO_ID
            if (i < topCount - 1) btn.nextFocusRightId = topBar.getChildAt(i + 1).id else btn.nextFocusRightId = View.NO_ID
        }

        // Tools popup chain (horizontal).
        for (i in 0 until toolsPopup.childCount) {
            val v = toolsPopup.getChildAt(i)
            v.nextFocusLeftId = if (i > 0) toolsPopup.getChildAt(i - 1).id else View.NO_ID
            v.nextFocusRightId = if (i < toolsPopup.childCount - 1) toolsPopup.getChildAt(i + 1).id else View.NO_ID
            v.nextFocusUpId = View.NO_ID
            v.nextFocusDownId = View.NO_ID
        }

        // Card ghost.
        cardGhost?.let { cg ->
            cg.nextFocusUpId = lastTop?.id ?: View.NO_ID
            cg.nextFocusDownId = dockId
            cg.nextFocusLeftId = View.NO_ID
            cg.nextFocusRightId = View.NO_ID
        }
        adhkarGhost?.let { ag ->
            ag.nextFocusUpId = cardId
            ag.nextFocusDownId = dockId
            ag.nextFocusLeftId = View.NO_ID
            ag.nextFocusRightId = View.NO_ID
        }

        // Dock children.
        for (i in 0 until dock.childCount) {
            val v = dock.getChildAt(i)
            v.nextFocusUpId = if (cardRectReady) cardId else (lastTop?.id ?: View.NO_ID)
            v.nextFocusDownId = View.NO_ID
            v.nextFocusLeftId = if (i > 0) dock.getChildAt(i - 1).id else View.NO_ID
            v.nextFocusRightId = if (i < dock.childCount - 1) dock.getChildAt(i + 1).id else View.NO_ID
        }
    }

    private fun flipCard(dir: String) {
        try {
            webView.evaluateJavascript(
                "window.__onHomeFlip && window.__onHomeFlip('$dir');",
                null
            )
        } catch (_: Throwable) { }
    }

    private fun dominantColor(d: Drawable): Int {
        return try {
            val size = dp(32).coerceAtLeast(8)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            val small = Bitmap.createScaledBitmap(bmp, 16, 16, true)
            var best = Color.GRAY
            var bestScore = -1f
            for (y in 0 until small.height) {
                for (x in 0 until small.width) {
                    val c = small.getPixel(x, y)
                    if (Color.alpha(c) < 128) continue
                    val hsv = FloatArray(3)
                    Color.colorToHSV(c, hsv)
                    val score = hsv[1] * hsv[2]
                    if (score > bestScore) {
                        bestScore = score
                        best = c
                    }
                }
            }
            best
        } catch (_: Throwable) {
            Color.GRAY
        }
    }

    override fun onResume() {
        super.onResume()
    }
}