# Resume checkpoint

Active item: - [ ] 158. Audit older Unreleased changelog claims for source/test traceability.

Files in flight:
- CHANGELOG.md
- Anime/Manga episode/chapter row rendering consumers for timestamp visibility
- Remaining current-project Unreleased claim mapping
- .agent/backlog.md

Last passing checks:
- Unreleased inventory: 73 bullets (48 Added, 5 Fixed, 20 Other); 20 imported-history entries (19 upstream-attributed, one prior Animetail2 fork PR); 0 exact duplicates. Imported entries are grouped under Other.
- Tracker 19/19; History 29/29; Downloads/Browse 15/15; Player HUD/Network Stream 15/15; Local Media 9 assertions; storyboard 12/12; SAF sharing 6/6; decoder quick-cycle 8/8. Static proxy evidence in .agent/*-static-proxy.md artifacts and prior completed items 26, 32, 45, 50, 91, 98, 165.
- Fixed History source-ID pagination, Anime-only retry wording, duplicate Network Stream layout, stale storyboard state/cache race, mixed/unknown SAF MIME fallback, and missing decoder badge/quick-cycle wiring. Added DecoderCycleTest and LocalMediaBrowserSharingResolveMimeTypeTest source; JUnit not run.
- Local Video resume writer remains open (180); Anime4K runtime integration remains open (181); storyboard tests 184/185, SAF runtime test 187, and decoder JUnit/device verification 189 remain open.
- Prior audit artifact covers HEAD 52f57e447e030e2df58a8919cf01d8ea054c7008 and is stale after code commits; re-audit current HEAD before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run.

Exact next command:
- Verify the Unreleased claim about episode/chapter timestamp visibility: locate Anime episode and Manga chapter row components, trace showEpisodeTimestamps/showChapterTimestamps from UiPreferences into row rendering, confirm hiding only suppresses bad extension-provided timestamps, and inspect tests.
