# App-wide transition synchronization design

## Intent
Make screen and player transitions feel like one coordinated motion. Stop the mini-player, expanded player, top/bottom app chrome, and system navigation backdrop from appearing or disappearing on different schedules. Preserve the existing Pulse loading experience.

## Audit findings
- `ui/component/BottomSheet.kt` uses non-complementary fade windows: collapsed content fades from progress 0.00 to 0.25, while expanded content fades from 0.15 to 0.40. This creates a low-opacity interval where the underlying screen can show through.
- The player-sheet background uses a separate square-root fade curve, so its timing does not match either content layer.
- The bottom system-navigation backdrop in `MainActivity.kt` becomes transparent immediately when progress becomes non-zero.
- The bottom navigation is composed above the player sheet and is removed only when `state.isExpanded` becomes exactly true; on collapse it is restored as soon as the state leaves that exact endpoint.
- `BottomSheetPlayer` is suppressed immediately on Pulse and Settings routes. A tab tap can start collapsing the sheet and change the route in the same frame, unmounting the sheet before its collapse animation finishes.
- The top-bar visibility is mirrored into mutable state from a `LaunchedEffect(navBackStackEntry)`, adding an avoidable asynchronous route-to-chrome update before its own fade animation.

## Goals
- Use one clamped 0..1 expansion progress for all player-sheet visual layers.
- Crossfade collapsed and expanded content symmetrically: collapsed alpha = 1 - progress; expanded alpha = progress.
- Fade the player background in with expansion progress.
- Fade app navigation and the system-navigation backdrop out with 1 - progress, and restore them with the same timing on collapse.
- Keep the player sheet composed on Pulse/Settings while it is expanded or between anchors, then suppress it once it reaches the collapsed or dismissed state.
- Derive top-bar visibility directly from the current route, so it starts transitioning in the same composition as navigation.
- Add JVM unit tests for the shared alpha mapping and route-visibility policy.

## Non-goals
- Do not change Pulse data loading or remove its loading indicator.
- Do not redesign the player, app navigation, or settings UI.
- Do not change playback, queue, lyrics, artwork loading, or screen ViewModel lifecycles.
- Do not remove the existing enter/exit animations for detail destinations.

## Approaches considered
1. **Shared progress-driven transition (chosen):** derive all relevant alpha values from the bottom-sheet's normalized progress and keep the sheet alive until its close animation completes on normally suppressed routes. This is a small, local change to the existing Compose architecture and preserves the current motion.
2. **Remove transitions:** make the player and chrome appear/disappear instantly. This avoids fade overlap but discards the current polished motion and does not address route-triggered sheet disposal.
3. **Rebuild the root/player host:** move the player and app chrome into a new shared transition container. This could provide deeper control, but is a much larger architectural change and is not justified by the current evidence.

## Design decisions
- The existing `BottomSheetState.progress` remains the single source of truth.
- Progress is clamped to [0, 1] for visual interpolation; dismissed overscroll must not produce alpha outside that range.
- The expanded sheet remains on-screen during route changes to Pulse/Settings only while it is expanded or transitioning between anchors. A fully collapsed/dismissed player stays hidden on those routes.
- Existing route behavior for `wrapped` remains an unconditional player-sheet suppression.
- Top-bar visibility remains governed by the current route rules; only the delayed mutable-state mirror is removed.

## Constraints
- Use existing Jetpack Compose APIs and current project dependencies.
- Preserve route names, bottom-navigation selection, player gesture behavior, and status-bar handling.
- Keep changes limited to the shared player/navigation transition path.
