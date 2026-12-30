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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalChangelogState
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.component.ReleaseNotesCard
import com.metrolist.music.utils.Updater

private data class SettingsRowItem(
    val icon: Painter,
    val title: String,
    val trailingText: String? = null,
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
    val showChangelog = LocalChangelogState.current

    // MainActivity already renders the top bar for the top-level Settings tab.
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colorScheme.background)
                .verticalScroll(scrollState)
                .windowInsetsPadding(
                    windowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                )
                .padding(horizontal = 16.dp),
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                windowInsets.only(WindowInsetsSides.Top),
            ),
        )
        Spacer(Modifier.height(8.dp))

        if (hasUpdate) {
            val releaseInfo = Updater.getCachedLatestRelease()
            val downloadUrl = releaseInfo?.let { Updater.getDownloadUrlForCurrentVariant(it) }

            if (downloadUrl != null) {
                Surface(
                    onClick = { uriHandler.openUri(downloadUrl) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.update),
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.new_version_available),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = latestVersionName,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.navigate_next),
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            ReleaseNotesCard()
            Spacer(Modifier.height(18.dp))
        }

        SettingsGroupCard(
            title = stringResource(R.string.appearance),
            items = listOf(
                SettingsRowItem(
                    icon = painterResource(R.drawable.palette),
                    title = stringResource(R.string.appearance),
                ) { navController.navigate("settings/appearance") },
                SettingsRowItem(
                    icon = painterResource(R.drawable.language),
                    title = stringResource(R.string.content),
                ) { navController.navigate("settings/content") },
                SettingsRowItem(
                    icon = painterResource(R.drawable.translate),
                    title = stringResource(R.string.ai_lyrics_translation),
                ) { navController.navigate("settings/ai") },
            ),
        )

        Spacer(Modifier.height(20.dp))

        SettingsGroupCard(
            title = stringResource(R.string.player_and_audio),
            items = buildList {
                add(
                    SettingsRowItem(
                        icon = painterResource(R.drawable.play),
                        title = stringResource(R.string.player_and_audio),
                    ) { navController.navigate("settings/player") },
                )
                add(
                    SettingsRowItem(
                        icon = painterResource(R.drawable.integration),
                        title = stringResource(R.string.integrations),
                    ) { navController.navigate("settings/integrations") },
                )
                if (hasAndroidAuto) {
                    add(
                        SettingsRowItem(
                            icon = painterResource(R.drawable.ic_android_auto),
                            title = stringResource(R.string.android_auto),
                        ) { navController.navigate("settings/android_auto") },
                    )
                }
            },
        )

        Spacer(Modifier.height(20.dp))

        SettingsGroupCard(
            title = stringResource(R.string.settings_section_storage),
            items = listOf(
                SettingsRowItem(
                    icon = painterResource(R.drawable.storage),
                    title = stringResource(R.string.storage),
                ) { navController.navigate("settings/storage") },
                SettingsRowItem(
                    icon = painterResource(R.drawable.restore),
                    title = stringResource(R.string.backup_restore),
                ) { navController.navigate("settings/backup_restore") },
                SettingsRowItem(
                    icon = painterResource(R.drawable.security),
                    title = stringResource(R.string.privacy),
                ) { navController.navigate("settings/privacy") },
            ),
        )

        Spacer(Modifier.height(20.dp))

        SettingsGroupCard(
            title = stringResource(R.string.settings_section_system),
            items = buildList {
                if (isAndroid12OrLater) {
                    add(
                        SettingsRowItem(
                            icon = painterResource(R.drawable.link),
                            title = stringResource(R.string.default_links),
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
                        SettingsRowItem(
                            icon = painterResource(R.drawable.update),
                            title = stringResource(R.string.updater),
                        ) { navController.navigate("settings/updater") },
                    )
                }

                add(
                    SettingsRowItem(
                        icon = painterResource(R.drawable.newspaper),
                        title = stringResource(R.string.changelog),
                    ) { showChangelog.value = true },
                )

                add(
                    SettingsRowItem(
                        icon = painterResource(R.drawable.info),
                        title = stringResource(R.string.about),
                        trailingText = "v${BuildConfig.VERSION_NAME}",
                    ) { navController.navigate("settings/about") },
                )
            },
        )

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    items: List<SettingsRowItem>,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp),
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 52.dp, end = 16.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                    }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClick = item.onClick)
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = item.icon,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (!item.trailingText.isNullOrBlank()) {
                            Text(
                                text = item.trailingText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.navigate_next),
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
