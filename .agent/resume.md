# Resume checkpoint

Active item: - [ ] 138. Add navigation integration coverage for the standalone Anime/Manga extensions destination. Files: app/src/main/java/eu/kanade/tachiyomi/ui/browse/ExtensionsListScreen.kt, app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt, app/src/test/java/eu/kanade/tachiyomi/ui/home/ (new navigation tests). Verify: with Browse hidden, both extension event types open the correct media list, search/filter state remains functional, back returns to the previous top-level tab, and visible Browse continues using its existing pager/event path.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/browse/ExtensionsListScreen.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreenModel.kt
- app/src/test/java/eu/kanade/tachiyomi/ui/home/ (new tests)

Last passing checks:
- Item 135 sorting preference repair static proxy: 11/11 assertions passed; evidence in .agent/sorting-preference-repair-static-proxy.md.
- Item 129 external repository migration static proxy: 9/9 assertions passed; evidence in .agent/external-repo-migration-static-proxy.md.
- Item 128 Trust extension repository static proxy: 10/10 assertions passed; evidence in .agent/trust-extension-repo-static-proxy.md.
- Item 127 migration process-death replay static proxy: 10/10 assertions passed; classification in .agent/migration-replay-audit.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 138; inspect HomeScreen event handling, ExtensionsListScreen route destination, navigation back-stack APIs, Browse visibility conditions, and existing HomeScreen tests; trace Anime and Manga event dispatch through to the standalone screen before adding integration coverage.
