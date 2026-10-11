# 7xTune Performance Engineering Specification v1.0

- **Status:** Approved by project owner; awaiting written-spec review
- **Date:** 2026-10-11
- **Repository:** `RahulExe69/7xTune`
- **Scope:** Android responsiveness, frame smoothness, startup, and regression prevention
- **Implementation status:** No production-code changes are authorized by this specification alone

## 1. Purpose

Improve perceived and measured performance across 7xTune without removing features, degrading playback behavior, or replacing the app's architecture without evidence. The work must identify measurable bottlenecks, make small isolated fixes, and establish repeatable checks that reduce the chance of regressions.

## 2. User-visible outcomes

The intended outcomes are:
- Top-level navigation feels responsive when moving between Home, Pulse, Library, Listen Together, and Settings.
- The mini-player and now-playing UI reflect playback state promptly without avoidable UI-thread work.
- Scrolling, artwork loading, and Pulse interactions remain smooth under realistic use.
- Startup and screen entry avoid redundant work where measurements demonstrate it is material.
- Existing playback, queue, recommendations, lyrics, floating lyrics, Listen Together, library, themes, and other current features continue to work.

No fixed percentage improvement is promised before a baseline exists. Results must be reported with the device, build variant, test conditions, and measurement method.

## 3. Non-goals and guardrails

- Do not remove features, artwork, or useful animations simply to improve a benchmark.
- Do not perform a broad rewrite or change navigation architecture without measured justification.
- Do not change playback-state collection or lifecycle behavior without checking update correctness and background playback.
- Do not introduce dependencies or a large benchmark framework until compatibility with the existing Android Gradle setup and CI is confirmed.
- Do not conflate network/service latency with rendering or main-thread jank.
- Do not claim device-level results from source inspection or CI compilation alone.
- Keep changes isolated and reviewable. Avoid unrelated cleanup.
- Existing signing configuration, release identity, package name, and release process must remain untouched unless separately approved.

## 4. Investigation and measurement

### 4.1 Baseline journeys

Establish a repeatable baseline for the following journeys, using the same device and conditions for before/after comparisons where possible:

1. Cold app startup to first usable screen.
2. Repeated navigation among Home, Pulse, Library, Listen Together, and Settings.
3. Mini-player updates during track changes, play/pause, seeking, and queue transitions.
4. Scrolling in long lists and loading artwork.
5. Entering Pulse, swiping through recommendations, and returning to another tab.
6. Lyrics and floating-lyrics updates while playback continues.
7. Background playback followed by returning to the app.

Record frame timing/jank and relevant traces when tooling permits. For operations involving network data, separately record loading/network behavior so it is not misclassified as UI performance.

### 4.2 Tooling decision

First inspect the current Gradle, Android SDK, test, and CI configuration. Prefer existing compatible tools. If practical, add Android Macrobenchmark and/or Baseline Profile infrastructure in a separate, reviewable task. If the environment cannot run instrumentation or a physical device is unavailable, document that limitation and provide reproducible commands for local/device execution rather than inventing results.

### 4.3 Source-level candidates

These are hypotheses to test, not confirmed root causes:
- Destination entry work and unnecessary recomposition/state observation during tab switching.
- Playback state collectors and their lifecycle behavior.
- Repeated artwork decoding, palette extraction, and cache misses.
- Pulse animation work while paused or not meaningfully visible.
- Bursts of concurrent recommendation requests and artwork loading during screen entry.
- Expensive startup initialization and frequently executed code paths.

A candidate should only be changed when a trace, benchmark, reproducible observation, or clear correctness issue justifies it.

## 5. Optimization strategy

### Phase A — Establish baseline
- Inspect the current source and CI configuration.
- Select a minimal compatible benchmark/profiling approach.
- Define reproducible journeys and capture baseline results where execution access permits.
- Record environmental limitations and any unavailable device-only measurements.

### Phase B — Target measured bottlenecks
- Prioritize the largest repeatable user-visible issue.
- Change one logical cause at a time.
- Prefer local improvements to unnecessary work, lifecycle correctness, caching, and state/recomposition boundaries.
- Retain all user-facing behavior and verify each affected feature.
- Compare against the baseline after each meaningful change.

### Phase C — Regression protection
- Add automated checks that are stable and useful in the available CI environment.
- Use Macrobenchmark and/or Baseline Profiles only when their setup and measured benefit justify the maintenance cost.
- Document device-only manual checks that cannot reliably run in CI.
- Keep benchmark outputs and claims reproducible.

## 6. Acceptance criteria

A work unit is ready for review only when:
- The suspected cause and evidence are documented.
- A focused test, benchmark, or reproducible verification is defined before implementation where feasible.
- Relevant tests pass, and the applicable project build checks are run.
- Before/after measurements are reported when the environment supports them.
- No known regression is introduced in playback, queue handling, recommendations, Pulse, lyrics/floating lyrics, Listen Together, navigation, library, or background playback.
- Limitations are explicit; unmeasured improvements are not represented as proven.

The overall effort is complete when the prioritized bottlenecks have been addressed or explicitly deferred with reasons, regression checks exist for the most valuable repeatable journeys, and a concise results report records what improved, what did not, and what still requires real-device validation.

## 7. Risks and mitigations

- **Measurement noise:** repeat runs, keep device/build conditions consistent, and report variance when available.
- **Network variability:** separate remote loading latency from UI rendering time.
- **Lifecycle regressions:** test tab changes, app backgrounding/foregrounding, and continuous playback.
- **Over-optimization:** require evidence and focus on user-visible hotspots rather than speculative micro-optimizations.
- **Toolchain/CI incompatibility:** validate current Gradle and SDK support before adding benchmark modules or plugins.
- **Device-only behavior:** clearly label anything not validated on a physical Android device.

## 8. Delivery and review process

Follow the project owner's Plan → Work → Review → Next Work → Review workflow. After this written specification is reviewed, prepare a separate detailed implementation plan. Do not start production-code implementation until the plan is reviewed and an execution approach is selected. Implement in small, independently verifiable units; review each unit before proceeding; run final regression checks before proposing a merge.

## 9. Initial findings and evidence limits

The initial source audit found candidate areas in navigation/destination activation, mini-player state and artwork processing, and Pulse animation/recommendation loading. MainActivity already disables top-level enter/exit navigation animations, so removing those animations again is not an evidence-based fix. No dedicated Macrobenchmark/Baseline Profile module or navigation performance benchmark infrastructure was found in the inspected repository tree.

These findings are source-level observations only. No running app was profiled on the owner's physical phone as part of the initial audit; exact root causes and improvements remain to be measured.
