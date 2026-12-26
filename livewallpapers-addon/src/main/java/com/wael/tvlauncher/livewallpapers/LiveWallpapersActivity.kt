package com.wael.tvlauncher.livewallpapers

import android.app.Activity
import android.app.Dialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native Aerial streaming live wallpaper + HUD for Android TV.
 * - 237 verified clean Aerial scenes (Apple / Amazon / community) from assets/aerial_catalog.json
 * - 24 instant Pexels/NASA scenes as fast fallback
 * - dual ExoPlayer crossfade, next-scene preloading, 12s failover, persistent last scene
 * - synced with launcher SettingsStore keys, ambient nature/Quran audio with focus handling
 * - OLED pixel shift, optional clock, sleep timer, official Aerial Views installer
 */
class LiveWallpapersActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("WaelTVLauncher/1.0 (Android TV)")
        .setAllowCrossProtocolRedirects(true)

    private lateinit var videoContainer: FrameLayout
    private lateinit var playerViewA: PlayerView
    private lateinit var playerViewB: PlayerView
    private lateinit var loadingWrap: LinearLayout
    private lateinit var loadingText: TextView
    private lateinit var scrimView: View
    private lateinit var hudContainer: LinearLayout
    private lateinit var statusTv: TextView
    private lateinit var exitBtn: TextView
    private lateinit var prevBtn: TextView
    private lateinit var nextBtn: TextView
    private lateinit var pickBtn: TextView
    private lateinit var soundBtn: TextView
    private lateinit var rotateBtn: TextView
    private lateinit var timerBtn: TextView
    private lateinit var clockBtn: TextView
    private lateinit var aerialAppBtn: TextView
    private lateinit var hideBtn: TextView
    private lateinit var categoryRow: LinearLayout
    private lateinit var clockTv: TextView
    private lateinit var screenOffOverlay: View

    private class Slot(
        val view: PlayerView,
        val player: ExoPlayer
    ) {
        var scene: WallpaperScene? = null
        var candidateIdx: Int = 0
        var token: Int = 0
        var ready: Boolean = false
        var active: Boolean = false
        var activateWhenReady: Boolean = false
        var timeout: Runnable? = null
    }

    private lateinit var slotA: Slot
    private lateinit var slotB: Slot
    private var activeSlot: Slot? = null
    private var standbySlot: Slot? = null

    private val allAerialScenes: List<WallpaperScene> by lazy {
        LiveWallpaperCatalog.loadAerialScenes(this, LiveWallpaperCatalog.supportsHevc())
    }
    private val quickScenes: List<WallpaperScene> by lazy { LiveWallpaperCatalog.quickScenes() }
    private var activeScenes: List<WallpaperScene> = emptyList()
    private var activeCategory: String = "nature"
    private var sceneIdx: Int = 0
    private var currentSceneTitle: String = "الخلفيات الحية السينمائية"
    private var consecutiveFailures: Int = 0

    private var rotateMinutes: Int = 0
    private var timerMinutes: Int = 0
    private var soundMode: String = "none"
    private var clockEnabled: Boolean = false
    private var hudVisible: Boolean = true
    private var isScreenOff: Boolean = false
    private var isUiActive: Boolean = false
    private var sleepDeadlineMs: Long = 0L
    private var oledShiftStep: Int = 0

    private var ambientPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var syncReceiverRegistered: Boolean = false

    private val NATURE_AUDIO_URL = "https://actions.google.com/sounds/v1/ambiences/jungle_atmosphere_afternoon.ogg"
    private val QURAN_RADIO_URL = "https://backup.qurango.net/radio/mix"
    private val rotateChoices = listOf(0, 5, 15, 30)
    private val timerChoices = listOf(0, 15, 30, 60, 90)

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                try { ambientPlayer?.pause() } catch (_: Throwable) { }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try { ambientPlayer?.setVolume(0.12f, 0.12f) } catch (_: Throwable) { }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                try {
                    ambientPlayer?.setVolume(0.35f, 0.35f)
                    if (isUiActive && !isScreenOff && ambientPlayer?.isPlaying == false) ambientPlayer?.start()
                } catch (_: Throwable) { }
            }
        }
    }

    private val syncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != LiveWallpaperSettings.ACTION_SYNC) return
            LiveWallpaperSettings.applySyncIntent(this@LiveWallpapersActivity, intent)
            handler.post { applySettingsFromPrefs() }
        }
    }

    private val rotateRunnable = Runnable {
        if (!isFinishing && !isScreenOff && rotateMinutes > 0 && activeScenes.isNotEmpty()) {
            playScene(sceneIdx + 1)
        }
    }

    private val preloadRunnable = Runnable {
        if (isFinishing || isScreenOff) return@Runnable
        val active = activeSlot ?: return@Runnable
        if (!active.ready || activeScenes.size <= 1) return@Runnable
        val nextScene = activeScenes[(sceneIdx + 1) % activeScenes.size]
        if (nextScene.id == active.scene?.id) return@Runnable
        val target = if (active === slotA) slotB else slotA
        if (target === active) return@Runnable
        if (target.scene?.id == nextScene.id && (target.ready || target.player.playbackState == Player.STATE_BUFFERING)) return@Runnable
        prepareSlot(target, nextScene, activateWhenReady = false)
    }

    private val autoHideHudRunnable = Runnable {
        if (!isFinishing && !isScreenOff && hudVisible) setHudVisible(false)
    }

    private val sleepTickRunnable = object : Runnable {
        override fun run() {
            if (sleepDeadlineMs <= 0L) return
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

    private val clockTickRunnable = object : Runnable {
        override fun run() {
            updateClockText()
            if (clockEnabled && !isFinishing) handler.postDelayed(this, 30_000L)
        }
    }

    private val oledShiftRunnable = object : Runnable {
        override fun run() {
            if (isFinishing) return
            if (!isScreenOff) {
                oledShiftStep = (oledShiftStep + 1) % 4
                val offsets = arrayOf(
                    intArrayOf(0, 0), intArrayOf(5, 3), intArrayOf(-4, -5), intArrayOf(3, -2)
                )
                val o = offsets[oledShiftStep]
                videoContainer.animate()
                    .translationX(dp(o[0]).toFloat())
                    .translationY(dp(o[1]).toFloat())
                    .setDuration(1800L)
                    .start()
            }
            handler.postDelayed(this, 45_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Guard: this addon runs only inside Wael Original Launcher.
        run {
            val launcherPkg = "com.wael.tvlauncher"
            val launcherInfo = try { packageManager.getPackageInfo(launcherPkg, android.content.pm.PackageManager.GET_SIGNATURES) } catch (_: Throwable) { null }
            val selfInfo = try { packageManager.getPackageInfo(packageName, android.content.pm.PackageManager.GET_SIGNATURES) } catch (_: Throwable) { null }
            val launcherSig = launcherInfo?.signatures?.firstOrNull()?.toByteArray()
            val selfSig = selfInfo?.signatures?.firstOrNull()?.toByteArray()
            if (launcherInfo == null || launcherSig == null || selfSig == null || !launcherSig.contentEquals(selfSig)) {
                android.app.AlertDialog.Builder(this)
                    .setTitle("إضافة لانشر وائل")
                    .setMessage("هذه الإضافة تعمل حصرياً داخل لانشر وائل الأصلي (Wael Original Launcher)")
                    .setCancelable(false)
                    .setPositiveButton("إغلاق") { _, _ -> finish() }
                    .show()
                return
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )

        val sp = LiveWallpaperSettings.prefs(this)
        activeCategory = LiveWallpaperSettings.normalizeCategory(
            sp.getString(LiveWallpaperSettings.KEY_CATEGORY, null)
                ?: sp.getString("liveWpSource", null)
        )
        soundMode = LiveWallpaperSettings.normalizeSound(sp.getString(LiveWallpaperSettings.KEY_SOUND, "none"))
        rotateMinutes = LiveWallpaperSettings.normalizeRotate(sp.getInt(LiveWallpaperSettings.KEY_ROTATE, 0))
        timerMinutes = sp.getInt(LiveWallpaperSettings.KEY_TIMER, 0).coerceIn(0, 180)
        clockEnabled = sp.getBoolean(LiveWallpaperSettings.KEY_CLOCK, false)

        buildUi()
        setupPlayers()
        registerSyncReceiver()
        scheduleSleepTimer()
        setClockEnabled(clockEnabled, save = false)
        selectCategory(activeCategory, restoreSceneId = sp.getString(LiveWallpaperSettings.KEY_LAST_SCENE, null))
        scheduleAutoHideHud()
        handler.postDelayed(oledShiftRunnable, 45_000L)
    }

    override fun onStart() {
        super.onStart()
        isUiActive = true
        if (!isScreenOff) {
            try { activeSlot?.player?.playWhenReady = true } catch (_: Throwable) { }
            startAmbientAudio()
            scheduleAutoRotate()
        }
        handler.removeCallbacks(oledShiftRunnable)
        handler.postDelayed(oledShiftRunnable, 45_000L)
    }

    override fun onResume() {
        super.onResume()
        refreshAerialBtnLabel()
        applySettingsFromPrefs()
    }

    override fun onStop() {
        isUiActive = false
        try { activeSlot?.player?.playWhenReady = false } catch (_: Throwable) { }
        try { standbySlot?.player?.playWhenReady = false } catch (_: Throwable) { }
        stopAmbientAudio()
        handler.removeCallbacks(rotateRunnable)
        handler.removeCallbacks(preloadRunnable)
        handler.removeCallbacks(oledShiftRunnable)
        super.onStop()
    }

    override fun onDestroy() {
        if (syncReceiverRegistered) {
            try { unregisterReceiver(syncReceiver) } catch (_: Throwable) { }
            syncReceiverRegistered = false
        }
        handler.removeCallbacksAndMessages(null)
        stopAmbientAudio()
        try { slotA.player.release() } catch (_: Throwable) { }
        try { slotB.player.release() } catch (_: Throwable) { }
        super.onDestroy()
    }

    private fun registerSyncReceiver() {
        try {
            val filter = IntentFilter(LiveWallpaperSettings.ACTION_SYNC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(syncReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(syncReceiver, filter)
            }
            syncReceiverRegistered = true
        } catch (_: Throwable) { }
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun pillBg(active: Boolean, focused: Boolean): GradientDrawable {
        val fill = when {
            focused -> Color.parseColor("#0EA5E9")
            active -> Color.argb(225, 2, 132, 199)
            else -> Color.argb(185, 10, 18, 30)
        }
        val stroke = if (focused) Color.parseColor("#FFD54F") else Color.argb(95, 255, 255, 255)
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(18).toFloat()
            setStroke(dp(if (focused) 3 else 1), stroke)
        }
    }

    private fun makeChip(label: String, active: Boolean = false, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(13), dp(8), dp(13), dp(8))
            isFocusable = true
            isFocusableInTouchMode = true
            tag = active
            background = pillBg(active, false)
            setOnFocusChangeListener { v, hasFocus ->
                val act = (v.tag as? Boolean) == true
                v.background = pillBg(act, hasFocus)
                v.animate().scaleX(if (hasFocus) 1.05f else 1f).scaleY(if (hasFocus) 1.05f else 1f).setDuration(110).start()
                if (hasFocus) scheduleAutoHideHud()
            }
            setOnClickListener {
                onClick()
                scheduleAutoHideHud()
            }
        }
    }

    private fun makePlayerView(): PlayerView = PlayerView(this).apply {
        useController = false
        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        visibility = View.GONE
        alpha = 0f
        setBackgroundColor(Color.BLACK)
    }

    private fun buildUi() {
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#050811"))
        }

        videoContainer = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.BLACK)
        }
        playerViewA = makePlayerView()
        playerViewB = makePlayerView()
        videoContainer.addView(playerViewA, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        videoContainer.addView(playerViewB, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(videoContainer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        loadingWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.argb(215, 5, 8, 17))
            addView(ProgressBar(this@LiveWallpapersActivity).apply { isIndeterminate = true }, LinearLayout.LayoutParams(dp(50), dp(50)))
            loadingText = TextView(this@LiveWallpapersActivity).apply {
                text = "جارٍ تجهيز المشهد عالي الدقة..."
                setTextColor(Color.rgb(226, 232, 240))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(14), dp(24), 0)
            }
            addView(loadingText)
        }
        root.addView(loadingWrap, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        scrimView = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.argb(205, 3, 10, 18), Color.argb(12, 3, 10, 18), Color.argb(150, 3, 10, 18))
            )
        }
        root.addView(scrimView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        hudContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(16), dp(22), dp(18))
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        exitBtn = makeChip("↩ خروج") { finish() }
        topRow.addView(exitBtn)
        statusTv = TextView(this).apply {
            text = "🌅 الخلفيات الحية السينمائية Aerial"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(14), 0, dp(14), 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        topRow.addView(statusTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        hudContainer.addView(topRow)

        val catHeader = TextView(this).apply {
            text = "🗂️ التصنيفات — Aerial فقط (بدون مدن أو أشخاص)"
            setTextColor(Color.parseColor("#FFD54F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(2))
        }
        hudContainer.addView(catHeader)

        categoryRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val catScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(categoryRow)
        }
        hudContainer.addView(catScroll)

        hudContainer.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        val controlsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        prevBtn = makeChip("◀ السابق") { playScene(sceneIdx - 1, force = true) }
        nextBtn = makeChip("التالي ▶") { playScene(sceneIdx + 1, force = true) }
        pickBtn = makeChip("📋 المشاهد") { showSceneListDialog() }
        soundBtn = makeChip(soundLabel()) { cycleSound() }
        rotateBtn = makeChip(rotateLabel()) { cycleRotate() }
        timerBtn = makeChip("⏱ المؤقت: بدون") { cycleTimer() }
        clockBtn = makeChip("🕒 الساعة") { setClockEnabled(!clockEnabled, save = true) }
        aerialAppBtn = makeChip(aerialLabel()) { AerialViewsInstaller.openOrInstall(this) }
        val dreamBtn = makeChip("🌙 شاشة التوقف") { AerialViewsInstaller.openDreamSettings(this) }
        hideBtn = makeChip("👁 إخفاء الأزرار") { setHudVisible(false) }

        listOf(prevBtn, nextBtn, pickBtn, soundBtn, rotateBtn, timerBtn, clockBtn, aerialAppBtn, dreamBtn, hideBtn).forEach { b ->
            controlsRow.addView(
                b,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(6))
                }
            )
        }
        val ctrlScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(controlsRow)
        }
        hudContainer.addView(ctrlScroll)

        root.addView(hudContainer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        clockTv = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(6f, 0f, 2f, Color.BLACK)
            visibility = View.GONE
        }
        root.addView(
            clockTv,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
                topMargin = dp(18)
                marginEnd = dp(26)
            }
        )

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

    private fun setupPlayers() {
        slotA = createSlot(playerViewA)
        slotB = createSlot(playerViewB)
        standbySlot = slotA
    }

    private fun createSlot(view: PlayerView): Slot {
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
            .build()
        player.videoChangeFrameRateStrategy = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        player.repeatMode = Player.REPEAT_MODE_ONE
        player.volume = 0f
        player.playWhenReady = false
        val slot = Slot(view, player)
        view.player = player
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val token = slot.token
                    handler.post { onSlotReady(slot, token) }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val token = player.currentMediaItem?.mediaId?.toIntOrNull() ?: slot.token
                handler.post { onCandidateFailed(slot, token) }
            }

            override fun onRenderedFirstFrame() {
                handler.post {
                    if (slot === activeSlot && !isScreenOff) {
                        loadingWrap.visibility = View.GONE
                        statusTv.text = "🎬 ${slot.scene?.title ?: currentSceneTitle}"
                    }
                }
            }
        })
        return slot
    }

    private fun selectCategory(category: String, restoreSceneId: String?) {
        activeCategory = LiveWallpaperSettings.normalizeCategory(category)
        LiveWallpaperSettings.prefs(this).edit().putString(LiveWallpaperSettings.KEY_CATEGORY, activeCategory).apply()
        activeScenes = when (activeCategory) {
            "quick" -> quickScenes
            else -> allAerialScenes.filter { it.category == activeCategory }
        }
        if (activeScenes.isEmpty()) {
            activeScenes = quickScenes
            activeCategory = "quick"
        }
        val idx = if (restoreSceneId != null) activeScenes.indexOfFirst { it.id == restoreSceneId } else -1
        sceneIdx = if (idx >= 0) idx else sceneIdx.coerceIn(0, (activeScenes.size - 1).coerceAtLeast(0))
        rebuildCategoryChips()
        updatePickBtn()
        playScene(sceneIdx, force = false)
    }

    private fun rebuildCategoryChips() {
        categoryRow.removeAllViews()
        LiveWallpaperCatalog.ALL_CATEGORIES.forEach { (id, label) ->
            val b = makeChip(label, id == activeCategory) {
                if (id != activeCategory) selectCategory(id, restoreSceneId = null)
            }
            categoryRow.addView(
                b,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(6))
                }
            )
        }
    }

    private fun updatePickBtn() {
        if (::pickBtn.isInitialized) pickBtn.text = "📋 المشاهد (${activeScenes.size})"
    }

    private fun fallbackUrlsForCategory(category: String): List<String> {
        val out = LinkedHashSet<String>()
        fun addByPrefix(prefix: String) {
            quickScenes.filter { it.id.startsWith(prefix) }.forEach { out.addAll(it.candidateUrls) }
        }
        when (category) {
            "nature" -> { addByPrefix("forest"); addByPrefix("rain"); addByPrefix("waterfall") }
            "space" -> addByPrefix("space")
            "sea", "beach" -> addByPrefix("ocean")
            "countryside" -> addByPrefix("waterfall")
            else -> { addByPrefix("forest"); addByPrefix("ocean"); addByPrefix("space") }
        }
        if (out.isEmpty()) out.addAll(quickScenes.take(2).flatMap { it.candidateUrls })
        return out.toList()
    }

    private fun prepareSlot(slot: Slot, scene: WallpaperScene, activateWhenReady: Boolean) {
        slot.timeout?.let { handler.removeCallbacks(it) }
        slot.timeout = null
        slot.scene = scene
        slot.activateWhenReady = activateWhenReady
        slot.ready = false
        slot.token += 1
        slot.candidateIdx = 0
        attemptCandidate(slot, slot.token)
    }

    private fun attemptCandidate(slot: Slot, token: Int) {
        if (token != slot.token) return
        val scene = slot.scene ?: return
        val urls = scene.candidateUrls
        val url = urls.getOrNull(slot.candidateIdx)
        if (url == null) {
            onSlotExhausted(slot, token)
            return
        }
        val showLoading = activeSlot == null || activeSlot?.ready != true
        if (showLoading) {
            loadingWrap.visibility = View.VISIBLE
            loadingText.text = "جارٍ تجهيز المشهد: ${scene.title}"
            statusTv.text = "⏳ ${scene.title}"
        }
        try {
            slot.player.stop()
            slot.player.clearMediaItems()
            slot.player.setMediaItem(MediaItem.Builder().setUri(url).setMediaId(token.toString()).build())
            slot.player.repeatMode = Player.REPEAT_MODE_ONE
            slot.player.volume = 0f
            slot.player.playWhenReady = false
            slot.player.prepare()
            val timeout = Runnable {
                if (token == slot.token && slot.player.playbackState != Player.STATE_READY) {
                    onCandidateFailed(slot, token)
                }
            }
            slot.timeout = timeout
            handler.postDelayed(timeout, 13_000L)
        } catch (_: Throwable) {
            onCandidateFailed(slot, token)
        }
    }

    private fun onSlotReady(slot: Slot, token: Int) {
        if (token != slot.token) return
        if (slot.player.playbackState != Player.STATE_READY) return
        slot.timeout?.let { handler.removeCallbacks(it) }
        slot.timeout = null
        slot.ready = true
        val active = activeSlot
        if (slot.activateWhenReady || slot === active || active == null || !active.active) {
            activateSlot(slot)
        }
    }

    private fun activateSlot(slot: Slot) {
        val old = activeSlot
        slot.ready = true
        slot.active = true
        slot.activateWhenReady = false
        slot.timeout?.let { handler.removeCallbacks(it) }
        slot.timeout = null
        slot.view.visibility = View.VISIBLE
        if (old !== slot) slot.view.alpha = 0f
        slot.player.volume = 0f
        slot.player.playWhenReady = isUiActive && !isScreenOff

        if (old != null && old !== slot) {
            old.active = false
            old.ready = false
            old.timeout?.let { handler.removeCallbacks(it) }
            old.timeout = null
            try { old.player.playWhenReady = false } catch (_: Throwable) { }
            old.view.animate().alpha(0f).setDuration(600L).withEndAction {
                if (old !== activeSlot) {
                    old.view.visibility = View.GONE
                    try { old.player.stop() } catch (_: Throwable) { }
                    old.scene = null
                }
            }.start()
            standbySlot = old
        } else {
            standbySlot = if (slot === slotA) slotB else slotA
        }
        activeSlot = slot
        slot.view.animate().alpha(1f).setDuration(600L).start()
        loadingWrap.visibility = View.GONE
        currentSceneTitle = slot.scene?.title ?: currentSceneTitle
        statusTv.text = "🎬 $currentSceneTitle"
        sceneIdx = activeScenes.indexOfFirst { it.id == slot.scene?.id }.let { if (it >= 0) it else sceneIdx }
        slot.scene?.id?.let { id ->
            LiveWallpaperSettings.prefs(this).edit().putString(LiveWallpaperSettings.KEY_LAST_SCENE, id).apply()
        }
        consecutiveFailures = 0
        updatePickBtn()
        handler.removeCallbacks(preloadRunnable)
        handler.postDelayed(preloadRunnable, 1200L)
        scheduleAutoRotate()
    }

    private fun onCandidateFailed(slot: Slot, token: Int) {
        if (token != slot.token) return
        slot.timeout?.let { handler.removeCallbacks(it) }
        slot.timeout = null
        slot.candidateIdx += 1
        val size = slot.scene?.candidateUrls?.size ?: 0
        if (slot.candidateIdx < size) {
            if (activeSlot == null || slot.activateWhenReady || slot === activeSlot) {
                loadingText.text = "جارٍ التحويل إلى جودة بديلة..."
            }
            attemptCandidate(slot, token)
        } else {
            onSlotExhausted(slot, token)
        }
    }

    private fun onSlotExhausted(slot: Slot, token: Int) {
        if (token != slot.token) return
        slot.timeout?.let { handler.removeCallbacks(it) }
        slot.timeout = null
        val active = activeSlot
        val shouldRecover = slot.activateWhenReady || slot === active || active == null
        if (!shouldRecover) {
            slot.scene = null
            return
        }
        consecutiveFailures += 1
        if (consecutiveFailures > maxOf(4, activeScenes.size)) {
            consecutiveFailures = 0
            activeScenes = quickScenes
            activeCategory = "quick"
            sceneIdx = 0
            rebuildCategoryChips()
            updatePickBtn()
            val target = if (active == null) slotA else if (active === slotA) slotB else slotA
            prepareSlot(target, activeScenes[0], activateWhenReady = true)
        } else {
            playScene(sceneIdx + 1, force = true)
        }
    }

    private fun playScene(idx: Int, force: Boolean = false) {
        if (activeScenes.isEmpty()) return
        sceneIdx = ((idx % activeScenes.size) + activeScenes.size) % activeScenes.size
        val scene = activeScenes[sceneIdx]
        currentSceneTitle = scene.title
        statusTv.text = "🎬 $currentSceneTitle"
        updatePickBtn()
        scheduleAutoRotate()
        LiveWallpaperSettings.prefs(this).edit().putString(LiveWallpaperSettings.KEY_LAST_SCENE, scene.id).apply()

        val current = activeSlot
        if (!force && current != null && current.active && current.ready && current.scene?.id == scene.id) {
            try { current.player.playWhenReady = isUiActive && !isScreenOff } catch (_: Throwable) { }
            return
        }
        val target = if (current == null) slotA else if (current === slotA) slotB else slotA
        if (!force && target.scene?.id == scene.id && target.ready && target.player.playbackState == Player.STATE_READY) {
            target.activateWhenReady = true
            activateSlot(target)
            return
        }
        prepareSlot(target, scene, activateWhenReady = true)
    }

    private fun showSceneListDialog() {
        if (activeScenes.isEmpty()) return
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0B1220"))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(2), Color.parseColor("#38BDF8"))
            }
        }
        val header = TextView(this).apply {
            text = "📋 مشاهد Aerial — ${activeScenes.size} مشهد"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        }
        container.addView(header)
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        activeScenes.forEachIndexed { i, item ->
            val label = (if (i == sceneIdx) "▶ " else "") + item.title
            val btn = makeChip(label) {
                playScene(i, force = true)
                dialog.dismiss()
            }
            list.addView(
                btn,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, dp(3), 0, dp(3))
                }
            )
        }
        scroll.addView(list)
        container.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(430)))
        container.addView(makeChip("إغلاق") { dialog.dismiss() })
        dialog.setContentView(container)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun scheduleAutoHideHud() {
        handler.removeCallbacks(autoHideHudRunnable)
        handler.postDelayed(autoHideHudRunnable, 5000L)
    }

    private fun setHudVisible(show: Boolean) {
        hudVisible = show
        val vis = if (show) View.VISIBLE else View.GONE
        hudContainer.visibility = vis
        scrimView.visibility = vis
        if (show) {
            scheduleAutoHideHud()
            if (currentFocus == null || currentFocus == exitBtn) {
                nextBtn.post { nextBtn.requestFocus() }
            }
        }
    }

    private fun scheduleAutoRotate() {
        handler.removeCallbacks(rotateRunnable)
        if (rotateMinutes > 0 && !isScreenOff && !isFinishing && activeScenes.isNotEmpty()) {
            handler.postDelayed(rotateRunnable, rotateMinutes * 60_000L)
        }
    }

    private fun rotateLabel(): String =
        if (rotateMinutes <= 0) "🔄 التبديل: إيقاف" else "🔄 تبديل: كل $rotateMinutes د"

    private fun cycleRotate() {
        val i = rotateChoices.indexOf(rotateMinutes).let { if (it >= 0) it else 0 }
        rotateMinutes = rotateChoices[(i + 1) % rotateChoices.size]
        LiveWallpaperSettings.prefs(this).edit().putInt(LiveWallpaperSettings.KEY_ROTATE, rotateMinutes).apply()
        rotateBtn.text = rotateLabel()
        scheduleAutoRotate()
    }

    private fun scheduleSleepTimer() {
        handler.removeCallbacks(sleepTickRunnable)
        if (timerMinutes <= 0) {
            sleepDeadlineMs = 0L
            if (::timerBtn.isInitialized) timerBtn.text = "⏱ المؤقت: بدون"
        } else {
            sleepDeadlineMs = System.currentTimeMillis() + timerMinutes * 60_000L
            if (::timerBtn.isInitialized) timerBtn.text = "⏱ المؤقت: $timerMinutes د"
            handler.postDelayed(sleepTickRunnable, 15_000L)
        }
    }

    private fun cycleTimer() {
        val i = timerChoices.indexOf(timerMinutes).let { if (it >= 0) it else 0 }
        timerMinutes = timerChoices[(i + 1) % timerChoices.size]
        LiveWallpaperSettings.prefs(this).edit().putInt(LiveWallpaperSettings.KEY_TIMER, timerMinutes).apply()
        scheduleSleepTimer()
    }

    private fun enterScreenOff() {
        isScreenOff = true
        handler.removeCallbacks(rotateRunnable)
        handler.removeCallbacks(preloadRunnable)
        stopAmbientAudio()
        try { activeSlot?.player?.playWhenReady = false } catch (_: Throwable) { }
        try { standbySlot?.player?.playWhenReady = false } catch (_: Throwable) { }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenOffOverlay.visibility = View.VISIBLE
    }

    private fun wakeScreen() {
        isScreenOff = false
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenOffOverlay.visibility = View.GONE
        sleepDeadlineMs = 0L
        timerMinutes = 0
        LiveWallpaperSettings.prefs(this).edit().putInt(LiveWallpaperSettings.KEY_TIMER, 0).apply()
        scheduleSleepTimer()
        try { activeSlot?.player?.playWhenReady = isUiActive } catch (_: Throwable) { }
        if (soundMode != "none" && isUiActive) startAmbientAudio()
        scheduleAutoRotate()
        setHudVisible(true)
    }

    private fun soundLabel(): String = when (soundMode) {
        "nature" -> "🔊 صوت الطبيعة"
        "quran" -> "📻 إذاعة القرآن"
        else -> "🔇 بدون صوت"
    }

    private fun cycleSound() {
        val next = when (soundMode) {
            "none" -> "nature"
            "nature" -> "quran"
            else -> "none"
        }
        setSoundMode(next, save = true)
    }

    private fun setSoundMode(mode: String, save: Boolean) {
        soundMode = LiveWallpaperSettings.normalizeSound(mode)
        if (save) LiveWallpaperSettings.prefs(this).edit().putString(LiveWallpaperSettings.KEY_SOUND, soundMode).apply()
        if (::soundBtn.isInitialized) soundBtn.text = soundLabel()
        if (isUiActive && !isScreenOff && soundMode != "none") startAmbientAudio() else stopAmbientAudio()
    }

    private fun requestAudioFocus(): Boolean {
        return try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Throwable) { false }
    }

    private fun abandonAudioFocus() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        } catch (_: Throwable) { }
        audioFocusRequest = null
    }

    private fun startAmbientAudio() {
        stopAmbientAudio()
        if (soundMode == "none" || !isUiActive || isScreenOff) return
        val modeAtStart = soundMode
        val url = if (modeAtStart == "quran") QURAN_RADIO_URL else NATURE_AUDIO_URL
        try { requestAudioFocus() } catch (_: Throwable) { }
        try {
            val mp = MediaPlayer()
            ambientPlayer = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.isLooping = (modeAtStart == "nature")
            mp.setDataSource(url)
            mp.setVolume(0.35f, 0.35f)
            mp.setOnPreparedListener { player ->
                if (ambientPlayer === player && soundMode == modeAtStart && isUiActive && !isScreenOff) {
                    try { player.start() } catch (_: Throwable) { }
                }
            }
            mp.setOnCompletionListener { player ->
                if (ambientPlayer === player && soundMode == "quran" && isUiActive && !isScreenOff) {
                    handler.post { if (soundMode == "quran" && isUiActive && !isScreenOff) startAmbientAudio() }
                }
            }
            mp.setOnErrorListener { _, _, _ -> true }
            mp.prepareAsync()
        } catch (_: Throwable) {
            stopAmbientAudio()
        }
    }

    private fun stopAmbientAudio() {
        try { ambientPlayer?.stop() } catch (_: Throwable) { }
        try { ambientPlayer?.release() } catch (_: Throwable) { }
        ambientPlayer = null
        abandonAudioFocus()
    }

    private fun setClockEnabled(enabled: Boolean, save: Boolean) {
        clockEnabled = enabled
        if (save) LiveWallpaperSettings.prefs(this).edit().putBoolean(LiveWallpaperSettings.KEY_CLOCK, enabled).apply()
        if (::clockTv.isInitialized) clockTv.visibility = if (enabled) View.VISIBLE else View.GONE
        if (::clockBtn.isInitialized) clockBtn.text = if (enabled) "🕒 الساعة: تشغيل" else "🕒 الساعة: إيقاف"
        handler.removeCallbacks(clockTickRunnable)
        if (enabled) {
            updateClockText()
            handler.postDelayed(clockTickRunnable, 30_000L)
        }
    }

    private fun updateClockText() {
        if (!::clockTv.isInitialized) return
        clockTv.text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
    }

    private fun aerialLabel(): String =
        if (AerialViewsInstaller.isInstalled(this)) "🚀 فتح Aerial Views 4K" else "⬇️ تثبيت Aerial Views 4K"

    private fun refreshAerialBtnLabel() {
        if (::aerialAppBtn.isInitialized) aerialAppBtn.text = aerialLabel()
    }

    private fun applySettingsFromPrefs() {
        if (isFinishing) return
        val p = LiveWallpaperSettings.prefs(this)
        val newCat = LiveWallpaperSettings.normalizeCategory(p.getString(LiveWallpaperSettings.KEY_CATEGORY, null))
        if (newCat != activeCategory) selectCategory(newCat, restoreSceneId = null)
        val newSound = LiveWallpaperSettings.normalizeSound(p.getString(LiveWallpaperSettings.KEY_SOUND, "none"))
        if (newSound != soundMode) setSoundMode(newSound, save = false)
        val newRotate = LiveWallpaperSettings.normalizeRotate(p.getInt(LiveWallpaperSettings.KEY_ROTATE, 0))
        if (newRotate != rotateMinutes) {
            rotateMinutes = newRotate
            if (::rotateBtn.isInitialized) rotateBtn.text = rotateLabel()
            scheduleAutoRotate()
        }
        val newTimer = p.getInt(LiveWallpaperSettings.KEY_TIMER, 0).coerceIn(0, 180)
        if (newTimer != timerMinutes) {
            timerMinutes = newTimer
            scheduleSleepTimer()
        }
        val newClock = p.getBoolean(LiveWallpaperSettings.KEY_CLOCK, false)
        if (newClock != clockEnabled) setClockEnabled(newClock, save = false)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (isScreenOff) {
                wakeScreen()
                return true
            }
            if (!hudVisible) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { playScene(sceneIdx + 1, force = true); return true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { playScene(sceneIdx - 1, force = true); return true }
                    else -> { setHudVisible(true); return true }
                }
            } else {
                scheduleAutoHideHud()
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    finish()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
