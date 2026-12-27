package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_PHOTO_DIMENSION_PX = 640
private const val MAX_JPEG_BYTES = 220_000
private const val MAX_BASE64_LENGTH = 420_000

@DrawableRes
fun productFallbackDrawable(imageKey: String): Int = when (imageKey) {
    "hero" -> R.drawable.img_hero_cafe_1796496072214
    "breakfast" -> R.drawable.img_food_breakfast_1796496072489
    "coffee" -> R.drawable.img_food_coffee_1796496072739
    "sandwich" -> R.drawable.img_food_sandwich_1796496073587
    else -> R.drawable.img_food_coffee_1796496072739
}

suspend fun encodeFoodPhotoFromUri(context: Context, uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(context, uri)
            val jpegBytes = ByteArrayOutputStream().use { baos ->
                var quality = 84
                do {
                    baos.reset()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    quality -= 10
                } while (baos.size() > MAX_JPEG_BYTES && quality >= 34)
                baos.toByteArray()
            }
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
            require(jpegBytes.isNotEmpty()) { "Could not compress selected image." }

            val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            require(encoded.length <= MAX_BASE64_LENGTH) {
                "Selected photo is too large even after compression. Please pick another image."
            }
            encoded
        }
    }

private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap {
    val resolver = context.contentResolver

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val modernResult = runCatching {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val origW = info.size.width
                val origH = info.size.height
                val largest = max(origW, origH)
                if (largest > MAX_PHOTO_DIMENSION_PX && origW > 0 && origH > 0) {
                    val scale = MAX_PHOTO_DIMENSION_PX.toFloat() / largest.toFloat()
                    val targetW = (origW * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (origH * scale).roundToInt().coerceAtLeast(1)
                    decoder.setTargetSize(targetW, targetH)
                }
            }
        }
        modernResult.getOrNull()?.let { return it }
    }

    val boundsOptions = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    val openedBoundsStream = resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOptions)
        true
    } ?: false
    require(openedBoundsStream) { "Could not read selected image." }

    val origWidth = boundsOptions.outWidth
    val origHeight = boundsOptions.outHeight
    require(origWidth > 0 && origHeight > 0) {
        "Selected file is not a supported image."
    }

    var sampleSize = 1
    while (origWidth / sampleSize > MAX_PHOTO_DIMENSION_PX * 2 ||
        origHeight / sampleSize > MAX_PHOTO_DIMENSION_PX * 2
    ) {
        sampleSize *= 2
    }

    val decodeOptions = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
    }
    val sampledBitmap = resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: error("Failed to decode selected image.")

    val orientation = runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val orientedBitmap = applyExifOrientation(sampledBitmap, orientation)
    val scaledBitmap = scaleBitmapToMaxDimension(orientedBitmap, MAX_PHOTO_DIMENSION_PX)

    if (scaledBitmap !== orientedBitmap && orientedBitmap !== sampledBitmap && !orientedBitmap.isRecycled) {
        orientedBitmap.recycle()
    }
    if (scaledBitmap !== sampledBitmap && !sampledBitmap.isRecycled) {
        sampledBitmap.recycle()
    }
    return scaledBitmap
}

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

private fun scaleBitmapToMaxDimension(bitmap: Bitmap, maxDim: Int): Bitmap {
    val largest = max(bitmap.width, bitmap.height)
    if (largest <= maxDim) return bitmap
    val scale = maxDim.toFloat() / largest.toFloat()
    val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
}

private const val MAX_DECODED_CACHE_BYTES = 10 * 1024 * 1024 // 10 MB bounded bitmap cache

private val foodPhotoCache = object : LruCache<String, ImageBitmap>(MAX_DECODED_CACHE_BYTES) {
    override fun sizeOf(key: String, value: ImageBitmap): Int {
        // RGB_565 uses ~2 bytes/pixel (fall back conservatively if ARGB_8888)
        return (value.width * value.height * 2).coerceAtLeast(1)
    }
}

private fun foodPhotoCacheKey(imageBase64: String): String {
    val len = imageBase64.length
    val prefix = if (len >= 24) imageBase64.substring(0, 24) else imageBase64
    val suffix = if (len >= 24) imageBase64.substring(len - 24) else ""
    return "${len}_${imageBase64.hashCode()}_${prefix}_$suffix"
}

private fun getCachedFoodPhotoBitmap(imageBase64: String): ImageBitmap? {
    if (imageBase64.isBlank()) return null
    val key = foodPhotoCacheKey(imageBase64)
    return synchronized(foodPhotoCache) { foodPhotoCache.get(key) }
}

fun decodeFoodPhotoBitmap(imageBase64: String): ImageBitmap? {
    if (imageBase64.isBlank()) return null
    val key = foodPhotoCacheKey(imageBase64)
    synchronized(foodPhotoCache) {
        foodPhotoCache.get(key)?.let { return it }
    }
    return runCatching {
        val bytes = Base64.decode(imageBase64, Base64.DEFAULT)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PHOTO_DIMENSION_PX * 2 ||
            bounds.outHeight / sampleSize > MAX_PHOTO_DIMENSION_PX * 2
        ) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val imageBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
        if (imageBitmap != null) {
            synchronized(foodPhotoCache) {
                foodPhotoCache.put(key, imageBitmap)
            }
        }
        imageBitmap
    }.getOrNull()
}

@Composable
fun ProductFoodImage(
    imageBase64: String,
    imageKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val cachedBitmap = remember(imageBase64) { getCachedFoodPhotoBitmap(imageBase64) }
    val uploadedBitmap by produceState(initialValue = cachedBitmap, key1 = imageBase64) {
        if (imageBase64.isBlank()) {
            value = null
        } else if (cachedBitmap != null) {
            value = cachedBitmap
        } else {
            value = withContext(Dispatchers.Default) {
                decodeFoodPhotoBitmap(imageBase64)
            }
        }
    }

    val bitmap = cachedBitmap ?: uploadedBitmap
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = productFallbackDrawable(imageKey)),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
