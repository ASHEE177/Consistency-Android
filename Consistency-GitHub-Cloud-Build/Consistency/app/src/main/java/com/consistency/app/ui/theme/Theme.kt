package com.consistency.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ConsistencyColors = lightColorScheme(
    primary = Color(0xFF536DFE),
    onPrimary = Color.White,
    secondary = Color(0xFF00A896),
    tertiary = Color(0xFFFFB547),
    background = Color(0xFFF7F8FC),
    surface = Color.White,
    onSurface = Color(0xFF20243A)
)

@Composable
fun ConsistencyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ConsistencyColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
