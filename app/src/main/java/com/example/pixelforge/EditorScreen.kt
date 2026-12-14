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

@Composable
fun EditorScreen() {
    // Данные редактора и настройки приложения.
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
    // Возвращаем исходные значения фильтров.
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
    // Загрузка фотографии через системное окно.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            loading = true
            error = ""
            try {
                image = withContext(Dispatchers.IO) { ImageUtils.load(context, uri) }
                projectId = null
                val loaded = image
                if (loaded != null) projectName = loaded.name else projectName = "Проект"
                reset()
                original = false
            } catch (e: Exception) { error = "Ошибка загрузки" }
            finally { loading = false }
        }
    }
    val current = image
    var painting by remember { mutableStateOf(false) }
    // Ручные правки сбрасываются при изменении фильтров.
    var edited by remember(
        current, size, brightness, contrast, saturation, grayscale, palette, limit
    ) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    // Обрабатываем фото отдельно от интерфейса.
    val grid by produceState<android.graphics.Bitmap?>(
        null, current, size, brightness, contrast, saturation, grayscale, palette, limit
    ) {
        value = null
        if (current != null) {
            value = withContext(Dispatchers.Default) {
                ImageProcessor.process(
                    current.bitmap, size, brightness, contrast,
                    saturation, grayscale, palette, limit, gridOnly = true
                )
            }
        }
    }
    val manualResult = edited
    val result = if (manualResult != null) manualResult else grid
    // Автосохранение только уже созданного проекта, после завершения обработки.
    LaunchedEffect(result, projectId, autoSave) {
        val id = projectId
        val bitmap = result
        if (autoSave && id != null && bitmap != null) {
            kotlinx.coroutines.delay(800)
            try {
                store.save(id, projectName, bitmap)
            } catch (e: Exception) {
                error = "Ошибка автосохранения"
            }
        }
    }
    var section by remember { mutableIntStateOf(-1) }
    var info by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    if (painting && result != null) {
        PixelPaint(
            result,
            onCancel = { painting = false },
            onApply = {
                edited = it
                original = false
                painting = false
            }
        )
        return
    }
    // Основной экран и панель инструментов.
    Scaffold { padding ->
        val screenModifier = Modifier.fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
        Column(screenModifier,
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "PixelForge",
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { picker.launch("image/*") }, enabled = !loading) {
                    ForgeIcon("open", "Открыть")
                }
                IconButton(onClick = { info = true }, enabled = current != null) {
                    ForgeIcon("info", "Информация")
                }
            }
            
            Row {
                TextButton(onClick = { gallery = true }) { Text("Проекты") }
                TextButton(onClick = { saveDialog = true }, enabled = result != null) {
                    Text("Сохранить проект")
                }
                TextButton(onClick = { settings = true }) { Text("Настройки") }
            }
            // Настройки, сохранение и открытие проектов.
            if (settings) {
                AlertDialog(
                    onDismissRequest = { settings = false },
                    title = { Text("Настройки") },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = autoSave,
                                onCheckedChange = {
                                    autoSave = it
                                    prefs.edit().putBoolean("autosave", it).apply()
                                }
                            )
                            Text("Автосохранение проектов")
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { settings = false }) { Text("Закрыть") }
                    }
                )
            }
            if (saveDialog) {
                var name by remember { mutableStateOf(projectName) }
                AlertDialog(
                    onDismissRequest = { saveDialog = false },
                    title = { Text("Сохранить проект") },
                    text = {
                        OutlinedTextField(name, { name = it }, label = { Text("Название") })
                    },
                    confirmButton = {
                        TextButton(enabled = name.isNotBlank(), onClick = {
                            try {
                                if (result != null) {
                                    projectId = store.save(projectId, name.trim(), result)
                                    projectName = name.trim()
                                }
                            } catch (e: Exception) {
                                error = "Ошибка сохранения"
                            }
                            saveDialog = false
                        }) {
                            Text("Сохранить")
                        }
                    }
                )
            }
            if (gallery) {
                ProjectsDialog(
                    store,
                    onClose = { gallery = false },
                    onOpen = { p ->
                        try {
                            image = store.open(p)
                            reset()
                            size = 1
                            projectId = p.id
                            projectName = p.name
                            original = false
                        } catch (e: Exception) {
                            error = "Ошибка открытия"
                        }
                        gallery = false
                    },
                    onChanged = { id ->
                        if (projectId == id) projectId = null
                    }
                )
            }
            if (current == null) Button(onClick = { picker.launch("image/*") }, enabled = !loading,
                modifier = Modifier.fillMaxWidth()) { Text("Открыть изображение") }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            if (current != null) {
                if (info) {
                    AlertDialog(
                        onDismissRequest = { info = false },
                        title = { Text("Изображение") },
                        text = {
                            Column {
                                Text(current.name, style = MaterialTheme.typography.titleMedium)
                                Text("${current.width} × ${current.height} px · ${current.format}")
                                if (current.bytes >= 0) {
                                    Text("Размер: ${current.bytes / 1024} КБ")
                                } else {
                                    Text("Размер неизвестен")
                                }
                                Text("Рабочая копия: ${current.bitmap.width} × ${current.bitmap.height}")
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { info = false }) { Text("Закрыть") }
                        }
                    )
                }
                // Переключение оригинала и результата.
                val preview = if (original || result == null) current.bitmap else result
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    val painter = androidx.compose.ui.graphics.painter.BitmapPainter(
                        preview.asImageBitmap(), filterQuality = FilterQuality.None)
                    val previewModifier = Modifier.fillMaxWidth()
                        .height(340.dp)
                        .padding(8.dp)
                    Image(painter, "Предпросмотр", previewModifier, contentScale = ContentScale.Fit)
                }
                if (result == null && !original) LinearProgressIndicator(Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = original,
                        onClick = { original = true },
                        label = { Text("Оригинал") }
                    )
                    FilterChip(
                        selected = !original,
                        onClick = { original = false },
                        label = { Text("Результат") }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(onClick = { menu = true }) { ForgeIcon("tools", "Инструменты") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            val titles = listOf("Пиксели", "Цвет", "Палитра", "Экспорт")
                            for (index in titles.indices) {
                                val title = titles[index]
                                DropdownMenuItem(
                                    text = { Text(title) },
                                    onClick = {
                                        section = index
                                        menu = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { painting = true }, enabled = result != null) {
                        ForgeIcon("brush", "Pixel Paint")
                    }
                    IconButton(onClick = { section = if (section == 3) -1 else 3 }) {
                        ForgeIcon("save", "Экспорт")
                    }
                    IconButton(onClick = {
                        reset()
                        edited = null
                        original = false
                    }) {
                        ForgeIcon("undo", "Сброс")
                    }
                    if (section >= 0) {
                        IconButton(onClick = { section = -1 }) {
                            ForgeIcon("close", "Скрыть настройки")
                        }
                    }
                }
                if (edited != null) Text("Изменение фильтров сбросит ручные правки.")
                when (section) {
                    0 -> PixelSizePanel(size, current.bitmap.width, current.bitmap.height) {
                        size = it
                        original = false
                    }
                    1 -> ColorPanel(brightness, contrast, saturation, grayscale,
                        {
                            brightness = it
                            original = false
                        },
                        {
                            contrast = it
                            original = false
                        },
                        {
                            saturation = it
                            original = false
                        },
                        {
                            grayscale = it
                            original = false
                        })
                    2 -> PalettePanel(palette, limit, grayscale,
                        {
                            palette = it
                            original = false
                        },
                        {
                            limit = it
                            original = false
                        })
                }
                if (section in 0..2) {
                    OutlinedButton(
                        onClick = {
                            reset()
                            edited = null
                            original = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сбросить настройки")
                    }
                }
                if (section == 3) {
                    ExportPanel(current.bitmap.width, current.bitmap.height, result, loading)
                }
            } else if (!loading) Text("Выберите фотографию, чтобы начать обработку.")
        }
    }
}
