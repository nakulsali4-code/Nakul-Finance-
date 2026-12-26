package com.example.util

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object WallpaperHelper {
    private const val TAG = "WallpaperHelper"
    private const val FILE_NAME = "custom_wallpaper.jpg"
    private const val TEMP_SOURCE_NAME = "temp_wallpaper_source"
    private const val TEMP_OUTPUT_NAME = "custom_wallpaper.tmp"
    private const val MAX_DIMENSION_PX = 1280
    private const val JPEG_QUALITY = 86

    @Volatile
    private var cachedPath: String = ""
    @Volatile
    private var cachedVersion: Long = -1L
    @Volatile
    private var cachedBitmap: ImageBitmap? = null

    suspend fun saveWallpaperFromUri(context: Context, uri: Uri): Result<Pair<String, Long>> =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val appContext = context.applicationContext
            val tempSource = File(appContext.cacheDir, TEMP_SOURCE_NAME)
            val tempOutput = File(appContext.cacheDir, TEMP_OUTPUT_NAME)
            try {
                val copied = copyUriToTempFile(resolver, uri, tempSource)

                val decodedBitmap: Bitmap = when {
                    copied && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                        try {
                            decodeWithImageDecoderFile(tempSource)
                        } catch (e: Exception) {
                            Log.w(TAG, "ImageDecoder from temp file failed, trying BitmapFactory", e)
                            decodeWithBitmapFactoryFile(tempSource)
                        }
                    }

                    copied -> {
                        decodeWithBitmapFactoryFile(tempSource)
                    }

                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                        decodeWithImageDecoderUri(resolver, uri)
                    }

                    else -> {
                        throw IllegalStateException("ફોટો ખોલી શકાયો નહીં.")
                    }
                } ?: throw IllegalStateException("ફોટો વાંચી શકાયો નહીં.")

                val finalBitmap = scaleDownIfNeeded(decodedBitmap, MAX_DIMENSION_PX)

                FileOutputStream(tempOutput).use { out ->
                    val compressed = finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    out.flush()
                    if (!compressed) {
                        throw IllegalStateException("ફોટો સેવ થઈ શક્યો નહીં.")
                    }
                }

                if (finalBitmap !== decodedBitmap) finalBitmap.recycle()
                decodedBitmap.recycle()

                if (!tempOutput.exists() || tempOutput.length() <= 0L) {
                    throw IllegalStateException("ફોટો સેવ થઈ શક્યો નહીં.")
                }

                val targetFile = File(appContext.filesDir, FILE_NAME)
                FileInputStream(tempOutput).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }

                Result.success(targetFile.absolutePath to System.currentTimeMillis())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to save custom wallpaper for uri=$uri", e)
                val friendly = when (e) {
                    is SecurityException -> "આ ફોટો વાંચવાની પરવાનગી મળી નથી. ફાઇલ/ગેલેરીમાંથી ફરીથી પસંદ કરો."
                    else -> e.message?.takeIf { it.isNotBlank() } ?: "ફોટો ખોલી શકાયો નહીં."
                }
                Result.failure(IllegalStateException(friendly, e))
            } catch (oom: OutOfMemoryError) {
                Log.w(TAG, "Out of memory decoding wallpaper", oom)
                Result.failure(IllegalStateException("ફોટો બહુ મોટો છે. બીજો ફોટો પસંદ કરો."))
            } finally {
                runCatching { if (tempSource.exists()) tempSource.delete() }
                runCatching { if (tempOutput.exists()) tempOutput.delete() }
            }
        }

    private fun copyUriToTempFile(
        resolver: ContentResolver,
        uri: Uri,
        tempFile: File
    ): Boolean {
        runCatching { if (tempFile.exists()) tempFile.delete() }

        // 1. Standard openInputStream
        try {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }
            if (tempFile.exists() && tempFile.length() > 0L) return true
        } catch (e: Exception) {
            Log.w(TAG, "openInputStream failed for uri=$uri", e)
        }

        // 2. Fallback: openAssetFileDescriptor (works on OEM / cloud gallery URIs)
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
        } catch (e: Exception) {
            Log.w(TAG, "openAssetFileDescriptor failed for uri=$uri", e)
        }

        // 3. Fallback: openFileDescriptor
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
        } catch (e: Exception) {
            Log.w(TAG, "openFileDescriptor failed for uri=$uri", e)
        }

        return false
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoderFile(file: File): Bitmap {
        val source = ImageDecoder.createSource(file)
        return decodeImageSource(source)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoderUri(resolver: ContentResolver, uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(resolver, uri)
        return decodeImageSource(source)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeImageSource(source: ImageDecoder.Source): Bitmap {
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            val width = info.size.width
            val height = info.size.height
            val maxSide = maxOf(width, height)
            if (maxSide > MAX_DIMENSION_PX && width > 0 && height > 0) {
                val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
                val targetW = (width * ratio).toInt().coerceAtLeast(1)
                val targetH = (height * ratio).toInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }
    }

    private fun decodeWithBitmapFactoryFile(file: File): Bitmap {
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            throw IllegalStateException("અમાન્ય ફોટો ફાઇલ.")
        }

        val sampleSize = calculateInSampleSize(
            width = boundsOpts.outWidth,
            height = boundsOpts.outHeight,
            maxDim = MAX_DIMENSION_PX
        )
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            ?: throw IllegalStateException("ફોટો વાંચી શકાયો નહીં.")

        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val oriented = rotateIfNeeded(rawBitmap, orientation)
        if (oriented !== rawBitmap) rawBitmap.recycle()
        return oriented
    }

    suspend fun deleteWallpaper(context: Context, path: String) = withContext(Dispatchers.IO) {
        try {
            cachedPath = ""
            cachedVersion = -1L
            cachedBitmap = null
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

    fun getCachedWallpaperBitmap(path: String, version: Long): ImageBitmap? {
        if (path.isBlank()) return null
        return if (cachedPath == path && cachedVersion == version) cachedBitmap else null
    }

    suspend fun loadWallpaperBitmap(path: String, version: Long = 0L): ImageBitmap? =
        withContext(Dispatchers.IO) {
            if (path.isBlank()) return@withContext null
            if (cachedPath == path && cachedVersion == version && cachedBitmap != null) {
                return@withContext cachedBitmap
            }
            try {
                val file = File(path)
                if (!file.exists() || !file.canRead()) return@withContext null
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                if (bmp != null) {
                    cachedPath = path
                    cachedVersion = version
                    cachedBitmap = bmp
                }
                bmp
            } catch (e: Exception) {
                Log.w(TAG, "Failed to load wallpaper", e)
                null
            } catch (oom: OutOfMemoryError) {
                Log.w(TAG, "Out of memory loading wallpaper", oom)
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

data class AppWallpaperState(
    val path: String = "",
    val version: Long = 0L,
    val dimAlpha: Float = 0.76f
) {
    val hasWallpaper: Boolean
        get() = path.isNotBlank()
}

val LocalAppWallpaper = compositionLocalOf { AppWallpaperState() }

@Composable
fun rememberWallpaperImage(path: String, version: Long): ImageBitmap? {
    val initial = WallpaperHelper.getCachedWallpaperBitmap(path, version)
    val image by produceState(initialValue = initial, path, version) {
        value = if (path.isBlank()) null else WallpaperHelper.loadWallpaperBitmap(path, version)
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
        val baseColor = MaterialTheme.colorScheme.background
        val safeAlpha = dimAlpha.coerceIn(0.45f, 0.92f)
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
                        Brush.verticalGradient(
                            colors = listOf(
                                baseColor.copy(alpha = (safeAlpha + 0.10f).coerceAtMost(0.95f)),
                                baseColor.copy(alpha = safeAlpha),
                                baseColor.copy(alpha = (safeAlpha + 0.08f).coerceAtMost(0.94f))
                            )
                        )
                    )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperModalBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val wallpaper = LocalAppWallpaper.current
    val bitmap = rememberWallpaperImage(wallpaper.path, wallpaper.version)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = shape,
        containerColor = if (bitmap != null) Color.Transparent else containerColor,
        dragHandle = if (bitmap != null) null else {
            { BottomSheetDefaults.DragHandle() }
        }
    ) {
        if (bitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
            ) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            MaterialTheme.colorScheme.surface.copy(
                                alpha = maxOf(wallpaper.dimAlpha, 0.78f).coerceIn(0.70f, 0.92f)
                            )
                        )
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                )
                        )
                    }
                    content()
                }
            }
        } else {
            content()
        }
    }
}
