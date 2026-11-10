# Library shortcuts and category navigation redesign

## Intent
Restore the compact, familiar Library presentation while retaining the current Midnight Pulse application-wide redesign. The Library should prioritise its category selector and useful destinations, not a promotional Browse/Shape your collection hero.

## Goals
- Keep the Library / Playlists / Songs / Albums / Artists / Podcasts category selector directly below the Library screen toolbar, outside the scrolling content so it remains at the top.
- Remove the "BROWSE" eyebrow and "Shape your collection" heading.
- Remove the separate History / Stats quick-link cards.
- Present History, Stats, Liked, Downloaded, Cached and My Top 50 as one vertical list of consistent shortcut rows in the Library category.
- Use one shared icon tint (the existing shortcut-family secondary text tone) and one shared icon-container treatment for all six named rows. History and Stats must use the same shortcut-family color as Liked, Downloaded, Cached and My Top 50; no individually colored icons. Preserve the existing Uploaded shortcut as an additional row when its current preference is enabled, using the same shared treatment.
- Default the Library category to list mode for new installs / unset preference values.
- Preserve existing History and Stats destinations, auto-playlist destinations, search, sort, create-playlist action, and other category behavior.
- Keep the change isolated from unrelated Midnight Pulse screens and avoid reverting unrelated PR #73 work.

## Non-goals
- Do not redesign the History or Stats destination screens.
- Do not change the global bottom navigation, player, authentication, or other Midnight Pulse surfaces.
- Do not remove the user's explicit ability to switch to grid mode for library content.
- Do not change playlist category's independent view preference unless required by existing shared state.

## Approaches considered
1. **Selective Library restoration (chosen):** move category tabs out of the scrolling header, remove the promotional hero and separate quick links, and render all six destinations using one shared list-row component. This preserves unrelated Pulse work and reuses existing routes and playlist models.
2. Full rollback of Library-related files to their pre-Pulse versions, then re-add the features. This risks discarding useful category/navigation and search improvements and creates a larger diff.
3. Keep the current hero and only recolor/reposition shortcuts. This does not meet the explicit request to remove the promotional section and put categories first.

## Layout and behavior decisions
- Category selector is the first content below the Library toolbar and remains visible while the selected category's content scrolls.
- In the Library category, the existing search/sort controls remain at the top of the scrollable content, followed by shortcut rows in this order: Liked, Downloaded, History, Cached, Stats, My Top 50. Order is an implementation choice and can be adjusted later without changing behavior.
- Each shortcut row uses a consistent leading icon tile, common icon tint, common container background/shape/size, and a text label.
- History navigates to the existing `history` route; Stats navigates to the existing `stats` route. Auto-playlist shortcuts retain their existing `auto_playlist/*` destinations.
- The six named shortcuts remain visible in the Library category only, not in Playlists, Songs, Albums, Artists, or Podcasts. The existing Uploaded auto-playlist remains available as an additional row when enabled.
- The Library content view preference defaults to LIST when no preference has been saved. Existing saved user choices are respected.

## Constraints
- Continue using Jetpack Compose and existing navigation/preferences infrastructure.
- Reuse the existing `LibraryFilterBar`, `LibraryMixScreen`, and shortcut/playlist behavior where practical.
- Keep the current branch's other PR #73 changes intact.
- Preserve existing preference keys and navigation route names.
