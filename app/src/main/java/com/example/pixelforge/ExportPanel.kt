package com.example.pixelforge

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


// Настройки экспорта и системный диалог сохранения.
private data class ExportRequest(val bitmap: Bitmap, val format: String,
                                 val width: Int, val height: Int, val quality: Int)

@Composable
fun ExportPanel(sourceWidth: Int, sourceHeight: Int, result: Bitmap?, loading: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf("PNG") }
    var quality by remember { mutableIntStateOf(90) }
    var widthText by remember(sourceWidth) { mutableStateOf(sourceWidth.toString()) }
    var heightText by remember(sourceHeight) { mutableStateOf(sourceHeight.toString()) }
    var keepRatio by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<ExportRequest?>(null) }

    // Записываем выбранный формат в файл.
    fun save(uri: Uri?) {
        val request = pending
        pending = null
        if (uri == null || request == null) return
        scope.launch {
            saving = true
            try {
                withContext(Dispatchers.IO) {
                    ImageUtils.save(context, uri, request.bitmap, request.format,
                        request.width, request.height, request.quality)
                }
                message = "Изображение сохранено"
            } catch (e: Exception) {
                message = "Ошибка экспорта"
            } finally {
                saving = false
            }
        }
    }

    // Системные окна для выбора места сохранения.
    val png = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { save(it) }
    val jpeg = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { save(it) }
    val webp = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/webp")
    ) { save(it) }
    Text("Экспорт")
    Row {
        for (item in listOf("PNG", "JPEG", "WebP")) {
            FilterChip(selected = format == item, onClick = { format = item }, label = { Text(item) })
        }
    }
    if (format != "PNG") {
        Text("Качество: $quality%")
        Slider(quality.toFloat(), { quality = it.roundToInt() }, valueRange = 1f..100f)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(keepRatio, {
            keepRatio = it
            if (keepRatio) heightText = proportionalHeight(widthText, sourceWidth, sourceHeight)
        })
        Text("Сохранять пропорции")
    }
    OutlinedTextField(widthText, {
        widthText = digitsOnly(it)
        if (keepRatio) heightText = proportionalHeight(widthText, sourceWidth, sourceHeight)
    }, label = { Text("Ширина (px)") }, singleLine = true)
    OutlinedTextField(heightText, { heightText = digitsOnly(it) },
        enabled = !keepRatio, label = { Text("Высота (px)") }, singleLine = true)
    val width = widthText.toIntOrNull()
    val height = heightText.toIntOrNull()
    val valid = width != null && height != null && width in 1..4096 && height in 1..4096
    Button(enabled = valid && result != null && !saving && !loading, onClick = {
        if (result != null && width != null && height != null) {
            pending = ExportRequest(result, format, width, height, quality)
            message = ""
            when (format) {
                "JPEG" -> jpeg.launch("pixelforge.jpg")
                "WebP" -> webp.launch("pixelforge.webp")
                else -> png.launch("pixelforge.png")
            }
        }
    }) { Text(if (saving) "Сохранение..." else "Сохранить результат") }
    Text("Допустимый размер: 1–4096 px")
    if (message.isNotEmpty()) Text(message)
}

private fun digitsOnly(text: String): String {
    var result = ""
    for (letter in text) {
        if (letter.isDigit() && result.length < 4) result += letter
    }
    return result
}

private fun proportionalHeight(text: String, originalWidth: Int, originalHeight: Int): String {
    val width = text.toIntOrNull()
    if (width == null) return ""
    // Высота меняется в той же пропорции, что и ширина.
    val scale = width.toDouble() / originalWidth
    val height = maxOf(1, (originalHeight * scale).roundToInt())
    return height.toString()
}
