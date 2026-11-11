# Root destination overlap fix — design

## Problem
The 2026-11-11 recording shows the Settings root content remaining visibly rendered over Home during rapid Home ⇄ Settings tab changes. This is not a normal fade: the two destination trees are visible at the same time. The same class of overlap can affect other primary destinations.

## Evidence
- MainActivity hosts all routes in a single Navigation Compose NavHost.
- Top-level tab changes use saveable multi-back-stack navigation: pop to the graph start destination, save state, then navigate/restore the selected tab.
- MainActivity explicitly returns `EnterTransition.None` / `ExitTransition.None` for top-level-to-top-level navigation.
- The AndroidX issue tracker documents a NavHost skipped-animation fallback race that can expose stale/clipped destination content during rapid navigation. The branch already tried Navigation Compose 2.10.2; the new recording still reproduces visible old/new content overlap.
- The previous player alpha fix does not control destination content ownership.

## Decision
Keep Navigation Compose for route/back-stack and ViewModel ownership, but make top-level destination content draw only when its own `NavBackStackEntry.id` matches `NavController.currentBackStackEntry.id`.

When a root destination becomes inactive:
- Its screen subtree leaves composition so it cannot draw over the active destination.
- A per-entry `SaveableStateHolder` saves its saveable UI state while inactive.
- The current entry renders normally.
- Only Home, Search, Pulse, Library, Listen Together, and the Settings root use this gate. Detail destinations keep their existing route transitions.

The guard is entry-ID based rather than route-string based, so restored/replaced entries with the same route cannot both become visible.

## Preserve
- Existing nested/detail route transitions.
- Per-tab scroll state and saved UI state.
- Entry-scoped Hilt/ViewModels and navigation back-stack semantics.
- Pulse's current loading UX.
- The player mini/full-screen synchronized crossfade.
- Navigation Compose 2.10.2, which includes the upstream skipped-size-transform fix.

## Non-goals
- Replacing the app's entire navigation graph.
- Changing the visual design or animation durations of destination screens.
- Changing playback, Pulse loading, or data-fetching logic.
- Removing FOSS support or re-enabling full tests on every ordinary PR.

## Acceptance criteria
1. When current entry changes from Settings to Home, the Settings content is not drawn in any frame after Home becomes current.
2. On Home to Settings, Home is not drawn after Settings becomes current.
3. Rapid repeated Settings ⇄ Home switching cannot leave a stale root destination visible.
4. Returning to a tab restores its saveable scroll/UI state.
5. Secondary/detail destinations still use their existing enter/exit transitions.
6. Player mini/full-screen transitions continue to use one progress mapping.
