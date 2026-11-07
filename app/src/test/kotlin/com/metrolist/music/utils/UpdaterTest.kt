package com.metrolist.music.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UpdaterTest {
    @Test
    fun extractsOnlyPlayStoreStyleAppNotes() {
        val releaseBody = """
            ## What's new in 7xTune
            <!-- 7XTUNE_APP_NOTES_START -->
            ### Improvements
            - Faster navigation between tabs
            - Fixed mini-player delay
            <!-- 7XTUNE_APP_NOTES_END -->

            ## Developer changelog
            Internal build details
        """.trimIndent()

        assertEquals(
            "• Faster navigation between tabs\n• Fixed mini-player delay",
            Updater.getAppFacingNotes(releaseBody),
        )
    }

    @Test
    fun removesInternalMarkersFromFullReleaseNotes() {
        val body = """
            ## What's new
            <!-- 7XTUNE_APP_NOTES_START -->
            - Faster navigation
            <!-- 7XTUNE_APP_NOTES_END -->
            ## Developer changelog
            Technical details
        """.trimIndent()

        val displayed = Updater.getDisplayReleaseNotes(body)
        assertEquals(false, displayed.contains("7XTUNE_APP_NOTES"))
        assertEquals(true, displayed.contains("Technical details"))
    }

    @Test
    fun fallsBackToLegacyReleaseDescriptionWithoutMarkers() {
        assertEquals(
            "Legacy release notes",
            Updater.getAppFacingNotes("Legacy release notes"),
        )
    }

    @Test
    fun parsesKmpReleaseArtifact() {
        val response =
            """
            {
              "tag_name": "v1.2.3",
              "body": null,
              "published_at": "2026-09-05T12:00:00Z",
              "assets": [{
                "name": "7xTune-universal-gms.apk",
                "browser_download_url": "https://example.com/7xTune-universal-gms.apk",
                "size": 42
              }]
            }
            """.trimIndent()
        val release = checkNotNull(Updater.parseKmpRelease(response))

        assertEquals("1.2.3", release.versionName)
        assertEquals("", release.description)
        assertEquals("https://example.com/7xTune-universal-gms.apk", release.assets.single().downloadUrl)
        assertNull(Updater.parseKmpRelease(response.replace("7xTune-universal-gms.apk", "7xTune-universal-foss.apk")))
        assertNull(Updater.parseKmpRelease(response.replace("7xTune-universal-gms.apk", "Metrolist-with-Google-Cast.apk")))
    }
}
