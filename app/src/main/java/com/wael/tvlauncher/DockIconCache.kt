package com.wael.tvlauncher

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import java.util.Collections
import java.util.concurrent.Executors

/**
 * Shared 3-tier app icon & dominant-color cache (Memory LRU -> Disk WebP -> PackageManager).
 * Used by both MainActivity (Dock) and AppsGridActivity so opening the apps grid is instant
 * with pre-warmed WebP thumbnails and zero redundant PackageManager decoding.
 */
object DockIconCache {
    private const val META_PREFS = "dock_icon_meta"
    private const val CACHE_DIR = "dock_icons"
    private const val META_PREFIX = "v2|"

    private val safeNameRegex = Regex("[^a-zA-Z0-9._-]")
    private val drawableCache = LruCache<String, Drawable>(96)
    private val bannerFlagCache = LruCache<String, Boolean>(96)
    private val colorCache = LruCache<String, Int>(96)
    private val pendingLoads = Collections.synchronizedSet(HashSet<String>())
    private val executor = Executors.newFixedThreadPool(2)

    data class Entry(
        val drawable: Drawable?,
        val hasBanner: Boolean,
        val domColor: Int
    )

    fun getMemoryEntry(pkg: String): Entry? {
        val d = drawableCache.get(pkg) ?: return null
        val b = bannerFlagCache.get(pkg) ?: false
        val c = colorCache.get(pkg) ?: Color.rgb(56, 189, 248)
        return Entry(d, b, c)
    }

    fun getMemoryColor(pkg: String): Int? = colorCache.get(pkg)

    fun evictMemory() {
        try { drawableCache.evictAll() } catch (_: Throwable) { }
        try { bannerFlagCache.evictAll() } catch (_: Throwable) { }
        try { colorCache.evictAll() } catch (_: Throwable) { }
    }

    private fun cacheFile(context: Context, pkg: String): File {
        val dir = File(context.applicationContext.cacheDir, CACHE_DIR)
        if (!dir.exists()) {
            try { dir.mkdirs() } catch (_: Throwable) { }
        }
        val safe = pkg.replace(safeNameRegex, "_")
        return File(dir, "$safe.webp")
    }

    private fun drawableToBoundedBitmap(d: Drawable, maxW: Int, maxH: Int): Bitmap? {
        return try {
            val iw = d.intrinsicWidth
            val ih = d.intrinsicHeight
            val targetW: Int
            val targetH: Int
            if (iw > 0 && ih > 0) {
                val scale = minOf(maxW.toFloat() / iw.toFloat(), maxH.toFloat() / ih.toFloat(), 1f)
                targetW = (iw * scale).toInt().coerceAtLeast(16)
                targetH = (ih * scale).toInt().coerceAtLeast(16)
            } else {
                targetW = maxW
                targetH = maxH
            }
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val saved = d.copyBounds()
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            d.bounds = saved
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    private fun saveWebpAtomic(file: File, bmp: Bitmap) {
        try {
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(tmp).use { out ->
                bmp.compress(fmt, 82, out)
                out.flush()
            }
            if (!tmp.renameTo(file)) {
                try {
                    if (file.exists()) file.delete()
                    tmp.renameTo(file)
                } catch (_: Throwable) { }
            }
        } catch (_: Throwable) {
        }
    }

    fun dominantColorFromBitmap(bmp: Bitmap, fallbackColor: Int): Int {
        var small: Bitmap? = null
        return try {
            small = Bitmap.createScaledBitmap(bmp, 16, 16, true)
            var best = 0
            var bestScore = -1f
            var fallbackBright = 0
            var bestBrightScore = -1f
            val hsv = FloatArray(3)
            for (y in 0 until small.height) {
                for (x in 0 until small.width) {
                    val c = small.getPixel(x, y)
                    if (Color.alpha(c) < 128) continue
                    Color.colorToHSV(c, hsv)
                    val sat = hsv[1]
                    val bri = hsv[2]
                    if (sat >= 0.22f && bri >= 0.22f) {
                        val score = sat * bri
                        if (score > bestScore) {
                            bestScore = score
                            best = c
                        }
                    } else if (bri > bestBrightScore) {
                        bestBrightScore = bri
                        fallbackBright = c
                    }
                }
            }
            when {
                best != 0 -> {
                    Color.colorToHSV(best, hsv)
                    if (hsv[2] < 0.72f) hsv[2] = (hsv[2] + 0.24f).coerceAtMost(0.95f)
                    Color.HSVToColor(255, hsv)
                }
                fallbackBright != 0 -> Color.rgb(220, 232, 248)
                else -> fallbackColor
            }
        } catch (_: Throwable) {
            fallbackColor
        } finally {
            try { if (small != null && small !== bmp) small.recycle() } catch (_: Throwable) { }
        }
    }

    fun dominantColorFromDrawable(d: Drawable?, fallbackColor: Int): Int {
        if (d == null) return fallbackColor
        var bmp: Bitmap? = null
        return try {
            bmp = drawableToBoundedBitmap(d, 48, 48)
            if (bmp != null) dominantColorFromBitmap(bmp, fallbackColor) else fallbackColor
        } catch (_: Throwable) {
            fallbackColor
        } finally {
            try { bmp?.recycle() } catch (_: Throwable) { }
        }
    }

    /** Blocking load meant for background threads (Tier 1 -> Tier 2 WebP -> Tier 3 PM + write WebP). */
    fun loadSync(context: Context, pm: PackageManager, ri: ResolveInfo, fallbackColor: Int): Entry {
        val pkg = ri.activityInfo.packageName
        getMemoryEntry(pkg)?.let { return it }

        val appCtx = context.applicationContext
        val res = appCtx.resources
        val metaPrefs = appCtx.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
        val diskFile = cacheFile(appCtx, pkg)
        val metaStr = metaPrefs.getString(pkg, null)

        var displayDrawable: Drawable? = null
        var hasBanner = false
        var domColor = fallbackColor

        // Tier 2: Disk WebP thumbnail (bounded inSampleSize decode)
        if (diskFile.exists() && diskFile.length() > 0L && metaStr != null && metaStr.startsWith(META_PREFIX)) {
            val bmp = try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(diskFile.absolutePath, bounds)
                var sample = 1
                while ((bounds.outWidth / sample) > 288 || (bounds.outHeight / sample) > 288) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFile(diskFile.absolutePath, opts)
            } catch (_: Throwable) { null }
            if (bmp != null) {
                val parts = metaStr.split("|")
                domColor = parts.getOrNull(1)?.toIntOrNull() ?: fallbackColor
                hasBanner = parts.getOrNull(2) == "1"
                displayDrawable = BitmapDrawable(res, bmp)
            }
        }

        // Tier 3: Fresh PackageManager decode + bitmap dominant color + atomic WebP cache write
        if (displayDrawable == null) {
            val banner = try { ri.activityInfo.loadBanner(pm) } catch (_: Throwable) { null }
            val icon = try { ri.loadIcon(pm) } catch (_: Throwable) { null }
            hasBanner = banner != null && banner !== icon
            val rawDisplay = if (hasBanner) banner else icon
            val maxW = if (hasBanner) 276 else 144
            val maxH = if (hasBanner) 156 else 144
            val thumb = rawDisplay?.let { drawableToBoundedBitmap(it, maxW, maxH) }
            if (thumb != null) {
                domColor = dominantColorFromBitmap(thumb, fallbackColor)
                saveWebpAtomic(diskFile, thumb)
                metaPrefs.edit().putString(pkg, "$META_PREFIX$domColor|${if (hasBanner) 1 else 0}").apply()
                displayDrawable = BitmapDrawable(res, thumb)
            } else {
                domColor = dominantColorFromDrawable(rawDisplay, fallbackColor)
                displayDrawable = rawDisplay
            }
        }

        if (displayDrawable != null) {
            drawableCache.put(pkg, displayDrawable)
            bannerFlagCache.put(pkg, hasBanner)
        }
        colorCache.put(pkg, domColor)
        return Entry(displayDrawable, hasBanner, domColor)
    }

    /** Async non-blocking load with in-flight deduplication. */
    fun loadAsync(
        context: Context,
        pm: PackageManager,
        ri: ResolveInfo,
        fallbackColor: Int,
        onReady: (Entry) -> Unit
    ) {
        val pkg = ri.activityInfo.packageName
        getMemoryEntry(pkg)?.let {
            onReady(it)
            return
        }
        if (!pendingLoads.add(pkg)) return
        val appCtx = context.applicationContext
        try {
            executor.execute {
                try {
                    val entry = loadSync(appCtx, pm, ri, fallbackColor)
                    onReady(entry)
                } catch (_: Throwable) {
                } finally {
                    pendingLoads.remove(pkg)
                }
            }
        } catch (_: Throwable) {
            pendingLoads.remove(pkg)
        }
    }

    /** Silently pre-warms WebP cache for apps so AppsGridActivity opens instantly. */
    fun prewarmAsync(context: Context, pm: PackageManager, apps: List<ResolveInfo>, fallbackColor: Int) {
        if (apps.isEmpty()) return
        val appCtx = context.applicationContext
        try {
            executor.execute {
                for (ri in apps) {
                    val pkg = ri.activityInfo?.packageName ?: continue
                    if (drawableCache.get(pkg) != null) continue
                    try {
                        loadSync(appCtx, pm, ri, fallbackColor)
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }
}
