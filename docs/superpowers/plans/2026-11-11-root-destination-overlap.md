# Root Destination Overlap Fix Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Prevent inactive top-level tab content from drawing over the active screen while preserving per-tab saveable state.

**Architecture:** Add a pure entry-ID visibility policy and a Compose wrapper around primary NavHost destinations. The wrapper reads the current NavBackStackEntry, renders content only for the active entry, and uses a SaveableStateHolder to preserve inactive root screen UI state.

**Tech Stack:** Kotlin, Jetpack Compose, Navigation Compose 2.10.2, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-11-11-root-destination-overlap.md`

## Global Constraints
- Keep Navigation Compose 2.10.2.
- Do not change detail-destination animations.
- Preserve saved scroll/UI state and entry-scoped ViewModels.
- Do not change Pulse loading or playback behavior.
- Keep the normal PR workflow GMS-only; tests remain opt-in except for this dedicated fix PR.

## Review Focus
- Two different entries with identical route strings must not both render.
- A null current entry must render no root destination rather than briefly showing stale content.
- Returning to an inactive tab must restore its saveable state.
- Rapid repeated tab taps must always render the latest current entry.
- Navigating from Settings root into a Settings detail route must show only the detail route.

---

### Task 1: Active destination visibility policy

**Files:**
- Create: `app/src/main/kotlin/com/metrolist/music/ui/screens/ActiveRootDestination.kt`
- Create: `app/src/test/kotlin/com/metrolist/music/ui/screens/ActiveRootDestinationTest.kt`

**Interface:**
- `isActiveRootDestination(destinationEntryId: String, currentEntryId: String?): Boolean`
- `ActiveRootDestination(navController, entry, content)` composable wrapper that preserves saveable UI state while inactive.

- [ ] Write tests for matching entry IDs, stale IDs, and null current entry.
- [ ] Run the targeted test and verify it fails because the policy does not exist.
- [ ] Implement the policy and saveable-state wrapper.
- [ ] Run the targeted test and verify it passes.

### Task 2: Apply the gate to primary NavHost destinations

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/screens/NavigationBuilder.kt`

- [ ] Wrap Home, Search, Pulse, Library, Listen Together, top-bar Listen Together, and Settings root content in ActiveRootDestination.
- [ ] Leave secondary/detail destinations unchanged.
- [ ] Review the Settings-root to Settings-detail back-stack path and ensure the wrapper saves/restores content state.

### Task 3: Preserve the player transition improvements

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/MainActivity.kt`
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/component/BottomSheet.kt`
- Create: `app/src/main/kotlin/com/metrolist/music/ui/player/BottomSheetTransition.kt`
- Create: `app/src/test/kotlin/com/metrolist/music/ui/player/BottomSheetTransitionTest.kt`

- [ ] Carry forward the clamped complementary mini/full-player crossfade from the prior draft.
- [ ] Keep progress reads in graphics layers so MainActivity and player content do not recompose on every animation frame.
- [ ] Keep the player mounted during an actual collapse on Pulse/Settings.

### Task 4: Verify

- [ ] Run root destination and player transition unit tests in GitHub Actions.
- [ ] Build and upload the GMS debug APK.
- [ ] Review the final diff for saved-state preservation, detail-route transitions, and unchanged Pulse/playback paths.
- [ ] Perform an independent final code-review pass.
- [ ] Keep the PR draft until the build is green; do not merge the new fix automatically.
