# Unreleased changelog coverage static proxy

Reviewed commit range: 00d60cb0c6193a1993427e6964c7c453cf0d41b0..3976310fe6282ec6b2ff2230a540c32567aa56a2 (70 commits, 43 changed non-agent paths plus agent artifacts).

## Changes made

- Moved the initial Unreleased bullet under the existing `### Fixed` category; it was previously an unlabeled bullet before the first category heading.
- Expanded the notification entry to include per-media/item PendingIntent identity and URI-keyed backup-share actions.

## Traceability reviewed

Recent code fixes were checked against the Unreleased descriptions and corresponding regression tests/source evidence:

- Notification ID presence, grouped child/summary dismissal, per-entry PendingIntent identity, full Anime ID Airing tags, and legacy Airing cleanup: `NotificationsTest.kt`, `AiringNotificationJobTest.kt`, and the notification producer source.
- Generic search media resolution and explicit media-type preservation: `DeepLinkScreenTypeTest.kt`.
- Hidden-tab fallback, detail-payload routing, and hidden Browse extension routing: `NavigationTabVisibilityTest.kt`.
- Migration batch cancellation/replay: `MigratorTest.kt`.
- External repository URL normalization: `ExternalRepoMigrationTest.kt`.
- Sorting serialization, atomic writes, repair idempotence, and commit-failure reporting: `MigrateSortingModeMigrationTest.kt`, `RepairSortingModeMigrationTest.kt`.
- Failed extension repository retention and cancellation: `TrustExtensionRepositoryMigrationTest.kt`.

The backup-share producer was inspected directly: the source URI is placed in Intent.data and its hash is used as requestCode. There is no dedicated Android PendingIntent runtime test for this producer; that limitation is tracked in backlog item 154.

## Static assertions

1. Unreleased begins with a category heading rather than an orphan bullet.
2. Hidden-tab destination/search/shortcut behavior is recorded.
3. Grouped notifications and media/backup PendingIntent identity are recorded.
4. Negative notification IDs are recorded.
5. Legacy Airing cleanup and full-ID tags are recorded.
6. Deep-link resolver and explicit media handling are recorded.
7. Hidden Browse shortcut behavior is recorded.
8. Standalone extension Back navigation is recorded.
9. Sorting repair and atomic migration are recorded.
10. External repository normalization and failure recovery are recorded.
11. No exact duplicate Unreleased bullet claims exist.
12. Backup PendingIntent uses source URI as Intent.data and URI-derived requestCode.
13. Media-specific PendingIntent URI identity has a regression test.
14. Notification group identity and race cases have regression tests.
15. Airing full-ID and legacy cleanup have regression tests.
16. Deep-link media resolver has regression tests.
17. Hidden-tab and extension routing have regression tests.
18. Migration replay/cancellation has regression coverage.
19. External repository normalization and retries have regression coverage.
20. Sorting repair and atomic commit failures have regression coverage.

Static proxy result: 20/20 assertions passed. The Unreleased section contains 374 bullets and no exact duplicate bullet strings.

## Limitations

No Gradle/JUnit run was available. This review covers recent commits since the recorded audit baseline and the corresponding top-level Unreleased descriptions, not every historical Unreleased bullet. Repeated category headings in older Unreleased additions remain and are tracked in backlog item 155. Android PendingIntent token equality for backup sharing is not runtime-tested; static source evidence confirms URI data and hash-derived request code only.
