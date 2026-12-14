package com.example.pixelforge

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
fun PixelPaint(source: Bitmap, onCancel: () -> Unit, onApply: (Bitmap) -> Unit) {
    // Размер холста и массив его пикселей.
    val w = source.width
    val h = source.height
    var pixels by remember(source) {
        val data = IntArray(w * h)
        source.getPixels(data, 0, w, 0, 0, w, h)
        mutableStateOf(data)
    }
    // История действий и настройки инструментов.
    val undo = remember { mutableStateListOf<IntArray>() }
    val redo = remember { mutableStateListOf<IntArray>() }
    var tool by remember { mutableStateOf("Кисть") }
    var color by remember { mutableIntStateOf(0xFF000000.toInt()) }
    var hex by remember { mutableStateOf("000000") }
    var brush by remember { mutableIntStateOf(1) }
    var zoom by remember { mutableStateOf(1f) }
    var grid by remember { mutableStateOf(true) }
    var pan by remember { mutableStateOf(false) }
    var toolsOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    // Запоминаем картинку до изменения.
    fun snapshot() {
        undo.add(pixels.copyOf())
        if (undo.size > 10) undo.removeAt(0)
        redo.clear()
    }
    // Применяем выбранный инструмент к клетке.
    fun paint(x: Int,y: Int, previous: Pair<Int,Int>?) {
        if (x !in 0 until w || y !in 0 until h) return
        if (tool == "Пипетка") {
            val index = y * w + x
            color = pixels[index]
            hex = "%06X".format(color and 0xFFFFFF)
            return
        }
        val next = pixels.copyOf()
        if (tool == "Заливка") {
            PixelLogic.fill(next,w,h,x,y,color)
        } else {
            val paintColor = if (tool == "Ластик") 0 else color
            PixelLogic.stroke(next, w, h, x, y, previous, brush, paintColor)
        }
        pixels = next
    }
    val bitmap = remember(pixels) { Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888) }
    BackHandler { confirm = true }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Выйти без сохранения?") },
            confirmButton = {
                TextButton(onClick = onCancel) { Text("Выйти") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text("Остаться") }
            }
        )
    }
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                IconButton(onClick={confirm=true}) { ForgeIcon("back", "Назад") }
                Text("$w × $h", Modifier.weight(1f))
                IconButton(onClick={onApply(bitmap)}) { ForgeIcon("check", "Применить") }
            }
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                Box {
                    IconButton(onClick={toolsOpen=true}) { ForgeIcon("tools", "Выбор инструмента: $tool") }
                    DropdownMenu(expanded=toolsOpen,onDismissRequest={toolsOpen=false}) {
                        val tools = listOf("Кисть", "Ластик", "Заливка", "Пипетка", "Перемещение")
                        for (t in tools) {
                            DropdownMenuItem(
                                text = { Text(t) },
                                onClick = {
                                    if (t == "Перемещение") {
                                        pan = true
                                    } else {
                                        tool = t
                                        pan = false
                                    }
                                    toolsOpen = false
                                }
                            )
                        }
                    }
                }
                Text(if(pan) "Холст" else tool, Modifier.weight(1f))
                IconButton(enabled = undo.isNotEmpty(), onClick = {
                    redo.add(pixels)
                    pixels = undo.removeAt(undo.lastIndex)
                }) {
                    ForgeIcon("undo", "Отмена")
                }
                IconButton(enabled = redo.isNotEmpty(), onClick = {
                    undo.add(pixels)
                    pixels = redo.removeAt(redo.lastIndex)
                }) {
                    ForgeIcon("redo", "Повтор")
                }
                IconButton(onClick={grid=!grid}) { ForgeIcon("grid", "Сетка") }
            }
            // Холст с масштабированием и перемещением.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF777777))) {
                val widthScale = maxWidth.value / w
                val heightScale = maxHeight.value / h
                val scale = min(widthScale, heightScale) * zoom
                val hs = rememberScrollState()
                val vs = rememberScrollState()
                Box(Modifier.fillMaxSize().horizontalScroll(hs,enabled=pan).verticalScroll(vs,enabled=pan)) {
                    val input = if(pan) Modifier else Modifier.pointerInput(tool,brush,color,w,h) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            // Переводим координаты касания в номер клетки.
                            fun cell(p: Offset): Pair<Int, Int> {
                                val column = (p.x / size.width * w).toInt()
                                val row = (p.y / size.height * h).toInt()
                                return Pair(column.coerceIn(0, w - 1), row.coerceIn(0, h - 1))
                            }
                            var last=cell(down.position)
                            if(tool!="Пипетка") snapshot()
                            paint(last.first,last.second,null)
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) break
                                if (change.pressed && (tool == "Кисть" || tool == "Ластик")) {
                                    val pos = cell(change.position)
                                    if (pos != last) {
                                        paint(pos.first, pos.second, last)
                                        last = pos
                                    }
                                }
                                change.consume()
                            } while(change.pressed)
                        }
                    }
                    Canvas(Modifier.requiredSize((w*scale).dp,(h*scale).dp).then(input)) {
                        val canvasWidth = maxOf(1, size.width.roundToInt())
                        val canvasHeight = maxOf(1, size.height.roundToInt())
                        drawImage(
                            bitmap.asImageBitmap(),
                            dstSize = IntSize(canvasWidth, canvasHeight),
                            filterQuality = FilterQuality.None
                        )
                        val cellWidth = size.width / w
                        val cellHeight = size.height / h
                        // Рисуем сетку, если клетки достаточно крупные.
                        if (grid && cellWidth >= 5 && cellHeight >= 5) {
                            val lineColor = Color.Black.copy(alpha = 0.3f)
                            for (x in 0..w) {
                                val position = x * cellWidth
                                drawLine(lineColor, Offset(position, 0f), Offset(position, size.height))
                            }
                            for (y in 0..h) {
                                val position = y * cellHeight
                                drawLine(lineColor, Offset(0f, position), Offset(size.width, position))
                            }
                        }
                    }
                }
            }
            Row {
                FilterChip(
                    selected = grid,
                    onClick = { grid = !grid },
                    label = { Text("Сетка") }
                )
                Text("  Масштаб ${zoom.roundToInt()}×")
            }
            Slider(value=zoom,onValueChange={zoom=it},valueRange=1f..8f)
            TextButton(onClick = { settingsOpen = !settingsOpen }) {
                val title = if (settingsOpen) "Скрыть настройки кисти" else "Настройки кисти ▾"
                Text(title)
            }
            // Настройки кисти и выбор цвета.
            if (settingsOpen) {
                Text("Кисть: $brush px")
                Slider(
                    value = brush.toFloat(),
                    onValueChange = { brush = it.roundToInt() },
                    valueRange = 1f..8f,
                    steps = 6
                )
                val colors = listOf(
                    0xFF000000, 0xFFFFFFFF, 0xFFFF4444, 0xFFFFAA00,
                    0xFFFFFF00, 0xFF44BB55, 0xFF4488FF, 0xFFAA55DD
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (c in colors) {
                        Box(
                            Modifier.size(36.dp)
                                .background(Color(c.toInt()))
                                .clickable {
                                    color = c.toInt()
                                    hex = "%06X".format(color and 0xFFFFFF)
                                }
                        )
                    }
                }
                OutlinedTextField(
                    value = hex,
                    onValueChange = { text ->
                        hex = text.filter { c -> c in "0123456789abcdefABCDEF" }.take(6)
                        if (hex.length == 6) {
                            color = 0xFF000000.toInt() or hex.toInt(16)
                        }
                    },
                    label = { Text("Цвет RGB (HEX)") },
                    singleLine = true
                )
            }
        }
    }
}
