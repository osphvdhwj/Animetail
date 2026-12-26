# Resume checkpoint

Active item: - [ ] 158. Audit older Unreleased changelog claims for source/test traceability.

Files in flight:
- CHANGELOG.md
- Player HUD component implementations and settings consumers
- Episode/chapter timestamp settings and render consumers
- .agent/backlog.md

Last passing checks:
- Current Unreleased inventory: 72 bullets (48 Added, 4 Fixed, 20 Other); 20 imported-history bullets (19 upstream-attributed and one prior Animetail2 fork PR); 0 exact duplicate strings. Imported entries were moved into a distinct Other section.
- Tracker 19/19; History 29/29; Downloads/Browse 15/15; Player HUD/Network Stream 15/15; Local Media 9 assertions; storyboard 12/12; SAF sharing 6/6. Evidence is in corresponding .agent static-proxy artifacts; prior completed audit items 26, 32, 45, 50, 91, 98, and 165 cover additional claims.
- Fixed History paged source-ID matching, Anime-only retry wording, duplicate Network Stream layout, stale storyboard state/late results/cache concurrency, and mixed/unknown SAF MIME fallback. Added a five-case MIME unit test source; JUnit not run.
- Local Video resume setting remains unwired (item 180); Anime4K manager remains unwired to settings/playback (item 181); storyboard tests (184/185) and SAF runtime test (187) remain open.
- Prior audit artifact covers HEAD 52f57e447e030e2df58a8919cf01d8ea054c7008 and is stale after code commits; re-audit current HEAD before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run.

Exact next command:
- Trace the remaining player HUD component claims (ControlsSurface/ControlsGroup/FilledControlsButton, MpvExSeekbar/SeekbarWithTimers, timers, chapter/decoder controls, speed/brightness/volume/frame-navigation, sleep timer) and the episode/chapter timestamp settings to their actual rendering/interaction code; attach source assertions and close any contradicted claim.
