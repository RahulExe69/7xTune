# 7xTune Engineering Roadmap

This roadmap prioritizes stability and understanding before large architectural changes. Items are proposals until implementation and verification are completed.

## Phase 0 — Establish a reliable baseline

- [ ] Run the current GitHub Actions APK workflow and record the result.
- [ ] Confirm debug APK installation and basic playback on a real device.
- [ ] Verify navigation, mini-player updates, queue controls, downloads/cache, and background playback.
- [ ] Identify existing unit tests and note important gaps.
- [ ] Record current build commands, required SDK/JDK versions, and required secrets in `BUILDING.md`.
- [ ] Keep a known-good commit available for rollback.

**Exit criteria:** a repeatable build and a documented smoke-test checklist, with failures tracked rather than assumed fixed.

## Phase 1 — Architecture inventory

- [ ] Map Gradle modules and major package responsibilities.
- [ ] Identify app startup, navigation, playback, database, network, and dependency-injection entry points.
- [ ] Find duplicated helpers, overly coupled features, and high-risk legacy identifiers.
- [ ] Update `ARCHITECTURE.md` with findings from the actual code.
- [ ] Choose a small first refactor with clear tests and limited blast radius.

**Exit criteria:** proposed boundaries are based on the existing implementation, not only on an idealized folder tree.

## Phase 2 — Build a distinct 7xTune foundation

- [ ] Define shared design tokens and reusable UI conventions.
- [ ] Establish consistent loading, error, empty, and offline states.
- [ ] Organize one feature at a time into clearer packages.
- [ ] Improve navigation and state handling only where profiling or tests identify a problem.
- [ ] Keep accessibility, responsive layouts, and performance in the review checklist.

## Phase 3 — Stabilize core experiences

- [ ] Add or strengthen tests for queue and playback state.
- [ ] Test mini-player synchronization across navigation changes.
- [ ] Review Library, Search, Home, Pulse, and Listen Together as separate feature work.
- [ ] Verify persistence, reconnect behaviour, and error handling for network-dependent features.
- [ ] Document known limitations and expected behaviour.

## Phase 4 — Identifier and package cleanup

- [ ] Inventory manifest actions, intent filters, deep links, OAuth callbacks, widgets, notifications, database migrations, and external integrations.
- [ ] Plan package/namespace changes as a dedicated migration.
- [ ] Verify upgrade behaviour from an existing install before changing identifiers that affect app data.
- [ ] Remove obsolete names only after confirming they are not part of a compatibility contract.

## Working rules

- Work in a branch and keep each pull request focused.
- Follow **Plan → Work → Review → Test → Next Work → Review**.
- Do not claim a build or device test passed unless the relevant result is available.
- Do not merge a risky refactor solely because the diff looks clean.
- Update this roadmap as priorities change; completed work should include evidence or a linked PR.
