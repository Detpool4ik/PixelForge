package com.example.pixelforge

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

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
    var colorDialog by remember { mutableStateOf(false) }
    val customColors = remember { mutableStateListOf<Int>() }
    var rainbowIndex by remember { mutableIntStateOf(0) }
    var beforeRainbow by remember { mutableIntStateOf(0) }
    var brush by remember { mutableIntStateOf(1) }
    var grid by remember { mutableStateOf(true) }
    var pan by remember { mutableStateOf(false) }
    var toolsOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var beforeStroke by remember { mutableStateOf<IntArray?>(null) }

    // Запоминаем рисунок до начала мазка.
    fun startStroke() {
        beforeStroke = pixels
        beforeRainbow = rainbowIndex
    }

    // При масштабировании отменяем начатый мазок.
    fun finishStroke(cancelled: Boolean) {
        val previous = beforeStroke
        if (previous != null) {
            if (cancelled) {
                pixels = previous
                rainbowIndex = beforeRainbow
            } else if (pixels !== previous) {
                undo.add(previous)
                if (undo.size > 10) undo.removeAt(0)
                redo.clear()
            }
        }
        beforeStroke = null
        if (!cancelled && tool == "Пипетка") tool = "Кисть"
    }
    // Применяем выбранный инструмент к клетке.
    fun paint(x: Int,y: Int, previous: Pair<Int,Int>?) {
        if (x !in 0 until w || y !in 0 until h) return
        if (tool == "Пипетка") {
            val index = y * w + x
            color = pixels[index]
            return
        }
        val next = pixels.copyOf()
        if (tool == "Заливка") {
            PixelLogic.fill(next, w, h, x, y, color)
        } else if (tool == "Радуга") {
            rainbowIndex = PixelLogic.rainbowStroke(
                next, w, h, x, y, previous, brush, rainbowIndex
            )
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
                        val tools = listOf(
                            "Кисть", "Ластик", "Заливка", "Пипетка", "Радуга", "Перемещение"
                        )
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
            // Один палец рисует, два пальца меняют масштаб и положение.
            PixelCanvas(
                bitmap = bitmap,
                grid = grid,
                panMode = pan,
                continuous = tool == "Кисть" || tool == "Ластик" || tool == "Радуга",
                onStart = { startStroke() },
                onPaint = { x, y, previous -> paint(x, y, previous) },
                onFinish = { cancelled -> finishStroke(cancelled) },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            Text("Два пальца — масштаб и перемещение")

            // Быстрый выбор цвета и инструментов.
            val previewColor = if (tool == "Радуга") {
                PixelLogic.rainbowColors[rainbowIndex]
            } else {
                color
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedButton(onClick = { colorDialog = true }) {
                    Box(Modifier.size(20.dp).background(Color(previewColor)))
                    Spacer(Modifier.width(8.dp))
                    Text("Цвет")
                }
                TextButton(onClick = {
                    tool = "Пипетка"
                    pan = false
                }) {
                    Text("Пипетка")
                }
                TextButton(onClick = {
                    tool = if (tool == "Радуга") "Кисть" else "Радуга"
                    pan = false
                }) {
                    Text(if (tool == "Радуга") "Радуга ✓" else "Радуга")
                }
            }
            if (colorDialog) {
                ColorPickerDialog(
                    initialColor = color,
                    onClose = { colorDialog = false },
                    onSelect = { selected ->
                        color = selected
                        if (!customColors.contains(selected)) {
                            customColors.add(selected)
                            if (customColors.size > 12) customColors.removeAt(0)
                        }
                        tool = "Кисть"
                        pan = false
                        colorDialog = false
                    }
                )
            }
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
                    0xFF000000.toInt(), 0xFFFFFFFF.toInt(),
                    0xFFFF4444.toInt(), 0xFFFFAA00.toInt(),
                    0xFFFFFF00.toInt(), 0xFF44BB55.toInt(),
                    0xFF4488FF.toInt(), 0xFFAA55DD.toInt()
                )
                ColorSwatches(colors + customColors) { selected ->
                    color = selected
                    tool = "Кисть"
                    pan = false
                }
            }
        }
    }
}
