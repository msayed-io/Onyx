package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import java.io.File
import java.io.FileOutputStream

/**
 * Local-only profile storage:
 *  - Display name saved in private SharedPreferences.
 *  - Avatar image copied, scaled, and saved inside app-private filesDir so Photo Picker URIs
 *    never expire and no external storage permissions are ever needed.
 */
class ProfileStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val avatarFile = File(appContext.filesDir, AVATAR_FILE_NAME)

    fun loadDisplayName(): String = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty()

    fun saveDisplayName(name: String) {
        prefs.edit().putString(KEY_DISPLAY_NAME, name.trim()).apply()
    }

    fun loadAvatarFile(): File? = avatarFile.takeIf { it.exists() && it.length() > 0L }

    fun saveAvatarFromUri(uri: Uri): File? {
        val bitmap = decodeScaledBitmap(uri) ?: return null
        return try {
            avatarFile.parentFile?.mkdirs()
            val tempFile = File(appContext.filesDir, "${AVATAR_FILE_NAME}.tmp")
            val compressed = FileOutputStream(tempFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (!compressed || tempFile.length() <= 0L) {
                tempFile.delete()
                return null
            }
            if (avatarFile.exists()) {
                avatarFile.delete()
            }
            if (!tempFile.renameTo(avatarFile)) {
                tempFile.copyTo(avatarFile, overwrite = true)
                tempFile.delete()
            }
            avatarFile.takeIf { it.exists() && it.length() > 0L }
        } catch (_: Exception) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    fun removeAvatar() {
        if (avatarFile.exists()) {
            avatarFile.delete()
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
            if (maxSide > MAX_AVATAR_PX) {
                val scale = MAX_AVATAR_PX.toFloat() / maxSide.toFloat()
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
            while (maxSide / sampleSize > MAX_AVATAR_PX) {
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

        if (decoded.width <= MAX_AVATAR_PX && decoded.height <= MAX_AVATAR_PX) {
            return decoded
        }
        val scale = MAX_AVATAR_PX.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private companion object {
        const val PREFS_NAME = "onyx_profile"
        const val KEY_DISPLAY_NAME = "display_name"
        const val AVATAR_FILE_NAME = "onyx_profile_avatar.jpg"
        const val MAX_AVATAR_PX = 512
    }
}
