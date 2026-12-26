# Resume checkpoint

Active item: - [ ] 140. Clean up legacy untagged Airing notifications after the full-ID tag migration. Files: app/src/main/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJob.kt, app/src/main/java/eu/kanade/tachiyomi/data/notification/Notifications.kt, app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt, app/src/test/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJobTest.kt. Verify: identify legacy untagged Airing notification signatures using channel/tag/old ID range; cancel only those alerts, never unrelated notifications sharing numeric IDs; ensure newly tagged notifications survive and cleanup is repeat-safe.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJob.kt
- app/src/main/java/eu/kanade/tachiyomi/data/notification/Notifications.kt
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt
- app/src/test/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJobTest.kt

Last passing checks:
- Item 139 PendingIntent callsite static proxy: 22/22 assertions passed; evidence in .agent/pending-intent-callsites-static-proxy.md (partial: GitHub code-search index unavailable).
- Item 138 standalone extension navigation static proxy: 12/12 assertions passed; evidence in .agent/standalone-extension-navigation-static-proxy.md.
- Item 135 sorting preference repair static proxy: 11/11 assertions passed; evidence in .agent/sorting-preference-repair-static-proxy.md.
- Item 129 external repository migration static proxy: 9/9 assertions passed; evidence in .agent/external-repo-migration-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 140; inspect AiringNotificationJob channel ID, legacy modulo ID formula, NotificationManagerCompat activeNotifications/tag semantics, and all producers using the Airing channel; determine a discriminator that cannot cancel unrelated notifications before implementing cleanup.
