package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object WallpaperHelper {
    private const val TAG = "WallpaperHelper"
    private const val FILE_NAME = "custom_wallpaper.jpg"
    private const val MAX_DIMENSION_PX = 1280
    private const val JPEG_QUALITY = 86

    suspend fun saveWallpaperFromUri(context: Context, uri: Uri): Result<Pair<String, Long>> =
        withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val boundsOpts = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: return@withContext Result.failure(IllegalStateException("ફોટો ખોલી શકાયો નહીં."))

                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                    return@withContext Result.failure(IllegalStateException("અમાન્ય ફોટો ફાઇલ."))
                }

                val sampleSize = calculateInSampleSize(
                    width = boundsOpts.outWidth,
                    height = boundsOpts.outHeight,
                    maxDim = MAX_DIMENSION_PX
                )

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                val rawBitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalStateException("ફોટો વાંચી શકાયો નહીં."))

                val orientation = try {
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                } catch (_: Exception) {
                    ExifInterface.ORIENTATION_NORMAL
                }

                val oriented = rotateIfNeeded(rawBitmap, orientation)
                val finalBitmap = scaleDownIfNeeded(oriented, MAX_DIMENSION_PX)

                val targetFile = File(appContext.filesDir, FILE_NAME)
                FileOutputStream(targetFile).use { out ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    out.flush()
                }
                if (finalBitmap !== rawBitmap) finalBitmap.recycle()
                if (oriented !== rawBitmap && oriented !== finalBitmap) oriented.recycle()
                rawBitmap.recycle()

                Result.success(targetFile.absolutePath to System.currentTimeMillis())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to save custom wallpaper", e)
                Result.failure(e)
            }
        }

    suspend fun deleteWallpaper(context: Context, path: String) = withContext(Dispatchers.IO) {
        try {
            if (path.isNotBlank()) {
                val f = File(path)
                if (f.exists()) f.delete()
            }
            val defaultFile = File(context.applicationContext.filesDir, FILE_NAME)
            if (defaultFile.exists()) defaultFile.delete()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete wallpaper", e)
        }
    }

    suspend fun loadWallpaperBitmap(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        try {
            val file = File(path)
            if (!file.exists() || !file.canRead()) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load wallpaper", e)
            null
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var halfW = width / 2
        var halfH = height / 2
        while (halfW / inSampleSize >= maxDim && halfH / inSampleSize >= maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun rotateIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } catch (_: Exception) {
            bitmap
        }
    }
}

@Composable
fun rememberWallpaperImage(path: String, version: Long): ImageBitmap? {
    val image by produceState<ImageBitmap?>(initialValue = null, path, version) {
        value = if (path.isBlank()) null else WallpaperHelper.loadWallpaperBitmap(path)
    }
    return image
}

@Composable
fun CustomWallpaperBackground(
    wallpaperPath: String,
    wallpaperVersion: Long,
    dimAlpha: Float,
    modifier: Modifier = Modifier
) {
    val bitmap = rememberWallpaperImage(wallpaperPath, wallpaperVersion)
    if (bitmap != null) {
        Box(modifier = modifier.fillMaxSize()) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.background.copy(
                            alpha = dimAlpha.coerceIn(0.20f, 0.90f)
                        )
                    )
            )
        }
    }
}
