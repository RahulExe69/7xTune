/**
 * 7xTune Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalChangelogState
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.ReleaseNotesCard
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.Updater

private data class SettingsEntry(
    val icon: Painter,
    val title: String,
    val description: String,
    val accentColor: Color,
    val onClick: () -> Unit,
)

@Composable
fun SettingsScreen(
    navController: NavController,
    latestVersionName: String,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val scrollState = rememberScrollState()
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    val topBarAlpha by remember {
        derivedStateOf { (scrollState.value / 220f).coerceIn(0f, 1f) }
    }

    val isAndroid12OrLater = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasAndroidAuto =
        remember {
            try {
                context.packageManager.getPackageInfo("com.google.android.projection.gearhead", 0)
                true
            } catch (_: Exception) {
                false
            }
        }

    val hasUpdate = BuildConfig.UPDATER_AVAILABLE && latestVersionName != BuildConfig.BASE_VERSION_NAME
    val buildFlavor = BuildConfig.FLAVOR.ifBlank { "standard" }.uppercase()

    val accentBlue = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary
    val accentViolet = if (isDark) SevenXTunePalette.Violet else colorScheme.secondary
    val accentPink = if (isDark) SevenXTunePalette.PulsePink else colorScheme.tertiary
    val accentMagenta = if (isDark) SevenXTunePalette.Magenta else colorScheme.primary

    val heroBackdrop =
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    SevenXTunePalette.Violet.copy(alpha = 0.28f),
                    SevenXTunePalette.ElectricBlue.copy(alpha = 0.12f),
                    colorScheme.background,
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    colorScheme.primaryContainer.copy(alpha = 0.72f),
                    colorScheme.secondaryContainer.copy(alpha = 0.34f),
                    colorScheme.background,
                ),
            )
        }

    val showChangelog = LocalChangelogState.current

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
            // Full-bleed atmospheric editorial hero header matching AboutScreen
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(heroBackdrop),
            ) {
                Text(
                    text = "7x",
                    fontSize = 188.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-12).sp,
                    color = (if (isDark) Color.White else colorScheme.primary)
                        .copy(alpha = if (isDark) 0.045f else 0.08f),
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 22.dp, y = 44.dp),
                )

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top))
                            .padding(top = 68.dp, start = 20.dp, end = 20.dp, bottom = 24.dp),
                ) {
                    Text(
                        text = "7xTUNE",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentBlue,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Personalize playback, look, and storage.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(16.dp))

                    // Inline technical version ribbon
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingsMetaChip(
                            text = "v${BuildConfig.VERSION_NAME}",
                            monospaced = true,
                            highlighted = true,
                        )
                        SettingsMetaChip(text = buildFlavor)
                        SettingsMetaChip(
                            text = if (hasUpdate) "UPDATE" else "UP TO DATE",
                            dotColor = if (hasUpdate) SevenXTunePalette.PulsePink else Color(0xFF39D98A),
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // Quick-jump action dock
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SettingsQuickActionTile(
                            iconRes = R.drawable.palette,
                            label = stringResource(R.string.appearance),
                            modifier = Modifier.weight(1f),
                            accentColor = accentPink,
                            onClick = { navController.navigate("settings/appearance") },
                        )
                        SettingsQuickActionTile(
                            iconRes = R.drawable.play,
                            label = "Playback",
                            modifier = Modifier.weight(1f),
                            accentColor = accentBlue,
                            onClick = { navController.navigate("settings/player") },
                        )
                        SettingsQuickActionTile(
                            iconRes = R.drawable.storage,
                            label = stringResource(R.string.storage),
                            modifier = Modifier.weight(1f),
                            accentColor = accentViolet,
                            onClick = { navController.navigate("settings/storage") },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                if (hasUpdate) {
                    val releaseInfo = Updater.getCachedLatestRelease()
                    val downloadUrl = releaseInfo?.let { Updater.getDownloadUrlForCurrentVariant(it) }

                    if (downloadUrl != null) {
                        Surface(
                            onClick = { uriHandler.openUri(downloadUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                accentViolet.copy(alpha = 0.45f),
                            ),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    accentViolet.copy(alpha = 0.22f),
                                                    accentBlue.copy(alpha = 0.08f),
                                                ),
                                            ),
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(accentViolet.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.update),
                                            contentDescription = null,
                                            tint = accentBlue,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.new_version_available),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onSurface,
                                        )
                                        Text(
                                            text = latestVersionName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = FontFamily.Monospace,
                                            color = accentBlue,
                                        )
                                    }
                                    Icon(
                                        painter = painterResource(R.drawable.arrow_forward),
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    ReleaseNotesCard()
                }

                SettingsDirectorySection(
                    title = stringResource(R.string.settings_section_ui),
                    entries = listOf(
                        SettingsEntry(
                            painterResource(R.drawable.palette),
                            stringResource(R.string.appearance),
                            "Themes, colours, navigation and display",
                            accentPink,
                        ) { navController.navigate("settings/appearance") },
                    ),
                )

                SettingsDirectorySection(
                    title = stringResource(R.string.settings_section_player_content),
                    entries = listOf(
                        SettingsEntry(
                            painterResource(R.drawable.play),
                            stringResource(R.string.player_and_audio),
                            "Playback, controls, downloads and audio behaviour",
                            accentBlue,
                        ) { navController.navigate("settings/player") },
                        SettingsEntry(
                            painterResource(R.drawable.language),
                            stringResource(R.string.content),
                            "Language, regional content and browsing preferences",
                            accentViolet,
                        ) { navController.navigate("settings/content") },
                        SettingsEntry(
                            painterResource(R.drawable.translate),
                            stringResource(R.string.ai_lyrics_translation),
                            "Translation providers and lyric language options",
                            accentMagenta,
                        ) { navController.navigate("settings/ai") },
                    ),
                )

                if (hasAndroidAuto) {
                    SettingsDirectorySection(
                        title = "Android Auto",
                        entries = listOf(
                            SettingsEntry(
                                painterResource(R.drawable.ic_android_auto),
                                stringResource(R.string.android_auto),
                                "Control how 7xTune appears in Android Auto",
                                accentBlue,
                            ) { navController.navigate("settings/android_auto") },
                        ),
                    )
                }

                SettingsDirectorySection(
                    title = stringResource(R.string.settings_section_privacy),
                    entries = listOf(
                        SettingsEntry(
                            painterResource(R.drawable.security),
                            stringResource(R.string.privacy),
                            "Permissions, privacy controls and local app behaviour",
                            accentPink,
                        ) { navController.navigate("settings/privacy") },
                    ),
                )

                SettingsDirectorySection(
                    title = stringResource(R.string.settings_section_storage),
                    entries = listOf(
                        SettingsEntry(
                            painterResource(R.drawable.storage),
                            stringResource(R.string.storage),
                            "Downloads, cache and storage usage",
                            accentViolet,
                        ) { navController.navigate("settings/storage") },
                        SettingsEntry(
                            painterResource(R.drawable.restore),
                            stringResource(R.string.backup_restore),
                            "Back up and restore your 7xTune data",
                            accentBlue,
                        ) { navController.navigate("settings/backup_restore") },
                    ),
                )

                val systemEntries = buildList {
                    if (isAndroid12OrLater) {
                        add(
                            SettingsEntry(
                                painterResource(R.drawable.link),
                                stringResource(R.string.default_links),
                                "Choose whether 7xTune handles supported links",
                                accentBlue,
                            ) {
                                try {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                                            "package:${context.packageName}".toUri(),
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(context, R.string.open_app_settings_error, Toast.LENGTH_LONG).show()
                                } catch (_: SecurityException) {
                                    Toast.makeText(context, R.string.open_app_settings_error, Toast.LENGTH_LONG).show()
                                }
                            },
                        )
                    }

                    if (BuildConfig.UPDATER_AVAILABLE) {
                        add(
                            SettingsEntry(
                                painterResource(R.drawable.update),
                                stringResource(R.string.updater),
                                "Check and manage 7xTune updates",
                                accentViolet,
                            ) { navController.navigate("settings/updater") },
                        )
                    }

                    add(
                        SettingsEntry(
                            painterResource(R.drawable.newspaper),
                            stringResource(R.string.changelog),
                            "See what changed in recent releases",
                            accentMagenta,
                        ) { showChangelog.value = true },
                    )
                }

                SettingsDirectorySection(
                    title = stringResource(R.string.settings_section_system),
                    entries = systemEntries,
                )

                SettingsDirectorySection(
                    title = "7x",
                    entries = listOf(
                        SettingsEntry(
                            painterResource(R.drawable.info),
                            stringResource(R.string.about),
                            "A little about 7xTune and its creator",
                            accentPink,
                        ) { navController.navigate("settings/about") },
                    ),
                )

                Spacer(Modifier.height(12.dp))
            }
        }

        // Translucent floating top bar overlay matching AboutScreen
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(colorScheme.background.copy(alpha = topBarAlpha * 0.92f))
                    .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.alpha(topBarAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun SettingsDirectorySection(
    title: String,
    entries: List<SettingsEntry>,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsSectionLabel(title)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.36f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                entries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.28f),
                        )
                    }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClick = entry.onClick)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(entry.accentColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = entry.icon,
                                contentDescription = null,
                                tint = entry.accentColor,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = entry.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.arrow_forward),
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMetaChip(
    text: String,
    monospaced: Boolean = false,
    highlighted: Boolean = false,
    dotColor: Color? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (highlighted) {
            colorScheme.primary.copy(alpha = 0.16f)
        } else {
            colorScheme.surfaceContainerHigh.copy(alpha = 0.8f)
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) {
                colorScheme.primary.copy(alpha = 0.42f)
            } else {
                colorScheme.outlineVariant.copy(alpha = 0.38f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier =
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = if (monospaced) FontFamily.Monospace else FontFamily.Default,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) colorScheme.primary else colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingsQuickActionTile(
    iconRes: Int,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.36f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
