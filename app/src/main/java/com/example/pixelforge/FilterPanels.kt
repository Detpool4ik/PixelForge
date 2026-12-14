package com.example.pixelforge

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// Настройки размера пикселя.
@Composable
fun PixelSizePanel(size: Int, width: Int, height: Int, onSize: (Int) -> Unit) {
    Text("Размер пикселя: $size")
    Slider(value = size.toFloat(), onValueChange = { value ->
        onSize(value.roundToInt())
    }, valueRange = 1f..64f, steps = 62)
    val columns = maxOf(1, width / size)
    val rows = maxOf(1, height / size)
    Text("Сетка: $columns × $rows")
}

@Composable
// Ползунки яркости, контраста и насыщенности.
fun ColorPanel(brightness: Int, contrast: Int, saturation: Int, grayscale: Boolean,
               onBrightness: (Int) -> Unit, onContrast: (Int) -> Unit,
               onSaturation: (Int) -> Unit, onGrayscale: (Boolean) -> Unit) {
    Text("Цветовые настройки")
    Text("Яркость: $brightness")
    Slider(brightness.toFloat(), { value -> onBrightness(value.roundToInt()) }, valueRange = -100f..100f)
    Text("Контрастность: $contrast")
    Slider(contrast.toFloat(), { value -> onContrast(value.roundToInt()) }, valueRange = -100f..100f)
    Text("Насыщенность: $saturation%")
    Slider(
        saturation.toFloat(),
        { value -> onSaturation(value.roundToInt()) },
        valueRange = 0f..200f,
        enabled = !grayscale
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(grayscale, onGrayscale)
        Spacer(Modifier.width(8.dp))
        Text("Чёрно-белый режим")
    }
}

@Composable
// Выбор палитры и количества цветов.
fun PalettePanel(palette: String, limit: Int, grayscale: Boolean,
                 onPalette: (String) -> Unit, onLimit: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var limitsOpen by remember { mutableStateOf(false) }
    Text("Палитра Pixel Art")
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = !grayscale) { Text(palette) }
        DropdownMenu(expanded, { expanded = false }) {
            val palettes = listOf("Оригинал", "Game Boy", "Retro", "Grayscale", "Sepia")
            for (style in palettes) {
                DropdownMenuItem(text = { Text(style) }, onClick = {
                    onPalette(style)
                    expanded = false
                })
            }
        }
    }
    if (palette == "Оригинал" || palette == "Grayscale" || grayscale) {
        Text("Максимум цветов")
        Box {
            OutlinedButton(onClick = { limitsOpen = true }) {
                Text(colorLimitName(limit))
            }
            DropdownMenu(limitsOpen, { limitsOpen = false }) {
                for (count in listOf(0, 4, 8, 16, 32, 64, 256)) {
                    DropdownMenuItem(text = { Text(colorLimitName(count)) }, onClick = {
                        onLimit(count)
                        limitsOpen = false
                    })
                }
            }
        }
    } else {
        Text("Готовая палитра использует собственный набор цветов.")
    }
}

private fun colorLimitName(count: Int): String {
    if (count == 0) return "Без ограничения"
    return "$count цветов"
}
