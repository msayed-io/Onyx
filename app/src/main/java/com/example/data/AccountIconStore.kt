package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.annotation.RequiresApi
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * In-memory LRU bitmap cache for custom account icons, keyed by "$path#$version".
 * Allows synchronous cache hits inside LazyColumn rows and lifted context overlays without blank-frame flicker.
 */
object AccountIconBitmapCache {
    private const val MAX_CACHE_BYTES = 8 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            value.allocationByteCount.coerceAtLeast(1)
    }

    private fun cacheKey(path: String, version: Int): String = "$path#$version"

    fun getCached(path: String?, version: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val bmp = cache.get(cacheKey(path, version)) ?: return null
        return if (bmp.isRecycled) {
            cache.remove(cacheKey(path, version))
            null
        } else {
            bmp
        }
    }

    fun put(path: String, version: Int, bitmap: Bitmap) {
        if (path.isBlank() || bitmap.isRecycled) return
        cache.put(cacheKey(path, version), bitmap)
    }

    fun loadOrGet(path: String?, version: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        getCached(path, version)?.let { return it }
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        val decoded = runCatching {
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            })
        }.getOrNull() ?: return null
        put(path, version, decoded)
        return decoded
    }

    fun evictAll() {
        cache.evictAll()
    }
}

/**
 * Local-only encrypted/private storage for per-account custom photos.
 * Decodes picked Photo Picker URIs once, downscales cleanly to 256x256 max,
 * saves as PNG (preserving alpha transparency for custom brand logos) inside
 * `filesDir/account_icons/`, and cleans up atomically.
 */
class AccountIconStore(context: Context) {
    private val appContext = context.applicationContext
    private val iconsDir = File(appContext.filesDir, ICONS_DIR_NAME)

    fun iconFileFor(accountId: String): File {
        val hash = sha256Prefix(accountId)
        return File(iconsDir, "$hash.png")
    }

    fun saveIconFromUri(accountId: String, uri: Uri): File? {
        val bitmap = decodeScaledBitmap(uri) ?: return null
        val targetFile = iconFileFor(accountId)
        return try {
            iconsDir.mkdirs()
            val tempFile = File(iconsDir, "${targetFile.name}.tmp")
            val compressed = FileOutputStream(tempFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (!compressed || tempFile.length() <= 0L) {
                tempFile.delete()
                return null
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile.takeIf { it.exists() && it.length() > 0L }
        } catch (_: Exception) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    fun deleteIcon(accountId: String, customIconPath: String? = null) {
        if (!customIconPath.isNullOrBlank()) {
            runCatching { File(customIconPath).delete() }
        }
        val expected = iconFileFor(accountId)
        if (expected.exists()) {
            runCatching { expected.delete() }
        }
    }

    fun wipeAll() {
        AccountIconBitmapCache.evictAll()
        if (iconsDir.exists()) {
            runCatching { iconsDir.deleteRecursively() }
        }
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching { decodeWithImageDecoder(uri) }.getOrNull()
            if (decoded != null) return decoded
        }
        return decodeWithBitmapFactory(uri)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(uri: Uri): Bitmap? {
        val source = ImageDecoder.createSource(appContext.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width
            val srcH = info.size.height
            val maxSide = maxOf(srcW, srcH)
            if (maxSide > MAX_ICON_PX) {
                val scale = MAX_ICON_PX.toFloat() / maxSide.toFloat()
                decoder.setTargetSize(
                    (srcW * scale).toInt().coerceAtLeast(1),
                    (srcH * scale).toInt().coerceAtLeast(1)
                )
            }
        }
    }

    private fun decodeWithBitmapFactory(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val openedForBounds = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
            true
        } ?: false
        if (!openedForBounds) return null

        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        if (maxSide > 0) {
            while (maxSide / sampleSize > MAX_ICON_PX) {
                sampleSize *= 2
            }
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        if (decoded.width <= MAX_ICON_PX && decoded.height <= MAX_ICON_PX) {
            return decoded
        }
        val scale = MAX_ICON_PX.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun sha256Prefix(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val ICONS_DIR_NAME = "account_icons"
        const val MAX_ICON_PX = 256
    }
}
