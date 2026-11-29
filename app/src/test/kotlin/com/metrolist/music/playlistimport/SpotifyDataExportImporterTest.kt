package com.metrolist.music.playlistimport

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyDataExportImporterTest {
    @Test
    fun parsesSpotifyPlaylistJsonAndSkipsPodcastEpisodes() {
        val json = """
            {
              "playlists": [
                {
                  "name": "Late Night Drive",
                  "lastModifiedDate": "2026-10-01",
                  "items": [
                    {
                      "track": {
                        "trackName": "Warm Nights",
                        "artistName": "Artist One, Artist Two",
                        "albumName": "Midnight",
                        "trackUri": "spotify:track:abc"
                      },
                      "episode": null,
                      "audiobook": null,
                      "localTrack": null,
                      "addedDate": "2026-09-01"
                    },
                    {
                      "track": null,
                      "episode": {"episodeName": "Podcast episode"},
                      "audiobook": null,
                      "localTrack": null
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val playlists = SpotifyDataExportImporter.parse(
            ByteArrayInputStream(json.toByteArray()),
            "Playlist1.json",
        )

        assertEquals(1, playlists.size)
        assertEquals("Late Night Drive", playlists.single().name)
        assertEquals("2026-10-01", playlists.single().lastModifiedDate)
        assertEquals(1, playlists.single().tracks.size)
        assertEquals("Warm Nights", playlists.single().tracks.single().title)
        assertEquals(listOf("Artist One", "Artist Two"), playlists.single().tracks.single().artists)
        assertEquals("Midnight", playlists.single().tracks.single().album)
    }

    @Test
    fun parsesYourLibraryAsLikedSongs() {
        val json = """
            {
              "tracks": [
                {
                  "artist": "The Cranberries",
                  "album": "No Need To Argue",
                  "track": "Zombie",
                  "uri": "spotify:track:abc"
                },
                {
                  "artist": "Artist Two",
                  "album": "Album Two",
                  "track": "Track Two",
                  "uri": "spotify:track:def"
                }
              ],
              "albums": [],
              "shows": []
            }
        """.trimIndent()

        val playlists = SpotifyDataExportImporter.parse(
            ByteArrayInputStream(json.toByteArray()),
            "YourLibrary.json",
        )

        assertEquals(1, playlists.size)
        assertEquals("Liked Songs", playlists.single().name)
        assertEquals(2, playlists.single().tracks.size)
        assertEquals("Zombie", playlists.single().tracks.first().title)
        assertEquals("The Cranberries", playlists.single().tracks.first().artists.single())
        assertEquals("No Need To Argue", playlists.single().tracks.first().album)
    }

    @Test
    fun readsMultiplePlaylistFilesFromSpotifyZipArchive() {
        val playlist1 = """
            {
              "playlists": [
                {
                  "name": "First playlist",
                  "items": [
                    {
                      "track": {
                        "trackName": "First track",
                        "artistName": "First artist",
                        "albumName": "First album"
                      }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val playlist2 = """
            {
              "playlists": [
                {
                  "name": "Second playlist",
                  "items": [
                    {
                      "track": {
                        "trackName": "Second track",
                        "artistName": "Second artist",
                        "albumName": "Second album"
                      }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val bytes = ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("Spotify Account Data/Playlist1.json"))
                zip.write(playlist1.toByteArray())
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("Spotify Account Data/Playlist2.json"))
                zip.write(playlist2.toByteArray())
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("Spotify Account Data/Identity.json"))
                zip.write("""{"displayName":"Test User"}""".toByteArray())
                zip.closeEntry()
            }
            output.toByteArray()
        }

        val playlists = SpotifyDataExportImporter.parse(
            ByteArrayInputStream(bytes),
            "my_spotify_data.zip",
        )

        assertEquals(2, playlists.size)
        assertEquals("First playlist", playlists[0].name)
        assertEquals("Second playlist", playlists[1].name)
    }

    @Test
    fun reportsWhenArchiveContainsNoSupportedPlaylistFiles() {
        val bytes = ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("Spotify Account Data/Identity.json"))
                zip.write("""{"displayName":"Test User"}""".toByteArray())
                zip.closeEntry()
            }
            output.toByteArray()
        }

        val error = runCatching {
            SpotifyDataExportImporter.parse(
                ByteArrayInputStream(bytes),
                "spotify-export.zip",
            )
        }.exceptionOrNull()

        assertTrue(error is java.io.IOException)
        assertTrue(error?.message?.contains("No Playlist") == true)
    }

    @Test
    fun rejectsOversizedStandaloneJson() {
        val huge = """{"playlists":[],"extra":"${"x".repeat(8 * 1024 * 1024)}"}"""
        val error = runCatching {
            SpotifyDataExportImporter.parse(
                ByteArrayInputStream(huge.toByteArray()),
                "Playlist1.json",
            )
        }.exceptionOrNull()

        assertTrue(error is java.io.IOException)
    }
}
