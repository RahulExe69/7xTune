/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.SevenXTunePalette

@Composable
fun EmptyPlaceholder(
    @DrawableRes icon: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.isDarkCanvas()
    val badgeShape = RoundedCornerShape(26.dp)
    val accent = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(badgeShape)
                .background(
                    if (isDark) {
                        Brush.linearGradient(
                            listOf(
                                SevenXTunePalette.Violet.copy(alpha = 0.16f),
                                SevenXTunePalette.SurfaceRaised.copy(alpha = 0.82f),
                            ),
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                colorScheme.primaryContainer.copy(alpha = 0.55f),
                                colorScheme.surfaceContainerHigh,
                            ),
                        )
                    },
                )
                .border(
                    width = 1.dp,
                    brush = sevenXTuneBorderBrush(colorScheme, alpha = if (isDark) 0.44f else 0.30f),
                    shape = badgeShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(accent),
                modifier = Modifier.size(38.dp),
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
