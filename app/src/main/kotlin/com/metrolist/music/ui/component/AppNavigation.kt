/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.ui.theme.SevenXTuneRadii
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Stable
private fun isRouteSelected(
    currentRoute: String?,
    screenRoute: String,
    navigationItems: List<Screens>,
): Boolean {
    if (currentRoute == null) return false
    if (currentRoute == screenRoute) return true
    if (navigationItems.any { it.route == screenRoute } &&
        currentRoute.startsWith("$screenRoute/")
    ) {
        return true
    }

    // Fix: match the route template, not the resolved route
    if (screenRoute == "search_input" &&
        (currentRoute.startsWith("search/") || currentRoute == "search/{query}")
    ) {
        return true
    }

    return false
}

@Composable
fun AppNavigationRail(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
    onHomeLongHold: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.isDarkCanvas()
    val containerColor = sevenXTuneChromeSurface(colorScheme, pureBlack)
    val accentColor = if (isDark) SevenXTunePalette.Violet else colorScheme.primary
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current

    Row(modifier = modifier) {
        NavigationRail(
            containerColor = containerColor,
        ) {
            Spacer(modifier = Modifier.weight(1f))

            navigationItems.forEach { screen ->
                val isSelected = remember(currentRoute, screen.route) {
                    isRouteSelected(currentRoute, screen.route, navigationItems)
                }
                val currentIsSelected by rememberUpdatedState(isSelected)
                val iconRes = remember(isSelected, screen) {
                    if (isSelected) screen.iconIdActive else screen.iconIdInactive
                }

                val isSearchItem = screen == Screens.Search && onSearchLongClick != null
                val isHomeHoldItem = screen == Screens.Home && onHomeLongHold != null
                val interactionSource = remember { MutableInteractionSource() }

                // Long press detection using InteractionSource
                if (isSearchItem || isHomeHoldItem) {
                    LaunchedEffect(interactionSource) {
                        var isLongClick = false
                        interactionSource.interactions.collectLatest { interaction ->
                            when (interaction) {
                                is PressInteraction.Press -> {
                                    isLongClick = false
                                    delay(if (isHomeHoldItem) 15_000L else viewConfiguration.longPressTimeoutMillis)
                                    isLongClick = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isHomeHoldItem) onHomeLongHold.invoke() else onSearchLongClick?.invoke()
                                }

                                is PressInteraction.Release -> {
                                    if (!isLongClick) {
                                        onItemClick(screen, currentIsSelected)
                                    }
                                }

                                is PressInteraction.Cancel -> {
                                    isLongClick = false
                                }
                            }
                        }
                    }
                }

                NavigationRailItem(
                    selected = isSelected,
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = if (isDark) SevenXTunePalette.TextPrimary else colorScheme.primary,
                        unselectedIconColor = colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        indicatorColor = accentColor.copy(alpha = 0.20f),
                    ),
                    onClick = {
                        if (!isSearchItem && !isHomeHoldItem) {
                            onItemClick(screen, currentIsSelected)
                        }
                    },
                    interactionSource = interactionSource,
                    icon = {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = stringResource(screen.titleId),
                        )
                    },
                )
            }

            Spacer(modifier = Modifier.weight(1f))
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(sevenXTuneHairline(colorScheme)),
        )
    }
}

@Composable
fun AppNavigationBar(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
    slimNav: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
    onHomeLongHold: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.isDarkCanvas()
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current

    val dockShape = RoundedCornerShape(
        topStart = SevenXTuneRadii.hero,
        topEnd = SevenXTuneRadii.hero,
        bottomStart = 0.dp,
        bottomEnd = 0.dp,
    )
    val dockColor = sevenXTuneChromeSurface(colorScheme, pureBlack)
    val activeAccent = if (isDark) SevenXTunePalette.Violet else colorScheme.primary
    val activeContent = if (isDark) SevenXTunePalette.TextPrimary else colorScheme.primary
    val topGlowBrush = if (isDark) {
        Brush.horizontalGradient(
            listOf(
                SevenXTunePalette.ElectricBlue.copy(alpha = 0.24f),
                SevenXTunePalette.Violet.copy(alpha = 0.34f),
                SevenXTunePalette.PulsePink.copy(alpha = 0.22f),
            ),
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                colorScheme.outlineVariant.copy(alpha = 0.45f),
                colorScheme.primary.copy(alpha = 0.28f),
                colorScheme.outlineVariant.copy(alpha = 0.45f),
            ),
        )
    }

    // Seamless bottom dock with rounded top shoulders and gradient hairline accent.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (slimNav) com.metrolist.music.constants.SlimNavBarHeight else com.metrolist.music.constants.NavigationBarHeight)
                .clip(dockShape)
                .background(dockColor)
                .border(
                    width = 1.dp,
                    brush = topGlowBrush,
                    shape = dockShape,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = if (slimNav) 4.dp else 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                navigationItems.forEach { screen ->
                    val isSelected =
                        remember(currentRoute, screen.route) {
                            isRouteSelected(currentRoute, screen.route, navigationItems)
                        }
                    val currentIsSelected by rememberUpdatedState(isSelected)
                    val selectedScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1f,
                        animationSpec = tween(durationMillis = 220),
                        label = "navIconScale",
                    )
                    val iconRes = remember(isSelected, screen) {
                        if (isSelected) screen.iconIdActive else screen.iconIdInactive
                    }

                    val isSearchItem = screen == Screens.Search && onSearchLongClick != null
                    val isHomeHoldItem = screen == Screens.Home && onHomeLongHold != null
                    val interactionSource = remember { MutableInteractionSource() }

                    if (isSearchItem || isHomeHoldItem) {
                        LaunchedEffect(interactionSource) {
                            var isLongClick = false

                            interactionSource.interactions.collectLatest { interaction ->
                                when (interaction) {
                                    is PressInteraction.Press -> {
                                        isLongClick = false
                                        delay(
                                            if (isHomeHoldItem) {
                                                15_000L
                                            } else {
                                                viewConfiguration.longPressTimeoutMillis
                                            },
                                        )
                                        isLongClick = true
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)

                                        if (isHomeHoldItem) {
                                            onHomeLongHold?.invoke()
                                        } else {
                                            onSearchLongClick?.invoke()
                                        }
                                    }

                                    is PressInteraction.Release -> {
                                        if (!isLongClick) {
                                            onItemClick(screen, currentIsSelected)
                                        }
                                        isLongClick = false
                                    }

                                    is PressInteraction.Cancel -> {
                                        isLongClick = false
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(SevenXTuneRadii.control))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                            ) {
                                if (!isSearchItem && !isHomeHoldItem) {
                                    onItemClick(screen, currentIsSelected)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp)
                                .clip(RoundedCornerShape(SevenXTuneRadii.control)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = if (isSelected) 44.dp else 32.dp, height = if (slimNav) 24.dp else 28.dp)
                                    .scale(selectedScale)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) {
                                            activeAccent.copy(alpha = if (isDark) 0.20f else 0.14f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = activeAccent.copy(alpha = if (isDark) 0.34f else 0.24f),
                                                shape = RoundedCornerShape(12.dp),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(id = iconRes),
                                    contentDescription = stringResource(screen.titleId),
                                    tint = if (isSelected) {
                                        activeContent
                                    } else {
                                        colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    },
                                    modifier = Modifier.size(if (isSelected) 19.dp else 18.dp),
                                )
                            }

                            if (!slimNav) {
                                Text(
                                    text = stringResource(screen.titleId),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isSelected) {
                                        activeContent
                                    } else {
                                        colorScheme.onSurfaceVariant.copy(alpha = 0.70f)
                                    },
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(width = if (isSelected) 16.dp else 0.dp, height = 2.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isSelected) {
                                            sevenXTuneAccentBrush(colorScheme)
                                        } else {
                                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                        },
                                    ),
                            )
                        }
                    }
                }
            }

            // Mask the bottom border segment so the dock merges smoothly into the bottom inset bar.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(dockColor),
            )
        }
    }
}
