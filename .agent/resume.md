# Resume checkpoint

Active item: - [ ] 157. Audit notification PendingIntent request-code hash collisions for all URI-keyed producers. Files: app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt, NotificationHandler.kt, AiringNotificationJob.kt. Verify: Intent.data retains the complete identity wherever requestCode uses a hash, and tests include colliding URI/ID examples.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationHandler.kt
- app/src/main/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJob.kt
- app/src/test/java/eu/kanade/tachiyomi/data/notification/NotificationsTest.kt

Last passing checks:
- Item 156 Airing permission retry static proxy: 13/13 assertions passed; evidence in .agent/airing-permission-retry-static-proxy.md. Added regression test source; JUnit not run.
- Item 155 changelog heading consolidation: 142 headings consolidated into 7 unique categories; 873 nonblank body lines and 824 bullet lines preserved exactly. Evidence in .agent/changelog-heading-consolidation-static-proxy.md.
- Item 154 backup-share PendingIntent identity static proxy: 9/9 assertions passed; evidence in .agent/backup-share-pending-intent-identity-static-proxy.md.
- Item 153 grouped notification post/dismiss serialization static proxy: 20/20 assertions passed; evidence in .agent/grouped-notification-post-dismiss-serialization-static-proxy.md. Android auto-cancel race tracked in item 162.
- Item 145 MovePlayerPreferencesMigration static proxy: 13/13 assertions passed; evidence in .agent/move-player-preferences-migration-static-proxy.md.
- Item 144 tri-state/enum replay migration static proxy: 20/20 assertions passed; evidence in .agent/tri-state-enum-replay-migrations-static-proxy.md.
- Item 143 preference replay migration static proxy: 17/17 assertions passed; evidence in .agent/preference-replay-migrations-static-proxy.md.
- Latest audit .agent/audit-a87c299d643f1e6665966b04dede09d20b02ab87.md is stale after multiple source/test/changelog commits; re-audit current HEAD before any DONE stop.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 157; enumerate all PendingIntent producers in NotificationReceiver, NotificationHandler, and AiringNotificationJob; check requestCode hash usage against Intent.data identity and collision tests, including non-URI IDs and any missing data fields.
