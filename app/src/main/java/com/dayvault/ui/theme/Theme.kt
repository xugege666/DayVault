package com.dayvault.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF2F6F73),
    onPrimary = Color.White,
    secondary = Color(0xFF7A5C34),
    tertiary = Color(0xFF5A6E3C),
    background = Color(0xFFF7F8F5),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1F1D)
)

@Composable
fun DayVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
