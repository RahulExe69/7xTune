/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metrolist.music.R
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.ui.theme.SevenXTuneRadii

@Composable
fun ForceUpdateDialog(
    currentVersion: String,
    latestVersion: String,
    releaseNotes: String,
    isUpdating: Boolean,
    progress: Int,
    errorMessage: String?,
    onUpdate: () -> Unit,
    onExit: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.isDarkCanvas()
    val accent = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary
    val headerWash = if (isDark) {
        Brush.verticalGradient(
            listOf(
                SevenXTunePalette.Violet.copy(alpha = 0.24f),
                SevenXTunePalette.ElectricBlue.copy(alpha = 0.08f),
                Color.Transparent,
            ),
        )
    } else {
        Brush.verticalGradient(
            listOf(
                colorScheme.primaryContainer.copy(alpha = 0.65f),
                Color.Transparent,
            ),
        )
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(SevenXTuneRadii.hero),
            color = if (isDark) SevenXTunePalette.Surface else colorScheme.surfaceContainerLow,
            contentColor = colorScheme.onSurface,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, sevenXTuneBorderBrush(colorScheme, alpha = if (isDark) 0.42f else 0.30f)),
        ) {
            Column(
                modifier = Modifier
                    .background(headerWash)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SevenXTuneIconBadge(
                        accentColor = accent,
                        size = 46.dp,
                        cornerRadius = 15.dp,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.update),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onExit) {
                        Text("Exit app")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "MANDATORY UPDATE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = accent,
                    )
                    Text(
                        text = "Update required",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = "A newer version of 7xTune is available. Update before continuing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SevenXTuneRadii.control))
                        .background(colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.56f else 0.85f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "INSTALLED",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.sp,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = currentVersion,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.arrow_forward),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LATEST",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.sp,
                            color = accent,
                        )
                        Text(
                            text = latestVersion,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }

                HorizontalDivider(color = sevenXTuneHairline(colorScheme))

                Text(
                    text = "RELEASE NOTES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = releaseNotes.ifBlank { "Performance improvements and bug fixes." },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                if (isUpdating) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(
                            progress = { if (progress > 0) progress / 100f else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Text(
                            text = if (progress > 0) "Downloading update… $progress%" else "Preparing update…",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                errorMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error,
                    )
                }

                Button(
                    onClick = onUpdate,
                    enabled = !isUpdating,
                    shape = RoundedCornerShape(SevenXTuneRadii.control),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(
                        text = if (errorMessage == null) "Update now" else "Retry update",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
