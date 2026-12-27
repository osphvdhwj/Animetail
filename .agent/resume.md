# Resume checkpoint

Active item: - [ ] 180. Wire Local Video resume-position persistence into the actual player progress lifecycle.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerObserver.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoScreen.kt
- LocalVideoResumePolicy and related persistence/preferences
- .agent/backlog.md

Last passing checks:
- Item 173: Tracker provider Home feed/catalogue regression source coverage; static proxy 12/12 at .agent/tracker-home-catalogue-static-proxy.md. JUnit/Compose/provider integration not run.
- Item 175: in-memory JdbcSqliteDriver source-ID pagination tests for Manga/Anime 205-row fixtures and 200-row first-page queries; static proxy 11/11 at .agent/history-source-id-pagination-static-proxy.md. Gradle/JUnit not run.
- Item 178: NetworkStreamScreen/NetworkConnections source audit, single Scaffold/form, picker, headers/subtitles, saved SMB/FTP/WebDAV browser/playback, and encryption; static proxy 18/18 at .agent/network-stream-static-proxy.md.
- Item 210: removed unnecessary broad storage permission prompt before SAF OpenDocument and stacked the saved connection browser full-width below Reset; CHANGELOG updated; same 18/18 static proxy. Compose/device verification tracked as item 209.
- Item 206: corrected History cleanup retention wording and duplicate Other heading; static proxy 6/6.
- SQLDelight SQLite dependency and History test-source commits occurred after .agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd; that audit is stale for current HEAD. Re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch LocalVideoResumePolicy, LocalVideoScreen, PlayerActivity, PlayerViewModel, PlayerObserver, and PlayerPreferences; trace local-file identity through stream request creation, MPV load/progress events, pause/stop/dispose, and resume screen reads; identify the safest persistence lifecycle and missing tests before editing.
