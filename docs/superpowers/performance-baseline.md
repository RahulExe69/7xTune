# 7xTune Performance Baseline & Measurement Runbook

**Status:** Initial source/configuration baseline only. No device performance measurements have been recorded yet.
**Date:** 2026-10-11
**Reference:** `docs/superpowers/specs/2026-10-11-performance-engineering-design.md`

## Environment inspected

- Android Gradle Plugin: 9.4.1
- Kotlin: 2.4.20
- Compose: 1.12.1
- compileSdk: 37; minSdk: 26; targetSdk: 36
- Product flavors: `foss`, `gms`, and `izzy`
- Java/Kotlin toolchain: 21
- Gradle configuration cache and build cache are enabled in `gradle.properties`.
- Existing unit tests live under `app/src/test/kotlin`; no `androidTest`, Macrobenchmark, or Baseline Profile module was present in the inspected tree.
- Existing project build check from `AGENTS.md`: `./gradlew :app:assembleFossDebug`.

## Execution limitation

The current execution environment could not clone the repository because outbound DNS/network access to GitHub is unavailable. Therefore `./gradlew :app:testFossDebugUnitTest`, `./gradlew :app:assembleFossDebug`, emulator/device traces, and any frame-timing measurements have **not** been run in this environment. Do not interpret this document as evidence that the current build passes or that a performance improvement has been measured. Run the commands below in a normal checkout with Android SDK/Java 21 available before implementation or merge.

## Required build/test commands

From the repository root:

```bash
./gradlew :app:testFossDebugUnitTest
./gradlew :app:assembleFossDebug
```

Record the commit SHA, build variant, Android/Gradle environment, command, exit status, and relevant failure output for each run.

## Baseline journeys

Run each journey repeatedly on the same physical device where possible. Record device model, Android version, display refresh rate, app commit, build variant, network condition, and whether data/artwork are warm or cold. Avoid comparing runs made under materially different conditions.

| ID | Journey | Record |
|---|---|---|
| P1 | Cold launch to first usable Home screen | Startup duration, frame timeline/trace, first visible content |
| P2 | Repeated Home → Pulse → Library → Settings → Home navigation | Tap-to-responsive duration, dropped/janky frames, trace |
| P3 | Mini-player play/pause, seek, and rapid track changes | UI update delay, frame timeline, main-thread work |
| P4 | Scroll a long list with artwork | Janky frames, image-load behavior, memory pressure |
| P5 | Enter Pulse, swipe through several recommendations, leave and re-enter | Frame timing, recomposition/work bursts, request count if observable |
| P6 | Display synced lyrics and floating lyrics while changing tracks | Update delay, frame timing, overlay position/lock behavior |
| P7 | Start playback, background the app, navigate elsewhere, then return | Continued audio, timely UI state, lifecycle behavior |

For each journey, distinguish:
- UI rendering/main-thread stalls;
- background computation and image decoding;
- remote request or server latency;
- expected loading with no frame stall.

Do not use network wait time alone as proof of UI jank.

## Source-level hypotheses (not confirmed)

- `app/src/main/kotlin/com/metrolist/music/MainActivity.kt`: destination activation and state work during tab changes. Top-level enter/exit animations are already disabled; removing them again is not a useful proposed fix.
- `app/src/main/kotlin/com/metrolist/music/ui/player/MiniPlayer.kt`: playback-state observation and artwork/gradient palette update work.
- `app/src/main/kotlin/com/metrolist/music/ui/screens/pulse/PulseScreen.kt`: animation lifecycle and recommendation/artwork work during Pulse entry and swipes.
- `app/src/main/kotlin/com/metrolist/music/playback/FloatingLyricsService.kt`: verify overlay update work does not interfere with playback/lyrics responsiveness.

A hypothesis becomes actionable only when supported by a repeatable trace, benchmark, test, or clearly reproducible defect.

## Tooling decision

Do not add Macrobenchmark or Baseline Profile dependencies until the project can be built in a normal checkout and their compatibility with AGP 9.4.1, compileSdk 37, flavors, and current CI has been confirmed. If supported, begin with a minimal startup/navigation benchmark and avoid absolute timing thresholds on shared CI runners. If not supported or too costly to maintain, use this runbook with local Perfetto/Android Studio traces and retain automated unit/build regression checks.

## First low-risk change (validation pending)

- `PulseWaveform` in `app/src/main/kotlin/com/metrolist/music/ui/screens/pulse/PulseScreen.kt` now uses a finite `snap()` animation when playback is paused and retains the existing repeating waveform only while playback is active. This removes five unnecessary continuously changing animation values from the paused state while preserving the playing-state animation and paused visual height.
- This is a source-level optimization hypothesis, not a measured win. Confirm the waveform still animates during playback, settles when paused, resumes when playback restarts, and does not regress Pulse navigation. Build/test validation is pending; no performance delta is claimed.

## Result log template

| Commit | Device / Android | Variant | Journey | Runs | Median / range | Jank / trace notes | Network condition |
|---|---|---|---|---:|---|---|---|
| Not measured | Not available | Not available | P1–P7 | 0 | Not measured | Device/network tooling unavailable here | Not measured |

Update this table only with observed results. Link trace artifacts when available and do not fabricate measurements.
