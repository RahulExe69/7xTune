# 7xTune — Known Bugs

This file tracks known bugs and edge cases that are intentionally documented before a fix is implemented.

## KB-001 — Quick Picks can be hidden for users with no listening history

**Status:** Fixed (commits `20b47f2`, `4306772`)

**Severity:** Medium

**Area:** Home screen → Quick Picks

### Summary

On a fresh/new user account with little or no listening history, the **Quick Picks** shelf could remain hidden even though the rest of the Home screen loaded normally.

This has been fixed by adding a deterministic no-history fallback (`PersonalQuickPicksEngine.buildNoHistoryFallback`, wired in `HomeViewModel`) and suppressing duplicate Song mixes fallback sections.

---

# Full App Audit Findings (2026-12-30)

The items below were identified during a full codebase audit on `main` (`4306772`) and have not yet been fixed.

## High Severity & Security

### KB-002 — Removed downloads never clear from DB or in-memory map
- **Area:** Playback → Downloads
- **File:** `app/src/main/kotlin/com/metrolist/music/playback/DownloadUtil.kt:292-311`
- **Issue:** `onDownloadRemoved` calls `database.updateDownloadedInfo(downloadId, false, null)` synchronously inside `runCatching` on the main thread (unlike `onDownloadChanged`, which dispatches on `scope.launch`). Room throws `IllegalStateException`, which is swallowed.
- **Impact:** Removed downloads remain marked downloaded in Room and stuck in the in-memory `downloads` `StateFlow`.
- **Fix:** Dispatch `database.updateDownloadedInfo(...)` inside `scope.launch`, then update `downloads` on success.

### KB-003 — Widget buttons call `startService()` instead of `startForegroundService()` on Android O+
- **Area:** Widgets
- **Files:**
  - `app/src/main/kotlin/com/metrolist/music/widget/MusicWidgetReceiver.kt:69-77`
  - `app/src/main/kotlin/com/metrolist/music/widget/TurntableWidgetReceiver.kt:52-56`
  - `app/src/main/kotlin/com/metrolist/music/widget/PlaylistWidgetReceiver.kt:55-60`
- **Issue:** All three receivers call `context.startService(serviceIntent)` on Android 8+ (in `MusicWidgetReceiver`, both branches of the SDK check call `startService`).
- **Impact:** When `MusicService` is not already running, widget controls fail with `IllegalStateException` / `BackgroundServiceStartNotAllowedException` (silently swallowed).
- **Fix:** Use `ContextCompat.startForegroundService(context, serviceIntent)` on O+ when starting a stopped service.

### KB-004 — Out-of-bounds `subList` / `first()` crashes during queue loading
- **Area:** Playback → Queues
- **Files:**
  - `app/src/main/kotlin/com/metrolist/music/playback/queues/LocalAlbumRadio.kt:48-51`
  - `app/src/main/kotlin/com/metrolist/music/playback/queues/YouTubeAlbumRadio.kt:34, 47`
  - `app/src/main/kotlin/com/metrolist/music/playback/MusicService.kt:1810-1820`
- **Issue:** `subList(n, size)` assumes `items.size >= n`, `albumSongs.first()` assumes non-empty list, and `MusicService` slices with unchecked `initialStatus.mediaItemIndex`.
- **Impact:** Crashes with `IndexOutOfBoundsException`, `IllegalArgumentException`, or `NoSuchElementException`.
- **Fix:** Replace `subList(n, size)` with `.drop(n)`, use `firstOrNull()`, and bounds-check `mediaItemIndex` before slicing.

### KB-005 — Concurrent `playQueue()` race overwrites active queue
- **Area:** Playback
- **File:** `app/src/main/kotlin/com/metrolist/music/playback/MusicService.kt:1795-1835`
- **Issue:** `playQueue()` launches a coroutine without storing or cancelling the previous queue-load `Job`.
- **Impact:** Rapidly switching tracks/queues allows a slower first request to overwrite the newer active queue.
- **Fix:** Store `playQueueJob: Job?`, cancel it at the start of `playQueue()`, and check `isActive` before mutating `player`.

### KB-006 — Listen Together `QUEUE_CLEAR` passes count instead of `toIndex` to `removeMediaItems()`
- **Area:** Listen Together (Vibe Sync)
- **File:** `app/src/main/kotlin/com/metrolist/music/listentogether/ListenTogetherManager.kt:1326-1331`
- **Issue:** `player.removeMediaItems(currentIndex + 1, count - (currentIndex + 1))` passes item count where Media3 expects `toIndex`.
- **Impact:** Clears the wrong range and crashes with `IllegalArgumentException` whenever `itemsAfter < currentIndex + 1`.
- **Fix:** Change the second parameter to `count`.

### KB-007 — Unbounded GZIP decompression in Listen Together `MessageCodec` (OOM/DoS)
- **Area:** Listen Together / Security
- **File:** `app/src/main/kotlin/com/metrolist/music/listentogether/MessageCodec.kt:84-90`
- **Issue:** `GZIPInputStream(ByteArrayInputStream(data)).use { it.readBytes() }` has no size limit.
- **Impact:** A malicious or compromised server can trigger an uncaught `OutOfMemoryError` with a small compressed frame.
- **Fix:** Decompress in a bounded loop with a hard cap (e.g., 1–2 MB) and reject oversized payloads.

### KB-008 — Uncaught NPE on `storedRoomCode!!` / `storedUsername!!` after delay
- **Area:** Listen Together
- **File:** `app/src/main/kotlin/com/metrolist/music/listentogether/ListenTogetherClient.kt:1502-1512`
- **Issue:** On `session_not_found`, `scope.launch { delay(500); joinRoom(storedRoomCode!!, storedUsername!!) }` force-unwraps mutable fields after a suspension point.
- **Impact:** Uncaught `NullPointerException` if the user disconnects or clears the session during the 500ms delay.
- **Fix:** Capture local non-null vals before launching and re-check after `delay`.

### KB-009 — Global cleartext HTTP/WS traffic permitted
- **Area:** Security / Networking
- **File:** `app/src/main/res/xml/network_security_config.xml:5`
- **Issue:** `<base-config cleartextTrafficPermitted="true">` allows cleartext traffic app-wide instead of scoping it to local Listen Together servers.
- **Fix:** Set `cleartextTrafficPermitted="false"` in `<base-config>` and scope cleartext only to explicit local/LAN targets.

### KB-010 — Sensitive tokens/cookies/API keys included in Android backup & device transfer
- **Area:** Security / Storage
- **Files:**
  - `app/src/main/AndroidManifest.xml:36, 39, 41`
  - `app/src/main/res/xml/backup_rules.xml:1-12`
  - `app/src/main/res/xml/data_extraction_rules.xml:6-29`
- **Issue:** `android:allowBackup="true"` is enabled while DataStore and SharedPreferences are not excluded.
- **Impact:** YouTube cookies, Listen Together tokens, and DeepL/OpenRouter API keys can be backed up or transferred.
- **Fix:** Exclude sensitive DataStore/SharedPreferences files (or disable backup) in both XML rule files.

### KB-011 — Unsanitized JS/JSON string interpolation in `PoTokenWebView`
- **Area:** Security / PoToken
- **File:** `app/src/main/kotlin/com/metrolist/music/utils/potoken/PoTokenWebView.kt:175, 211, 227, 296`
- **Issue:** `requestKey`, `botguardResponse`, `parsedChallengeData`, and `integrityToken` are interpolated raw into `evaluateJavascript` and JSON request bodies inside a WebView with `@JavascriptInterface`.
- **Fix:** JSON-encode all strings/values with `JSONObject.quote(...)` or `kotlinx.serialization.json`.

### KB-012 — Uploaded albums sort queries return bookmarked albums instead of uploaded albums
- **Area:** Database
- **File:** `app/src/main/kotlin/com/metrolist/music/db/DatabaseDao.kt:976-1009`
- **Issue:** `albumsUploadedByNameAsc()`, `albumsUploadedByYearAsc()`, `albumsUploadedBySongCountAsc()`, `albumsUploadedByLengthAsc()`, and `albumsUploadedByPlayTimeAsc()` filter `WHERE bookmarkedAt IS NOT NULL` instead of `WHERE isUploaded = 1`.
- **Fix:** Replace `WHERE bookmarkedAt IS NOT NULL` with `WHERE isUploaded = 1` in all five queries.

### KB-013 — `allArtistsByPlayTime()` LEFT JOIN `OR` causes Cartesian blowup and corrupts ranking
- **Area:** Database
- **File:** `app/src/main/kotlin/com/metrolist/music/db/DatabaseDao.kt:729-755`
- **Issue:** `ON artist.id = artistId OR artist.bookmarkedAt IS NOT NULL` joins every bookmarked artist with every play-time row, inflating intermediate rows and assigning arbitrary play times to unplayed bookmarked artists.
- **Fix:** Join strictly `ON artist.id = artistId` and handle bookmarked ordering in `ORDER BY`.

### KB-014 — `quickPicks()` and `relatedSongs()` group before filtering by `songId`
- **Area:** Database
- **File:** `app/src/main/kotlin/com/metrolist/music/db/DatabaseDao.kt:375-404, 1620-1631`
- **Issue:** Subquery runs `GROUP BY relatedSongId` before the outer `WHERE songId ...`.
- **Impact:** SQLite collapses each `relatedSongId` to an arbitrary row first, silently dropping valid related songs belonging to the requested seed songs.
- **Fix:** Move the `WHERE songId ...` filter inside the subquery before `GROUP BY relatedSongId`.

### KB-015 — `HomeViewModel.onCleared()` disposes app-wide `@Singleton` `WrappedManager`
- **Area:** DI / ViewModels
- **File:** `app/src/main/kotlin/com/metrolist/music/viewmodels/HomeViewModel.kt:848-851` (singleton provided in `di/WrappedModule.kt:17-22`)
- **Impact:** Clearing `HomeViewModel` disposes the shared singleton for the rest of the process or other consumers.
- **Fix:** Do not call `wrappedManager.dispose()` from `HomeViewModel.onCleared()`.

### KB-016 — `HomeViewModel.frequentlyPlayedSongs` freezes `toTimeStamp` at construction time
- **Area:** Home / ViewModels
- **File:** `app/src/main/kotlin/com/metrolist/music/viewmodels/HomeViewModel.kt:140-146`
- **Impact:** Songs played after `HomeViewModel` is created have `timestamp > toTimeStamp` and never enter Speed Dial's most-played tier during that ViewModel lifetime.
- **Fix:** Make `toTimeStamp` unbounded/optional or refresh the window dynamically.

### KB-017 — Infinite API + DB update loops for artists with `thumbnailUrl == null` or albums with `songCount == 0`
- **Area:** Library / Stats ViewModels
- **Files:**
  - `app/src/main/kotlin/com/metrolist/music/viewmodels/LibraryViewModels.kt:178-196, 244-262, 410-448`
  - `app/src/main/kotlin/com/metrolist/music/viewmodels/StatsViewModel.kt:398-438`
- **Issue:** Updating Room without clearing the filter condition triggers continuous Room flow re-emissions and endless YouTube refetches.
- **Fix:** Track attempted IDs per session or enforce a `lastUpdateTime` cooldown even when `thumbnailUrl == null` / `songCount == 0`.

### KB-018 — Database migration bugs
- **Area:** Database
- **File:** `app/src/main/kotlin/com/metrolist/music/db/MusicDatabase.kt:445-450, 633, 645, 695`
- **Issues:**
  - `Migration11To12` (line 695) calls `db.query("CREATE INDEX ...")` instead of `execSQL()`.
  - `MIGRATION_1_2` (lines 445–450) discards the returned list from `playlistSongMaps.map { ... }`.
  - `Migration5To6` and `Migration6To7` (lines 633, 645) interpolate raw IDs into SQL strings without escaping `'`.
- **Fix:** Use `execSQL()` for DDL, assign the mapped list in `MIGRATION_1_2`, and use parameterized `execSQL()` / `ContentValues`.

### KB-019 — Duration unit mismatches break Paxsenix & LyricsPlus matching
- **Area:** Lyrics
- **Files:**
  - `app/src/main/kotlin/com/metrolist/paxsenix/Paxsenix.kt:173, 271, 288-295` (subtracts seconds from ms, applying `-50` penalty to valid tracks)
  - `app/src/main/kotlin/com/metrolist/music/lyrics/LyricsPlusProvider.kt:184` (divides duration already in seconds by `1000`, sending `duration=0` for songs under ~16.6 min)
- **Fix:** Compare and send durations in consistent units (seconds).

### KB-020 — UI null-pointer crashes (`!!`)
- **Area:** UI
- **Files:**
  - `app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScreen.kt:2204` (`recommendation.title.album!!.id` crashes on singles/videos without album metadata)
  - `app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScreen.kt:2104-2160` (`song!!` crashes if a Forgotten Favorites song is deleted while visible)
  - `app/src/main/kotlin/com/metrolist/music/ui/player/Queue.kt:366, 540, 556, 672, 711` (`mediaItem.metadata!!` crashes if any queued item lacks metadata)
- **Fix:** Replace `!!` with null-safe access/fallbacks.

---

## Medium Severity

### Security
- **Path traversal in playlist export:** `app/src/main/kotlin/com/metrolist/music/utils/PlaylistExporter.kt:45, 76, 110, 141, 149-162` — `playlistName` is used directly in `File(exportDir, "$playlistName.csv")` without sanitizing `/` or `..`.
- **Update installer cleanup & redirect validation:** `app/src/main/kotlin/com/metrolist/music/utils/UpdateInstaller.kt:51-56, 105-108` — failed SHA-256 verification does not delete `7xtune-update.apk` from `cacheDir`; `instanceFollowRedirects = true` skips redirect host checks; no lock guards concurrent downloads.
- **Overly broad `FileProvider` paths:** `app/src/main/res/xml/provider_paths.xml:3-11` — exposes entire external storage and cache roots (`path="."`).
- **Exported widget receivers accept internal control actions:** `app/src/main/AndroidManifest.xml:300-368` — `PLAY_PAUSE`, `LIKE`, `TAP_MIC`, etc. are reachable from any installed app without permission checks.

### Listen Together & Discord
- **Stale WebSocket callbacks, uncanceled reconnects, thread-safety & `!!` races:** `app/src/main/kotlin/com/metrolist/music/listentogether/ListenTogetherClient.kt:533-548, 595-598, 696-755, 779-808, 1042-1080, 1242-1597, 1977-1998`.
- **Dead `HostChanged` handler, `isSyncing` timer race, untracked bypass-buffer wait, duplicate `role.collect`:** `app/src/main/kotlin/com/metrolist/music/listentogether/ListenTogetherManager.kt:385-437, 639-693, 959-962, 1412-1418, 1568-1592`.
- **`DiscordOAuthActivity` missing `onNewIntent` for `singleTask` + exported abort DoS:** `app/src/main/kotlin/com/metrolist/music/discord/DiscordOAuthActivity.kt:41-76` (`AndroidManifest.xml:198-213`).
- **`DiscordGateway` reconnect fires after `close()` & `webSocket = null` clobber:** `app/src/main/kotlin/com/metrolist/music/discord/DiscordGateway.kt:97-118, 207-223, 306-320, 366-368`.

### Playback, EQ & Recognition
- **Unsynchronized `audioProcessors` list:** `app/src/main/kotlin/com/metrolist/music/eq/EqualizerService.kt:22, 35-55, 77-84, 113-119, 134-145`.
- **Mixed synchronization in `CustomEqualizerAudioProcessor`:** `app/src/main/kotlin/com/metrolist/music/eq/audio/CustomEqualizerAudioProcessor.kt:18-52, 95-105, 148-156`.
- **Unchecked `currentMediaItemIndex` in `PlayerConnection.updateCanSkipPreviousAndNext()`:** `app/src/main/kotlin/com/metrolist/music/playback/PlayerConnection.kt:675-689`.
- **`FloatingLyricsService` negative index crash & pre-layout unlock button positioning:** `app/src/main/kotlin/com/metrolist/music/playback/FloatingLyricsService.kt:273-275, 516-519, 590-597`.
- **Uncaught service start exceptions in `MusicRecognizerWidgetReceiver`:** `app/src/main/kotlin/com/metrolist/music/widget/MusicRecognizerWidgetReceiver.kt:101-106, 129-133`.
- **`DiscordRpcManager.getAccessToken()!!` NPE race:** `app/src/main/kotlin/com/metrolist/music/playback/MusicService.kt:1030-1038`.
- **`paginate()` doesn't clamp negative `page`/`pageSize`:** `app/src/main/kotlin/com/metrolist/music/playback/MediaLibrarySessionCallback.kt:953-960`.
- **`AudioRecord` validation & mic handle leak in `MusicRecognitionService`:** `app/src/main/kotlin/com/metrolist/music/recognition/MusicRecognitionService.kt:160-192`.
- **Unclosed OkHttp `Response` & swallowed `CancellationException` in `DeepLService`:** `app/src/main/kotlin/com/metrolist/music/api/DeepLService.kt:81-90, 125-129`.

### Database & ViewModels
- **`forgottenFavorites()` INNER JOIN excludes unplayed-lately favorites:** `app/src/main/kotlin/com/metrolist/music/db/DatabaseDao.kt:661-682`.
- **`LocalPlaylistViewModel.init` position normalization is dead code:** `app/src/main/kotlin/com/metrolist/music/viewmodels/LocalPlaylistViewModel.kt:94-105`.
- **`ArtistViewModel.toggleChannelSubscription()` reads `Lazily` `StateFlow.value`:** `app/src/main/kotlin/com/metrolist/music/viewmodels/ArtistViewModel.kt:73-74, 278-307`.
- **Loading flags not reset in `finally` & non-atomic `isHomeDataLoaded`:** `app/src/main/kotlin/com/metrolist/music/viewmodels/HomeViewModel.kt:533, 617, 818-841, 923-945` and `app/src/main/kotlin/com/metrolist/music/viewmodels/LyricsMenuViewModel.kt:67-78`.
- **`PulseViewModel` unsynchronized `LinkedHashSet` & scoring precedence bug:** `app/src/main/kotlin/com/metrolist/music/viewmodels/PulseViewModel.kt:52, 147-150, 187, 220, 256, 268`.
- **`OnlinePlaylistViewModel` continuation race:** `app/src/main/kotlin/com/metrolist/music/viewmodels/OnlinePlaylistViewModel.kt:64, 207-261`.
- **`BackupRestoreViewModel` unclosed OkHttp response & `Toast` off main thread:** `app/src/main/kotlin/com/metrolist/music/viewmodels/BackupRestoreViewModel.kt:119, 122, 445, 460, 530, 651`.

### UI & Lyrics
- **Queue mutation inside composition body:** `app/src/main/kotlin/com/metrolist/music/ui/player/Player.kt:392-394` (`addToQueueAutomix` should be in `LaunchedEffect`).
- **Broken tail-cut loop bound in KuGou lyrics normalization:** `app/src/main/kotlin/com/metrolist/kugou/KuGou.kt:181-187`.
- **Wrong `isLast` detection & O(n²) splitting in `parseWordTimestamps`:** `app/src/main/kotlin/com/metrolist/music/lyrics/LyricsUtils.kt:751-757`.
- **Infinite shimmer on empty Podcasts tab:** `app/src/main/kotlin/com/metrolist/music/ui/screens/AccountScreen.kt:386`.
- **Synchronous 640×640 QR `setPixel` loop on main thread & conditional `collectAsStateWithLifecycle()`:** `app/src/main/kotlin/com/metrolist/music/ui/screens/ListenTogetherScreen.kt:462, 919-931`.

---

## Low Severity

- **Localization format mismatch:** `app/src/main/res/values-fa/metrolist_strings.xml` omits `%1$d` in `seek_forward_dynamic` and `seek_backward_dynamic`.
- **Updater:** `app/src/main/kotlin/com/metrolist/music/utils/Updater.kt:35-40, 164-230, 278-305` — missing timeouts, HTTP status checks before JSON parsing, and `@Volatile` cache fields.
- **Playback/EQ:**
  - `app/src/main/kotlin/com/metrolist/music/playback/DownloadUtil.kt:556-591` — `saveAudioFile()` ignores cancellation and shows a failed notification on cancel.
  - `app/src/main/kotlin/com/metrolist/music/widget/PlaylistWidgetManager.kt:60-67, 514-542` — bitmap cache race.
  - `app/src/main/kotlin/com/metrolist/music/playback/MusicService.kt:4576-4583, 4632-4634` — duplicate alarm rescheduling in `handleAlarmTrigger()`.
  - `app/src/main/kotlin/com/metrolist/music/eq/data/EQProfileRepository.kt:93-179` — unlocked read-modify-write lost-update race.
  - `app/src/main/kotlin/com/metrolist/music/playback/queues/YouTubeQueue.kt:68, 97` and `YouTubePlaylistQueue.kt:61` — swallow `CancellationException` in retry loops.
- **DB/ViewModels:**
  - `app/src/main/kotlin/com/metrolist/music/db/DatabaseDao.kt:804-812, 842-850` — `ORDER BY` inside subquery rather than outer query.
  - `app/src/main/kotlin/com/metrolist/music/viewmodels/HomeViewModel.kt:752-770, 830-835` — empty sections retained after filter & uncanceled chip switch.
  - `app/src/main/kotlin/com/metrolist/music/viewmodels/ChartsViewModel.kt:46-63` — no in-flight guard on `loadMore`.
  - `app/src/main/kotlin/com/metrolist/music/viewmodels/TopPlaylistViewModel.kt:51` — `top.toInt()` unguarded.
  - `app/src/main/kotlin/com/metrolist/music/viewmodels/AccountSettingsViewModel.kt:106-108` and `BackupRestoreViewModel.kt:325-328` — nullable `getLaunchIntentForPackage`.
- **Lyrics/UI:**
  - `app/src/main/kotlin/com/metrolist/music/lyrics/LyricsPlusProvider.kt:132, 180` — double slash in `lyricsplus.atomix.one//v2/lyrics/get`.
  - `app/src/main/kotlin/com/metrolist/shazamkit/Shazam.kt:308-312` — YouTube video ID parsing retains extra query params (`&list=...`).
  - `app/src/main/kotlin/com/metrolist/music/lyrics/ZemerLyricsProvider.kt:190` — unchecked numeric HTML entity decode.
  - `app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScreen.kt:587, 624-627, 765-767` — `abs(Int.MIN_VALUE)` overflow & TOCTOU `dbPlaylist!!.playlist`.
  - `app/src/main/kotlin/com/metrolist/music/lyrics/KuGouLyricsProvider.kt:15` vs `LyricsProviderRegistry.kt:13` — `"Kugou"` vs `"KuGou"` casing mismatch.
  - `app/src/main/kotlin/com/metrolist/music/lyrics/PaxsenixLyricsProvider.kt:64` — emits empty string on exception in `getAllLyrics`.
  - `app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/LocalPlaylistScreen.kt:335, 383` — unsafe `playlist?.playlist!!.name` in dialogs.
