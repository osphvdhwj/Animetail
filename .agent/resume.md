# Resume checkpoint

Active item: 311. Audit DiscoverCacheStore synchronous size/read APIs and all call sites. Map call chains to Main/IO and move any UI-invoked filesystem traversal to IO with a static call-site proxy.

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
- Latest code commit: 5e16991d454f03990ced4896cf8792dd8fc4676c (Home feed Manga history indexing optimization).

Pending CI run ID: 52088513973 (push-triggered release APK build for code commit 5e16991d454f03990ced4896cf8792dd8fc4676c; NDK setup was in progress at checkpoint time). Prior run 52087916062 was cancelled after documentation-only pushes.

Exact next command:
- Poll run 52088513973 first. If completed, record its conclusion; on failure fetch logs and enter BUILD-FAIL LOOP. Then re-audit current HEAD because audit-b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34.md is stale after code commit 5e16991d454f03990ced4896cf8792dd8fc4676c. After a clean scoped re-audit, inspect DiscoverCacheStore size/read API call sites for item 311.
