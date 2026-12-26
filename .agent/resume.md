# Resume checkpoint

Active item: - [ ] 141. Verify grouped notification dismissal under activeNotifications races. Files: app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt, app/src/test/java/eu/kanade/tachiyomi/data/notification/NotificationsTest.kt. Original Android instrumentation race test is unavailable here; rewrite as a static-proxy audit of group/tag identity, active-notification snapshots, child/summary cancellation order, and race-safe behavior.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt
- app/src/test/java/eu/kanade/tachiyomi/data/notification/NotificationsTest.kt

Last passing checks:
- Item 140 legacy Airing cleanup static proxy: 14/14 assertions passed; evidence in .agent/legacy-airing-notification-cleanup-static-proxy.md.
- Item 139 PendingIntent callsite static proxy: 22/22 assertions passed; evidence in .agent/pending-intent-callsites-static-proxy.md (partial: code-search index unavailable).
- Item 138 standalone extension navigation static proxy: 12/12 assertions passed; evidence in .agent/standalone-extension-navigation-static-proxy.md.
- Item 135 sorting preference repair static proxy: 11/11 assertions passed; evidence in .agent/sorting-preference-repair-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 141; inspect NotificationReceiver group dismissal, activeNotifications iteration, group tags/IDs, summary repost/cancel logic, and existing NotificationsTest coverage; identify any stale-snapshot cancellation race and make the task a static proxy if Android runtime is unavailable.
