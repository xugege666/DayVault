package com.dayvault.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object DayVaultColors {
    val Background = Color(0xFFF5F7FB)
    val Surface = Color.White
    val SurfaceSubtle = Color(0xFFF9FBFD)
    val Ink = Color(0xFF171C24)
    val Muted = Color(0xFF667085)
    val Outline = Color(0xFFE2E8F0)
    val Primary = Color(0xFF2F5D8C)
    val PrimaryStrong = Color(0xFF17395F)
    val PrimarySoft = Color(0xFFE8F1FB)
    val Secondary = Color(0xFF0F766E)
    val SecondarySoft = Color(0xFFE4F6F3)
    val Accent = Color(0xFF6D5DF6)
    val AccentSoft = Color(0xFFEFECFF)
    val Warning = Color(0xFFB45309)
    val WarningSoft = Color(0xFFFFF4DE)
    val Danger = Color(0xFFBA1A1A)
    val DangerSoft = Color(0xFFFFE8E6)
}

internal object DayVaultLayout {
    val ScreenPadding = 20.dp
    val CardPadding = 18.dp
    val CardShape = RoundedCornerShape(24.dp)
    val CompactCardShape = RoundedCornerShape(18.dp)
    val ControlShape = RoundedCornerShape(16.dp)
}

internal val DayVaultHeroBrush = Brush.linearGradient(
    colors = listOf(
        DayVaultColors.PrimaryStrong,
        DayVaultColors.Primary,
        DayVaultColors.Accent
    )
)

@Composable
internal fun DayVaultCard(
    modifier: Modifier = Modifier,
    containerColor: Color = DayVaultColors.Surface,
    borderColor: Color = DayVaultColors.Outline,
    tonalElevation: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(DayVaultLayout.CardPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = DayVaultLayout.CardShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = tonalElevation),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun DayVaultSectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            color = DayVaultColors.Ink,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = DayVaultColors.Muted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun DayVaultInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    if (value.isBlank()) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = DayVaultColors.Muted,
            style = MaterialTheme.typography.labelLarge
        )
        Text(
            modifier = Modifier
                .weight(1f)
                .padding(start = 18.dp),
            text = value,
            color = DayVaultColors.Ink,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun DayVaultPill(
    text: String,
    containerColor: Color = DayVaultColors.PrimarySoft,
    contentColor: Color = DayVaultColors.Primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun DayVaultSoftBand(
    modifier: Modifier = Modifier,
    brush: Brush = DayVaultHeroBrush,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(brush, DayVaultLayout.CardShape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}
