package com.example.pixelforge

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns

// Характеристики оригинала и уменьшенная копия для редактора.
data class LoadedImage(val bitmap: Bitmap, val name: String, val format: String,
                       val bytes: Long, val width: Int, val height: Int)

object ImageUtils {
    fun load(context: Context, uri: Uri): LoadedImage {
        val resolver = context.contentResolver
        var name = "Изображение"
        var bytes = -1L
        // Читаем имя и размер файла.
        val metadata = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null, null, null)
        if (metadata != null) metadata.use { cursor ->
            if (cursor.moveToFirst()) {
                if (!cursor.isNull(0)) name = cursor.getString(0)
                if (!cursor.isNull(1)) bytes = cursor.getLong(1)
            }
        }
        // Сначала читаем только размеры, чтобы не переполнить память.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri)
        if (boundsStream != null) boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Неподдерживаемое изображение" }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val stream = resolver.openInputStream(uri)
        if (stream == null) error("Не удалось открыть изображение")
        val bitmap = stream.use { BitmapFactory.decodeStream(it, null, options) }
        if (bitmap == null) error("Не удалось открыть изображение")
        var format = bounds.outMimeType
        if (format == null) format = resolver.getType(uri)
        if (format == null) format = "Неизвестен"
        return LoadedImage(bitmap, name, format,
            bytes, bounds.outWidth, bounds.outHeight)
    }
    // Экспорт рабочей копии без сглаживания пикселей.
    fun save(context: Context, uri: Uri, bitmap: Bitmap, format: String,
             width: Int, height: Int, quality: Int) {
        require(width in 1..4096 && height in 1..4096)
        val scaled = Bitmap.createScaledBitmap(bitmap, width, height, false)
        val codec = when (format) {
            "JPEG" -> Bitmap.CompressFormat.JPEG
            "WebP" -> if (android.os.Build.VERSION.SDK_INT >= 30)
                Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
            else -> Bitmap.CompressFormat.PNG
        }
        val output = context.contentResolver.openOutputStream(uri)
        if (output == null) error("Не удалось открыть файл")
        output.use { check(scaled.compress(codec, quality, it)) { "Ошибка сохранения" } }
    }
}
