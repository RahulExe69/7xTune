# Library Shortcuts List Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Restore a compact Library layout with pinned category tabs and six consistent list shortcuts, including History and Stats.

**Architecture:** Keep category selection in `LibraryScreen` above the category content so it is not part of the scrolling lazy list. Keep search/sort controls in the Library content, remove the promotional header, and render the six destinations with a shared shortcut-row composable in `LibraryMixScreen`. Reuse existing navigation routes and auto-playlist actions.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, existing navigation and DataStore preference helpers.

**Spec:** `docs/superpowers/specs/2026-11-11-library-shortcuts-list-design.md`

## Global Constraints
- Do not revert unrelated Midnight Pulse / PR #73 changes.
- Keep category selector directly below the Library toolbar and outside scrolling content.
- Remove the Browse eyebrow and Shape your collection heading.
- Use one shared icon tint (SevenXTunePalette.TextSecondary) and icon-container treatment for all six named shortcut rows; preserve Uploaded as an additional row when enabled, with the same treatment.
- Preserve existing route names and playlist actions.
- Default the Library content view to LIST for unset preferences; preserve saved preferences.
- Do not redesign History or Stats destination screens.

## Review Focus
- Existing users with a saved GRID preference must retain that preference.
- New installs with no Library view preference must see list mode.
- History and Stats rows must navigate to the existing routes.
- Search filtering must not accidentally hide History/Stats or leave an empty-state placeholder while shortcuts are present.
- Switching categories must not move the category tabs into the scrollable content or reset unrelated category state.

---

### Task 1: Pin the category selector below the Library toolbar

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt`

- [ ] **Step 1: Inspect existing category state and filter-bar composition.** Confirm `filterType`, `LibraryFilterBar`, and the `key(filterType)` content boundary remain the source of category selection.
- [ ] **Step 2: Move `LibraryFilterBar` out of `filterContent`.** Render it directly below the screen's toolbar/content parent and before the weighted category content `Box`; keep `filterContent` free of the category bar.
- [ ] **Step 3: Remove the separate `LibraryQuickLinks` composition.** History and Stats will be rendered in the unified shortcut list in Task 2.
- [ ] **Step 4: Verify category switching.** Run `./gradlew :app:compileDebugKotlin`; expected: successful compilation and category content remains keyed by `filterType`.

### Task 2: Replace promotional Library controls with unified shortcut rows

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/component/PulseLibraryComponents.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryMixScreen.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt` (remove obsolete quick-link composables if not already removed)

- [ ] **Step 1: Add a shared shortcut-row composable.** In `PulseLibraryComponents.kt`, create a small reusable row API accepting icon resource, label, click callback, and modifier. Use the shared 7xTune palette for both icon tint and leading icon-container background; keep icon size, tile size, shape, spacing, and label style identical for every row.
- [ ] **Step 2: Add the History and Stats rows to the Library list.** In the `LibraryViewType.LIST` branch of `LibraryMixScreen.kt`, render the six named rows after the search/sort header in this order: Liked, Downloaded, History, Cached, Stats, My Top 50. Retain Uploaded as an additional row when its existing preference is enabled. Reuse existing auto-playlist objects and route actions for Liked, Downloaded, Cached, My Top 50 and Uploaded; use `navController.navigate("history")` and `navController.navigate("stats")` for the two screen shortcuts.
- [ ] **Step 3: Keep shortcut rows list-style independent of the content grid toggle.** The six shortcuts should remain vertical list rows even if a user switches the library's media collection to grid mode. Add equivalent full-width list rows to the grid branch as full-span items so shortcuts remain available and consistently list-styled.
- [ ] **Step 4: Remove the promotional section.** Remove `PulseSectionHeader` usage for the Browse/Shape your collection copy and remove the old two-card History/Stats layout. The controls should contain only the existing filter controls and search/sort header as needed.
- [ ] **Step 5: Verify search and empty-state behavior.** Ensure the empty-search placeholder only appears when no matching library items and no visible shortcuts remain; shortcuts should keep their expected navigation behavior. Run `./gradlew :app:compileDebugKotlin`.

### Task 3: Make list mode the default for the Library category

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt`

- [ ] **Step 1: Change only the unset Library view preference default.** Set `AlbumViewTypeKey`'s default from `LibraryViewType.GRID` to `LibraryViewType.LIST`. Keep `PlaylistViewTypeKey`'s independent default unchanged and do not overwrite existing saved values.
- [ ] **Step 2: Verify compilation.** Run `./gradlew :app:compileDebugKotlin`; expected: successful compilation.

### Task 4: Final verification and review

**Files:**
- Review: `LibraryScreen.kt`, `LibraryMixScreen.kt`, `PulseLibraryComponents.kt`

- [ ] **Step 1: Run the relevant unit test suite.** Run `./gradlew :app:testDebugUnitTest`; report any existing unrelated failures distinctly.
- [ ] **Step 2: Run the debug build.** Run `./gradlew :app:assembleDebug`; expected: exit code 0 and a generated debug APK.
- [ ] **Step 3: Review the diff against the spec.** Confirm categories are pinned at the top; no Browse/Shape your collection text remains in Library; six named shortcuts are list rows; all visible shortcut rows including Uploaded share the same icon color/tile treatment; History and Stats route correctly; existing playlist routes remain intact; and no unrelated files were changed.
