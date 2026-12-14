package com.example.pixelforge

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

@Composable
fun PixelCanvas(
    bitmap: Bitmap,
    grid: Boolean,
    panMode: Boolean,
    continuous: Boolean,
    onStart: () -> Unit,
    onPaint: (Int, Int, Pair<Int, Int>?) -> Unit,
    onFinish: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val width = bitmap.width
    val height = bitmap.height
    var zoom by remember(width, height) { mutableStateOf(1f) }
    var offset by remember(width, height) { mutableStateOf(Offset.Zero) }

    // Используем свежие обработчики, не прерывая жест при обновлении рисунка.
    val startStroke by rememberUpdatedState(onStart)
    val paintCell by rememberUpdatedState(onPaint)
    val finishStroke by rememberUpdatedState(onFinish)
    val picture = remember(bitmap) { bitmap.asImageBitmap() }

    val input = Modifier.pointerInput(width, height, panMode, continuous) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            val slop = viewConfiguration.touchSlop
            var drawing = false
            var multiTouch = false
            var moved = false
            var lastCell: Pair<Int, Int>? = null
            var completed = false

            // Координаты касания переводим в координаты пиксельной сетки.
            fun cell(position: Offset): Pair<Int, Int>? {
                val bounds = imageBounds(size.width, size.height, width, height, zoom, offset)
                val x = position.x - bounds.left
                val y = position.y - bounds.top
                if (x < 0 || y < 0 || x >= bounds.width || y >= bounds.height) {
                    return null
                }
                val column = (x * width / bounds.width).toInt()
                val row = (y * height / bounds.height).toInt()
                return Pair(column, row)
            }

            fun draw(position: Offset) {
                val current = cell(position)
                if (current == null) {
                    lastCell = null
                    return
                }
                if (!drawing) {
                    startStroke()
                    drawing = true
                }
                if (current != lastCell) {
                    paintCell(current.first, current.second, lastCell)
                    lastCell = current
                }
            }

            try {
                do {
                    val event = awaitPointerEvent()
                    val fingers = event.changes.count { it.pressed }
                    val previousFingers = event.changes.count { it.previousPressed }

                    if (fingers >= 2) {
                        // Не рисуем, пока пользователь масштабирует холст.
                        if (drawing) {
                            finishStroke(true)
                            drawing = false
                        }
                        multiTouch = true

                        if (previousFingers >= 2) {
                            val center = event.calculateCentroid(useCurrent = false)
                            val factor = event.calculateZoom()
                            val newZoom = (zoom * factor).coerceIn(1f, 8f)
                            val ratio = newZoom / zoom
                            val screenCenter = Offset(size.width / 2f, size.height / 2f)

                            // Приближаем относительно точки между пальцами.
                            val distance = offset + screenCenter - center
                            val newOffset = center - screenCenter + distance * ratio
                            val shifted = newOffset + event.calculatePan()
                            zoom = newZoom
                            offset = limitOffset(
                                shifted, size.width, size.height, width, height, zoom
                            )
                        }
                    } else if (!multiTouch) {
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null) {
                            val distance = (change.position - down.position).getDistance()
                            if (distance > slop) moved = true

                            if (panMode && change.pressed) {
                                val movement = change.position - change.previousPosition
                                offset = limitOffset(
                                    offset + movement, size.width, size.height,
                                    width, height, zoom
                                )
                            } else if (!panMode) {
                                if (continuous && change.pressed && moved) {
                                    if (!drawing) draw(down.position)
                                    draw(change.position)
                                }
                                // Обычное короткое касание — один пиксель, заливка или пипетка.
                                if (!change.pressed && !moved) {
                                    draw(down.position)
                                }
                            }
                        }
                    }

                    for (change in event.changes) {
                        change.consume()
                    }
                } while (event.changes.any { it.pressed })
                completed = true
            } finally {
                if (drawing) finishStroke(!completed)
            }
        }
    }

    Canvas(
        modifier
            .clipToBounds()
            .background(Color(0xFF777777))
            .then(input)
    ) {
        val bounds = imageBounds(
            size.width.roundToInt(), size.height.roundToInt(),
            width, height, zoom, offset
        )
        drawImage(
            picture,
            dstOffset = IntOffset(bounds.left, bounds.top),
            dstSize = IntSize(bounds.width, bounds.height),
            filterQuality = FilterQuality.None
        )

        val cellWidth = bounds.width.toFloat() / width
        val cellHeight = bounds.height.toFloat() / height

        // Показываем линии сетки только при достаточном приближении.
        if (grid && cellWidth >= 5 && cellHeight >= 5) {
            val lineColor = Color.Black.copy(alpha = 0.3f)
            for (x in 0..width) {
                val position = bounds.left + x * cellWidth
                val start = Offset(position, bounds.top.toFloat())
                val end = Offset(position, (bounds.top + bounds.height).toFloat())
                drawLine(lineColor, start, end)
            }
            for (y in 0..height) {
                val position = bounds.top + y * cellHeight
                val start = Offset(bounds.left.toFloat(), position)
                val end = Offset((bounds.left + bounds.width).toFloat(), position)
                drawLine(lineColor, start, end)
            }
        }
    }
}

// Размер и положение изображения на экране.
private data class ImageBounds(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

private fun imageBounds(
    screenWidth: Int,
    screenHeight: Int,
    imageWidth: Int,
    imageHeight: Int,
    zoom: Float,
    offset: Offset
): ImageBounds {
    val widthScale = screenWidth.toFloat() / imageWidth
    val heightScale = screenHeight.toFloat() / imageHeight
    val scale = minOf(widthScale, heightScale) * zoom
    val width = maxOf(1, (imageWidth * scale).roundToInt())
    val height = maxOf(1, (imageHeight * scale).roundToInt())
    val left = ((screenWidth - width) / 2f + offset.x).roundToInt()
    val top = ((screenHeight - height) / 2f + offset.y).roundToInt()
    return ImageBounds(left, top, width, height)
}

// Не даём увести изображение за пределы видимой области.
private fun limitOffset(
    offset: Offset,
    screenWidth: Int,
    screenHeight: Int,
    imageWidth: Int,
    imageHeight: Int,
    zoom: Float
): Offset {
    val bounds = imageBounds(
        screenWidth, screenHeight, imageWidth, imageHeight, zoom, Offset.Zero
    )
    val maxX = maxOf(0f, (bounds.width - screenWidth) / 2f)
    val maxY = maxOf(0f, (bounds.height - screenHeight) / 2f)
    return Offset(
        offset.x.coerceIn(-maxX, maxX),
        offset.y.coerceIn(-maxY, maxY)
    )
}
