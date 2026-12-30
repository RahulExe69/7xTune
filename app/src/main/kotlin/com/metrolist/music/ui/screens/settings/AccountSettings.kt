/**
 * 7xTune Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.utils.parseCookieString
import com.metrolist.music.BuildConfig
import com.metrolist.music.R
import com.metrolist.music.constants.AccountChannelHandleKey
import com.metrolist.music.constants.AccountEmailKey
import com.metrolist.music.constants.AccountNameKey
import com.metrolist.music.constants.DataSyncIdKey
import com.metrolist.music.constants.InnerTubeAuthUserKey
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.constants.UseLoginForBrowse
import com.metrolist.music.constants.VisitorDataKey
import com.metrolist.music.constants.YtmSyncKey
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.InfoLabel
import com.metrolist.music.ui.component.TextFieldDialog
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.utils.Updater
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.reportException
import com.metrolist.music.viewmodels.AccountSettingsViewModel
import com.metrolist.music.viewmodels.HomeViewModel
import kotlinx.coroutines.launch
import timber.log.Timber

@Composable
fun AccountSettings(
    navController: NavController,
    onClose: () -> Unit,
    latestVersionName: String,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    val (accountNamePref, _) = rememberPreference(AccountNameKey, "")
    val (accountEmail, _) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle, _) = rememberPreference(AccountChannelHandleKey, "")
    val (innerTubeCookie, onInnerTubeCookieChange) = rememberPreference(InnerTubeCookieKey, "")
    val (visitorData, _) = rememberPreference(VisitorDataKey, "")
    val (dataSyncId, _) = rememberPreference(DataSyncIdKey, "")
    val (authUser, _) = rememberPreference(InnerTubeAuthUserKey, "0")

    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }
    val (useLoginForBrowse, onUseLoginForBrowseChange) = rememberPreference(UseLoginForBrowse, true)
    val (ytmSync, onYtmSyncChange) = rememberPreference(YtmSyncKey, true)

    val homeViewModel: HomeViewModel = hiltViewModel()
    val accountSettingsViewModel: AccountSettingsViewModel = hiltViewModel()
    val accountName by homeViewModel.accountName.collectAsStateWithLifecycle()
    val accountImageUrl by homeViewModel.accountImageUrl.collectAsStateWithLifecycle()

    var showToken by remember { mutableStateOf(false) }
    var showTokenEditor by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val openTokenFlow: () -> Unit = {
        if (!isLoggedIn) {
            showTokenEditor = true
        } else if (!showToken) {
            showToken = true
        } else {
            showTokenEditor = true
        }
    }

    val backdropBrush =
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    SevenXTunePalette.Violet.copy(alpha = 0.22f),
                    colorScheme.background,
                    colorScheme.background,
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    colorScheme.primaryContainer.copy(alpha = 0.55f),
                    colorScheme.background,
                    colorScheme.background,
                ),
            )
        }

    if (showLogoutDialog) {
        DefaultDialog(
            onDismiss = { showLogoutDialog = false },
            title = { Text(stringResource(R.string.logout_dialog_title)) },
            content = {
                Text(
                    text = stringResource(R.string.logout_dialog_message),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            },
            buttons = {
                TextButton(
                    onClick = {
                        Timber.d("[LOGOUT_CLEAR] User chose to clear data")
                        scope.launch {
                            try {
                                accountSettingsViewModel.logoutAndClearLibraryData(context)
                                Timber.d("[LOGOUT_CLEAR] Library data cleared and account forgotten")
                            } catch (e: Exception) {
                                Timber.e(e, "[LOGOUT_CLEAR] Error clearing library data, proceeding with logout")
                                reportException(e)
                            }
                            onInnerTubeCookieChange("")
                            showLogoutDialog = false
                            onClose()
                        }
                    },
                ) {
                    Text(stringResource(R.string.logout_clear))
                }
                TextButton(
                    onClick = {
                        Timber.d("[LOGOUT_KEEP] User chose to keep data")
                        scope.launch {
                            accountSettingsViewModel.logoutKeepData(context, onInnerTubeCookieChange)
                            showLogoutDialog = false
                            onClose()
                        }
                    },
                ) {
                    Text(stringResource(R.string.logout_keep))
                }
            },
        )
    }

    if (showTokenEditor) {
        val text = """
            ***INNERTUBE COOKIE*** =$innerTubeCookie
            ***VISITOR DATA*** =$visitorData
            ***DATASYNC ID*** =$dataSyncId
            ***AUTH USER*** =$authUser
            ***ACCOUNT NAME*** =$accountNamePref
            ***ACCOUNT EMAIL*** =$accountEmail
            ***ACCOUNT CHANNEL HANDLE*** =$accountChannelHandle
        """.trimIndent()

        TextFieldDialog(
            initialTextFieldValue = TextFieldValue(text),
            onDone = { data ->
                var cookie = ""
                var visitorDataValue = ""
                var dataSyncIdValue = ""
                var authUserValue = "0"
                var accountNameValue = ""
                var accountEmailValue = ""
                var accountChannelHandleValue = ""

                data.split("\n").forEach {
                    when {
                        it.startsWith("***INNERTUBE COOKIE*** =") -> cookie = it.substringAfter("=")
                        it.startsWith("***VISITOR DATA*** =") -> visitorDataValue = it.substringAfter("=")
                        it.startsWith("***DATASYNC ID*** =") -> dataSyncIdValue = it.substringAfter("=")
                        it.startsWith("***AUTH USER*** =") -> authUserValue = it.substringAfter("=")
                        it.startsWith("***ACCOUNT NAME*** =") -> accountNameValue = it.substringAfter("=")
                        it.startsWith("***ACCOUNT EMAIL*** =") -> accountEmailValue = it.substringAfter("=")
                        it.startsWith("***ACCOUNT CHANNEL HANDLE*** =") -> accountChannelHandleValue = it.substringAfter("=")
                    }
                }

                accountSettingsViewModel.saveTokenAndRestart(
                    context = context,
                    cookie = cookie,
                    visitorData = visitorDataValue,
                    dataSyncId = dataSyncIdValue,
                    authUser = authUserValue,
                    accountName = accountNameValue,
                    accountEmail = accountEmailValue,
                    accountChannelHandle = accountChannelHandleValue,
                )
            },
            onDismiss = { showTokenEditor = false },
            singleLine = false,
            maxLines = 20,
            isInputValid = { fullText ->
                val cookieLine = fullText.lines()
                    .find { it.startsWith("***INNERTUBE COOKIE*** =") }
                val cookieValue =
                    cookieLine
                        ?.substringAfter("***INNERTUBE COOKIE*** =")
                        ?.trim()
                        ?: ""
                cookieValue.isNotEmpty() && "SAPISID" in parseCookieString(cookieValue)
            },
            extraContent = {
                Spacer(Modifier.height(8.dp))
                InfoLabel(text = stringResource(R.string.token_adv_login_description))
            },
        )
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(backdropBrush),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Minimal floating header with status badge & circular close control
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "ACCOUNT",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp,
                        color = colorScheme.onBackground,
                    )
                    Surface(
                        shape = CircleShape,
                        color =
                            if (isLoggedIn) {
                                Color(0xFF39D98A).copy(alpha = 0.16f)
                            } else {
                                colorScheme.surfaceContainerHigh
                            },
                        border = BorderStroke(
                            1.dp,
                            if (isLoggedIn) {
                                Color(0xFF39D98A).copy(alpha = 0.42f)
                            } else {
                                colorScheme.outlineVariant.copy(alpha = 0.36f)
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isLoggedIn) Color(0xFF39D98A) else colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        ),
                            )
                            Text(
                                text = if (isLoggedIn) "SYNCED" else "GUEST",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isLoggedIn) Color(0xFF39D98A) else colorScheme.onSurfaceVariant,
                                letterSpacing = 0.8.sp,
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.34f)),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.cd_back),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // Centered gradient-lit identity spotlight
            AccountIdentitySpotlight(
                isLoggedIn = isLoggedIn,
                isDark = isDark,
                accountName = accountName,
                accountEmail = accountEmail,
                accountChannelHandle = accountChannelHandle,
                accountImageUrl = accountImageUrl,
                onPrimaryAction = {
                    onClose()
                    navController.navigate(if (isLoggedIn) "account" else "login")
                },
                onSecondaryAction = {
                    if (isLoggedIn) {
                        showLogoutDialog = true
                    } else {
                        openTokenFlow()
                    }
                },
            )

            // Update alert banner when a newer release exists
            if (BuildConfig.UPDATER_AVAILABLE && latestVersionName != BuildConfig.BASE_VERSION_NAME) {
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
                            Brush.horizontalGradient(
                                listOf(
                                    SevenXTunePalette.ElectricBlue.copy(alpha = 0.65f),
                                    SevenXTunePalette.Violet.copy(alpha = 0.65f),
                                ),
                            ),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.update),
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.new_version_available),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Version $latestVersionName ready to download",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primary,
                            ) {
                                Text(
                                    text = "NEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Quick Bento actions when signed in
            if (isLoggedIn) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AccountQuickTile(
                        iconRes = R.drawable.account,
                        title = stringResource(R.string.switch_youtube_channel),
                        subtitle = accountChannelHandle.ifBlank { "Manage channels" },
                        accentColor = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = {
                            onClose()
                            navController.navigate("switch_channel")
                        },
                    )
                    AccountQuickTile(
                        iconRes = R.drawable.token,
                        title = if (showToken) "Edit token" else "Token access",
                        subtitle = if (showToken) stringResource(R.string.token_shown) else stringResource(R.string.token_hidden),
                        accentColor = if (isDark) SevenXTunePalette.PulsePink else colorScheme.tertiary,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = openTokenFlow,
                    )
                }
            }

            // Sync & Browsing 2-column Bento toggles
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "SYNC & BROWSING",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    if (!isLoggedIn) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.lock),
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Sign in to enable",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AccountToggleTile(
                        iconRes = R.drawable.explore_outlined,
                        title = stringResource(R.string.more_content),
                        subtitle = "Extra feeds from your account",
                        enabled = isLoggedIn,
                        checked = useLoginForBrowse,
                        accentColor = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.primary,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onCheckedChange = {
                            YouTube.useLoginForBrowse = it
                            onUseLoginForBrowseChange(it)
                        },
                    )
                    AccountToggleTile(
                        iconRes = R.drawable.sync,
                        title = stringResource(R.string.yt_sync),
                        subtitle = "Auto-sync library changes",
                        enabled = isLoggedIn,
                        checked = ytmSync,
                        accentColor = if (isDark) SevenXTunePalette.Violet else colorScheme.secondary,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onCheckedChange = onYtmSyncChange,
                    )
                }
            }

            // Connected services & utility directory
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "SERVICES",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.padding(start = 4.dp),
                )

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(colorScheme.surfaceContainerLow)
                            .border(
                                1.dp,
                                colorScheme.outlineVariant.copy(alpha = 0.34f),
                                RoundedCornerShape(22.dp),
                            ),
                ) {
                    AccountMenuRow(
                        iconRes = R.drawable.integration,
                        title = stringResource(R.string.integrations),
                        subtitle = "Connect Discord, Last.fm & supported services",
                        accentColor = if (isDark) SevenXTunePalette.Violet else colorScheme.primary,
                        onClick = {
                            onClose()
                            navController.navigate("settings/integrations")
                        },
                    )
                    if (!isLoggedIn) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.32f),
                        )
                        AccountMenuRow(
                            iconRes = R.drawable.token,
                            title = stringResource(R.string.advanced_login),
                            subtitle = "Import a YouTube Music auth token",
                            accentColor = if (isDark) SevenXTunePalette.PulsePink else colorScheme.tertiary,
                            onClick = openTokenFlow,
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.32f),
                    )
                    AccountMenuRow(
                        iconRes = R.drawable.info,
                        title = stringResource(R.string.about),
                        subtitle = "${stringResource(R.string.app_name)} • Version ${BuildConfig.VERSION_NAME}",
                        accentColor = if (isDark) SevenXTunePalette.ElectricBlue else colorScheme.secondary,
                        onClick = {
                            onClose()
                            navController.navigate("settings/about")
                        },
                    )
                }
            }

            // Minimal footer build signature
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${stringResource(R.string.app_name)}  •  v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            }
        }
    }
}

@Composable
private fun AccountIdentitySpotlight(
    isLoggedIn: Boolean,
    isDark: Boolean,
    accountName: String,
    accountEmail: String,
    accountChannelHandle: String,
    accountImageUrl: String?,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardGradient =
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    SevenXTunePalette.SurfaceBright,
                    SevenXTunePalette.Surface,
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    colorScheme.surfaceContainerHigh,
                    colorScheme.surfaceContainerLow,
                ),
            )
        }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(cardGradient)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            SevenXTunePalette.Violet.copy(alpha = if (isDark) 0.45f else 0.25f),
                            SevenXTunePalette.ElectricBlue.copy(alpha = if (isDark) 0.30f else 0.16f),
                            SevenXTunePalette.PulsePink.copy(alpha = if (isDark) 0.22f else 0.12f),
                        ),
                    ),
                    shape = RoundedCornerShape(30.dp),
                )
                .padding(horizontal = 22.dp, vertical = 26.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Luminous orbital avatar ring
            Box(
                modifier =
                    Modifier
                        .size(86.dp)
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
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDark) {
                                SevenXTunePalette.SurfaceHighlight
                            } else {
                                colorScheme.primaryContainer
                            },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoggedIn && !accountImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = accountImageUrl,
                        contentDescription = accountName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                } else {
                    Icon(
                        painter = painterResource(if (isLoggedIn) R.drawable.person else R.drawable.app_logo),
                        contentDescription = null,
                        tint = if (isDark) SevenXTunePalette.TextPrimary else colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(if (isLoggedIn) 38.dp else 56.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text =
                    if (isLoggedIn) {
                        accountName.ifBlank { stringResource(R.string.login) }
                    } else {
                        "Make 7xTune yours"
                    },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(6.dp))

            if (isLoggedIn) {
                if (accountEmail.isNotBlank()) {
                    Text(
                        text = accountEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (accountChannelHandle.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primary.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = accountChannelHandle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            } else {
                Text(
                    text = "Sign in with YouTube Music to sync playlists, likes, and personalized picks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccountBenefitPill("Playlists")
                    AccountBenefitPill("Likes")
                    AccountBenefitPill("Smart Mix")
                }
            }

            Spacer(Modifier.height(22.dp))

            // Side-by-side split action dock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Primary gradient CTA
                Box(
                    modifier =
                        Modifier
                            .weight(1.35f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        SevenXTunePalette.Violet,
                                        SevenXTunePalette.ElectricBlue,
                                    ),
                                ),
                            )
                            .clickable(onClick = onPrimaryAction),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(if (isLoggedIn) R.drawable.person else R.drawable.login),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isLoggedIn) "View profile" else stringResource(R.string.login),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }

                // Secondary action
                Surface(
                    onClick = onSecondaryAction,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    color =
                        if (isLoggedIn) {
                            colorScheme.error.copy(alpha = 0.10f)
                        } else {
                            colorScheme.surfaceContainerHigh.copy(alpha = 0.9f)
                        },
                    border = BorderStroke(
                        1.dp,
                        if (isLoggedIn) {
                            colorScheme.error.copy(alpha = 0.36f)
                        } else {
                            colorScheme.outlineVariant.copy(alpha = 0.45f)
                        },
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        Icon(
                            painter = painterResource(if (isLoggedIn) R.drawable.logout else R.drawable.token),
                            contentDescription = null,
                            tint = if (isLoggedIn) colorScheme.error else colorScheme.onSurface,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isLoggedIn) stringResource(R.string.action_logout) else "Token",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLoggedIn) colorScheme.error else colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountBenefitPill(label: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun AccountQuickTile(
    iconRes: Int,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.34f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun AccountToggleTile(
    iconRes: Int,
    title: String,
    subtitle: String,
    enabled: Boolean,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = { if (enabled) onCheckedChange(!checked) },
        enabled = enabled,
        modifier = modifier.alpha(if (enabled) 1f else 0.62f),
        shape = RoundedCornerShape(22.dp),
        color =
            if (enabled && checked) {
                accentColor.copy(alpha = 0.10f)
            } else {
                colorScheme.surfaceContainerLow
            },
        border = BorderStroke(
            1.dp,
            if (enabled && checked) {
                accentColor.copy(alpha = 0.38f)
            } else {
                colorScheme.outlineVariant.copy(alpha = 0.32f)
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = if (enabled) 0.18f else 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = if (enabled) accentColor else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Switch(
                    enabled = enabled,
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    thumbContent = {
                        Icon(
                            painter = painterResource(id = if (checked) R.drawable.check else R.drawable.close),
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                        )
                    },
                )
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp,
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
private fun AccountMenuRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            painter = painterResource(R.drawable.navigate_next),
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp),
        )
    }
}
