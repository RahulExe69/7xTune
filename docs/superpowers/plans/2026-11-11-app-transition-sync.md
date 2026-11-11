# App-wide Transition Synchronization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** Synchronize player-sheet and app-chrome transitions so they no longer flicker or expose partially faded layers.

**Architecture:** Add a small pure Kotlin helper that clamps bottom-sheet progress and calculates complementary alphas plus a route-aware player-sheet visibility decision. Reuse those decisions in the shared BottomSheet composable and MainActivity, keeping existing Compose structure and transitions.

**Tech Stack:** Kotlin, Jetpack Compose, JUnit 4, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-11-11-app-transition-sync-design.md`

## Global Constraints
- Preserve Pulse loading behavior.
- Keep the current player UI and bottom-navigation design.
- Do not change playback, queue, lyrics, artwork, or destination ViewModel behavior.
- Keep `wrapped` as an unconditional player-sheet suppression route.
- No new dependencies.

## Review Focus
- Progress below 0 and above 1 must not produce invalid alpha values.
- At progress 0 the mini-player and app chrome are fully visible and expanded content is hidden.
- At progress 1 the mini-player and app chrome are hidden and expanded content is fully visible.
- During expansion/collapse both player layers must crossfade complementarily without a dim gap.
- Navigating to Pulse/Settings while expanded must not unmount the player before its collapse completes.
- Dismissing the player on Pulse/Settings must not leave a stale player surface.

---

### Task 1: Specify shared transition and visibility policies with tests

**Files:**
- Create: `app/src/test/kotlin/com/metrolist/music/ui/player/BottomSheetTransitionTest.kt`
- Create: `app/src/main/kotlin/com/metrolist/music/ui/player/BottomSheetTransition.kt`

**Interfaces:**
- Produces `bottomSheetTransitionAlphas(progress: Float): BottomSheetTransitionAlphas`.
- Produces `shouldShowPlayerSheet(isPlayerReady: Boolean, alwaysHidden: Boolean, hideCollapsedOnRoute: Boolean, isExpandedOrTransitioning: Boolean): Boolean`.

- [ ] **Step 1: Write failing tests** for clamped progress, complementary content/chrome alpha, exact endpoints, and route policy.
- [ ] **Step 2: Run the targeted test** and confirm it fails because the production helper does not exist yet.
- [ ] **Step 3: Implement the minimal pure helper** with a data class exposing collapsed, expanded, background, and app-chrome alpha.
- [ ] **Step 4: Re-run targeted tests** and confirm all assertions pass.

### Task 2: Synchronize the shared bottom-sheet layers

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/ui/component/BottomSheet.kt`

- [ ] **Step 1: Replace the custom background fade curve** with the shared clamped background alpha.
- [ ] **Step 2: Use complementary alpha values** for expanded content and collapsed content.
- [ ] **Step 3: Compose expanded content only while normalized progress is positive**; keep dismissed/negative progress from creating an invisible expanded subtree.
- [ ] **Step 4: Verify the targeted helper tests** still pass.

### Task 3: Synchronize MainActivity chrome and route lifecycle

**Files:**
- Modify: `app/src/main/kotlin/com/metrolist/music/MainActivity.kt`

- [ ] **Step 1: Compute top-bar visibility directly from the current route** instead of mirroring it via `LaunchedEffect`.
- [ ] **Step 2: Use the shared app-chrome alpha** for the top bar, bottom navigation, navigation rail, and bottom system-navigation backdrop.
- [ ] **Step 3: Use the route-aware visibility helper** so the player sheet stays composed through an expansion/collapse transition when moving to Pulse/Settings, while retaining unconditional suppression for Wrapped.
- [ ] **Step 4: Keep existing player-aware inset accounting aligned** with whether the player sheet is actually rendered.
- [ ] **Step 5: Review both bottom-navigation and navigation-rail branches** for matching behavior.

### Task 4: Verify and review

**Files:**
- Review: `BottomSheetTransition.kt`, `BottomSheet.kt`, `MainActivity.kt`
- Test: `BottomSheetTransitionTest.kt`

- [ ] **Step 1: Run the complete app and Innertube unit test tasks** through the PR workflow.
- [ ] **Step 2: Build the GMS debug APK** and confirm artifact upload.
- [ ] **Step 3: Review the diff** for preserved route suppression, insets, status-bar handling, and no changes to Pulse loading or playback logic.
- [ ] **Step 4: Perform a separate final code-review pass** and address any Critical/Important findings with regression tests.

