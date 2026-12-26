# Resume checkpoint

Active item: - [ ] 160. Audit remaining preference migrations for nested PreferenceStore writes inside SharedPreferences.Editor blocks and non-atomic key conversion.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/*.kt
- Migration tests
- .agent/backlog.md

Last passing checks:
- Item 158 completed: 74 Unreleased bullets (48 Added, 6 Fixed, 20 Other), 20 imported-history entries (19 upstream-attributed plus one prior Animetail2 fork PR), 0 duplicate bullets. Imported history is separated under Other. Current-project claims traced through source proxies and prior scoped audits; evidence in .agent/*-static-proxy.md.
- Corrected History source-ID pagination, Anime-only retry wording, duplicate Network Stream layout, stale storyboard state/cache concurrency, SAF MIME fallback, decoder quick-cycle wiring, and Manga chapter timestamp visibility.
- Added unit test sources for SAF MIME fallback and decoder cycling; JUnit not run. Other runtime/test gaps remain in backlog items 168-191.
- Prior audit artifact covers HEAD 52f57e447e030e2df58a8919cf01d8ea054c7008 and is stale after code commits; re-audit current HEAD before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run.

Exact next command:
- Inspect all migration files under app/src/main/java/mihon/core/migration/migrations for PreferenceStore writes nested inside SharedPreferences.Editor blocks and key conversions split across separate editors; trace each to its migration tests, fix only non-atomic conversions, and add replay/preservation tests.
