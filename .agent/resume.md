# Resume checkpoint

Active item: 311. Finish the DiscoverCacheStore synchronous size/read API call-site audit. Keep the API unchanged until all callers are identified; the inspected TrackingScreenModel uses only suspend IO methods.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/data/discover/cache/DiscoverCacheStore.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeFeedScreenModel.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingScreenModel.kt

Last passing checks:
- Home first-composition static proxy 4/4: Home ViewModel database/remote work is IO-dispatched; Cast manager and CastContext are deferred past the first frame; DiscoverCacheStore constructor is now filesystem-free and all four writes create the directory from IO.
- Release Kotlin compilation correction proxy: all reported source-level error sites rechecked; follow-up CI run 52087386919 was cancelled during Gradle setup because a newer push superseded it.
- Latest audit artifact .agent/audit-3db0af08912b7a39743752d7c31c6189665df0d0.md was stale; re-audit of current tree b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34 is committed as .agent/audit-b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34.md (partial, scoped).
- Latest code commit: 5e16991d454f03990ced4896cf8792dd8fc4676c (Home feed Manga history indexing optimization).

Pending CI: run 52088691464 (master commit 17560731928ac610f25c5e8e80b3083b16761e4a) failed during release Kotlin compilation with Metro missing bindings for Application, DiscoverCacheStore, and DiscoverPreferences. The next master push will trigger the follow-up arm64-v8a release build; do not manually dispatch or rerun.

Exact next command:
- Poll the latest push-triggered run for current master. If completed, record its conclusion; on failure fetch job logs and repair source-level failures without modifying workflow files. Then continue item 311 by locating every callsite of DiscoverCacheStore.sizeBytes() and readableSize(); do not change their signatures until all callers are known.
