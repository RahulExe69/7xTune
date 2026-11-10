# Midnight Pulse 3.0 — Full 7xTune UI Redesign

**Status:** Approved to proceed under Rahul's standing instruction to make the design and implementation decisions for this task.
**Date:** 2026-11-11
**Target:** Android app, existing Jetpack Compose / Material 3 architecture.
**Branch:** `ui/library-category-tabs`

## Intent

Turn 7xTune into a recognisable, cohesive music product rather than a collection of individually themed screens. The current midnight/violet palette is a good brand foundation, but the UI still mixes stock Material 3 app bars, independent card styles, inconsistent action emphasis, and screen-specific spacing. The previous Midnight Pulse 2.0 pass reduced visual noise but did not change the overall experience enough.

The redesign should feel like a premium listening space: expressive where music deserves attention, quiet where users need control, and consistent across every major point in the listening journey.

## Product direction

**Chosen direction — Listening Canvas.** Keep the recognisable 7xTune midnight identity, but move from card-heavy layouts to a layered editorial interface:
- Deep midnight canvas with a small number of deliberate raised surfaces.
- Electric violet as the primary action/active-navigation signal; cyan as a secondary accent. Pink is reserved for small moments, not used as a third competing primary.
- Stronger type hierarchy: oversized screen/track titles, restrained metadata, compact section labels, consistent number/time styles.
- Artwork is the main expressive visual. Use intentional aspect ratios, clean crops, and subtle tonal overlays only where they improve legibility.
- Content-first shelves and lists; no decorative card wrapped around every section.
- Pill controls and chips have clear selected, unselected, disabled, and pressed states.
- Motion is short and purposeful; no continuous animation or expensive blur/palette work in scrolling lists.
- Large, reliable hit targets and explicit labels remain part of the design, not optional accessibility polish.

## Approaches considered

1. **Continue incremental polish.** Lowest risk, but it repeats the approach that already felt like a small cleanup rather than a redesign. Rejected.
2. **Redesign the visual system and re-compose the existing screens.** Introduce/standardise shared Compose primitives, then rework the hierarchy and layouts of the app shell, Home, Search, Library, Now Playing, media details, Settings and secondary listening surfaces while keeping their data/state owners. **Chosen:** substantial visible change with much lower behavioural risk than replacing navigation or the player architecture.
3. **Replace the app shell/player architecture and navigation system.** Could enable a more radical product change, but would entangle playback, gesture, back-stack, cast and Listen Together behaviour. Rejected for this pass.

## Scope

### Primary experiences
- **App shell:** app chrome, top-level navigation, selected states, mini-player, safe areas and expanded-player transition.
- **Home:** brand/greeting header, featured listening content, Quick Picks / Speed Dial, recommendation shelves, section headings and content density.
- **Search:** search entry, online/local source selector, suggestions, results and empty/loading/error states.
- **Library:** category navigation, History/Stats shortcuts, playlists, songs, albums, artists and podcasts.
- **Now Playing:** artwork, metadata, primary transport, seek/progress, secondary actions, queue and lyrics affordances.
- **Media details:** album, artist, online playlist, local playlist and podcast headers, primary actions and track-list hierarchy.
- **Settings and utility screens:** Settings, Stats, Pulse, Recognition and About should share the same navigation, grouping, card and control language.

### Shared foundations
- Refine the existing 7xTune semantic palette, spacing, shape, typography and elevation tokens.
- Create reusable screen header, section header, grouped surface, filter chip and action-control patterns where repeated use is real.
- Respect current theme options: standard dark, pure black, light, and user-selected accent colors where already supported.

## Goals and acceptance criteria

1. A user can identify a 7xTune screen from its composition, not only from a purple tint or wordmark.
2. Top-level screens share one coherent spacing, typography, surface and control language.
3. Home has a clear editorial hierarchy with discovery content as the focus, not a stack of generic cards.
4. Search and Library feel purpose-built for their tasks, with clearly discoverable filters and actions.
5. Now Playing feels like the visual centre of the product; artwork, title, artist, seek and transport have obvious priority.
6. Album, Artist, Playlist and Podcast details feel related without forcing their distinct information structures into an identical template.
7. Settings, Stats and Pulse use the same design language without losing information density.
8. All primary controls have appropriate semantics/content descriptions and at least 48dp touch targets where applicable.
9. No clipping, overlap or horizontal overflow on narrow phones, large font scales or long/localised text.
10. Dark, pure-black and light appearances remain readable.
11. Existing behavior and destinations remain unchanged; no new library dependency is introduced.
12. CI unit tests and both configured debug APK builds pass. Device-specific interactions remain a separate QA gate when hardware is unavailable.

## Non-goals and anti-goals

- Do not change playback engine/service, queue ordering, media session, shuffle/repeat semantics, seek logic, casting, Listen Together roles/permissions, repositories, providers, database, preferences, APIs, authentication or navigation route identifiers.
- Do not remove or hide current features to make a cleaner mockup.
- Do not add persistent glow, heavy blur, elaborate gradients on list rows, or animation that runs while idle.
- Do not add new UI dependencies or introduce a parallel design-token framework.
- Do not redesign Google sign-in or other external system-owned screens.
- Do not merge PR #73 or touch the separate Vibe Sync PR #72.

## Implementation constraints and calls

- Keep Kotlin, Jetpack Compose and Material 3.
- Reuse current 7xTune brand artwork and strings; do not invent data or account-specific copy.
- Keep existing Composable APIs and state flows wherever possible. Extract small shared UI pieces only where repeated use justifies them.
- Use existing artwork loading/caching. Do not add per-frame decode, blur, or palette work.
- Keep category selection, local/online source, theme mode, slim navigation and mini-player preferences intact.
- Preserve screen-specific layouts for Album, Artist, Playlist and Podcast where their data models differ.
- Treat the existing failing `UpdaterTest.parsesKmpReleaseArtifact` as a stale test fixture to align with the currently supported branded release names; do not loosen the production parser to accept old unbranded artifact names.

## Done means

The code and docs are updated, all changed files have been reviewed, the required CI workflow has fresh passing unit-test and APK-build evidence, and unverified physical-device checks are clearly listed. A successful source build is not a substitute for checking gestures and rendered layouts on a device.
