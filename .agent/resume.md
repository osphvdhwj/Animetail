# Resume checkpoint

Active item: - [ ] 158. Audit older Unreleased changelog claims for source/test traceability.

Files in flight:
- CHANGELOG.md
- Player storyboard metadata/tiles, seek preview cache, cancellation paths, and tests
- Remaining current-project Unreleased claims and imported-history boundaries
- .agent/backlog.md

Last passing checks:
- Unreleased structural inventory: 68 bullets including nested bullets; 19 upstream-attributed; 0 exact duplicate bullet strings.
- Tracker source proxy: 19/19; .agent/tracker-changelog-static-proxy.md.
- History source/UI proxy: 29/29; .agent/history-changelog-static-proxy.md. Fixed Anime/Manga paged source-ID search.
- Downloads/Browse source proxy: 15/15; .agent/download-browse-changelog-static-proxy.md. Scoped retry execution to Anime-only.
- Player HUD/Network Stream source proxy: 15/15; .agent/network-stream-static-proxy.md. Fixed duplicate nested NetworkStreamScreen Scaffold/form; preserved local-file picker and saved SMB/FTP/WebDAV connection browser.
- Local Media/Anime4K source evidence: .agent/local-media-shader-static-proxy.md. Verified selection Play/Info/Share/Blacklist and player request-envelope flow; identified Local Video resume preference with no writer in inspected player callsites; Anime4K manager/catalog/assets have no player settings or runtime callsites. CHANGELOG now explicitly scopes Anime4K as internal foundation.
- Backlog items 180 (Local Video resume wiring) and 181 (Anime4K playback integration boundary) added. Existing item 169 covers shader catalog/asset tests.
- Prior audit artifact covers HEAD 52f57e447e030e2df58a8919cf01d8ea054c7008 and is stale after code commits; re-audit current HEAD before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run.

Exact next command:
- Trace the Provider storyboard seek-preview Unreleased claim through source metadata parsing, tile prefetch/cancellation, seek-to-tile selection/cropping, bitmap cache behavior, and tests; verify each claimed behavior and record any source contradiction or untested path.
