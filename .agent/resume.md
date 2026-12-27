# Resume checkpoint

Active item: 301. Audit CheckForUpdates and extension update checks launched from first composition. Ensure network calls do not block first frame, cancellation is propagated, failures are isolated, and extension manager initialization does not compete with Anime/Manga cover readiness.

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

Pending CI run ID: 52087916062 (push-triggered build for b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34; still in progress at this checkpoint).

Exact next command:
- Poll GET /repos/osphvdhwj/Animetail/actions/runs/52087916062 until completed; if success, record build-verified in the next checkpoint; if failure, fetch job logs and fix the failing repository code without editing workflow files. Then read backlog item 301 and inspect CheckForUpdates/extension manager launch paths.
