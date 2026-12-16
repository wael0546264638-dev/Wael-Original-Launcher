package com.wael.tvlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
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
import android.widget.EditText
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
    private lateinit var toolsInline: LinearLayout
    private lateinit var dock: LinearLayout

    private var accentColor: Int = Color.rgb(56, 189, 248)

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            runOnUiThread {
                try { webView.reload() } catch (_: Throwable) { }
                try { buildDock() } catch (_: Throwable) { }
                try { ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this@MainActivity), accentColor) } catch (_: Throwable) { }
                try { com.wael.tvlauncher.athan.AthanScheduler.scheduleAll(this@MainActivity) } catch (_: Throwable) { }
                try { com.wael.tvlauncher.LiveDataSyncService.schedule(this@MainActivity) } catch (_: Throwable) { }
                try { com.wael.tvlauncher.LiveDataSyncService.syncWeather(this@MainActivity) } catch (_: Throwable) { }
            }
        }
    }

    private var arrowLeft: Button? = null
    private var arrowRight: Button? = null
    private var toolsBtn: Button? = null

    private var cardGhost: View? = null
    private var adhkarGhost: View? = null

    private val dockApps = mutableListOf<ResolveInfo>()

    private var cardRectReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.ensureDefaults(this)

        try { com.wael.tvlauncher.athan.AthanScheduler.scheduleAll(this) } catch (t: Throwable) { }
        try { com.wael.tvlauncher.LiveDataSyncService.schedule(this) } catch (t: Throwable) { }
        try { com.wael.tvlauncher.LiveDataSyncService.syncWeather(this) } catch (t: Throwable) { }

        window.decorView.setBackgroundColor(Color.BLACK)

        root = FrameLayout(this)

        webView = HomeModule.createWebView(
            this,
            { json -> runOnUiThread { applyRect(json, true) } },
            { json -> runOnUiThread { applyRect(json, false) } },
            { rgb -> runOnUiThread { applyAccentColor(rgb) } }
        )
        root.addView(webView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        // Top bar (visual right in RTL).
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(44), dp(16), dp(44), dp(8))
        }
        topBar.addView(glassPill("التطبيقات", "\uD83D\uDCF1") { startActivity(Intent(this@MainActivity, AppsGridActivity::class.java)) })
        topBar.addView(glassPill("الإعدادات", "\u2699\uFE0F") { startActivity(Intent(this@MainActivity, SettingsActivity::class.java).putExtra("accentColor", accentColor)) })
        topBar.addView(glassPill("إعدادات الجهاز", "\uD83D\uDCFA") { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) })
        toolsBtn = glassPill("الأدوات", "\uD83E\uDDF0") { toggleTools() }
        topBar.addView(toolsBtn)

        // Inline tools strip (same row, hidden until toggled).
        toolsInline = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding(dp(4), dp(0), dp(4), dp(0))
        }
        toolsInline.addView(glassPill("المصحف", "\uD83D\uDCD6") { openDetail("quran") })
        toolsInline.addView(glassPill("الحديث", "\uD83D\uDCDC") { openDetail("hadith") })
        toolsInline.addView(glassPill("الإذاعة", "\uD83D\uDCFB") { openDetail("radio") })
        toolsInline.addView(glassPill("الواي فاي", "\uD83D\uDCF6") { startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) })
        topBar.addView(toolsInline)

        root.addView(topBar, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.TOP or Gravity.START })

        // Dock (rectangular cards).
        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = null
        }
        root.addView(dock, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; bottomMargin = dpF(158.6f).toInt() - dp(80) })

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
        val fallbackCardLp = FrameLayout.LayoutParams(dp(120), dp(120)).apply {
            leftMargin = (resources.displayMetrics.widthPixels / 2) - dp(60)
            topMargin = (resources.displayMetrics.heightPixels / 3)
        }
        root.addView(cardGhost, fallbackCardLp)
        adhkarGhost = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isFocusable = true
            isFocusableInTouchMode = true
        }
        val fallbackAdhkarLp = FrameLayout.LayoutParams(dp(200), dp(56)).apply {
            leftMargin = (resources.displayMetrics.widthPixels / 2) - dp(100)
            topMargin = (resources.displayMetrics.heightPixels * 2 / 3)
        }
        root.addView(adhkarGhost, fallbackAdhkarLp)
        cardRectReady = true

        setContentView(root)

        try {
            registerReceiver(settingsReceiver, IntentFilter("com.wael.tvlauncher.SETTINGS_CHANGED"))
        } catch (_: Throwable) { }

        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")

        buildDock()
        ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor)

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
    private fun dpF(v: Float): Float = v * resources.displayMetrics.density

    private fun firstDockChild(): View? = if (dock.childCount > 0) dock.getChildAt(0) else null

    private fun glassPill(label: String, icon: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.id = View.generateViewId()
        b.text = "$icon  $label"
        b.isAllCaps = false
        b.setOnClickListener { onClick() }
        b.gravity = Gravity.CENTER
        b.setPadding(dp(14), dp(0), dp(14), dp(0))
        b.textSize = 13f
        b.setTextColor(Color.WHITE)
        val bgAlpha = 0.8f
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(17).toFloat()
            setColor(Color.argb((bgAlpha * 255).toInt().coerceIn(0, 255), 22, 28, 42))
            // border: none (no permanent white stroke)
        }
        b.background = bg
        b.elevation = dp(3).toFloat()
        b.setOnFocusChangeListener { v, hasFocus ->
            val d = v.background as? GradientDrawable ?: return@setOnFocusChangeListener
            if (hasFocus) {
                d.setColor(Color.argb(89, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                d.setStroke(dp(2), accentColor)
                v.scaleX = 1.06f
                v.scaleY = 1.06f
            } else {
                d.setColor(Color.argb((bgAlpha * 255).toInt().coerceIn(0, 255), 22, 28, 42))
                // border: none
                v.scaleX = 1f
                v.scaleY = 1f
            }
        }
        b.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(34)
        ).apply { setMargins(dp(3), dp(2), dp(3), dp(2)) }
        return b
    }

    private fun toggleTools() {
        if (toolsInline.visibility == View.VISIBLE) {
            toolsInline.visibility = View.GONE
            toolsBtn?.requestFocus()
        } else {
            toolsInline.visibility = View.VISIBLE
            toolsInline.getChildAt(0)?.requestFocus()
        }
        updateFocusChains()
    }

    private fun openDetail(type: String) {
        val i = Intent(this, DetailActivity::class.java)
        i.putExtra("type", type)
        i.putExtra("accentColor", accentColor)
        startActivity(i)
    }

    private fun buildDock() {
        dock.removeAllViews()
        dockApps.clear()
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val list = pm.queryIntentActivities(intent, 0)
        val prefs = SettingsStore.prefs(this)
        val orderStr = prefs.getString("dockOrder", "") ?: ""
        val order = orderStr.split(",").filter { it.isNotBlank() }.toMutableList()
        val chosen = mutableListOf<ResolveInfo>()
        if (order.isNotEmpty()) {
            for (pkg in order) {
                val ri = list.firstOrNull { it.activityInfo.packageName == pkg }
                if (ri != null) chosen.add(ri)
            }
        }
        for (ri in list) {
            if (chosen.size >= 8) break
            if (ri.activityInfo.packageName !in chosen.map { it.activityInfo.packageName }) chosen.add(ri)
        }
        chosen.take(8).let { c ->
            dockApps.clear(); dockApps.addAll(c)
        }
        val favorites = (prefs.getString("dockFavorites", "") ?: "").split(",").filter { it.isNotBlank() }.toSet()
        for (ri in dockApps) {
            val banner = try { ri.activityInfo.loadBanner(pm) } catch (_: Throwable) { null }
            val icon = banner ?: ri.loadIcon(pm)
            val pkg = ri.activityInfo.packageName
            val customName = prefs.getString("dockName_$pkg", null)
            val label = customName ?: ri.loadLabel(pm).toString()

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(6), dp(4), dp(6))
            }
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(Color.argb(120, 22, 28, 42))
            }
            card.background = bg
            card.id = View.generateViewId()
            card.layoutParams = LinearLayout.LayoutParams(dp(160), dp(80)).apply {
                setMargins(dp(7), dp(2), dp(7), dp(2))
            }
            card.isFocusable = true
            card.isClickable = true

            val iconView = ImageView(this).apply {
                setImageDrawable(icon)
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            }
            val nameView = android.widget.TextView(this).apply {
                text = label
                textSize = 11f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            card.addView(iconView)
            card.addView(nameView)
            card.contentDescription = label

            card.setOnClickListener {
                try {
                    val launch = pm.getLaunchIntentForPackage(pkg)
                    if (launch != null) startActivity(launch)
                } catch (_: Throwable) { }
            }
            card.setOnLongClickListener {
                showDockMenu(ri)
                true
            }
            card.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    val openGrid = SettingsStore.prefs(this@MainActivity).getBoolean(SettingsStore.KEY_OPENAPPSGRIDONDOCKDOWN, true)
                    if (openGrid) {
                        startActivity(Intent(this@MainActivity, AppsGridActivity::class.java))
                        return@setOnKeyListener true
                    }
                }
                false
            }
            card.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    val color = dominantColor(icon)
                    val glow = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(12).toFloat()
                        setColor(Color.argb(200, Color.red(color), Color.green(color), Color.blue(color)))
                    }
                    v.background = glow
                    v.scaleX = 1.05f
                    v.scaleY = 1.05f
                    v.translationY = -dp(3).toFloat()
                    v.elevation = dp(6).toFloat()
                } else {
                    v.background = bg
                    v.scaleX = 1f
                    v.scaleY = 1f
                    v.translationY = 0f
                    v.elevation = 0f
                }
            }
            dock.addView(card)
        }
        updateFocusChains()
    }

    private fun showDockMenu(ri: ResolveInfo) {
        val pm = packageManager
        val pkg = ri.activityInfo.packageName
        val prefs = SettingsStore.prefs(this)
        val label = ri.loadLabel(pm).toString()
        val favorites = (prefs.getString("dockFavorites", "") ?: "").split(",").filter { it.isNotBlank() }.toMutableSet()
        val isFav = pkg in favorites
        val items = arrayOf(
            "تقديم",
            "تأخير",
            "تعديل الاسم",
            if (isFav) "إزالة من المفضلة" else "إضافة إلى المفضلة",
            "معلومات التطبيق",
            "إلغاء التثبيت",
            "إزالة من الشريط"
        )
        AlertDialog.Builder(this)
            .setTitle(label)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> { moveDockItem(pkg, -1) }
                    1 -> { moveDockItem(pkg, 1) }
                    2 -> { renameDockItem(pkg, ri.loadLabel(pm).toString()) }
                    3 -> {
                        if (isFav) favorites.remove(pkg) else favorites.add(pkg)
                        prefs.edit().putString("dockFavorites", favorites.joinToString(",")).apply()
                        Toast.makeText(this, if (isFav) "أُزيل من المفضلة" else "أُضيف للمفضلة", Toast.LENGTH_SHORT).show()
                    }
                    4 -> {
                        try {
                            startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:$pkg")
                            })
                        } catch (_: Throwable) { }
                    }
                    5 -> {
                        try {
                            startActivity(Intent(Intent.ACTION_DELETE).apply {
                                data = Uri.parse("package:$pkg")
                            })
                        } catch (_: Throwable) { }
                    }
                    6 -> {
                        for (i in 0 until dock.childCount) {
                            val v = dock.getChildAt(i)
                            if (v is ImageButton && v.contentDescription == (prefs.getString("dockName_$pkg", null) ?: label)) {
                                dock.removeViewAt(i)
                                break
                            }
                        }
                        dockApps.removeAll { it.activityInfo.packageName == pkg }
                        saveDockOrder()
                        updateFocusChains()
                    }
                }
            }
            .show()
    }

    private fun moveDockItem(pkg: String, delta: Int) {
        val idx = dockApps.indexOfFirst { it.activityInfo.packageName == pkg }
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, dockApps.lastIndex)
        if (target == idx) return
        val item = dockApps.removeAt(idx)
        dockApps.add(target, item)
        // rebuild views
        val views = (0 until dock.childCount).map { dock.getChildAt(it) }
        dock.removeAllViews()
        // re-add in new order by matching pkg
        val orderedPkgs = dockApps.map { it.activityInfo.packageName }
        for (ri in dockApps) {
            // find existing view? just rebuild via buildDock is simpler but loses nothing
        }
        saveDockOrder()
        buildDock()
    }

    private fun saveDockOrder() {
        val prefs = SettingsStore.prefs(this)
        prefs.edit().putString("dockOrder", dockApps.joinToString(",") { it.activityInfo.packageName }).apply()
    }

    private fun renameDockItem(pkg: String, defaultLabel: String) {
        val prefs = SettingsStore.prefs(this)
        val input = EditText(this)
        input.setText(prefs.getString("dockName_$pkg", defaultLabel) ?: defaultLabel)
        AlertDialog.Builder(this)
            .setTitle("تعديل الاسم")
            .setView(input)
            .setPositiveButton("حفظ") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isBlank() || name == defaultLabel) prefs.edit().remove("dockName_$pkg").apply()
                else prefs.edit().putString("dockName_$pkg", name).apply()
                buildDock()
            }
            .setNegativeButton("إلغاء", null)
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
            var clampedY = y
            if (isCard) {
                val topBound = topBar.height + dp(8)
                val bottomBound = (resources.displayMetrics.heightPixels - dock.height - h - dp(8)).coerceAtLeast(topBound)
                clampedY = y.coerceIn(topBound, bottomBound)
            }
            val lp = FrameLayout.LayoutParams(w, h)
            lp.leftMargin = x
            lp.topMargin = clampedY
            v?.layoutParams = lp
            v?.requestLayout()
            if (isCard) {
                if (!cardRectReady && w > 4 && h > 4) {
                    cardRectReady = true
                    updateFocusChains()
                }
                val alp = FrameLayout.LayoutParams(dp(48), dp(48))
                alp.leftMargin = (x - dp(52)).coerceAtLeast(0)
                alp.topMargin = clampedY + (h / 2) - dp(24)
                arrowLeft?.layoutParams = alp
                arrowLeft?.requestLayout()
                val rlp = FrameLayout.LayoutParams(dp(48), dp(48))
                rlp.leftMargin = x + w + dp(4)
                rlp.topMargin = clampedY + (h / 2) - dp(24)
                arrowRight?.layoutParams = rlp
                arrowRight?.requestLayout()
            }
        } catch (_: Throwable) { }
    }

    private fun updateFocusChains() {
        val cardId = cardGhost?.id ?: View.NO_ID
        val dockId = firstDockChild()?.id ?: View.NO_ID
        val downTarget = if (cardRectReady) cardId else dockId

        // Build the ordered list of top-bar focusable views (inline tools only when visible).
        val topList = mutableListOf<View>()
        for (i in 0 until topBar.childCount) {
            val c = topBar.getChildAt(i)
            if (c === toolsInline && c.visibility != View.VISIBLE) continue
            if (c === toolsInline) {
                for (j in 0 until toolsInline.childCount) topList.add(toolsInline.getChildAt(j))
            } else {
                topList.add(c)
            }
        }
        // Wire horizontal chain across the combined top row.
        for (i in topList.indices) {
            val v = topList[i]
            v.nextFocusUpId = View.NO_ID
            v.nextFocusDownId = downTarget
            v.nextFocusLeftId = if (i > 0) topList[i - 1].id else View.NO_ID
            v.nextFocusRightId = if (i < topList.size - 1) topList[i + 1].id else View.NO_ID
        }
        val lastTop = if (topList.isNotEmpty()) topList.last() else null

        // Card ghost.
        cardGhost?.let { cg ->
            cg.nextFocusUpId = lastTop?.id ?: View.NO_ID
            cg.nextFocusDownId = adhkarGhost?.id ?: dockId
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

    private fun applyAccentColor(rgb: String) {
        try {
            val parts = rgb.split(",")
            if (parts.size == 3) {
                accentColor = Color.rgb(
                    parts[0].trim().toInt().coerceIn(0, 255),
                    parts[1].trim().toInt().coerceIn(0, 255),
                    parts[2].trim().toInt().coerceIn(0, 255)
                )
            }
        } catch (_: Throwable) { }
        ColorEngine.applyTopBar(topBar, SettingsStore.prefs(this), accentColor)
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

    override fun onDestroy() {
        try { unregisterReceiver(settingsReceiver) } catch (_: Throwable) { }
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
    }
}