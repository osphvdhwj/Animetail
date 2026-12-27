Scope audited at code HEAD `de27af4a11e6a83a741babbc1f3b499a7bb93ba8`:
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingScreenModel.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/discover/TrackerHomeFeedTest.kt`
- `CHANGELOG.md`
- `.agent/tracker-home-catalogue-static-proxy.md`, backlog and resume updates.
- Directly involved Tracker interfaces and existing provider capability/state tests were inspected for context.

Method:
- Compared commits from prior audited code HEAD `d6df8225b8ee23b8700774554ca8177cf55f5061` through this HEAD.
- Inspected all 24 prior suspend `runCatching` callsites in TrackingScreenModel, all six suspend API `Result.getOrElse` fallbacks, surrounding coroutine cancellation handling, and the new helper tests.
- Static source proxy: 8/8.

Findings:
1. Tracker feed refresh cancels the prior request on tracker/search changes. Its suspend API wrappers previously used Kotlin `runCatching`, which catches CancellationException. The old behavior could turn a superseded request into an empty result and continue through cache/fallback/state publication. All those callsites now use `runCatchingTrackerCall`, which rethrows cancellation while retaining best-effort ordinary failure handling.
2. Six AniList API Result fallback handlers previously treated a CancellationException stored in Result.failure as a regular error/empty state. They now use `getOrElseRethrowingCancellation`.
3. Tests cover cancellation rethrow from both thrown suspend calls and failed Result values, plus ordinary provider failures remaining recoverable.

Limitations:
- No Gradle/Kotlin compilation or JUnit execution was available. Live provider requests, rapid query switching and stale-state behavior were not runtime-tested. No CI workflow or APK build was triggered.
- This is a scoped source audit, not a claim that the entire app compiles or that all provider adapters are runtime-verified.
