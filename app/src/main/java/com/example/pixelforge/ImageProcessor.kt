package com.example.pixelforge

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

object ImageProcessor {
    // Цветовые настройки применяются к уменьшенной картинке до увеличения.
    fun process(
        source: Bitmap,
        size: Int,
        brightness: Int,
        contrast: Int,
        saturation: Int,
        grayscale: Boolean,
        palette: String = "Оригинал",
        limit: Int = 0,
        gridOnly: Boolean = false
    ): Bitmap {
        // Уменьшаем изображение до размера пиксельной сетки.
        val width = maxOf(1, source.width / size)
        val height = maxOf(1, source.height / size)
        val small = Bitmap.createScaledBitmap(source, width, height, true)
        val matrix = ColorMatrix()
        val saturationFactor = if (grayscale) 0f else saturation / 100f
        matrix.setSaturation(saturationFactor)
        // Контраст относительно среднего серого; яркость — смещение RGB.
        val factor = 1f + contrast / 100f
        val contrastOffset = 128f * (1f - factor)
        val brightnessOffset = brightness * 2.55f
        val offset = contrastOffset + brightnessOffset
        matrix.postConcat(ColorMatrix(floatArrayOf(
            factor, 0f, 0f, 0f, offset,
            0f, factor, 0f, 0f, offset,
            0f, 0f, factor, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        )))
        val colored = Bitmap.createBitmap(small.width, small.height, Bitmap.Config.ARGB_8888)
        val paint = Paint()
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        Canvas(colored).drawBitmap(small, 0f, 0f, paint)
        applyPalette(colored, palette, limit, grayscale)
        if (gridOnly) return colored
        return Bitmap.createScaledBitmap(
            colored, source.width, source.height, false
        )
    }

    // Палитра с равномерным распределением уровней RGB.
    private fun rgbPalette(count: Int): IntArray {
        val levels = when (count) {
            4 -> intArrayOf(2, 2, 1)
            8 -> intArrayOf(2, 2, 2)
            16 -> intArrayOf(2, 4, 2)
            32 -> intArrayOf(4, 4, 2)
            64 -> intArrayOf(4, 4, 4)
            else -> intArrayOf(8, 8, 4)
        }
        fun channel(i: Int, n: Int) = if (n == 1) 128 else i * 255 / (n - 1)
        val colors = mutableListOf<Int>()
        for (r in 0 until levels[0]) for (g in 0 until levels[1]) for (b in 0 until levels[2]) {
            colors.add(Color.rgb(channel(r, levels[0]), channel(g, levels[1]), channel(b, levels[2])))
        }
        return colors.toIntArray()
    }

    // Заменяем каждый пиксель ближайшим цветом палитры.
    private fun applyPalette(bitmap: Bitmap, style: String, limit: Int, grayscale: Boolean) {
        val colors = when {
            grayscale || style == "Grayscale" -> IntArray(if (limit == 0) 256 else limit) { i ->
                val v = i * 255 / ((if (limit == 0) 256 else limit) - 1)
                Color.rgb(v, v, v)
            }
            style == "Game Boy" -> intArrayOf(0x0F380F, 0x306230, 0x8BAC0F, 0x9BBC0F)
            style == "Retro" -> intArrayOf(
                0x000000, 0x1D2B53, 0x7E2553, 0x008751,
                0xAB5236, 0x5F574F, 0xC2C3C7, 0xFFF1E8,
                0xFF004D, 0xFFA300, 0xFFEC27, 0x00E436,
                0x29ADFF, 0x83769C, 0xFF77A8, 0xFFCCAA
            )
            style == "Sepia" -> intArrayOf(0x24160E, 0x63432B, 0xA67C52, 0xE2C49A, 0xFFF0D5)
            limit > 0 -> rgbPalette(limit)
            else -> return
        }
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        // Кэшируем найденные цвета, чтобы не повторять одинаковые вычисления.
        val cache = HashMap<Int, Int>()
        for (i in pixels.indices) {
            val pixel = pixels[i]
            val rgb = pixel and 0xFFFFFF
            var nearest = cache[rgb]
            if (nearest == null) {
                nearest = PixelLogic.nearest(pixel, colors) and 0xFFFFFF
                if (cache.size < 65536) cache[rgb] = nearest
            }
            pixels[i] = (pixel and 0xFF000000.toInt()) or (nearest and 0xFFFFFF)
        }
        bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    }
}
