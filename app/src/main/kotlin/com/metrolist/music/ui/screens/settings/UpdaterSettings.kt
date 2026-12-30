/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.R
import com.metrolist.music.ui.component.EditorialSettingsScaffold
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UpdaterScreen(
    navController: NavController
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    var isChecking by remember { mutableStateOf(false) }
    var updateAvailable by remember { mutableStateOf(false) }
    var latestVersion by remember { mutableStateOf<String?>(null) }
    var showChangelog by remember { mutableStateOf(false) }
    var changelogContent by remember { mutableStateOf<String?>(null) }
    var checkError by remember { mutableStateOf<String?>(null) }
    val failedToCheckUpdatesTemplate = stringResource(R.string.failed_to_check_updates)

    val coroutineScope = rememberCoroutineScope()

    fun performManualCheck() {
        coroutineScope.launch {
            isChecking = true
            checkError = null
            withContext(Dispatchers.IO) {
                Updater
                    .checkForUpdate(forceRefresh = true)
                    .onSuccess { (releaseInfo, hasUpdate) ->
                        if (releaseInfo != null) {
                            latestVersion = releaseInfo.versionName
                            updateAvailable = hasUpdate
                            changelogContent = releaseInfo.description
                        }
                    }.onFailure {
                        checkError = String.format(failedToCheckUpdatesTemplate, it.message ?: "Unknown error")
                    }
            }
            isChecking = false
        }
    }

    EditorialSettingsScaffold(
        title = stringResource(R.string.updater),
        eyebrow = "SYSTEM",
        subtitle = "Keep 7xTune up to date with the latest releases.",
        accentColor = if (isDark) SevenXTunePalette.Violet else colorScheme.secondary,
        onBack = navController::navigateUp,
        onLongBack = navController::backToMain,
    ) {
        Spacer(Modifier.height(8.dp))

        Material3SettingsGroup(
            title = stringResource(R.string.current_version),
            items =
                listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.info),
                        title = {
                            Text(stringResource(R.string.version_format, BuildConfig.VERSION_NAME))
                        },
                        description = {
                            val arch = BuildConfig.ARCHITECTURE
                            val variant = if (BuildConfig.CAST_AVAILABLE) "GMS" else "FOSS"
                            Text("$arch - $variant")
                        },
                    ),
                ),
        )

        Spacer(Modifier.height(18.dp))

        Material3SettingsGroup(
            title = stringResource(R.string.update_settings),
            items =
                listOf(
                    Material3SettingsItem(
                        title = {
                            Text(
                                stringResource(
                                    if (BuildConfig.DEBUG) {
                                        R.string.debug_updates_title
                                    } else {
                                        R.string.automatic_updates_title
                                    },
                                ),
                            )
                        },
                        description = {
                            Text(
                                stringResource(
                                    if (BuildConfig.DEBUG) {
                                        R.string.debug_updates_description
                                    } else {
                                        R.string.automatic_updates_description
                                    },
                                ),
                            )
                        },
                        icon = painterResource(R.drawable.update),
                    ),
                ),
        )

        if (!BuildConfig.DEBUG) {
            Spacer(Modifier.height(18.dp))

            Material3SettingsGroup(
                title = stringResource(R.string.check_for_updates_title),
                items =
                    listOf(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.refresh),
                            title = {
                                if (isChecking) {
                                    Text(stringResource(R.string.checking_for_updates))
                                } else if (latestVersion != null) {
                                    Text(stringResource(R.string.latest_version_format, latestVersion!!))
                                } else {
                                    Text(stringResource(R.string.check_for_updates_button))
                                }
                            },
                            trailingContent = {
                                if (isChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else if (updateAvailable) {
                                    Icon(
                                        painter = painterResource(R.drawable.download),
                                        contentDescription = stringResource(R.string.update_available_title),
                                        tint = colorScheme.primary,
                                    )
                                }
                            },
                            onClick = { if (!isChecking) performManualCheck() },
                        ),
                    ),
            )
        }

        checkError?.let {
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.errorContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.35f)),
            ) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        if (updateAvailable && latestVersion != null) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { showChangelog = !showChangelog },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    if (showChangelog) {
                        stringResource(R.string.hide_changelog)
                    } else {
                        stringResource(R.string.view_changelog)
                    },
                )
            }

            if (showChangelog && changelogContent != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.36f)),
                ) {
                    Text(
                        text = changelogContent!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}
