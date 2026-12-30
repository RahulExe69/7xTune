/**
 * 7xTune Project (C) 2026
 */

package com.metrolist.music.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.ui.utils.backToMain

private const val SEVEN_X_MASTER_ICON =
    "https://raw.githubusercontent.com/RahulExe69/7x/main/brand/assets/icon.png"
private const val RAHUL_PROFILE_IMAGE =
    "https://avatars.githubusercontent.com/u/203097752?v=4"

private const val SEVEN_X_HUB_URL = "https://7xhub.vercel.app"
private const val SEVEN_X_TUNE_URL = "https://7xtune.vercel.app/"
private const val RAHUL_GITHUB_URL = "https://github.com/RahulExe69"

@Composable
fun AboutScreen(
    navController: NavController,
) {
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var masterIconFailed by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val topBarAlpha by remember {
        derivedStateOf { (scrollState.value / 240f).coerceIn(0f, 1f) }
    }

    val buildChannel = if (BuildConfig.DEBUG) "DEBUG" else "RELEASE"
    val buildFlavor = BuildConfig.FLAVOR.ifBlank { "standard" }.uppercase()
    val diagnosticsSummary = remember {
        "7xTune v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • $buildFlavor • $buildChannel\n${BuildConfig.APPLICATION_ID}"
    }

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
            // Full-bleed atmospheric editorial hero header
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(heroBackdrop),
            ) {
                // Giant typographic watermark for editorial poster depth
                Text(
                    text = "7x",
                    fontSize = 188.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-12).sp,
                    color = (if (isDark) Color.White else colorScheme.primary).copy(alpha = if (isDark) 0.045f else 0.08f),
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 22.dp, y = 44.dp),
                )

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Horizontal))
                            .padding(top = 68.dp, start = 20.dp, end = 20.dp, bottom = 24.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(
                                        if (isDark) SevenXTunePalette.SurfaceRaised else colorScheme.surfaceContainerHighest,
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                SevenXTunePalette.ElectricBlue.copy(alpha = 0.75f),
                                                SevenXTunePalette.Violet.copy(alpha = 0.75f),
                                                SevenXTunePalette.PulsePink.copy(alpha = 0.65f),
                                            ),
                                        ),
                                        shape = RoundedCornerShape(26.dp),
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!masterIconFailed) {
                                AsyncImage(
                                    model = SEVEN_X_MASTER_ICON,
                                    contentDescription = "7x master icon",
                                    contentScale = ContentScale.Fit,
                                    onError = { masterIconFailed = true },
                                    modifier = Modifier.fillMaxSize().padding(10.dp),
                                )
                            } else {
                                Text(
                                    text = "7x",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Black,
                                    color = colorScheme.primary,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "7x ECOSYSTEM",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.8.sp,
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1).sp,
                                color = colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = "Music, tuned to your world.",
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
                        AboutMetaChip(
                            text = "v${BuildConfig.VERSION_NAME}",
                            monospaced = true,
                            highlighted = true,
                        )
                        AboutMetaChip(text = buildFlavor)
                        AboutMetaChip(
                            text = buildChannel,
                            dotColor = if (BuildConfig.DEBUG) SevenXTunePalette.PulsePink else Color(0xFF39D98A),
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // Quick-jump action dock
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AboutQuickActionTile(
                            iconRes = R.drawable.explore_outlined,
                            label = "7x Hub",
                            modifier = Modifier.weight(1f),
                            accentColor = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary,
                            onClick = { uriHandler.openUri(SEVEN_X_HUB_URL) },
                        )
                        AboutQuickActionTile(
                            iconRes = R.drawable.language,
                            label = "Website",
                            modifier = Modifier.weight(1f),
                            accentColor = if (isDark) SevenXTunePalette.Violet else colorScheme.secondary,
                            onClick = { uriHandler.openUri(SEVEN_X_TUNE_URL) },
                        )
                        AboutQuickActionTile(
                            iconRes = R.drawable.github,
                            label = "GitHub",
                            modifier = Modifier.weight(1f),
                            accentColor = if (isDark) SevenXTunePalette.PulsePink else colorScheme.tertiary,
                            onClick = { uriHandler.openUri(RAHUL_GITHUB_URL) },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Asymmetric Bento Grid: What powers 7xTune
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AboutSectionLabel("THE EXPERIENCE")

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier =
                                Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight(),
                            shape = RoundedCornerShape(24.dp),
                            color = colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (isDark) {
                                    SevenXTunePalette.Violet.copy(alpha = 0.28f)
                                } else {
                                    colorScheme.primary.copy(alpha = 0.18f)
                                },
                            ),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    (if (isDark) SevenXTunePalette.Violet else colorScheme.primary).copy(alpha = 0.22f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                        )
                                        .padding(18.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colorScheme.primary.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.pulse_filled),
                                            contentDescription = null,
                                            tint = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(22.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Discovery",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Personalized picks, moods, and instant radio tuned to how you listen.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant,
                                            lineHeight = 17.sp,
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AboutCompactBentoTile(
                                iconRes = R.drawable.library_music_filled,
                                title = "Your Library",
                                subtitle = "Playlists, downloads & history",
                                accentColor = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary,
                            )
                            AboutCompactBentoTile(
                                iconRes = R.drawable.lyrics,
                                title = "Live Lyrics",
                                subtitle = "Synced lines & translation",
                                accentColor = if (isDark) SevenXTunePalette.PulsePink else colorScheme.tertiary,
                            )
                        }
                    }

                    // Bottom full-width strip in bento grid
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            (if (isDark) SevenXTunePalette.Magenta else colorScheme.secondary).copy(alpha = 0.16f),
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.group_filled),
                                    contentDescription = null,
                                    tint = if (isDark) SevenXTunePalette.Magenta else colorScheme.secondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Vibe Sync & Beyond",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Listen together in real time with QR invites and shared queues.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Creator Spotlight Banner
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AboutSectionLabel("CREATOR")

                    Surface(
                        onClick = { uriHandler.openUri(RAHUL_GITHUB_URL) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    SevenXTunePalette.Violet.copy(alpha = if (isDark) 0.4f else 0.25f),
                                    SevenXTunePalette.ElectricBlue.copy(alpha = if (isDark) 0.28f else 0.16f),
                                ),
                            ),
                        ),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                (if (isDark) SevenXTunePalette.Violet else colorScheme.primary).copy(alpha = 0.14f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    )
                                    .padding(18.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(66.dp)
                                            .border(
                                                width = 2.dp,
                                                brush = Brush.linearGradient(
                                                    listOf(
                                                        SevenXTunePalette.ElectricBlue,
                                                        SevenXTunePalette.Violet,
                                                        SevenXTunePalette.PulsePink,
                                                    ),
                                                ),
                                                shape = CircleShape,
                                            )
                                            .padding(3.dp),
                                ) {
                                    AsyncImage(
                                        model = RAHUL_PROFILE_IMAGE,
                                        contentDescription = "Rahul, creator of 7x",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "DESIGNED & BUILT BY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                    )
                                    Text(
                                        text = "Rahul",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black,
                                    )
                                    Text(
                                        text = "@RahulExe69 • Creator of 7x",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.primary.copy(alpha = 0.14f),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.navigate_next),
                                        contentDescription = "Open creator profile",
                                        tint = colorScheme.primary,
                                        modifier = Modifier.padding(10.dp).size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Minimalist Ecosystem Directory
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AboutSectionLabel("EXPLORE 7x")

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(colorScheme.surfaceContainerLow),
                    ) {
                        AboutDirectoryRow(
                            iconRes = R.drawable.explore_outlined,
                            title = "7x Ecosystem",
                            caption = "7xhub.vercel.app",
                            onClick = { uriHandler.openUri(SEVEN_X_HUB_URL) },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                        AboutDirectoryRow(
                            iconRes = R.drawable.music_note,
                            title = "7xTune Website",
                            caption = "7xtune.vercel.app",
                            onClick = { uriHandler.openUri(SEVEN_X_TUNE_URL) },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                        AboutDirectoryRow(
                            iconRes = R.drawable.github,
                            title = "Creator Profile",
                            caption = "github.com/RahulExe69",
                            onClick = { uriHandler.openUri(RAHUL_GITHUB_URL) },
                        )
                    }
                }

                // Monospace Build Diagnostics Ledger with Tap-to-Copy
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AboutSectionLabel("BUILD DETAILS", modifier = Modifier.weight(1f))
                        Surface(
                            onClick = {
                                copyAboutText(context, "7xTune build info", diagnosticsSummary)
                            },
                            shape = CircleShape,
                            color = colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.content_copy),
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Copy",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary,
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AboutSpecRow(
                                label = "Version",
                                value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant.copy(alpha = 0.3f),
                            )
                            AboutSpecRow(
                                label = "Variant",
                                value = "$buildFlavor / $buildChannel",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant.copy(alpha = 0.3f),
                            )
                            AboutSpecRow(
                                label = "Package ID",
                                value = BuildConfig.APPLICATION_ID,
                                onClick = {
                                    copyAboutText(context, "Package ID", BuildConfig.APPLICATION_ID)
                                },
                            )
                        }
                    }
                }

                // Editorial Footer Sign-off
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "7xTune  •  Part of the 7x Ecosystem",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "© 2026 7xTune Project",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Translucent floating top bar that solidifies smoothly on scroll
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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.32f)),
                ) {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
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
                    text = stringResource(R.string.about),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alpha(topBarAlpha),
                )

                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.32f)),
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp,
        modifier = modifier.padding(start = 4.dp),
    )
}

@Composable
private fun AboutMetaChip(
    text: String,
    monospaced: Boolean = false,
    highlighted: Boolean = false,
    dotColor: Color? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (highlighted) colorScheme.primary.copy(alpha = 0.16f) else colorScheme.surfaceContainerHigh.copy(alpha = 0.8f),
        border = BorderStroke(
            1.dp,
            if (highlighted) colorScheme.primary.copy(alpha = 0.42f) else colorScheme.outlineVariant.copy(alpha = 0.38f),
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
private fun AboutQuickActionTile(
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

@Composable
private fun AboutCompactBentoTile(
    iconRes: Int,
    title: String,
    subtitle: String,
    accentColor: Color,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.32f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun AboutDirectoryRow(
    iconRes: Int,
    title: String,
    caption: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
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

@Composable
private fun AboutSpecRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
        )
    }
}

private fun copyAboutText(
    context: Context,
    label: String,
    text: String,
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}
