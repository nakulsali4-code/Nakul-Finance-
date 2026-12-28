package com.example.util

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object CustomIconHelper {
    private const val TAG = "CustomIconHelper"
    private const val FILE_NAME = "custom_app_icon.png"
    private const val TEMP_SOURCE_NAME = "temp_icon_source"
    private const val ICON_SIZE_PX = 256

    @Volatile
    private var cachedPath: String = ""
    @Volatile
    private var cachedVersion: Long = -1L
    @Volatile
    private var cachedBitmap: ImageBitmap? = null

    suspend fun saveCustomIconFromUri(context: Context, uri: Uri): Result<Pair<String, Long>> =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val appContext = context.applicationContext
            val tempSource = File(appContext.cacheDir, TEMP_SOURCE_NAME)
            try {
                val copied = copyUriToTempFile(resolver, uri, tempSource)
                val decoded: Bitmap = when {
                    copied && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                        try {
                            ImageDecoder.decodeBitmap(ImageDecoder.createSource(tempSource)) { decoder, _, _ ->
                                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                                decoder.isMutableRequired = false
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "ImageDecoder file failed, trying BitmapFactory", e)
                            BitmapFactory.decodeFile(tempSource.absolutePath)
                                ?: throw IllegalStateException("ફોટો વાંચી શકાયો નહીં.")
                        }
                    }

                    copied -> {
                        BitmapFactory.decodeFile(tempSource.absolutePath)
                            ?: throw IllegalStateException("ફોટો વાંચી શકાયો નહીં.")
                    }

                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.isMutableRequired = false
                        }
                    }

                    else -> throw IllegalStateException("ફોટો ખોલી શકાયો નહીં.")
                }

                val square = cropCenterSquare(decoded, ICON_SIZE_PX)
                if (square !== decoded) decoded.recycle()

                val targetFile = File(appContext.filesDir, FILE_NAME)
                FileOutputStream(targetFile).use { out ->
                    val ok = square.compress(Bitmap.CompressFormat.PNG, 95, out)
                    out.flush()
                    if (!ok) {
                        square.recycle()
                        throw IllegalStateException("આઇકોન સેવ થઈ શક્યો નહીં.")
                    }
                }
                val version = System.currentTimeMillis()
                cachedPath = targetFile.absolutePath
                cachedVersion = version
                cachedBitmap = square.asImageBitmap()

                Result.success(targetFile.absolutePath to version)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to save custom icon", e)
                val friendly = when (e) {
                    is SecurityException -> "ફોટો વાંચવાની પરવાનગી નથી. ગેલેરીમાંથી ફરી પ્રયાસ કરો."
                    else -> e.message?.takeIf { it.isNotBlank() } ?: "ફોટો ખોલી શકાયો નહીં."
                }
                Result.failure(IllegalStateException(friendly, e))
            } finally {
                runCatching { if (tempSource.exists()) tempSource.delete() }
            }
        }

    fun deleteCustomIcon(path: String) {
        if (path.isNotBlank()) {
            runCatching { File(path).delete() }
        }
        cachedPath = ""
        cachedVersion = -1L
        cachedBitmap = null
    }

    suspend fun loadCustomIconBitmap(path: String, version: Long): ImageBitmap? {
        if (path.isBlank()) return null
        if (cachedPath == path && cachedVersion == version && cachedBitmap != null) {
            return cachedBitmap
        }
        return withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) return@withContext null
            val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext null
            val img = bmp.asImageBitmap()
            cachedPath = path
            cachedVersion = version
            cachedBitmap = img
            img
        }
    }

    fun loadNotificationIconBitmap(context: Context, sizePx: Int = 192): Bitmap? {
        val appContext = context.applicationContext
        val customFile = File(appContext.filesDir, FILE_NAME)
        if (customFile.exists()) {
            val rawCustom = runCatching { BitmapFactory.decodeFile(customFile.absolutePath) }.getOrNull()
            if (rawCustom != null) {
                val rounded = createRoundedSquareBitmap(rawCustom, sizePx)
                if (rounded !== rawCustom) rawCustom.recycle()
                return rounded
            }
        }
        return runCatching {
            val drawable = appContext.packageManager.getApplicationIcon(appContext.packageName)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            bmp
        }.getOrNull()
    }

    /**
     * Requests the launcher to pin a home-screen shortcut icon using the user's
     * exact chosen Gallery photo. Zero extra permissions required.
     */
    fun pinCustomHomeShortcut(context: Context, iconPath: String, customLabel: String = ""): Result<String> {
        return try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                return Result.failure(
                    IllegalStateException("તમારો લોન્ચર કસ્ટમ શોર્ટકટ આઇકોન સપોર્ટ કરતો નથી.")
                )
            }
            val file = File(iconPath)
            if (!file.exists()) {
                return Result.failure(
                    IllegalStateException("પહેલા ગેલેરીમાંથી તમારો આઇકોન ફોટો પસંદ કરો.")
                )
            }
            val raw = BitmapFactory.decodeFile(file.absolutePath)
                ?: return Result.failure(IllegalStateException("ફોટો લોડ થઈ શક્યો નહીં."))
            val rounded = createRoundedSquareBitmap(raw, ICON_SIZE_PX)
            if (rounded !== raw) raw.recycle()

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val label = customLabel.trim().ifBlank { context.getString(R.string.app_name) }
            val shortcutId = "custom_gallery_icon_${System.currentTimeMillis()}"

            val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
                .setShortLabel(label.take(25))
                .setLongLabel(label)
                .setIcon(IconCompat.createWithBitmap(rounded))
                .setIntent(launchIntent)
                .build()

            val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (requested) {
                Result.success("હોમ સ્ક્રીન પર તમારો કસ્ટમ ફોટો આઇકોન ઉમેરવા વિનંતી મોકલી છે!")
            } else {
                Result.failure(IllegalStateException("હોમ સ્ક્રીન પર આઇકોન ઉમેરી શકાયો નહીં."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "pinCustomHomeShortcut failed", e)
            Result.failure(IllegalStateException(e.message ?: "શોર્ટકટ બનાવી શકાયો નહીં."))
        }
    }

    private fun cropCenterSquare(src: Bitmap, sizePx: Int): Bitmap {
        val minDim = minOf(src.width, src.height).coerceAtLeast(1)
        val xOffset = (src.width - minDim) / 2
        val yOffset = (src.height - minDim) / 2
        val square = Bitmap.createBitmap(src, xOffset, yOffset, minDim, minDim)
        val scaled = if (minDim != sizePx) {
            Bitmap.createScaledBitmap(square, sizePx, sizePx, true).also {
                if (square !== src && square !== it) square.recycle()
            }
        } else {
            square
        }
        return scaled
    }

    private fun createRoundedSquareBitmap(src: Bitmap, sizePx: Int): Bitmap {
        val base = cropCenterSquare(src, sizePx)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(base, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = sizePx * 0.24f
        canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), radius, radius, paint)
        if (base !== src) base.recycle()
        return out
    }

    private fun copyUriToTempFile(
        resolver: ContentResolver,
        uri: Uri,
        tempFile: File
    ): Boolean {
        runCatching { if (tempFile.exists()) tempFile.delete() }
        try {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }
            if (tempFile.exists() && tempFile.length() > 0L) return true
        } catch (_: Exception) {
        }
        try {
            resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.createInputStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
            }
            if (tempFile.exists() && tempFile.length() > 0L) return true
        } catch (_: Exception) {
        }
        try {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
            }
            if (tempFile.exists() && tempFile.length() > 0L) return true
        } catch (_: Exception) {
        }
        return false
    }
}

@Composable
fun rememberCustomAppIcon(path: String, version: Long): ImageBitmap? {
    val image by produceState<ImageBitmap?>(initialValue = null, path, version) {
        value = if (path.isNotBlank()) CustomIconHelper.loadCustomIconBitmap(path, version) else null
    }
    return image
}
