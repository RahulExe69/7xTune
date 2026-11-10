# Midnight Pulse 3.0 — Full Redesign Implementation Plan

> Execute in order. Keep the plan ledger current after every completed task. Work only on `ui/library-category-tabs`; PR #73 stays open and unmerged, and PR #72 remains untouched.

**Goal:** Deliver the Listening Canvas redesign defined in `docs/superpowers/specs/2026-11-11-midnight-pulse-3-full-redesign.md`.

**Architecture:** Existing Kotlin + Jetpack Compose + Material 3. Recompose current screens with the current brand palette and state owners. Do not rewrite routing, playback, persistence, providers or app architecture.

**Tech:** Kotlin, Compose, Material 3, Coil 3, GitHub Actions.

## Global invariants

- Do not change navigation route IDs, ViewModel/data ownership, event ordering, persistence keys, playback/service state, seek/queue/cast, Listen Together permissions, search execution, refresh/pagination, or provider/backend behavior.
- Do not add libraries or use heavy/continuous rendering effects.
- Keep standard dark, pure black, light, and custom accent behavior intact.
- Preserve existing strings/localisations. New hard-coded user copy is not allowed.
- Keep important controls at least 48dp and give icon-only controls meaningful descriptions.
- Maintain stable LazyColumn/LazyRow item keys and avoid moving expensive work into item composition.
- Keep History and Stats visible and labelled.
- Do not treat CI compilation as visual-device verification.

## Task 0 — Restore a trustworthy CI baseline

**Files**
- Modify: `app/src/test/kotlin/com/metrolist/music/utils/UpdaterTest.kt`
- Inspect (read-only unless a confirmed workflow defect exists): `.github/scripts/verify-launcher-icon.sh`, `.github/workflows/7xtune-pr-build.yml`

**Work**
1. Align the KMP release parser test fixture with the production `KMP_APK_NAMES` contract: `7xTune-universal-gms.apk` is accepted; the legacy `Metrolist.apk` and the Google-Cast-specific legacy artifact are rejected.
2. Keep production `Updater.kt` unchanged. This is a stale fixture, not a reason to expand the accepted production artifact list.
3. Record the unrelated launcher-check shell diagnostics separately; only modify its script if a fresh isolated run confirms a real failing defect.

**Verification**
- Confirm the old test was failing at `UpdaterTest.kt:70`.
- Run the targeted test and the full configured unit-test task through GitHub Actions after pushing.
- Keep the unit test suite and APK assembly as independent gates.

## Task 1 — Establish the shared Listening Canvas visual language

**Files**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/theme/SevenXTuneDesignSystem.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/theme/Theme.kt`
- Create only if the repeated patterns justify it: `app/src/main/kotlin/com/metrolist/music/ui/component/MidnightPulseComponents.kt`

**Work**
1. Audit current use of palette, gradients, shapes and Material 3 colors before changing token values.
2. Define clear semantic roles for canvas, elevated surface, surface highlight, primary/secondary text, active violet, secondary cyan, separator, and disabled state. Keep custom theme color support intact.
3. Standardise spacing/shape/touch-target tokens; do not introduce duplicate token systems.
4. Create only genuinely reusable components: screen heading, section heading, grouped surface, filter/action chip. Each should accept content/callbacks rather than owning app state.
5. Verify dark, pure-black, light and non-default accent branches remain readable.

**Verification**
- Compile the app through CI.
- Review each new composable for semantics, minimum target size, colour-scheme use and stable composition.
- Avoid snapshot dependencies unless the repository already has a maintained screenshot-test harness.

## Task 2 — Redesign the app shell and persistent controls

**Files**
- Modify: `app/src/main/kotlin/com/metrolist/music/MainActivity.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/component/AppNavigation.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/player/MiniPlayer.kt`

**Work**
1. Rework the top app chrome to feel like 7xTune, with consistent title alignment, wordmark placement, action spacing, insets and scroll treatment.
2. Recompose bottom navigation/rail selected states and labels using the shared system.
3. Redesign the mini-player as one clear listening strip: artwork, title/artist, playback state, progress and cast/guest restrictions should be visually legible without competing borders or gradients.
4. Preserve nav selection, scroll-to-top behavior, long-press, Home/Search special cases, account dialog, recognition, cast behavior, mini-player expansion/swipe, slim-nav and rail modes.

**Verification**
- Diff the event/callback/pointer-input paths against the prior version.
- CI compile/test and both debug APK variants.
- Physical-device QA: nav taps, long-press, nested route selection, mini-player swipe and expansion.

## Task 3 — Redesign discovery and personal library

**Files**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/component/PulseHomeComponents.kt`
- Modify only when necessary: `app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScreen.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchScreen.kt`
- Modify if needed: `app/src/main/kotlin/com/metrolist/music/ui/screens/search/LocalSearchScreen.kt`, `OnlineSearchScreen.kt`, `OnlineSearchResult.kt`

**Work**
1. Home: make the header/featured content feel editorial and music-led; give Quick Picks and Speed Dial distinct but related roles; unify shelf headings and content spacing without removing sections or changing their order/data.
2. Library: create a clearer collection overview; retain horizontal category navigation and labelled History/Stats shortcuts; improve density, grouping, empty/loading/error states, and selected category hierarchy.
3. Search: create a focused search-entry state and clean local/online selector, then unify suggestions, result groups and empty/loading/error treatment.
4. Preserve every filter, sort, search source, query/focus/keyboard action, refresh/pagination and result action.

**Verification**
- Review HomeViewModel consumption, Quick Picks/Speed Dial fallback, shelf ordering and all click/long-click callbacks.
- Test local and online search query flow plus library filters via CI/physical QA.

## Task 4 — Make Now Playing the visual centre of the app

**Files**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/player/Player.kt`
- Modify if shared player artwork/metadata is present there: `app/src/main/kotlin/com/metrolist/music/ui/player/MiniPlayer.kt`
- Inspect queue/lyrics composables embedded in Player.kt and their direct components before editing.

**Work**
1. Rework expanded-player hierarchy around prominent artwork, clear track/artist metadata, seek/progress and one obvious primary transport action.
2. Group secondary actions (favourite, download, share, cast, repeat, shuffle, offset) so they remain discoverable without competing with play/pause.
3. Refine queue and lyrics entry/active surfaces and their bottom sheets using the same component language.
4. Preserve artwork preferences, background/blur options, fullscreen and orientation behaviour, lyrics source/translation, queue selection/reorder, previous/next, seek and sheet transitions.

**Verification**
- Compare the exact playback/state callback blocks before and after.
- CI tests and debug APK build.
- Physical-device QA: seek, transport, repeat/shuffle, queue, lyrics, cast, orientation and mini-player-to-expanded gesture.

## Task 5 — Unify media detail experiences

**Files**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/component/NavigationTitle.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/AlbumScreen.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistScreen.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/OnlinePlaylistScreen.kt`
- Inspect local playlist and podcast screens; modify their UI only when needed to meet the same system.

**Work**
1. Establish a shared visual rhythm for artwork, metadata, primary actions and list section headings.
2. Keep album, artist, playlist and podcast information structures distinct where the data differs; do not force a common template.
3. Keep track row density, sorting, filtering, selection, subscribe/save, share and play actions unchanged.
4. Review image placeholders, missing metadata and long titles.

**Verification**
- CI compile/test and APK build.
- Review all detail-page callbacks, selection state, save/loading/error and artist subscription paths.
- Physical-device QA for long text and artwork loading.

## Task 6 — Bring Settings and utility surfaces into the same product

**Files**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SettingsScreen.kt`
- Modify if needed: `app/src/main/kotlin/com/metrolist/music/ui/screens/StatsScreen.kt`
- Modify if needed: `app/src/main/kotlin/com/metrolist/music/ui/screens/pulse/PulseScreen.kt`
- Inspect Recognition, About and secondary settings routes via `NavigationBuilder.kt`; only make focused UI-only changes.

**Work**
1. Organise settings into clear grouped sections with consistent icon, description, divider and control hierarchy.
2. Give Stats/Pulse a distinct but related visual hierarchy; retain chart/data density and sensor/player behavior.
3. Align screen headers, back affordances, empty states, dialogs and action buttons with shared components.
4. Preserve all settings keys, preference semantics, external intents/URLs, sensor listeners, recognition actions and screen routes.

**Verification**
- Diff all preference writes, sensor registration, external intents, callbacks and routes.
- CI tests and APK builds.
- Physical-device QA for scroll, font scale, insets and settings controls.

## Task 7 — Review, verify and report

1. Re-read the design spec and every changed file.
2. Review the final diff for unrelated changes, missing imports, duplicated primitives, unsafe hard-coded colors, accessibility regressions, expensive effects and state/callback changes.
3. Use a fresh reviewer when an independent reviewer capability is available; otherwise record implementer self-review explicitly.
4. Run the full PR workflow and inspect every job/step. The required gates are `:app:testFossDebugUnitTest`, `:innertube:testDebugUnitTest`, `:app:assembleGmsDebug` and `:app:assembleFossDebug`.
5. Record physical-device checks not completed. Keep PR #73 open and unmerged.

## Execution ledger

- Branch: `ui/library-category-tabs`
- Design spec: `docs/superpowers/specs/2026-11-11-midnight-pulse-3-full-redesign.md`
- Starting PR head: `35794419381e27b194b309a946e1830d360fd99c`
- Baseline CI run #123 / ID `42883011685` exposed a stale `UpdaterTest.parsesKmpReleaseArtifact` fixture and shell quoting diagnostics in launcher-icon verification. Both were fixed without changing production update parsing. Corrected run #150 / ID `42887236115` passed launcher verification, both unit-test suites, GMS and FOSS debug APK assembly, and artifact upload. That pass was on an earlier revision; the latest full-redesign commits still require their own fresh verification.
- Local Gradle/Android SDK workspace is not available in this execution environment; GitHub Actions is the build/test source of truth.
- Physical-device checks remain mandatory before declaring the visual redesign fully QA-complete.\n- Latest code changes include queue/lyrics presentation, local playlist hero, podcast artwork rows, Stats/Settings app bars, Pulse action states, pure-black grouped surfaces, 48dp queue controls, dynamic queue header height, and Artist subscription accent. Any in-progress run that predates these commits is not valid evidence for the latest head.

### Progress
- [x] Design specification written and committed.
- [x] Task 0 — CI baseline fixes (verified green by Actions run #150 on the corrected baseline).
- [x] Task 1 — shared design system and reusable Listening Canvas primitives.
- [x] Task 2 — app shell and persistent navigation/mini-player visual pass.
- [x] Task 3 — Home, Library and Search.
- [x] Task 4 — Now Playing, Queue and Lyrics.
- [x] Task 5 — Album, Artist, online/local Playlist and podcast artwork surfaces.
- [x] Task 6 — Settings, Stats and Pulse.
- [ ] Task 7 — final source review complete; fresh CI for the latest head and physical-device QA outstanding.

### Decisions and deviations
- Keep the current branch and PR instead of creating a competing overlapping UI PR.
- Use shared components only where repeated composition is visible in multiple screens; no forced identical templates across all media types.
- Keep current app routes and all business/playback behaviour out of scope.
- The CI updater test is a fixture correction only; production update parsing remains unchanged.
- Reviewer dispatch is unavailable in this connector-only workspace unless a dedicated review/subagent tool is exposed; final review may therefore be implementer self-review and must be labelled accurately.


### Latest execution update (2026-11-11)
- Reworked Queue header/footer and collapsed Queue/Lyrics controls with accent states and clearer count/duration hierarchy; queue selection, reorder, dismiss/undo, shuffle/repeat callbacks remain in place.
- Added a focused Lyrics surface without modifying lyric retrieval or next-track prefetch.
- Recomposed local Playlist header with compact artwork, metadata, author and description; thumbnail editing/removal/upload actions remain unchanged.
- Aligned podcast saved-artwork cards, Stats/Settings top bars, Pulse action affordances and Artist subscription accent with the current theme.
- Added a 48dp queue touch-target pass and changed the queue header to a minimum height so it can grow with larger text.
- Fixed grouped surface use of `colorScheme.surface` so pure-black mode remains black.
- PR metadata updated to “Midnight Pulse 3.0”; PR #73 remains draft and unmerged.
- Latest known source head before this plan update: `7969b2b7356b5d8fc023514ac56318c2c6a94a11`. A fresh Actions run for that final revision is still required; previous run #157 / ID `42895728377` was cancelled by subsequent pushes.
- No physical Android device/renderer was available for screenshot-based QA. Verify narrow widths, large font scale, light/dark/pure-black themes, player gestures, queue edit/undo, lyrics, cast and Listen Together guest mode before marking all acceptance criteria complete.
