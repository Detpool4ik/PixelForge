package com.example.pixelforge

import kotlin.math.abs
import kotlin.math.roundToInt

object PixelLogic {
    // Заливка: обходим соседние клетки, пока их цвет совпадает с исходным.
    fun fill(next: IntArray, w: Int, h: Int, x: Int, y: Int, color: Int) {
        if (x < 0 || x >= w || y < 0 || y >= h) return

        val start = y * w + x
        val target = next[start]
        if (target == color) return

        val queue = IntArray(next.size)
        var head = 0
        var tail = 0

        fun add(index: Int) {
            if (next[index] == target) {
                next[index] = color
                queue[tail] = index
                tail++
            }
        }

        add(start)
        while (head < tail) {
            val index = queue[head]
            head++
            val column = index % w
            val row = index / w

            if (column > 0) add(index - 1)
            if (column < w - 1) add(index + 1)
            if (row > 0) add(index - w)
            if (row < h - 1) add(index + w)
        }
    }

    // Кисть: заполняем клетки между предыдущей и текущей точками.
    fun stroke(next: IntArray, w: Int, h: Int, x: Int, y: Int,
               previous: Pair<Int, Int>?, brush: Int, color: Int) {
        if (x < 0 || x >= w || y < 0 || y >= h) return

        val startX = if (previous == null) x else previous.first
        val startY = if (previous == null) y else previous.second
        val distanceX = x - startX
        val distanceY = y - startY
        val steps = maxOf(1, abs(distanceX), abs(distanceY))

        for (i in 0..steps) {
            val offsetX = distanceX * i.toFloat() / steps
            val offsetY = distanceY * i.toFloat() / steps
            val centerX = (startX + offsetX).roundToInt()
            val centerY = (startY + offsetY).roundToInt()

            for (dy in 0 until brush) {
                for (dx in 0 until brush) {
                    val column = centerX + dx - brush / 2
                    val row = centerY + dy - brush / 2
                    if (column >= 0 && column < w && row >= 0 && row < h) {
                        next[row * w + column] = color
                    }
                }
            }
        }
    }

    // Ближайший цвет: сравниваем разницу красного, зелёного и синего.
    fun nearest(pixel: Int, colors: IntArray): Int {
        require(colors.isNotEmpty())
        var best = colors[0]
        var smallestDistance = Int.MAX_VALUE

        for (color in colors) {
            val red = channel(pixel, 16) - channel(color, 16)
            val green = channel(pixel, 8) - channel(color, 8)
            val blue = channel(pixel, 0) - channel(color, 0)
            val distance = red * red + green * green + blue * blue

            if (distance < smallestDistance) {
                smallestDistance = distance
                best = color
            }
        }
        // Сохраняем исходную прозрачность.
        val alpha = pixel and 0xFF000000.toInt()
        val rgb = best and 0xFFFFFF
        return alpha or rgb
    }

    // Из целого числа ARGB получаем один цветовой канал от 0 до 255.
    private fun channel(color: Int, shift: Int): Int {
        return (color ushr shift) and 255
    }
}
