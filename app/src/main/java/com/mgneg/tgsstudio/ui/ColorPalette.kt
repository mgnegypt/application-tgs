package com.mgneg.tgsstudio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object StudioColors {
    val swatches: List<Long> = listOf(
        0xFFF6F2FF, // Ice White
        0xFFBAFA2E, // Electric Acid Lime
        0xFFB5A1FF, // Lavender Neon
        0xFF7C4DFF, // Electric Violet
        0xFF00E5FF, // Cyan Neon
        0xFF00E676, // Matrix Green
        0xFFFFD54F, // Gold
        0xFFFF7043, // Sunset Orange
        0xFFFF3D81, // Hot Pink
        0xFFFF1744, // Crimson Red
        0xFF0E0C20, // Obsidian Indigo
        0xFF0B192C, // Deep Navy
        0xFF1A1A2E, // Midnight
        0xFF230A18, // Dark Wine
        0xFF000000  // Pure Black
    )
}

@Composable
fun ColorSwatchRow(
    label: String,
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(StudioColors.swatches) { argb ->
                val isSelected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 34.dp else 28.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) palette.royalPurple else palette.textMuted.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(argb) }
                )
            }
        }
    }
}
