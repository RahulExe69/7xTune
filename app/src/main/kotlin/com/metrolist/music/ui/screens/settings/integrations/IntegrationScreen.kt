/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings.integrations

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.R
import com.metrolist.music.ui.component.EditorialSettingsScaffold
import com.metrolist.music.ui.component.IntegrationCard
import com.metrolist.music.ui.component.IntegrationCardItem
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.ui.utils.backToMain

@Composable
fun IntegrationScreen(
    navController: NavController
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    EditorialSettingsScaffold(
        title = stringResource(R.string.integrations),
        eyebrow = "CONNECTIONS",
        subtitle = "Link external apps and scrobbling services.",
        accentColor = if (isDark) SevenXTunePalette.Violet else colorScheme.primary,
        onBack = navController::navigateUp,
        onLongBack = navController::backToMain,
    ) {
        Spacer(Modifier.height(8.dp))
        IntegrationCard(
            title = stringResource(R.string.general),
            items = listOf(
                IntegrationCardItem(
                    icon = painterResource(R.drawable.discord),
                    title = { Text(stringResource(R.string.discord_integration)) },
                    description = { Text("Show what you're listening to on Discord") },
                    trailingContent = {
                        Icon(
                            painter = painterResource(R.drawable.arrow_forward),
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = { navController.navigate("settings/integrations/discord") }
                ),
                IntegrationCardItem(
                    icon = painterResource(R.drawable.music_note),
                    title = { Text(stringResource(R.string.lastfm_integration)) },
                    description = { Text("Scrobble tracks and sync listening history") },
                    trailingContent = {
                        Icon(
                            painter = painterResource(R.drawable.arrow_forward),
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = { navController.navigate("settings/integrations/lastfm") }
                )
            )
        )
    }
}
