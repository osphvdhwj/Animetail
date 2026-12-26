# Resume checkpoint

Active item: - [ ] 158. Audit older Unreleased changelog claims for source/test traceability.

Files in flight:
- CHANGELOG.md
- app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoScreen.kt
- Local media query, metadata, playlist, resume, and file-operation policies
- Anime4K/shader assets, renderer integration, and tests
- .agent/backlog.md

Last passing checks:
- Unreleased structural inventory: 68 bullets including nested bullets; 19 upstream-attributed; 0 exact duplicate bullet strings.
- Tracker source proxy: 19/19 assertions passed; .agent/tracker-changelog-static-proxy.md.
- History source/UI proxy: 29/29 assertions passed; .agent/history-changelog-static-proxy.md. Fixed source-ID omissions in both paged History SQL queries; commits d3faeec and 2515b44; CHANGELOG commit 5c4406e.
- Downloads/Browse source proxy: 15/15 assertions passed; .agent/download-browse-changelog-static-proxy.md. Scoped retry claim to Anime-only; CHANGELOG correction commit 1e350c3.
- Player HUD/Network Stream source proxy: 15/15 assertions passed; .agent/network-stream-static-proxy.md. Confirmed preference persistence and control wiring; consolidated duplicate nested NetworkStreamScreen Scaffold/form into one while retaining local file picker and saved SMB/FTP/WebDAV browser. Code commit 7caf55d8; CHANGELOG commit 2630c9a8.
- Item 177 completed. Item 178 tracks unavailable Compose/runtime verification. Items 168, 170, 171, 173, 175, 178 remain open.
- Prior audit artifact covers HEAD 52f57e447e030e2df58a8919cf01d8ea054c7008 and is stale after code commits; re-audit current HEAD before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run.

Exact next command:
- Trace the current-project Local Media and Anime4K/shader Unreleased claims against the actual UI, persistence, query, operation, asset, and renderer source paths; verify that claimed actions are wired to real implementations and distinguish bundled assets from a functioning playback renderer.
