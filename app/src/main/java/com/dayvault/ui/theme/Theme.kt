package com.dayvault.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF2F5D8C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F1FB),
    onPrimaryContainer = Color(0xFF17395F),
    secondary = Color(0xFF0F766E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4F6F3),
    onSecondaryContainer = Color(0xFF063F3A),
    tertiary = Color(0xFF6D5DF6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEFECFF),
    onTertiaryContainer = Color(0xFF28205E),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF171C24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171C24),
    surfaceVariant = Color(0xFFE8ECF2),
    onSurfaceVariant = Color(0xFF667085),
    outline = Color(0xFFE2E8F0),
    error = Color(0xFFBA1A1A)
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFA7C7F0),
    onPrimary = Color(0xFF0A2B4C),
    primaryContainer = Color(0xFF17395F),
    onPrimaryContainer = Color(0xFFD5E6FA),
    secondary = Color(0xFF80D5CB),
    onSecondary = Color(0xFF003C37),
    secondaryContainer = Color(0xFF0E5C56),
    onSecondaryContainer = Color(0xFFE4F6F3),
    tertiary = Color(0xFFC8C0FF),
    onTertiary = Color(0xFF302782),
    tertiaryContainer = Color(0xFF4D40C9),
    onTertiaryContainer = Color(0xFFEFECFF),
    background = Color(0xFF10141B),
    onBackground = Color(0xFFE7ECF3),
    surface = Color(0xFF171C24),
    onSurface = Color(0xFFE7ECF3),
    surfaceVariant = Color(0xFF2A313D),
    onSurfaceVariant = Color(0xFFC6CEDA),
    outline = Color(0xFF3B4655),
    error = Color(0xFFFFB4AB)
)

private val DayVaultTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    )
}

private val DayVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DayVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme -> dynamicDarkColorScheme(context)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DayVaultTypography,
        shapes = DayVaultShapes,
        content = content
    )
}
