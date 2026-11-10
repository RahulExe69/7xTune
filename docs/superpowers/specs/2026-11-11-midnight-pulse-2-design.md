# 7xTune — Midnight Pulse 2.0 Design Specification

**Date:** 2026-11-11  
**Status:** Approved for implementation by the project owner  
**Branch:** `ui/library-category-tabs` (existing isolated visual-work branch)

## Intent

Give 7xTune a coherent, premium music-player identity that feels intentionally designed rather than like a collection of individually styled Compose screens. The visual direction is **Midnight Pulse 2.0**: deep midnight surfaces, restrained electric-violet accents, cool-blue highlights, occasional magenta energy, strong album-art presence, clear typography, and fluid but lightweight interactions.

The purpose is to make the app easier to scan and more enjoyable to use while preserving the fast, familiar music-player workflows that already exist.

## Current implementation and constraints

- The app is a native Android application built with Jetpack Compose and Material 3.
- Shared brand tokens already exist in `ui/theme/SevenXTuneDesignSystem.kt`: palette, gradients, spacing, sizes, and shapes. These are the source of truth; do not introduce a parallel design system.
- The primary listening surfaces are implemented in `HomeScreen.kt`, `ui/player/Player.kt`, and `ui/player/MiniPlayer.kt`.
- The app shell and navigation host live in `MainActivity.kt`; the bottom navigation component is `ui/component/AppNavigation.kt`.
- Library work is already in the open PR #73 branch. That change replaces the category strip with a horizontal `LazyRow` and reduces the History/Stats footprint. Its current CI run fails during Kotlin compilation in `LibraryScreen.kt`; that compile blocker is part of the first implementation task.
- Album, artist, and online-playlist details use separate Compose screens and can be brought into alignment through their existing headers and repeated content patterns.
- The Home and Player source files are large. Keep edits focused and avoid broad file restructuring during this visual pass.

## Design principles

1. **Artwork leads, chrome supports.** Use album and playlist artwork as the visual anchor. UI surfaces should support content, not compete with it.
2. **One visual vocabulary.** Reuse the existing palette, gradients, spacing, sizes, and shapes. Choose surface levels and accent usage consistently across screens.
3. **Hierarchy over decoration.** Use spacing, typography, alignment, and contrast before adding borders, shadows, or glow.
4. **Accent with restraint.** Violet is the primary action/selection cue; blue and magenta are supporting accents. Do not apply a bright gradient to every control or container.
5. **Compact but discoverable.** Keep controls space-efficient without hiding their meaning. Library History and Stats must remain clearly identifiable and reachable.
6. **Motion should explain state.** Use short, restrained transitions for selection, playback, and player expansion. Avoid perpetual animation, heavy blur, or motion that interferes with scrolling.
7. **Accessible by default.** Preserve content descriptions, readable contrast, sensible text scaling, and touch targets of at least 48 dp for primary interactive controls.

## Approaches considered

### A. Global theme-only adjustment
Change palette and Material theme values while leaving screen layouts substantially as they are. This is low risk, but it does not address the inconsistent screen hierarchy, cramped control groups, or player/navigation composition.

### B. Full screen and architecture rewrite
Replace major screens and restructure navigation/player composition. This offers maximum freedom but introduces unnecessary playback, state-restoration, performance, and regression risk.

### C. Incremental Compose visual system refinement — selected
Retain the current architecture and state flows, refine existing shared components, and update the most visible screens in focused phases. This gives the largest user-facing improvement for the least behavioural risk and makes every phase independently reviewable.

## Scope

### In scope

- **Library:** finish the horizontal category navigation; improve the discoverability and layout of History and Stats actions; reduce redundant containers and inconsistent spacing; keep category filtering, sorting, search, layout preferences, and navigation unchanged.
- **Home:** strengthen the greeting/discovery hierarchy, section headings, featured content presentation, and spacing; preserve Quick Picks, Speed Dial, recommendations, refresh/loading behaviour, ordering, and playback actions.
- **Mini-player and navigation:** visually unify the mini-player and bottom navigation dock; refine selected/unselected states, spacing, artwork/title treatment, and progress visibility; preserve gestures, long-press actions, route selection, and player state.
- **Now Playing:** improve artwork prominence, metadata hierarchy, progress/seek affordance, transport-control grouping, and the presentation of queue/lyrics entry points; preserve all playback commands, settings, background modes, lyrics, queue, and bottom-sheet transitions.
- **Album, artist, and playlist details:** standardise header rhythm, artwork treatment, metadata hierarchy, action placement, and track-list spacing while retaining each screen's existing data and actions.
- **Search and shared surfaces:** align recurring search controls, dialogs, bottom sheets, empty states, and loading placeholders where the current UI already exposes those patterns. Do not redesign every individual settings preference in this pass.

### Out of scope

- Playback engine, audio processing, loudness/volume behaviour, queue algorithms, history/statistics calculations, data models, repositories, API/provider integrations, authentication, and backend protocols.
- Navigation route changes or removing features.
- Adding UI libraries or dependencies.
- Replacing the current Compose/Material 3 architecture.
- A new light-theme product direction; existing theme modes must remain functional.
- Expensive always-on visual effects or animations that compromise scrolling, battery, or recomposition performance.

## Implementation decisions

- Work on the existing `ui/library-category-tabs` branch so the in-progress Library change and the broader visual refresh remain one reviewable PR. Do not touch `main` or the separate Vibe Sync PR #72.
- Fix the current `LibraryScreen.kt` Kotlin compiler error before further visual work.
- Prefer focused edits in existing components. Extract a shared component only when a repeated pattern is genuinely present in more than one screen.
- Preserve public composable interfaces unless a narrowly scoped interface change is demonstrably needed.
- Keep artwork extraction and other asynchronous work out of composition hot paths; do not add new decoding or blur work per frame.
- Keep History and Stats visibly labelled as well as accessible; compact must not mean icon-only or ambiguous.
- Avoid changing feature flags or stored preferences as part of a visual adjustment.

## Acceptance criteria

- The Home, Library, mini-player/navigation, Now Playing, and media-detail surfaces feel like one 7xTune product.
- Visual hierarchy is clear on narrow phones without clipping, overlapping, or horizontal overflow.
- History and Stats remain visible, labelled, and navigable.
- Existing actions, state flows, routes, gestures, loading/error states, theme preferences, and playback behaviour are preserved.
- Interactive controls retain meaningful semantics/content descriptions and usable touch targets.
- No new heavy dependencies, continuous animations, or avoidable expensive rendering work are introduced.
- CI unit tests and both configured debug APK build variants pass.
- A final source/diff review is completed; any screen behaviour that requires a physical-device check is explicitly listed rather than claimed as verified.
