package com.example.pixelforge

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// Выбор любого цвета через RGB или шестизначный HEX.
@Composable
fun ColorPickerDialog(
    initialColor: Int,
    onClose: () -> Unit,
    onSelect: (Int) -> Unit
) {
    var red by remember { mutableIntStateOf(AndroidColor.red(initialColor)) }
    var green by remember { mutableIntStateOf(AndroidColor.green(initialColor)) }
    var blue by remember { mutableIntStateOf(AndroidColor.blue(initialColor)) }
    var hex by remember { mutableStateOf(rgbHex(initialColor)) }
    val color = AndroidColor.rgb(red, green, blue)

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Выбор цвета") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    Modifier.fillMaxWidth().height(48.dp)
                        .background(Color(color))
                        .border(1.dp, MaterialTheme.colorScheme.outline)
                )
                RgbSlider("Красный", red) {
                    red = it
                    hex = rgbHex(AndroidColor.rgb(red, green, blue))
                }
                RgbSlider("Зелёный", green) {
                    green = it
                    hex = rgbHex(AndroidColor.rgb(red, green, blue))
                }
                RgbSlider("Синий", blue) {
                    blue = it
                    hex = rgbHex(AndroidColor.rgb(red, green, blue))
                }
                OutlinedTextField(
                    value = hex,
                    onValueChange = { text ->
                        var valid = ""
                        for (letter in text) {
                            if (letter in "0123456789abcdefABCDEF" && valid.length < 6) {
                                valid += letter
                            }
                        }
                        hex = valid
                        if (hex.length == 6) {
                            val selected = hex.toInt(16)
                            red = AndroidColor.red(selected)
                            green = AndroidColor.green(selected)
                            blue = AndroidColor.blue(selected)
                        }
                    },
                    label = { Text("HEX (6 символов)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = hex.length == 6,
                onClick = { onSelect(color) }
            ) {
                Text("Выбрать")
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Отмена") }
        }
    )
}

@Composable
private fun RgbSlider(name: String, value: Int, onChange: (Int) -> Unit) {
    Text("$name: $value")
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.roundToInt()) },
        valueRange = 0f..255f
    )
}

private fun rgbHex(color: Int): String {
    return "%06X".format(color and 0xFFFFFF)
}

// Готовые и недавно добавленные пользователем цвета.
@Composable
fun ColorSwatches(colors: List<Int>, onSelect: (Int) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (color in colors) {
            Box(
                Modifier.size(36.dp)
                    .background(Color(color))
                    .border(1.dp, MaterialTheme.colorScheme.outline)
                    .clickable { onSelect(color) }
            )
        }
    }
}
