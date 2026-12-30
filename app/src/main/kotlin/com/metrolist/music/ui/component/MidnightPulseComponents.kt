package com.metrolist.music.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.ui.theme.SevenXTuneRadii

fun ColorScheme.isDarkCanvas(): Boolean = background.luminance() < 0.5f

fun sevenXTuneChromeSurface(
    colorScheme: ColorScheme,
    pureBlack: Boolean = false,
): Color = when {
    pureBlack -> Color.Black
    colorScheme.isDarkCanvas() -> SevenXTunePalette.MidnightSoft
    else -> colorScheme.surfaceContainerLow
}

fun sevenXTuneCardSurface(
    colorScheme: ColorScheme,
): Color = colorScheme.surfaceContainerLow

fun sevenXTuneHairline(
    colorScheme: ColorScheme,
): Color = if (colorScheme.isDarkCanvas()) {
    SevenXTunePalette.Hairline
} else {
    colorScheme.outlineVariant.copy(alpha = 0.45f)
}

fun sevenXTuneAccentBrush(
    colorScheme: ColorScheme,
    alpha: Float = 1f,
): Brush = if (colorScheme.isDarkCanvas()) {
    Brush.horizontalGradient(
        listOf(
            SevenXTunePalette.ElectricBlue.copy(alpha = alpha),
            SevenXTunePalette.Violet.copy(alpha = alpha),
            SevenXTunePalette.PulsePink.copy(alpha = alpha * 0.85f),
        ),
    )
} else {
    Brush.horizontalGradient(
        listOf(
            colorScheme.primary.copy(alpha = alpha),
            colorScheme.secondary.copy(alpha = alpha),
        ),
    )
}

fun sevenXTuneBorderBrush(
    colorScheme: ColorScheme,
    alpha: Float = 0.36f,
): Brush = if (colorScheme.isDarkCanvas()) {
    Brush.horizontalGradient(
        listOf(
            SevenXTunePalette.Violet.copy(alpha = alpha),
            SevenXTunePalette.ElectricBlue.copy(alpha = alpha * 0.7f),
        ),
    )
} else {
    Brush.horizontalGradient(
        listOf(
            colorScheme.primary.copy(alpha = alpha * 0.65f),
            colorScheme.outlineVariant.copy(alpha = alpha),
        ),
    )
}

/** Squircle tonal icon badge aligned with the About and Account redesigns. */
@Composable
fun SevenXTuneIconBadge(
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 13.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Crisp monospace metadata pill with optional status indicator dot. */
@Composable
fun SevenXTuneMetaPill(
    text: String,
    modifier: Modifier = Modifier,
    monospaced: Boolean = false,
    highlighted: Boolean = false,
    dotColor: Color? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.isDarkCanvas()
    val container = if (highlighted) {
        if (isDark) SevenXTunePalette.Violet.copy(alpha = 0.18f) else colorScheme.primaryContainer.copy(alpha = 0.85f)
    } else {
        colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.72f else 0.9f)
    }
    val content = if (highlighted) {
        if (isDark) SevenXTunePalette.TextPrimary else colorScheme.onPrimaryContainer
    } else {
        colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                (if (isDark) SevenXTunePalette.Violet else colorScheme.primary).copy(alpha = 0.38f)
            } else {
                sevenXTuneHairline(colorScheme)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (monospaced) FontFamily.Monospace else FontFamily.Default,
                    letterSpacing = if (monospaced) 0.3.sp else 0.4.sp,
                ),
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A screen-level title block for Listening Canvas surfaces.
 *
 * The optional actions slot keeps screen chrome local to the screen while
 * standardising title, eyebrow and supporting-copy hierarchy.
 */
@Composable
fun MidnightScreenHeading(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.isDarkCanvas()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!eyebrow.isNullOrBlank()) {
            Text(
                text = eyebrow.uppercase(),
                color = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                color = colorScheme.onBackground,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            actions?.invoke(this)
        }

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Consistent content-first section heading with a properly sized optional action. */
@Composable
fun MidnightSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = colorScheme.onBackground,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = actionLabel,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A quiet grouped surface; reserve borders for places that need separation. */
@Composable
fun MidnightSurface(
    modifier: Modifier = Modifier,
    bordered: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(SevenXTuneRadii.card),
        color = sevenXTuneCardSurface(colorScheme),
        contentColor = colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = if (bordered) {
            BorderStroke(1.dp, sevenXTuneHairline(colorScheme))
        } else {
            null
        },
    ) {
        content()
    }
}

/** Branded filter chip with explicit selected, disabled and pressed semantics. */
@Composable
fun MidnightFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.isDarkCanvas()
    val accent = if (isDark) SevenXTunePalette.Violet else colors.primary
    val selectedColor = accent.copy(alpha = if (enabled) 0.18f else 0.08f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 40.dp),
        shape = CircleShape,
        color = if (selected) selectedColor else colors.surfaceContainerHigh.copy(alpha = if (isDark) 0.68f else 0.92f),
        contentColor = if (selected) {
            if (isDark) SevenXTunePalette.TextPrimary else colors.primary
        } else {
            colors.onSurfaceVariant
        },
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.50f) else sevenXTuneHairline(colors),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            leadingContent?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

