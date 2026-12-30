/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.ui.theme.SevenXTuneRadii

@Composable
fun <T> EnumDialog(
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    title: String,
    current: T,
    values: List<T>,
    valueText: @Composable (T) -> String,
    valueDescription: (@Composable (T) -> String)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.isDarkCanvas()
    val accent = if (isDark) SevenXTunePalette.Violet else colorScheme.primary

    ListDialog(
        onDismiss = onDismiss,
    ) {
        if (title.isNotBlank()) {
            item(key = "enum_dialog_title") {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 10.dp),
                )
            }
        }
        items(values) { value ->
            val selected = value == current
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(SevenXTuneRadii.control))
                    .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable {
                        onSelect(value)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                RadioButton(
                    selected = selected,
                    onClick = null,
                )

                Column(
                    modifier = Modifier.padding(start = 12.dp),
                ) {
                    Text(
                        text = valueText(value),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.9f),
                    )
                    if (valueDescription != null) {
                        Text(
                            text = valueDescription(value),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
