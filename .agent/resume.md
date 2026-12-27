# Resume checkpoint

Active item: - [ ] 175. Add a database-level regression test proving Anime and Manga paged History queries find source-ID matches beyond the first page.

Files in flight:
- data/src/main/sqldelight/view/historyView.sq
- data/src/main/sqldelightanime/view/animehistoryView.sq
- data/src/test/java/tachiyomi/data/HistoryQueryRegressionTest.kt
- generated SQLDelight query interfaces and History query tests
- .agent/backlog.md

Last passing checks:
- Item 173: Tracker provider Home feed and catalogue capability tests added for local modifiedAt ordering independent of sync time, positive score filtering, completed/finishedAt filtering, Trakt search-only, unsupported self-hosted adapters, unauthenticated/already-linked add gating, and remote bind-before-local-merge/failure behavior. Static proxy 12/12; .agent/tracker-home-catalogue-static-proxy.md. Gradle/JUnit/Compose/provider integration not run.
- Item 206: corrected History cleanup changelog wording to include permanent purge of expired previously deleted rows and consolidated duplicate Other headings. Static proxy 6/6 verified both Anime/Manga interactors, bounded SQL purge predicates, and one Other heading.
- Existing History item 174: source-ID predicates are present in both Anime/Manga paged SQL queries and execute before LIMIT/OFFSET; .agent/history-changelog-static-proxy.md records 12/12 static assertions. Item 175 must add generated-query/database regression coverage for matches beyond the first 200 rows.
- Earlier items 160–172 and 174 are recorded in .agent/backlog.md with their source-proxy evidence.
- Re-audit gap from audited tree 52f57e447e030e2df58a8919cf01d8ea054c7008 spans 276 commits and 115 changed paths. Current scoped re-audit inspected tracker Home/catalogue behavior/tests, app test dependencies, History cleanup SQL/interactors, and Unreleased changelog correction; all other changed paths remain explicitly uninspected. No Gradle/JUnit/device tests or APK builds were run.
- No local checkout or command runner is available through the GitHub connector; no build/test verification is claimed.

Exact next command:
- Fetch both History paged SQL definitions, the generated query method signatures, HistoryQueryRegressionTest, and existing SQLDelight test driver helpers; add an executable query fixture with more than 200 rows and a source-ID-only match beyond page one for both media types, verifying source filtering happens before LIMIT/OFFSET and unrelated IDs are excluded.
