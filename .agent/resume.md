# Resume checkpoint

Active item: 49 — Run AppStartupTasksTest and verify startup failure isolation.
Files in flight: app/src/main/java/eu/kanade/tachiyomi/App.kt, AppStartupTasks.kt, AnimeWidgetManager.kt, MangaWidgetManager.kt, and app/src/test/java/eu/kanade/tachiyomi/AppStartupTasksTest.kt; no source edits in flight.
Last passing check: item 48 static proxy passed: SyncDataJob rethrows CancellationException and finally clears syncing before best-effort notification cancellation; SyncManager and both sync adapters preserve cancellation. No WorkManager cancellation test exists; Gradle execution unavailable through GitHub connector.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate App startup task wiring, widget managers, and startup tests; inspect per-task failure isolation and ordering.
