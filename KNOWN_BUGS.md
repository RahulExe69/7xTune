# Known Bugs

This document tracks confirmed or reproducible issues that are not yet fixed. Update an entry when its status or reproduction details change.

## Quick Picks may be empty for users with no listening history

- **Status:** Known issue; fix not implemented.
- **Area:** Home screen → Quick Picks.
- **Observed behavior:** Quick Picks can be hidden or show no recommendations when a user has not listened to any songs yet. After the user listens to one or two songs, Quick Picks starts appearing/working normally.
- **Likely trigger:** A brand-new or otherwise history-free listening profile, where the recommendation pipeline has no recent song to use as a seed for YouTube-based similar-song enrichment.
- **Workaround:** Play one or two songs, then return to or refresh the Home screen.
- **User impact:** First-run experience can make Quick Picks look broken even though it starts working once listening history exists.
- **Fix direction:** Add a reliable cold-start fallback that does not depend on listening history (for example, suitable locally available recommendations or a safe default recommendation source). Ensure the section can render a useful empty/loading state when no recommendations are available.
- **Verification:** Test with a fresh profile/database with zero playback events, then after one playback event and after two playback events. Confirm Quick Picks behavior in each case, including offline/network-failure scenarios.
- **Last confirmed:** 2026-10-07 (user observation).

