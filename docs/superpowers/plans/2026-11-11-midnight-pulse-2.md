# Midnight Pulse 2.0 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver a coherent Midnight Pulse 2.0 visual refresh across 7xTune's Library, app shell, player, Home, media-detail, and Search surfaces without changing music or navigation behaviour.

**Architecture:** Keep the current Jetpack Compose and Material 3 architecture. Build on the existing SevenXTune palette, gradients, spacing, sizes, shapes, and composables; make focused visual changes in each owning screen/component and preserve existing state, data, callbacks, routes, and gestures.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Coil 3, Android Gradle Plugin, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-11-11-midnight-pulse-2-design.md`

## Global Constraints

- Do not modify `main`; all implementation commits go to `ui/library-category-tabs`.
- Keep PR #72 (Vibe Sync) untouched; keep PR #73 open and unmerged.
- Do not add UI libraries, visual-effect dependencies, or a second design-token system.
- Preserve playback engine behaviour, queue semantics, state flows, storage/preferences, navigation routes, Listen Together permissions, and data loading/refresh logic.
- Keep the app usable on narrow phones, with large fonts, long/localised labels, both light/dark settings, and empty/loading/error states.
- Maintain meaningful labels/content descriptions and minimum 48 dp touch targets for primary actions.
- Prefer hierarchy, spacing, and typography over extra borders, glow, blur, or perpetual animation.
- Source-only work must not be described as device-verified. Physical-device interaction checks remain an explicit final checklist.

## Review Focus

- Small screens and large font scale: no clipping, overlap, inaccessible controls, or accidental horizontal page overflow.
- Theme preference combinations: standard dark, pure black, and light mode continue to use readable foreground/background pairs.
- Missing/slow artwork: placeholders and metadata remain readable without palette extraction or image loading blocking composition.
- Listen Together guest/cast/paused states: existing action restrictions, swipe behaviour, and player state remain unchanged.
- Long translations and empty/loading/error results: controls remain discoverable and content hierarchy remains understandable.

---

### Task 1: Repair and finish the Library refresh

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt`
- Existing baseline: PR #73 CI run #110, Kotlin errors at lines 174, 181, and 182.

**Interfaces:**
- Consumes: `LibraryFilter`, `rememberEnumPreference`, current Library screen destinations and callbacks.
- Produces: the existing Library screen API with swipeable category pills and compact, labelled History and Stats actions.

- [x] **Step 1: Reconfirm the failing baseline.** The last PR #73 run already demonstrated the failure: `Modifier.background` inferred `Any` because a `Brush` and `Color` shared one conditional expression. Keep the exact compiler diagnostic in the execution ledger.
- [x] **Step 2: Fix the typed background modifier.** Use separate `Modifier.background(brush = ...)` and `Modifier.background(color = ...)` branches; preserve the existing clip, selected border, LazyRow, selected-tab auto-scroll, and filter callback.
- [x] **Step 3: Make History and Stats compact but explicitly labelled.** Retain the existing destinations and callbacks. Use a shared visual treatment for both actions, readable label text, a minimum 48 dp interaction height, and restrained surface styling.
- [ ] **Step 4: Run verification.** The PR workflow must pass `:app:testFossDebugUnitTest` and `:innertube:testDebugUnitTest`; the APK build jobs must complete. Do not continue to visual tasks while the Library compile error remains.
- [x] **Step 5: Commit.** `fix(library): repair category tab styling and labelled shortcuts`.

### Task 2: Unify the bottom dock and mini-player

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/component/AppNavigation.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/player/MiniPlayer.kt`
- Reference tokens: `app/src/main/kotlin/com/metrolist/music/ui/theme/SevenXTuneDesignSystem.kt`

**Interfaces:**
- Consumes: existing `Screens`, `onItemClick`, long-press callbacks, `MiniPlayer` parameters, player connection state, artwork/background preferences.
- Produces: unchanged navigation and mini-player APIs with aligned surface, selected-state, typography, spacing, progress, and artwork presentation.

- [x] **Step 1: Record behaviour invariants from the existing implementation.** Navigation route selection, Home long-hold, Search long-press, tap feedback, mini-player expansion, horizontal swipe-to-skip, cast handling, and progress drawing must remain untouched.
- [x] **Step 2: Refine the dock styling.** Reduce competing gradient treatments; use the shared brand accent for the active destination and quieter inactive states. Keep touch areas, label visibility, pure-black mode, slim-navigation preference, and wide-screen rail intact.
- [x] **Step 3: Refine the mini-player shell.** Harmonise its container, outline, artwork, metadata hierarchy, and progress line with the dock. Remove only redundant decorative chrome; retain background-style preferences and artwork-derived palette behaviour.
- [ ] **Step 4: Verify.** Run the PR test/build workflow. Review the changed composables to confirm callbacks, pointer-input handlers, player state collection, and navigation route logic are unchanged.
- [x] **Step 5: Commit.** `ui(player): unify mini player and navigation surfaces`.

### Task 3: Refine the expanded Now Playing experience

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/player/Player.kt`
- Reference tokens: `app/src/main/kotlin/com/metrolist/music/ui/theme/SevenXTuneDesignSystem.kt`

**Interfaces:**
- Consumes: current `BottomSheetPlayer` interface, Media3 player state, metadata, queue/lyrics state, and current appearance preferences.
- Produces: unchanged player interface and actions with a clearer visual hierarchy.

- [x] **Step 1: Map the existing visual groups** (artwork/background, metadata/actions, seek bar, transport, secondary controls, queue/lyrics) without moving their state owners or changing their callbacks.
- [x] **Step 2: Improve the artwork and metadata balance.** Keep current artwork loading, crop settings, blur/gradient/default backgrounds, fullscreen mode, and colour-contrast decisions. Prefer spacing and text hierarchy over new image effects.
- [x] **Step 3: Refine seek and playback-control grouping.** Improve spacing, sizing consistency, and primary/secondary control emphasis while preserving repeat, shuffle, previous/next, play/pause, cast, favourite, download, share, and offset behaviours.
- [x] **Step 4: Preserve lyrics and queue affordances.** Keep lyrics provider selection, translation, queue sheet, selection, and existing bottom-sheet transitions working through the same state.
- [ ] **Step 5: Verify.** Run the PR tests and debug APK build. Diff the player control and state-handling blocks to ensure changes remain presentational.
- [x] **Step 6: Commit.** `ui(player): polish expanded now playing hierarchy`.

### Task 4: Clean up the Home discovery experience

**Files:**
- Primary: `app/src/main/kotlin/com/metrolist/music/ui/component/PulseHomeComponents.kt`
- Modify only if needed: `app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScreen.kt`

**Interfaces:**
- Consumes: existing home header inputs, recommendation items/cards, HomeViewModel state, section ordering, pagination, refresh and playback callbacks.
- Produces: visually calmer, more editorial Home components; no changes to data selection or loading.

- [x] **Step 1: Audit the existing Pulse header and home section card components.** Reuse existing string resources and artwork models. Do not add hard-coded account copy or fabricate discovery data.
- [x] **Step 2: Simplify the header hierarchy.** Retain brand/greeting and playback status, but remove nested decorative treatment where it competes with the content. Keep labels readable and handle guest/blank account names.
- [x] **Step 3: Standardise repeated section headings/cards.** Use shared spacing, shapes, text hierarchy, and artwork ratios; keep existing item sizes and content density appropriate to the current Home settings.
- [ ] **Step 4: Verify.** Run the PR tests and APK build. Review the full HomeScreen diff to confirm Quick Picks, Speed Dial, pinned items, section ordering, refresh, pagination, podcast data, and item click/long-click callbacks are unchanged.
- [x] **Step 5: Commit.** `ui(home): clarify discovery hierarchy and content cards`.

### Task 5: Align album, artist, and playlist detail screens

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/AlbumScreen.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistScreen.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/OnlinePlaylistScreen.kt`
- Reuse/refine only where it reduces duplication: `app/src/main/kotlin/com/metrolist/music/ui/component/NavigationTitle.kt`

**Interfaces:**
- Consumes: each screen's existing view model, metadata, song list, selection/menu actions, and player/navigation callbacks.
- Produces: a consistent media-detail visual rhythm with artwork and metadata prominent, actions easy to find, and track lists aligned.

- [x] **Step 1: Compare the current screen headers and content structures.** Identify the smallest shared visual pattern; do not force unrelated screens into an identical layout.
- [x] **Step 2: Align artwork, title/artist metadata, primary actions, and spacing** using existing composables and design tokens.
- [x] **Step 3: Review track-list section spacing and dividers.** Keep the existing row components and their density/order intact; align the surrounding section-heading rhythm through the shared NavigationTitle component without changing item order, filtering, selection, menu actions, or playback.
- [ ] **Step 4: Verify.** Run the PR tests and APK build. Check that artist subscribe/description states, album versions and selection mode, and playlist search/save/loading/error paths remain intact.
- [x] **Step 5: Commit.** `ui(library): align album artist and playlist details`.

### Task 6: Finish Search and shared states

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchScreen.kt`
- Reuse/refine if required: `app/src/main/kotlin/com/metrolist/music/ui/component/LibrarySearchHeader.kt`
- Reuse/refine if required: `app/src/main/kotlin/com/metrolist/music/ui/component/EmptyPlaceholder.kt`

**Interfaces:**
- Consumes: current search query state, focus/keyboard flow, local/online result components, existing empty/loading/error content.
- Produces: consistent search controls and empty/loading states without changing search execution or result semantics.

- [x] **Step 1: Inspect the existing Search header, filters, focus handling, and clear/back actions.**
- [x] **Step 2: Align control surfaces, text hierarchy, and empty/loading presentation** with the same spacing and shape tokens; keep content descriptions and focus affordances.
- [ ] **Step 3: Verify.** Run the PR tests and APK build. Check local/online search navigation, query editing, keyboard actions, result clicks, and empty/error handling remain wired to the same callbacks.
- [x] **Step 4: Commit.** `ui(search): align search controls and shared states`.

### Task 7: Final review and delivery

**Files:**
- Review all changed files in PR #73.
- Update this plan's checkboxes and execution record.

- [ ] **Step 1: Run the complete PR workflow** and inspect each job/step result, including unit tests and both configured APK build variants.
- [x] **Step 2: Review the full diff against the original base.** Check for unrelated changes, duplicated UI primitives, unused imports, state/callback changes, unsafe hard-coded colours, accessibility regressions, and large/expensive visual effects.
- [x] **Step 3: Record any remaining physical-device checks** (small-screen layout, large font scale, swipe-to-skip, mini-player expansion, lyrics/queue, theme variants) honestly.
- [x] **Step 4: Update PR #73 title and description** so it accurately describes the complete visual refresh. Keep it open and unmerged.
- [x] **Step 5: Record self-review.** No subagent/reviewer dispatch capability is available in this workspace; explicitly record that the final review was performed by the implementer rather than a fresh independent reviewer.

## Execution record

- Workspace: existing isolated branch `ui/library-category-tabs`; local clone/worktree is unavailable in this runtime, so repository operations and CI verification use the connected GitHub repository.
- Baseline: PR #73 workflow run #110 failed in `:app:compileFossDebugKotlin` because `LibraryScreen.kt` passed mixed `Brush`/`Color` values to a single `Modifier.background` conditional. `:innertube:testDebugUnitTest` completed successfully; APK steps were skipped.
- Progress is recorded by checking tasks below and appending commit SHA / CI run results here as each task is completed.


### Commits

- Design specification: `83c87889669044f1e91d7eb272bea68e8650cda7`
- Implementation plan: `83253e4c4d2dbf24f58469dbf9556221911e6df8`
- Task 1 — Library: `4c7760df728613265f50b3f8923cc140cffaee9f`
- Task 2 — dock: `90e8a68836034db1cd98e9876d6a225d3bba506d`; mini-player: `83b9911434803c9970bc29868a8ce1a8ae321f9f`
- Task 3 — expanded player: `2bc182e69079da8306397b1eb961d2f3e3b507a0`
- Task 4 — Home: `92fd24e448032277fe4fedf0a6cca17122599df0`
- Task 5 — detail pages and shared heading: `3fd4390547e24943a62f58d3037e53c8cc22002f`, `9ca58110ba3be0325b2ecfd4d3835d1faa009ad2`, `9c8eb2aab7673c258c1bc87f1cd2cb7495bfb0f4`, `8f4b83ee305952b3c78452e75220f479628c08dc`
- Task 6 — Search and shared states: `fc8d694f98b4989bbc7e740a7826a08b1063d34f`, `c80fda925906dd919eddca77a0cdb561a96dca84`, `1653267f8698784b3279522a1a278c56b6c43248`, `7db01e0f05fb8dc893c1d5ad38b779684c154b5d`, `b0e570a0dd51b0930bd7770dbcdc7cc54d64cd6f`

### Verification and review ledger

- Initial PR #73 run #110 failed at app Kotlin compilation because the selected/unselected tab background conditional mixed a Compose Brush and Color. The Library fix now uses separate typed Modifier.background branches.
- Combined code snapshot run #121 (`42882622434`) was in progress at last check; its unit-test step had started. Run #122 (`42882810186`) was queued for the latest Search accessibility/import cleanup. Fresh final CI evidence is still required before this plan can be marked fully verified.
- Local Gradle execution is unavailable because this runtime has no checked-out Android repository/SDK workspace. CI Actions is the source of build/test evidence.
- Physical-device checks not performed: narrow-screen/large-font rendering, both theme modes, mini-player swipe-to-skip and expansion, Now Playing seek/queue/lyrics, casting, and Listen Together guest behaviour.
- Final diff self-review: 12 UI source files and 2 Superpowers documentation files only; no playback engine, queue logic, repositories, providers, backend, database, or navigation-route files changed. No new dependency introduced.
- Final reviewer: self-review by the implementer; no independent subagent dispatch capability is available in this workspace.

### Rulings

- **Ruling:** Continue the remaining UI-only tasks after applying the exact Library compile fix, while fresh CI was still pending — the compiler diagnostic had a clear typed-Modifier correction and the user explicitly asked for end-to-end execution; cost if wrong: a compiler issue may still remain, so CI verification is a release gate.
- **Ruling:** Keep the existing three distinct media-detail compositions rather than force Album, Artist, and Playlist into one template — their artwork and metadata structures differ; cost if wrong: some minor visual inconsistency may remain.
- **Ruling:** Keep track-list row implementations unchanged and align their surrounding headings instead — avoids layout/selection/playback regressions; cost if wrong: small spacing differences between list rows may remain.
- **Ruling:** Use implementer self-review rather than a fresh reviewer — no reviewer/subagent tool is available; cost if wrong: same-author blind spots may survive.
