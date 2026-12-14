package com.example.pixelforge

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ProjectsDialog(
    store: ProjectStore,
    onClose: () -> Unit,
    onOpen: (Project) -> Unit,
    onChanged: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Project?>(null) }
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    // Обновляем список при поиске или изменении проекта.
    val projects = remember(query, revision) {
        try {
            store.list(query)
        } catch (e: Exception) {
            emptyList()
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Мои проекты") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Поиск") }
                )
                if (projects.isEmpty()) Text("Нет проектов")
                for (p in projects) {
                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                    Row {
                        TextButton(onClick = { onOpen(p) }) {
                            Text("Открыть")
                        }
                        TextButton(onClick = {
                            selected = p
                            name = p.name
                        }) {
                            Text("Изменить")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (error.isNotEmpty()) Text(error)
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Закрыть") }
        }
    )

    // Переименование или удаление выбранного проекта.
    val p = selected
    if (p != null) {
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text("Изменить проект") },
            text = { OutlinedTextField(name, { name = it }) },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        try {
                            store.rename(p.id, name.trim())
                            onChanged(p.id)
                            revision++
                        } catch (e: Exception) {
                            error = e.message.orEmpty()
                        }
                        selected = null
                    }
                ) {
                    Text("Переименовать")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    try {
                        store.delete(p.id)
                        onChanged(p.id)
                        revision++
                    } catch (e: Exception) {
                        error = e.message.orEmpty()
                    }
                    selected = null
                }) {
                    Text("Удалить")
                }
            }
        )
    }
}
