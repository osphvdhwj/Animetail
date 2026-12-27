# Resume checkpoint

Active item: 300. Audit HomeRoute/HomeViewModel first composition for synchronous database, preference, extension, or file work on Main. Trace first-frame flows and move only blocking upstream work to IO while keeping Compose state publication on Main.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt and related HomeRoute composables
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeViewModel.kt or current HomeFeedScreenModel callsites
- relevant Home screen ViewModel tests

Last passing checks:
- Current scoped re-audit: HomeFeed/MainActivity/widgets/MPV/external-player 12/12; extension-store insert cancellation 11/11; HomeFeed generation declaration uniqueness 7/7.
- Audit artifact: .agent/audit-3db0af08912b7a39743752d7c31c6189665df0d0.md; audited tree 3db0af08912b7a39743752d7c31c6189665df0d0; audit commit d82e204604a5194fe579efc1632e0182f115ea2e.
- HomeFeed off-main work and latest-generation publication source proxy 15/15; widget dispatcher 6/6 and independent failure isolation 11/11; lazy MainActivity dependency resolution 10/10; extension insert cancellation 11/11.
- Latest code commit 2e8cc29575a7839e6bf30f257cac89f626429e49 adds CancellationException propagation to the Compose app-update check and carries [skip ci]. The most recent non-skipped code run 52080153490 (commit 4152e5f25046d8a800e78858191cb2b1f906c57d) concluded cancelled. No green CI run covers the latest code tree.

Pending CI run ID: none.

Exact next command:
- Locate and fetch HomeRoute/HomeScreen and HomeViewModel or current screen model callsites, plus their database/preferences/extension/file dependencies. Trace every first-composition path and identify only synchronous/blocking upstream work on Main. Preserve initial state, ordering, cancellation, and Compose StateFlow publication context. Fix only demonstrated defects, add focused tests or a static proxy, update CHANGELOG only for user-visible behavior, run available checks, commit the coherent fix, and inspect the triggered CI run.
