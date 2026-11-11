package com.metrolist.music.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState

/**
 * Root tab content is visible only for the exact active back-stack entry.
 *
 * Compare entry IDs rather than route strings: Navigation can save and restore
 * multiple entries for the same route while switching between top-level tabs.
 */
internal fun isActiveRootDestination(
    destinationEntryId: String,
    currentEntryId: String?,
): Boolean = currentEntryId != null && destinationEntryId == currentEntryId

/**
 * Prevents NavHost's outgoing root destination from drawing over the new tab.
 *
 * The SaveableStateHolder saves the inactive screen subtree (scroll positions,
 * rememberSaveable values, etc.) while the NavBackStackEntry and its ViewModels
 * remain owned by Navigation. Detail destinations continue using NavHost's
 * normal transitions and are not wrapped by this helper.
 */
@Composable
internal fun ActiveRootDestination(
    navController: NavHostController,
    entry: NavBackStackEntry,
    content: @Composable () -> Unit,
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val saveableStateHolder = rememberSaveableStateHolder()

    if (isActiveRootDestination(entry.id, currentEntry?.id)) {
        saveableStateHolder.SaveableStateProvider(entry.id) {
            content()
        }
    } else {
        Box(Modifier.fillMaxSize())
    }
}
