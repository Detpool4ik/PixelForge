package com.example.pixelforge

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun EditorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { ProjectStore(context.applicationContext) }
    val prefs = remember { context.getSharedPreferences("settings", 0) }
    var autoSave by remember { mutableStateOf(prefs.getBoolean("autosave", false)) }
    var projectId by remember { mutableStateOf<String?>(null) }
    var projectName by remember { mutableStateOf("Проект") }
    var gallery by remember { mutableStateOf(false) }
    var saveDialog by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var image by remember { mutableStateOf<LoadedImage?>(null) }
    var size by remember { mutableIntStateOf(12) }
    var brightness by remember { mutableIntStateOf(0) }
    var contrast by remember { mutableIntStateOf(0) }
    var saturation by remember { mutableIntStateOf(100) }
    var grayscale by remember { mutableStateOf(false) }
    var palette by remember { mutableStateOf("Оригинал") }
    var limit by remember { mutableIntStateOf(0) }
    fun reset() {
        palette = "Оригинал"
        limit = 0
        size = 12
        brightness = 0
        contrast = 0
        saturation = 100
        grayscale = false
    }
    var original by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            loading = true
            error = ""
            try {
                image = withContext(Dispatchers.IO) { ImageUtils.load(context, uri) }
                projectId = null
                projectName = image?.name ?: "Проект"
                reset()
                original = false
            } catch (e: Exception) { error = e.message ?: "Ошибка загрузки" }
            finally { loading = false }
        }
    }
    var format by remember { mutableStateOf("PNG") }
    var quality by remember { mutableIntStateOf(90) }
    var exportWidth by remember { mutableStateOf("") }
    var exportHeight by remember { mutableStateOf("") }
    var keepRatio by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val current = image
    var painting by remember { mutableStateOf(false) }
    var edited by remember(current, size, brightness, contrast, saturation, grayscale, palette, limit) { mutableStateOf<android.graphics.Bitmap?>(null) }
    val grid by produceState<android.graphics.Bitmap?>(null, current, size, brightness, contrast, saturation, grayscale, palette, limit) {
        value = null
        value = current?.let { withContext(Dispatchers.Default) { ImageProcessor.process(it.bitmap, size, brightness, contrast, saturation, grayscale, palette, limit, gridOnly = true) } }
    }
    val result = edited ?: grid
    // Автосохранение только уже созданного проекта, после завершения обработки.
    LaunchedEffect(result, projectId, autoSave) {
        val id = projectId
        val bitmap = result
        if (autoSave && id != null && bitmap != null) {
            kotlinx.coroutines.delay(800)
            try { store.save(id, projectName, bitmap) } catch (e: Exception) { error = e.message ?: "Ошибка автосохранения" }
        }
    }
    // Снимок параметров на момент открытия системного диалога.
    var pending by remember { mutableStateOf<ExportRequest?>(null) }
    val pngSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val request = pending
        pending = null
        if (uri != null && request != null) scope.launch {
            saving = true
            try { withContext(Dispatchers.IO) { ImageUtils.save(context, uri, request.bitmap, request.format, request.width, request.height, request.quality) }; message = "Изображение сохранено" }
            catch (e: Exception) { error = e.message ?: "Ошибка экспорта" }
            finally { saving = false }
        }
    }
    val jpegSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        val request = pending; pending = null
        if (uri != null && request != null) scope.launch {
            saving = true
            try { withContext(Dispatchers.IO) { ImageUtils.save(context, uri, request.bitmap, request.format, request.width, request.height, request.quality) }; message = "Изображение сохранено" }
            catch (e: Exception) { error = e.message ?: "Ошибка экспорта" }
            finally { saving = false }
        }
    }
    val webpSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/webp")) { uri ->
        val request = pending; pending = null
        if (uri != null && request != null) scope.launch {
            saving = true
            try { withContext(Dispatchers.IO) { ImageUtils.save(context, uri, request.bitmap, request.format, request.width, request.height, request.quality) }; message = "Изображение сохранено" }
            catch (e: Exception) { error = e.message ?: "Ошибка экспорта" }
            finally { saving = false }
        }
    }
    LaunchedEffect(current) {
        exportWidth = current?.bitmap?.width?.toString() ?: ""
        exportHeight = current?.bitmap?.height?.toString() ?: ""
        message = ""
    }
    var section by remember { mutableIntStateOf(-1) }
    var info by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    if (painting && result != null) {
        PixelPaint(result, onCancel = { painting = false }, onApply = { edited = it; original = false; painting = false })
        return
    }
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PixelForge", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { picker.launch("image/*") }, enabled = !loading) { ForgeIcon("open", "Открыть") }
                IconButton(onClick = { info = true }, enabled = current != null) { ForgeIcon("info", "Информация") }
            }
            
            Row {
                TextButton(onClick = { gallery = true }) { Text("Проекты") }
                TextButton(onClick = { saveDialog = true }, enabled = result != null) { Text("Сохранить проект") }
                TextButton(onClick = { settings = true }) { Text("Настройки") }
            }
            if (settings) AlertDialog(onDismissRequest = { settings = false }, title = { Text("Настройки") }, text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = autoSave, onCheckedChange = { autoSave = it; prefs.edit().putBoolean("autosave", it).apply() })
                    Text("Автосохранение проектов")
                }
            }, confirmButton = { TextButton(onClick = { settings = false }) { Text("Закрыть") } })
            if (saveDialog) {
                var name by remember { mutableStateOf(projectName) }
                AlertDialog(onDismissRequest = { saveDialog = false }, title = { Text("Сохранить проект") }, text = { OutlinedTextField(name, { name = it }, label = { Text("Название") }) }, confirmButton = {
                    TextButton(enabled = name.isNotBlank(), onClick = {
                        try { result?.let { projectId = store.save(projectId, name.trim(), it); projectName = name.trim() }; saveDialog = false }
                        catch (e: Exception) { error = e.message ?: "Ошибка сохранения"; saveDialog = false }
                    }) { Text("Сохранить") }
                })
            }
            if (gallery) ProjectsDialog(store, onClose = { gallery = false }, onOpen = { p ->
                try { image = store.open(p); reset(); size = 1; projectId = p.id; projectName = p.name; original = false; gallery = false }
                catch (e: Exception) { error = e.message ?: "Ошибка открытия"; gallery = false }
            }, onChanged = { id -> if (projectId == id) { projectId = null } })
            if (current == null) Button(onClick = { picker.launch("image/*") }, enabled = !loading,
                modifier = Modifier.fillMaxWidth()) { Text("Открыть изображение") }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            if (current != null) {
                if (info) AlertDialog(onDismissRequest = { info = false }, title = { Text("Изображение") }, text = {
                    Column {
                        Text(current.name, style = MaterialTheme.typography.titleMedium)
                        Text("${current.width} × ${current.height} px · ${current.format}")
                        Text(if (current.bytes >= 0) "Размер: ${current.bytes / 1024} КБ" else "Размер неизвестен")
                        Text("Рабочая копия: ${current.bitmap.width} × ${current.bitmap.height}")
                    }
                }, confirmButton = { TextButton(onClick = { info = false }) { Text("Закрыть") } })
                val preview = if (original) current.bitmap else result ?: current.bitmap
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Image(androidx.compose.ui.graphics.painter.BitmapPainter(preview.asImageBitmap(), filterQuality = FilterQuality.None), "Предпросмотр", Modifier.fillMaxWidth().height(340.dp).padding(8.dp), contentScale = ContentScale.Fit)
                }
                if (result == null && !original) LinearProgressIndicator(Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = original, onClick = { original = true }, label = { Text("Оригинал") })
                    FilterChip(selected = !original, onClick = { original = false }, label = { Text("Результат") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(onClick = { menu = true }) { ForgeIcon("tools", "Инструменты") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            listOf("Пиксели", "Цвет", "Палитра", "Экспорт").forEachIndexed { index, title ->
                                DropdownMenuItem(text = { Text(title) }, onClick = { section = index; menu = false })
                            }
                        }
                    }
                    IconButton(onClick = { painting = true }, enabled = result != null) { ForgeIcon("brush", "Pixel Paint") }
                    IconButton(onClick = { section = if (section == 3) -1 else 3 }) { ForgeIcon("save", "Экспорт") }
                    IconButton(onClick = { reset(); edited = null; original = false }) { ForgeIcon("undo", "Сброс") }
                    if (section >= 0) IconButton(onClick = { section = -1 }) { ForgeIcon("close", "Скрыть настройки") }
                }
                if (edited != null) Text("Изменение фильтров сбросит ручные правки.")
                if (section == 0) {
                Text("Размер пикселя: $size")
                Slider(value = size.toFloat(), onValueChange = { size = it.roundToInt(); original = false },
                    valueRange = 1f..64f, steps = 62)
                Text("Сетка: ${ (current.bitmap.width / size).coerceAtLeast(1) } × ${ (current.bitmap.height / size).coerceAtLeast(1) }")
                }
                if (section == 1) {
                Text("Цветовые настройки", style = MaterialTheme.typography.titleMedium)
                Text("Яркость: $brightness")
                Slider(value = brightness.toFloat(), onValueChange = { brightness = it.roundToInt(); original = false }, valueRange = -100f..100f)
                Text("Контрастность: $contrast")
                Slider(value = contrast.toFloat(), onValueChange = { contrast = it.roundToInt(); original = false }, valueRange = -100f..100f)
                Text("Насыщенность: $saturation%")
                Slider(value = saturation.toFloat(), onValueChange = { saturation = it.roundToInt(); original = false }, valueRange = 0f..200f, enabled = !grayscale)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Switch(checked = grayscale, onCheckedChange = { grayscale = it; original = false })
                    Spacer(Modifier.width(8.dp))
                    Text("Чёрно-белый режим")
                }
                }
                if (section == 2) {
                Text("Палитра Pixel Art", style = MaterialTheme.typography.titleMedium)
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { expanded = true }, enabled = !grayscale) { Text(palette) }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        listOf("Оригинал", "Game Boy", "Retro", "Grayscale", "Sepia").forEach { style ->
                            DropdownMenuItem(text = { Text(style) }, onClick = {
                                palette = style; expanded = false; original = false
                            })
                        }
                    }
                }
                if (palette == "Оригинал" || palette == "Grayscale" || grayscale) {
                    Text("Максимум RGB-цветов: ${if (limit == 0) "Без ограничения" else limit}")
                    var limitsOpen by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { limitsOpen = true }) { Text(if (limit == 0) "Без ограничения" else "$limit цветов") }
                        DropdownMenu(expanded = limitsOpen, onDismissRequest = { limitsOpen = false }) {
                            listOf(0, 4, 8, 16, 32, 64, 256).forEach { count ->
                                DropdownMenuItem(text = { Text(if (count == 0) "Без ограничения" else "$count цветов") }, onClick = {
                                    limit = count; limitsOpen = false; original = false
                                })
                            }
                        }
                    }
                } else Text("Готовая палитра использует собственный набор цветов.")
                }
                if (section in 0..2) OutlinedButton(onClick = { reset(); edited = null; original = false }, modifier = Modifier.fillMaxWidth()) { Text("Сбросить настройки") }
                if (section == 3) {
                HorizontalDivider()
                Text("Экспорт", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PNG", "JPEG", "WebP").forEach { item ->
                        FilterChip(selected = format == item, onClick = { format = item }, label = { Text(item) })
                    }
                }
                if (format != "PNG") {
                    Text("Качество: $quality%")
                    Slider(value = quality.toFloat(), onValueChange = { quality = it.roundToInt() }, valueRange = 1f..100f)
                } else Text("PNG: сохранение без потерь")
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Switch(checked = keepRatio, onCheckedChange = { keepRatio = it; if (it) exportHeight = exportWidth.toIntOrNull()?.let { w -> (w.toDouble() * current.bitmap.height / current.bitmap.width).roundToInt().coerceAtLeast(1).toString() } ?: "" })
                    Text("Сохранять пропорции")
                }
                OutlinedTextField(value = exportWidth, onValueChange = { text ->
                    exportWidth = text.filter { it.isDigit() }.take(4)
                    if (keepRatio) exportHeight = exportWidth.toIntOrNull()?.let { w -> (w.toDouble() * current.bitmap.height / current.bitmap.width).roundToInt().coerceAtLeast(1).toString() } ?: ""
                }, label = { Text("Ширина (px)") }, singleLine = true)
                OutlinedTextField(value = exportHeight, onValueChange = { exportHeight = it.filter { c -> c.isDigit() }.take(4) }, enabled = !keepRatio, label = { Text("Высота (px)") }, singleLine = true)
                Text("Допустимый размер: 1–4096 px по каждой стороне")
                val w = exportWidth.toIntOrNull() ?: 0
                val h = exportHeight.toIntOrNull() ?: 0
                Button(enabled = !saving && !loading && result != null && w in 1..4096 && h in 1..4096,
                    modifier = Modifier.fillMaxWidth(), onClick = {
                        val bitmap = result ?: return@Button
                        pending = ExportRequest(bitmap, format, w, h, quality)
                        error = ""; message = ""
                        when (format) {
                            "JPEG" -> jpegSaver.launch("pixelforge.jpg")
                            "WebP" -> webpSaver.launch("pixelforge.webp")
                            else -> pngSaver.launch("pixelforge.png")
                        }
                    }) { Text(if (saving) "Сохранение..." else "Сохранить результат") }
                if (message.isNotEmpty()) Text(message)
                }
            } else if (!loading) Text("Выберите фотографию, чтобы начать обработку.")
        }
    }
}

private data class ExportRequest(val bitmap: android.graphics.Bitmap, val format: String, val width: Int, val height: Int, val quality: Int)
