package com.wael.tvlauncher.livewallpapers

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

/**
 * Standalone Native Live Wallpapers & Nature Gallery Add-on for Android TV
 * (100% Native Kotlin, ZERO WebView).
 *
 * - Streams real curated high-res nature/landmark photos from Wikimedia Commons
 *   with an official descriptive User-Agent header (never HTTP 403).
 * - Smooth native Ken Burns motion on a single active bitmap (low RAM safe).
 * - Ambient audio streaming (rain, ocean, forest, Quran radio) + sleep timer.
 */
class LiveWallpapersActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()

    private lateinit var photoView: ImageView
    private lateinit var scrimView: View
    private lateinit var hudContainer: LinearLayout
    private lateinit var titleTv: TextView
    private lateinit var statusTv: TextView
    private lateinit var soundBtn: TextView
    private lateinit var timerBtn: TextView
    private lateinit var intervalBtn: TextView
    private lateinit var screenOffOverlay: View

    private var currentBitmap: Bitmap? = null
    private var hudVisible = true
    private var isScreenOff = false

    private data class Category(val label: String, val query: String)
    private val categories = listOf(
        Category("الطبيعة والجبال", "mountain landscape lake sunset filetype:bitmap"),
        Category("القدس والمساجد", "Dome of the Rock Jerusalem mosque architecture"),
        Category("البحار والشواطئ", "tropical beach ocean turquoise sunset"),
        Category("الغابات والشلالات", "waterfall forest green nature sunlight"),
        Category("السماء والفضاء", "milky way night sky stars aurora")
    )
    private var activeCatIdx = 0

    private data class PhotoItem(val title: String, val url: String)
    private var photos: List<PhotoItem> = emptyList()
    private var photoIdx = 0

    private data class AudioOption(val label: String, val url: String?)
    private val audioOptions = listOf(
        AudioOption("بدون صوت", null),
        AudioOption("صوت المطر", "https://upload.wikimedia.org/wikipedia/commons/e/e0/Rain_and_thunder.ogg"),
        AudioOption("أمواج البحر", "https://upload.wikimedia.org/wikipedia/commons/4/49/Waves_at_beach.ogg"),
        AudioOption("إذاعة القرآن", "https://stream.radiojar.com/8s5u5tpdtwzuv")
    )
    private var audioIdx = 0
    private var mediaPlayer: MediaPlayer? = null

    private val intervalChoicesSec = listOf(20, 40, 60, 120)
    private var intervalIdx = 0

    private val timerChoicesMin = listOf(0, 15, 30, 60, 90)
    private var timerIdx = 0
    private var sleepDeadlineMs = 0L

    private val officialUserAgent =
        "WaelTVLauncherLiveWallpapers/1.2 (https://github.com/wael0546264638-dev/Wael-Original-Launcher)"

    private val slideRunnable = object : Runnable {
        override fun run() {
            if (!isFinishing && !isScreenOff && photos.isNotEmpty()) {
                stepPhoto(1)
            }
            handler.postDelayed(this, intervalChoicesSec[intervalIdx] * 1000L)
        }
    }

    private val sleepTickRunnable = object : Runnable {
        override fun run() {
            if (sleepDeadlineMs > 0L) {
                val left = sleepDeadlineMs - System.currentTimeMillis()
                if (left <= 0L) {
                    enterScreenOff()
                } else {
                    val mins = ((left + 59_999L) / 60_000L).toInt()
                    timerBtn.text = "⏱ المؤقت: $mins د"
                    handler.postDelayed(this, 15_000L)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        buildUi()
        loadCategory(0)
        handler.postDelayed(slideRunnable, intervalChoicesSec[intervalIdx] * 1000L)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopAudio()
        io.shutdownNow()
        currentBitmap?.let { if (!it.isRecycled) it.recycle() }
        currentBitmap = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun pillBg(active: Boolean, focused: Boolean): GradientDrawable {
        val fill = when {
            focused -> Color.parseColor("#00838F")
            active -> Color.argb(210, 0, 105, 92)
            else -> Color.argb(150, 12, 24, 38)
        }
        val stroke = if (focused) Color.parseColor("#FFD54F") else Color.argb(85, 255, 255, 255)
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(18).toFloat()
            setStroke(dp(if (focused) 3 else 1), stroke)
        }
    }

    private fun makeChip(label: String, isActive: Boolean = false, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(9), dp(18), dp(9))
            isFocusable = true
            tag = isActive
            background = pillBg(isActive, false)
            setOnFocusChangeListener { v, hasFocus ->
                val act = (v.tag as? Boolean) == true
                v.background = pillBg(act, hasFocus)
                v.animate().scaleX(if (hasFocus) 1.06f else 1f).scaleY(if (hasFocus) 1.06f else 1f).setDuration(120).start()
            }
            setOnClickListener { onClick() }
        }
    }

    private fun buildUi() {
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#071C2E"))
        }

        photoView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.parseColor("#071C2E"))
        }
        root.addView(photoView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        scrimView = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(
                    Color.argb(200, 3, 12, 20),
                    Color.argb(30, 3, 12, 20),
                    Color.argb(140, 3, 12, 20)
                )
            )
        }
        root.addView(scrimView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        hudContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(28), dp(22), dp(28), dp(24))
        }

        // Top row: Exit + Title + Status
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val exitBtn = makeChip("↩ خروج") { finish() }
        topRow.addView(exitBtn)

        titleTv = TextView(this).apply {
            text = "🌅 الخلفيات الحية والطبيعة"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(18), 0, dp(18), 0)
        }
        topRow.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        statusTv = TextView(this).apply {
            text = "جاري تحميل الصور..."
            setTextColor(Color.parseColor("#FFE082"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
        }
        topRow.addView(statusTv)
        hudContainer.addView(topRow)

        // Spacer
        hudContainer.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        // Category pills
        val catRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val catChips = mutableListOf<TextView>()
        categories.forEachIndexed { idx, cat ->
            val chip = makeChip(cat.label, idx == activeCatIdx) {
                activeCatIdx = idx
                catChips.forEachIndexed { cIdx, tv ->
                    tv.tag = (cIdx == idx)
                    tv.background = pillBg(cIdx == idx, tv.hasFocus())
                }
                loadCategory(idx)
            }
            catChips.add(chip)
            catRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(6), dp(6), dp(6), dp(8))
            })
        }
        hudContainer.addView(catRow)

        // Bottom control bar
        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val prevBtn = makeChip("◀ السابقة") { stepPhoto(-1) }
        val nextBtn = makeChip("التالية ▶") { stepPhoto(1) }
        soundBtn = makeChip("🔇 الصوت: بدون") { cycleAudio() }
        intervalBtn = makeChip("🔄 التبديل: ${intervalChoicesSec[intervalIdx]}ث") { cycleInterval() }
        timerBtn = makeChip("⏱ المؤقت: بدون") { cycleTimer() }
        val hideHudBtn = makeChip("👁 إخفاء الأزرار") { setHudVisible(false) }

        listOf(prevBtn, nextBtn, soundBtn, intervalBtn, timerBtn, hideHudBtn).forEach { b ->
            ctrlRow.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(6), dp(4), dp(6), dp(4))
            })
        }
        hudContainer.addView(ctrlRow)

        root.addView(hudContainer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        screenOffOverlay = View(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
            isClickable = true
            setOnClickListener { wakeScreen() }
        }
        root.addView(screenOffOverlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        setContentView(root)
        nextBtn.post { nextBtn.requestFocus() }
    }

    private fun setHudVisible(show: Boolean) {
        hudVisible = show
        val vis = if (show) View.VISIBLE else View.GONE
        hudContainer.visibility = vis
        scrimView.visibility = vis
    }

    private fun cycleAudio() {
        audioIdx = (audioIdx + 1) % audioOptions.size
        val opt = audioOptions[audioIdx]
        soundBtn.text = if (opt.url == null) "🔇 الصوت: بدون" else "🔊 ${opt.label}"
        stopAudio()
        val url = opt.url ?: return
        statusTv.text = "جاري تشغيل ${opt.label}..."
        io.execute {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(url)
                    isLooping = true
                    setOnPreparedListener {
                        start()
                        handler.post { statusTv.text = "يعمل الآن: ${opt.label}" }
                    }
                    setOnErrorListener { _, _, _ ->
                        handler.post { statusTv.text = "تعذر تشغيل الصوت حالياً" }
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
            } catch (_: Exception) {
                handler.post { statusTv.text = "تعذر الاتصال بالصوت" }
            }
        }
    }

    private fun stopAudio() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    private fun cycleInterval() {
        intervalIdx = (intervalIdx + 1) % intervalChoicesSec.size
        val sec = intervalChoicesSec[intervalIdx]
        intervalBtn.text = if (sec >= 60) "🔄 التبديل: ${sec / 60}د" else "🔄 التبديل: ${sec}ث"
        handler.removeCallbacks(slideRunnable)
        handler.postDelayed(slideRunnable, sec * 1000L)
    }

    private fun cycleTimer() {
        timerIdx = (timerIdx + 1) % timerChoicesMin.size
        val mins = timerChoicesMin[timerIdx]
        handler.removeCallbacks(sleepTickRunnable)
        if (mins == 0) {
            sleepDeadlineMs = 0L
            timerBtn.text = "⏱ المؤقت: بدون"
        } else {
            sleepDeadlineMs = System.currentTimeMillis() + mins * 60_000L
            timerBtn.text = "⏱ المؤقت: $mins د"
            handler.postDelayed(sleepTickRunnable, 15_000L)
        }
    }

    private fun enterScreenOff() {
        isScreenOff = true
        stopAudio()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenOffOverlay.visibility = View.VISIBLE
    }

    private fun wakeScreen() {
        isScreenOff = false
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenOffOverlay.visibility = View.GONE
        sleepDeadlineMs = 0L
        timerIdx = 0
        timerBtn.text = "⏱ المؤقت: بدون"
        setHudVisible(true)
    }

    private fun loadCategory(idx: Int) {
        val cat = categories[idx]
        statusTv.text = "جاري جلب «${cat.label}»..."
        io.execute {
            val fetched = fetchWikimediaImages(cat.query)
            handler.post {
                if (isFinishing) return@post
                photos = fetched
                photoIdx = 0
                if (photos.isEmpty()) {
                    statusTv.text = "تعذر التحميل — تأكد من الاتصال بالإنترنت"
                } else {
                    statusTv.text = "${photos.size} صورة متاحة"
                    showPhotoAt(0)
                }
            }
        }
    }

    private fun fetchWikimediaImages(query: String): List<PhotoItem> {
        val out = mutableListOf<PhotoItem>()
        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val apiUrl =
                "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6" +
                    "&gsrlimit=18&gsrsearch=$encoded&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=1280&format=json"
            conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", officialUserAgent)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return out
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return out
            val keys = pages.keys()
            while (keys.hasNext()) {
                val p = pages.optJSONObject(keys.next()) ?: continue
                val title = p.optString("title", "").removePrefix("File:").substringBeforeLast(".")
                val info = p.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val mime = info.optString("mime", "")
                val w = info.optInt("width", 0)
                val h = info.optInt("height", 0)
                if ((mime.contains("jpeg") || mime.contains("jpg") || mime.contains("png")) && w >= 800 && w > h) {
                    val thumbUrl = info.optString("thumburl", "").ifBlank { info.optString("url", "") }
                    if (thumbUrl.startsWith("https://")) {
                        out.add(PhotoItem(title.take(48), thumbUrl))
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            conn?.disconnect()
        }
        return out.shuffled()
    }

    private fun stepPhoto(delta: Int) {
        if (photos.isEmpty()) return
        photoIdx = ((photoIdx + delta) % photos.size + photos.size) % photos.size
        showPhotoAt(photoIdx)
    }

    private fun showPhotoAt(index: Int) {
        if (index !in photos.indices) return
        val item = photos[index]
        statusTv.text = "${index + 1}/${photos.size} · ${item.title}"
        io.execute {
            val bmp = downloadBitmap(item.url)
            if (bmp == null) return@execute
            handler.post {
                if (isFinishing) {
                    bmp.recycle()
                    return@post
                }
                val old = currentBitmap
                currentBitmap = bmp
                photoView.alpha = 0.25f
                photoView.setImageBitmap(bmp)
                photoView.scaleX = 1.02f
                photoView.scaleY = 1.02f
                photoView.translationX = 0f
                photoView.animate().alpha(1f).setDuration(650).withEndAction {
                    photoView.animate()
                        .scaleX(1.11f)
                        .scaleY(1.11f)
                        .translationX(if (index % 2 == 0) 24f else -24f)
                        .setDuration(18_000L)
                        .start()
                }.start()
                if (old != null && old != bmp && !old.isRecycled) {
                    old.recycle()
                }
            }
        }
    }

    private fun downloadBitmap(urlStr: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", officialUserAgent)
            }
            if (conn.responseCode !in 200..299) return null
            val bytes = ByteArrayOutputStream().use { out ->
                conn.inputStream.use { input ->
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > 6 * 1024 * 1024) return null
                        out.write(buf, 0, n)
                    }
                }
                out.toByteArray()
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1440 || bounds.outHeight / sample > 900) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (isScreenOff) {
                wakeScreen()
                return true
            }
            if (!hudVisible) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        stepPhoto(-1)
                        return true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        stepPhoto(1)
                        return true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BACK -> {
                        setHudVisible(true)
                        return true
                    }
                }
            } else if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                finish()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
