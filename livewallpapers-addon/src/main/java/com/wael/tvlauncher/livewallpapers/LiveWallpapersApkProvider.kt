package com.wael.tvlauncher.livewallpapers

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/**
 * Minimal zero-dependency ContentProvider serving only downloaded APK files
 * confined strictly to cacheDir/updates/ for Android PackageInstaller.
 */
class LiveWallpapersApkProvider : ContentProvider() {

    companion object {
        const val PATH_PREFIX = "updates"
        private const val MIME_APK = "application/vnd.android.package-archive"

        fun authority(packageName: String): String = "$packageName.fileprovider"

        fun updatesDir(context: Context): File {
            val dir = File(context.cacheDir, PATH_PREFIX)
            if (!dir.exists()) {
                try { dir.mkdirs() } catch (_: Throwable) { }
            }
            return dir
        }

        fun contentUriFor(packageName: String, apkFile: File): Uri {
            return Uri.Builder()
                .scheme("content")
                .authority(authority(packageName))
                .appendPath(PATH_PREFIX)
                .appendPath(apkFile.name)
                .build()
        }
    }

    override fun onCreate(): Boolean = true

    private fun resolveSafeApk(uri: Uri): File {
        val ctx = context ?: throw FileNotFoundException("Missing provider context")
        val segments = uri.pathSegments
        if (segments.size != 2 || segments[0] != PATH_PREFIX) {
            throw SecurityException("Invalid update URI path")
        }
        val fileName = segments[1]
        if (!fileName.endsWith(".apk", ignoreCase = true) ||
            fileName.contains("..") ||
            fileName.contains("/") ||
            fileName.contains("\\")
        ) {
            throw SecurityException("Invalid APK filename")
        }
        val baseDir = updatesDir(ctx).canonicalFile
        val target = File(baseDir, fileName).canonicalFile
        val basePrefix = baseDir.path + File.separator
        if (!target.path.startsWith(basePrefix)) {
            throw SecurityException("Blocked path traversal")
        }
        if (!target.exists() || !target.isFile) {
            throw FileNotFoundException("APK file not found")
        }
        return target
    }

    override fun getType(uri: Uri): String = MIME_APK

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw SecurityException("Read-only provider")
        val file = resolveSafeApk(uri)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val file = resolveSafeApk(uri)
        val cols = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val row = arrayOfNulls<Any>(cols.size)
        for (i in cols.indices) {
            row[i] = when (cols[i]) {
                OpenableColumns.DISPLAY_NAME -> file.name
                OpenableColumns.SIZE -> file.length()
                else -> null
            }
        }
        return MatrixCursor(cols, 1).apply { addRow(row) }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("Read-only provider")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Read-only provider")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = throw UnsupportedOperationException("Read-only provider")
}
