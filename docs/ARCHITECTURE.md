# 7xTune Architecture

## Purpose

This document describes the current project boundaries and the intended direction for future refactoring. It is a living guide; update it when implementation changes.

## Current baseline

- The Android application is in the Gradle `:app` module.
- The project also includes an `:innertube` module for YouTube/YouTube Music-related functionality.
- The app uses Kotlin, Jetpack Compose, Gradle Kotlin DSL, and a version catalog at `gradle/libs.versions.toml`.
- The Android application ID is configured as `com.sevenx.tune`; the current Android namespace and some existing component identifiers still use legacy naming. Treat these as migration work, not as proof that every identifier can be changed safely.
- Playback, persistence, authentication/integrations, and external URL handling are sensitive areas. Refactor them incrementally.

## Target direction

Prefer clear feature boundaries and small, testable units over a large rewrite.

Potential areas to establish as boundaries (not all need to become Gradle modules):

- **App shell:** application startup, dependency injection, top-level navigation, app-level configuration.
- **Core UI/design system:** typography, colour tokens, spacing, reusable controls, loading/error/empty states.
- **Feature UI:** Home, Search, Library, Player, Pulse, Listen Together, Settings, and other user-facing areas.
- **Playback:** queue and playback coordination, media session integration, background playback, and player state.
- **Data:** repositories, database access, persistence, caching, and remote data sources.
- **YouTube/InnerTube integration:** isolate network/API details behind interfaces where practical.
- **Build and tooling:** Gradle configuration, CI workflows, tests, and developer documentation.

These are logical responsibilities first. Create new Gradle modules only when dependency boundaries, build performance, ownership, or test isolation justify the extra complexity.

## Dependency rules

1. UI should render state and send user actions to state holders; avoid embedding network or database operations directly in composables.
2. Keep remote API and persistence details behind repositories or focused interfaces where practical.
3. Avoid circular dependencies between features.
4. Shared code should be genuinely shared; do not create a generic abstraction for a single trivial use.
5. Keep playback and background-service behaviour stable while unrelated UI is refactored.
6. Keep credentials out of source control. Use local configuration or GitHub Actions secrets.
7. Preserve required copyright, licence, and third-party notices for included dependencies and inherited code.

## Safe refactoring process

1. Inspect the existing implementation and its call sites before moving a file.
2. Record the current behaviour and add/identify tests for it.
3. Make one cohesive change on a dedicated branch.
4. Run the narrowest relevant tests, then compilation/build checks.
5. Review the diff for changed package names, manifest declarations, deep links, persisted identifiers, and integration callbacks.
6. Update this document when the architecture actually changes.

## Open questions

- Which existing packages should become feature boundaries?
- Which legacy package names can be renamed without breaking integrations or migrations?
- Which tests are missing around playback, queue state, downloads, and Listen Together?
