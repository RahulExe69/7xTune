# 7xTune Performance Engineering Implementation Plan

**Status:** Approved; implementation in progress.

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Measure and improve real 7xTune responsiveness while preserving all current features and adding repeatable regression checks.

**Architecture:** Establish repeatable performance journeys first, using compatible Android tooling and existing Gradle/CI conventions. Use the evidence to fix one bottleneck at a time, then add only the performance checks that can be run reliably in CI or documented for physical-device execution.

**Tech Stack:** Kotlin, Jetpack Compose, Android Gradle Plugin 9.4.1, Gradle configuration cache, existing JUnit/Robolectric tests, Android instrumentation tooling if compatible.

**Spec:** `docs/superpowers/specs/2026-10-11-performance-engineering-design.md`

## Global Constraints

- Do not remove or degrade any existing user-facing feature to improve performance scores.
- Do not change the app version, package identity, signing configuration, or release process.
- Do not edit the database schema unless absolutely necessary.
- Keep changes isolated, testable, and focused on measured bottlenecks.
- Do not claim physical-device improvements without physical-device measurements.
- Use `./gradlew :app:assembleFossDebug` as the required build check.
- Preserve timely playback updates and background playback behavior.

## Review Focus

1. **Playback continues while navigating or backgrounded:** state collection and lifecycle optimizations must not stop or delay playback/now-playing updates. Test navigation and existing playback-state logic; confirm physical-device background playback.
2. **Slow or unavailable network:** loading latency must not be reported as UI jank or leave screens stuck. Test offline/slow-network handling where existing tests support it.
3. **Pulse entered repeatedly or while paused:** animation/request work must not multiply across visits or change discovery behavior. Add focused tests for any extracted state/decision logic; validate the full screen on device.
4. **Artwork cache miss or rapid track changes:** artwork and palette work must not block the main thread or show stale colors/artwork. Test extracted cache/key behavior where practical and verify track transitions.
5. **Different devices/build variants:** benchmarks must not assume one refresh rate, display size, flavor, or debug-only behavior. Document test device/build details and validate the required FOSS debug build.

---

## Task 1: Establish baseline and select compatible measurement tooling

**Files:**
- Inspect: `settings.gradle.kts`
- Inspect: `gradle/libs.versions.toml`
- Inspect: `app/build.gradle.kts`
- Inspect: `.github/workflows/7xtune-build.yml`
- Inspect: `app/src/main/kotlin/com/metrolist/music/MainActivity.kt`
- Inspect: `app/src/main/kotlin/com/metrolist/music/ui/player/MiniPlayer.kt`
- Inspect: `app/src/main/kotlin/com/metrolist/music/ui/screens/pulse/PulseScreen.kt`
- Inspect: `app/src/main/kotlin/com/metrolist/music/playback/FloatingLyricsService.kt`

**Interfaces:**
- Produces: documented baseline journey list, exact supported local/CI commands, and a tooling decision before benchmark dependencies are introduced.

- [ ] **Step 1: Capture current build/test environment** by reviewing the Gradle wrapper, plugin versions, test dependencies, and workflow.
- [ ] **Step 2: Run existing checks before adding tooling.** Run `./gradlew :app:testFossDebugUnitTest` and `./gradlew :app:assembleFossDebug` in an environment with the required Android SDK.
- [ ] **Step 3: Record baseline journeys and limitations** for startup, tab navigation, mini-player track changes, list scrolling/artwork, Pulse swipes, lyrics, and background playback. Capture real frame traces only where a device or emulator is available.
- [ ] **Step 4: Decide whether Macrobenchmark/Baseline Profile modules are compatible** with the current AGP, SDK, flavor structure, and CI. Do not add them if they create disproportionate build or maintenance risk; document device-run instructions instead.
- [ ] **Step 5: Commit the baseline/tooling deliverable** as `docs(perf): document 7xTune performance baseline`.

**Acceptance:** The project build/test state is known; baseline journeys are reproducible; unavailable device measurements are explicitly marked as not yet measured.

## Task 2: Add a minimal, repeatable performance harness

**Files (final selection depends on Task 1 compatibility decision):**
- Possible create: `benchmark/build.gradle.kts`
- Possible modify: `settings.gradle.kts`
- Possible modify: `gradle/libs.versions.toml`
- Possible create: `benchmark/src/main/AndroidManifest.xml`
- Possible create: `benchmark/src/main/kotlin/com/sevenx/tune/benchmark/NavigationBenchmark.kt`
- Possible create: `benchmark/src/main/kotlin/com/sevenx/tune/benchmark/StartupBenchmark.kt`
- Or, if Macrobenchmark is not practical, create a concise performance runbook under `docs/superpowers/` with exact commands and trace-capture steps.

**Interfaces:**
- Consumes: Task 1 tooling decision and reproducible journeys.
- Produces: one documented way to compare startup/navigation before and after changes.

- [ ] **Step 1: Define benchmark journey assertions** for cold startup and repeated top-level navigation; avoid asserting brittle absolute timings on heterogeneous CI devices.
- [ ] **Step 2: For a benchmark module, add a minimal instrumentation smoke test** that launches the configured target and confirms the app reaches its launch activity; verify the test is discovered before implementation.
- [ ] **Step 3: Implement the smallest compatible harness** only for journeys it can actually drive reliably; don't introduce broad test-only production APIs. If Macrobenchmark is incompatible, implement the documented runbook path instead and omit the unused module/dependencies.
- [ ] **Step 4: Run the benchmark task discovery/build check** (or validate every runbook command against the current project) and the required `:app:assembleFossDebug` build.
- [ ] **Step 5: Commit** as `test(perf): add repeatable startup and navigation checks`.

**Acceptance:** A contributor can reproduce the supported journey, record results and environment, and distinguish CI-only evidence from device-level results.

## Task 3: Profile and fix the highest-impact navigation/UI bottleneck

**Files:**
- Inspect/modify only as evidence requires: `app/src/main/kotlin/com/metrolist/music/MainActivity.kt`
- Inspect/modify only as evidence requires: `app/src/main/kotlin/com/metrolist/music/ui/player/MiniPlayer.kt`
- Add focused tests only for extracted deterministic logic under `app/src/test/kotlin/com/metrolist/music/ui/` or the owning package.

**Interfaces:**
- Consumes: Task 1 baseline and Task 2 measurement harness.
- Produces: one isolated navigation or UI-state improvement with before/after evidence.

- [ ] **Step 1: Capture a trace or repeatable reproduction** showing where tab switching or mini-player updates spend time.
- [ ] **Step 2: Write a focused failing test first** for any deterministic state/lifecycle behavior being changed; do not write tests that merely assert implementation details.
- [ ] **Step 3: Make one minimal fix** to the measured cause. Do not re-remove tab animations; the current source already disables top-level enter/exit animations.
- [ ] **Step 4: Run the focused test, `./gradlew :app:testFossDebugUnitTest`, and `./gradlew :app:assembleFossDebug`.**
- [ ] **Step 5: Compare the same navigation journey** against the baseline and document any physical-device checks still required.
- [ ] **Step 6: Commit** with a conventional `perf(ui): ...` message naming the verified cause.

**Acceptance:** Measured improvement or a clearly documented reason the attempted change was rejected; no playback-state or navigation regression.

## Task 4: Profile and fix Pulse/recommendation/animation work

**Files:**
- Inspect/modify only as evidence requires: `app/src/main/kotlin/com/metrolist/music/ui/screens/pulse/PulseScreen.kt`
- Inspect related recommendation/view-model files only when the trace points to them.
- Add focused tests under the owning existing `app/src/test/kotlin/com/metrolist/music/viewmodels/` or `app/src/test/kotlin/com/metrolist/music/ui/screens/` package if deterministic logic is changed.

**Interfaces:**
- Consumes: baseline and measurement harness.
- Produces: one isolated Pulse optimization with discovery behavior preserved.

- [ ] **Step 1: Reproduce Pulse entry/swipe behavior** and determine whether frame cost comes from animation, recomposition, artwork, or recommendation/network work.
- [ ] **Step 2: Add a failing test first** for any extracted decision/state logic, such as whether animation work should run for a given visibility/playback state.
- [ ] **Step 3: Implement only the measured fix**; preserve recommendation ordering/semantics and avoid cancelling requests needed by visible content.
- [ ] **Step 4: Run focused tests, full unit tests, and the FOSS debug build.**
- [ ] **Step 5: Compare Pulse entry and swipe traces**, and verify repeated entry/exit and paused playback on device where available.
- [ ] **Step 6: Commit** with a conventional `perf(pulse): ...` message naming the verified cause.

**Acceptance:** Pulse remains functional and visually correct; unnecessary work is demonstrably reduced or the hypothesis is rejected without retaining speculative code.

## Task 5: Investigate artwork/palette processing and playback collectors

**Files:**
- Inspect/modify only as evidence requires: `app/src/main/kotlin/com/metrolist/music/ui/player/MiniPlayer.kt`
- Inspect/modify only as evidence requires: `app/src/main/kotlin/com/metrolist/music/playback/FloatingLyricsService.kt`
- Add focused tests in the owning `app/src/test/kotlin/com/metrolist/music/` package for extracted deterministic cache/key logic, if any.

**Interfaces:**
- Consumes: playback/track-change traces and baseline.
- Produces: a focused fix for duplicate processing, stale results, or lifecycle-related work only if confirmed.

- [ ] **Step 1: Trace rapid track changes and artwork/palette updates**, noting thread, repeated work, and cache behavior.
- [ ] **Step 2: Write a failing test first** for any deterministic deduplication/cache or stale-result rule being introduced.
- [ ] **Step 3: Implement the smallest confirmed improvement** while keeping heavy image processing off the main thread and ensuring old async results cannot overwrite the current track's artwork.
- [ ] **Step 4: Run focused tests, full unit tests, and the FOSS debug build.**
- [ ] **Step 5: Verify rapid track changes, lyrics overlay position/locking, and background playback** on device where available.
- [ ] **Step 6: Commit** with a conventional `perf(playback): ...` message naming the verified cause.

**Acceptance:** Current-track artwork/palette stays correct; no playback or floating-lyrics regression; repeated work decreases where measured.

## Task 6: Final regression review and performance report

**Files:**
- Create/update: `docs/superpowers/specs/2026-10-11-performance-engineering-design.md` only if results require a factual clarification
- Create: `docs/superpowers/performance-results-2026-10-11.md` or an equivalent report path agreed in the branch
- Run: existing test and build commands; benchmark commands from Task 2.

- [ ] **Step 1: Run full relevant unit tests** with `./gradlew :app:testFossDebugUnitTest`.
- [ ] **Step 2: Run the required build** with `./gradlew :app:assembleFossDebug`.
- [ ] **Step 3: Re-run all supported performance journeys** under the same conditions as baseline.
- [ ] **Step 4: Review the diff** for feature removals, version bumps, signing changes, schema changes, unrelated cleanup, or unsupported performance claims.
- [ ] **Step 5: Write the results report** including wins, neutral results, regressions, test status, environment, and physical-device checks still needed.
- [ ] **Step 6: Commit** as `docs(perf): report 7xTune performance results`.

**Acceptance:** Every claimed improvement has supporting measurements or is explicitly labeled a source-level/qualitative observation; test failures and device-only limitations are reported honestly.

---

## Execution notes

- Start from the latest `main` when beginning implementation and create a dedicated implementation branch; do not implement directly on `main`.
- Work one task at a time and review its diff before starting the next task.
- If profiling shows that a candidate is not a bottleneck, do not force an optimization into the code. Record the finding and move to the next measured candidate.
- Do not merge until the final review and agreed build/test checks pass.
