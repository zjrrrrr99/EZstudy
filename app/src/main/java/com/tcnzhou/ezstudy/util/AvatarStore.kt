package com.tcnzhou.ezstudy.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * 头像存储：从相册选图 → 居中裁剪成正方形 → 缩到 512px → JPEG 存到 App 内部 filesDir。
 *
 * 不申请存储权限（用系统照片选择器）；不进入数据库，也不进备份包。
 */
object AvatarStore {

    private const val FILE_NAME = "avatar.jpg"
    private const val MAX_SIDE = 512
    private const val QUALITY = 88

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun exists(context: Context): Boolean = file(context).exists()

    fun load(context: Context): Bitmap? {
        val f = file(context)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    /** 从相册 Uri 保存头像。失败返回 false。 */
    fun saveFromUri(context: Context, uri: Uri): Boolean = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        var sample = 1
        while (bounds.outWidth / sample > MAX_SIDE * 2 || bounds.outHeight / sample > MAX_SIDE * 2) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val source = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return false

        val side = minOf(source.width, source.height)
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, left, top, side, side)
        val scaled = if (side > MAX_SIDE) {
            Bitmap.createScaledBitmap(cropped, MAX_SIDE, MAX_SIDE, true)
        } else {
            cropped
        }

        FileOutputStream(file(context)).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
        }
        true
    }.getOrDefault(false)

    fun clear(context: Context) {
        file(context).delete()
    }
}
