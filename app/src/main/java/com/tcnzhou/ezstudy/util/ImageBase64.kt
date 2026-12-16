package com.tcnzhou.ezstudy.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

/**
 * 把相册图片压成 base64，供大模型视觉接口用。
 *
 * 为什么要压：原图 2000×2900、4MB，转 base64 接近 6MB，既慢又贵。
 * 长边限到 1600px、JPEG 质量 80，肉眼够看清题干，token 也省。
 */
object ImageBase64 {

    private const val MAX_SIDE = 1600
    private const val QUALITY = 80

    fun fromUri(context: Context, uri: Uri): String {
        val resolver = context.contentResolver

        // 先读尺寸，算出采样率，避免大图直接把内存打爆
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val sample = calculateSampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE)

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IllegalStateException("图片读不出来")

        val scaled = scaleDown(bitmap, MAX_SIDE)
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, QUALITY, output)
        if (scaled !== bitmap) bitmap.recycle()
        scaled.recycle()
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    private fun calculateSampleSize(width: Int, height: Int, maxSide: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (width / sample > maxSide * 2 || height / sample > maxSide * 2) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }
}
