/**
 * 7xTune Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.theme.SevenXTunePalette

/**
 * Shared editorial layout for 7xTune settings sub-screens, matching AboutScreen:
 * - Atmospheric gradient hero header with eyebrow, bold title, and optional subtitle
 * - Floating circular back button pinned directly below the system status bar
 * - Translucent top bar that smoothly fades in its background and title on scroll
 */
@Composable
fun EditorialSettingsScaffold(
    title: String,
    eyebrow: String = "SETTINGS",
    subtitle: String? = null,
    accentColor: Color? = null,
    onBack: () -> Unit,
    onLongBack: () -> Unit = onBack,
    actions: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val scrollState = rememberScrollState()
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    val topBarAlpha by remember {
        derivedStateOf { (scrollState.value / 180f).coerceIn(0f, 1f) }
    }

    val resolvedAccent = accentColor ?: if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary
    val secondaryAccent = if (isDark) SevenXTunePalette.Violet else colorScheme.secondary

    val heroBackdrop =
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    resolvedAccent.copy(alpha = 0.22f),
                    secondaryAccent.copy(alpha = 0.08f),
                    colorScheme.background,
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    colorScheme.primaryContainer.copy(alpha = 0.56f),
                    colorScheme.secondaryContainer.copy(alpha = 0.20f),
                    colorScheme.background,
                ),
            )
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colorScheme.background),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .windowInsetsPadding(
                        windowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    ),
        ) {
            // Atmospheric editorial header
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(heroBackdrop),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 66.dp, start = 20.dp, end = 20.dp, bottom = 18.dp),
                ) {
                    Text(
                        text = eyebrow.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = resolvedAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.6).sp,
                        color = colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                content = content,
            )

            Spacer(Modifier.height(24.dp))
        }

        // Translucent floating top bar pinned to system status bar (no extra AppBarHeight gap)
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(colorScheme.background.copy(alpha = topBarAlpha * 0.94f))
                    .statusBarsPadding()
                    .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.32f)),
                ) {
                    IconButton(
                        onClick = onBack,
                        onLongClick = onLongBack,
                        modifier = Modifier.size(42.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.cd_back),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .weight(1f)
                            .alpha(topBarAlpha),
                )

                if (actions != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        content = actions,
                    )
                }
            }
        }
    }
}
