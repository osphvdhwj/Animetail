# Resume checkpoint

Active item: 307. Audit startup memory/CPU behavior for large libraries: Home feed snapshots, cross-reference hashing, recommendation candidate allocation/shuffle, Anime/Manga cover requests and image loader caches. Add bounded batching or allocation reductions only when they preserve visible results.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt
- app/src/main/java/eu/kanade/tachiyomi/data/updater/AppUpdateChecker.kt
- app/src/main/java/eu/kanade/tachiyomi/data/anime/extension/AnimeExtensionManager.kt
- app/src/main/java/eu/kanade/tachiyomi/data/manga/extension/MangaExtensionManager.kt
- app/src/main/java/eu/kanade/tachiyomi/data/discover/cache/DiscoverCacheStore.kt

Last passing checks:
- Home first-composition static proxy 4/4: Home ViewModel database/remote work is IO-dispatched; Cast manager and CastContext are deferred past the first frame; DiscoverCacheStore constructor is now filesystem-free and all four writes create the directory from IO.
- Release Kotlin compilation correction proxy: all reported source-level error sites rechecked; follow-up CI run 52087386919 was cancelled during Gradle setup because a newer push superseded it.
- Latest audit artifact .agent/audit-3db0af08912b7a39743752d7c31c6189665df0d0.md was stale; re-audit of current tree b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34 is committed as .agent/audit-b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34.md (partial, scoped).
- Latest code commit: b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34.

Latest code-commit CI: run 52087916062 for b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34 was cancelled after subsequent documentation-only pushes. Agent-only commit run 52088071604 is in progress and does not verify code. A new code push is required to obtain a non-superseded build run.

Exact next command:
- Inspect HomeFeedScreenModel snapshot/update allocation bounds, batch hashing, recommendation candidate pool and shuffle; inspect Anime/Manga cover cache request fan-out and image-loader cache bounds. Use exact source limits and cancellation points before proposing any code change.
