package com.metrolist.music.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveRootDestinationTest {
    @Test
    fun `only the current back stack entry renders its root content`() {
        assertTrue(isActiveRootDestination("entry-home-1", "entry-home-1"))
        assertFalse(isActiveRootDestination("entry-settings-1", "entry-home-1"))
    }

    @Test
    fun `a stale entry with the same route identity cannot render after restore`() {
        // Navigation can save and restore entries with the same route. Entry IDs,
        // not route strings, determine which root content is allowed to draw.
        val previousSettingsEntry = "entry-settings-old"
        val restoredSettingsEntry = "entry-settings-restored"

        assertFalse(isActiveRootDestination(previousSettingsEntry, restoredSettingsEntry))
        assertTrue(isActiveRootDestination(restoredSettingsEntry, restoredSettingsEntry))
    }

    @Test
    fun `rapid root tab switches always expose only the latest entry`() {
        val switches = listOf(
            Triple("home-entry", "home-entry", true),
            Triple("settings-entry", "home-entry", false),
            Triple("settings-entry", "settings-entry", true),
            Triple("home-entry", "settings-entry", false),
            Triple("home-entry", "home-entry", true),
            Triple("settings-restored-entry", "home-entry", false),
            Triple("settings-restored-entry", "settings-restored-entry", true),
        )

        switches.forEach { (destinationEntryId, currentEntryId, expected) ->
            assertEquals(
                expected,
                isActiveRootDestination(destinationEntryId, currentEntryId),
            )
        }
    }

    @Test
    fun `no root destination renders when the controller has no active entry`() {
        assertFalse(isActiveRootDestination("entry-settings-1", null))
    }
}
