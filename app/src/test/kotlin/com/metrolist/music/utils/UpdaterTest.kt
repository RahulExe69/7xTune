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
    fun rejectsReleaseAssetsWithoutGitHubSha256Digest() {
        val response = """
            {
              "tag_name": "v1.2.3",
              "published_at": "2026-09-05T12:00:00Z",
              "assets": [{
                "name": "7xTune-v1.2.3-release.apk",
                "browser_download_url": "https://example.com/7xTune.apk",
                "size": 42
              }]
            }
        """.trimIndent()

        assertNull(Updater.parseKmpRelease(response)?.assets?.singleOrNull()?.sha256)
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
                "name": "7xTune-v1.2.3-release.apk",
                "browser_download_url": "https://example.com/Metrolist.apk",
                "size": 42,
                "digest": "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
              }]
            }
            """.trimIndent()
        val release = checkNotNull(Updater.parseKmpRelease(response))

        assertEquals("1.2.3", release.versionName)
        assertEquals("", release.description)
        assertEquals("https://example.com/Metrolist.apk", release.assets.single().downloadUrl)
        assertEquals(
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            release.assets.single().sha256,
        )
        assertNull(Updater.parseKmpRelease(response.replace("7xTune-v1.2.3-release.apk", "7xTune-v1.2.3-with-Google-Cast.apk")))

        val brandedResponse = response.replace("7xTune-v1.2.3-release.apk", "7xTune-universal-gms.apk")
        assertEquals("1.2.3", checkNotNull(Updater.parseKmpRelease(brandedResponse)).versionName)

        val currentReleaseResponse = response.replace(
            "7xTune-v1.2.3-release.apk",
            "7xTune-universal-gms.apk",
        ).replace(
            "https://example.com/Metrolist.apk",
            "https://example.com/7xTune-universal-gms.apk",
        )
        assertEquals(
            "https://example.com/7xTune-universal-gms.apk",
            checkNotNull(Updater.parseKmpRelease(currentReleaseResponse)).assets.single().downloadUrl,
        )
    }
    @Test
    fun verifiesUpdateDigestAndRejectsMismatchOrMalformedDigest() {
        val digest = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        UpdateInstaller.verifySha256(digest, digest.uppercase())
        org.junit.Assert.assertThrows(IllegalStateException::class.java) {
            UpdateInstaller.verifySha256(digest, "0".repeat(64))
        }
        org.junit.Assert.assertThrows(IllegalStateException::class.java) {
            UpdateInstaller.verifySha256("", digest)
        }
    }
}
