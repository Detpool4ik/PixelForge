package com.example.pixelforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

// Точка входа в приложение.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PixelForgeTheme {
                EditorScreen()
            }
        }
    }
}
