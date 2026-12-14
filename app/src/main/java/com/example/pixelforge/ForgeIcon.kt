package com.example.pixelforge
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
// Рисуем иконки инструментов по координатам.
@Composable fun ForgeIcon(kind: String, description: String) {
    val vector = ImageVector.Builder(kind,24.dp,24.dp,24f,24f).apply {
        path(stroke=SolidColor(Color.Black),strokeLineWidth=2f) {
            when(kind) {
                "open" -> {
                    moveTo(3f, 5f)
                    lineTo(10f, 5f)
                    lineTo(12f, 8f)
                    lineTo(21f, 8f)
                    lineTo(19f, 20f)
                    lineTo(3f, 20f)
                    close()
                }
                "info" -> {
                    moveTo(12f, 3f)
                    lineTo(21f, 12f)
                    lineTo(12f, 21f)
                    lineTo(3f, 12f)
                    close()
                    moveTo(12f, 10f)
                    lineTo(12f, 16f)
                    moveTo(12f, 7f)
                    lineTo(12f, 8f)
                }
                "save" -> {
                    moveTo(12f, 3f)
                    lineTo(12f, 16f)
                    moveTo(6f, 10f)
                    lineTo(12f, 16f)
                    lineTo(18f, 10f)
                    moveTo(3f, 17f)
                    lineTo(3f, 21f)
                    lineTo(21f, 21f)
                    lineTo(21f, 17f)
                }
                "brush" -> {
                    moveTo(4f, 20f)
                    lineTo(7f, 13f)
                    lineTo(17f, 3f)
                    lineTo(21f, 7f)
                    lineTo(11f, 17f)
                    close()
                }
                "undo","back" -> {
                    moveTo(9f, 5f)
                    lineTo(3f, 11f)
                    lineTo(9f, 17f)
                    moveTo(3f, 11f)
                    lineTo(17f, 11f)
                    lineTo(21f, 15f)
                }
                "redo" -> {
                    moveTo(15f, 5f)
                    lineTo(21f, 11f)
                    lineTo(15f, 17f)
                    moveTo(21f, 11f)
                    lineTo(7f, 11f)
                    lineTo(3f, 15f)
                }
                "check" -> {
                    moveTo(4f, 12f)
                    lineTo(10f, 18f)
                    lineTo(21f, 5f)
                }
                "close" -> {
                    moveTo(5f, 5f)
                    lineTo(19f, 19f)
                    moveTo(19f, 5f)
                    lineTo(5f, 19f)
                }
                "grid" -> {
                    moveTo(3f, 3f)
                    lineTo(21f, 3f)
                    lineTo(21f, 21f)
                    lineTo(3f, 21f)
                    close()
                    moveTo(12f, 3f)
                    lineTo(12f, 21f)
                    moveTo(3f, 12f)
                    lineTo(21f, 12f)
                }
                else -> {
                    moveTo(3f, 6f)
                    lineTo(21f, 6f)
                    moveTo(3f, 12f)
                    lineTo(21f, 12f)
                    moveTo(3f, 18f)
                    lineTo(21f, 18f)
                }
            }
        }
    }.build()
    Icon(vector, contentDescription=description)
}
