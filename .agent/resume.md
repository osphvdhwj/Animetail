# Resume checkpoint

Active item: - [ ] 120. Fix notification dismissal for negative hash-based notification IDs. Files: app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt, app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt, app/src/test/java/eu/kanade/tachiyomi/data/notification/NotificationsTest.kt. Verify: replace the `notificationId > -1` sentinel checks with explicit extra-presence checks; cover negative IDs, -1 as a valid stored ID, zero, and an absent extra without changing notification grouping behavior.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt
- app/src/test/java/eu/kanade/tachiyomi/data/notification/NotificationsTest.kt

Last passing checks:
- Hidden Browse extension destination static proxy: 16/16 assertions passed; evidence in .agent/hidden-browse-extension-static-proxy.md.
- Added pure route tests for Anime/Manga hidden-Browse destinations and visible-Browse event preservation; Gradle/JUnit execution unavailable.
- Prior item 117 migration failure policy proxy: 21/21 assertions passed; Gradle/JUnit execution unavailable.
- Prior item 116 overlay provider ancestry proxy: 12/12 assertions passed.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 120; inspect MainActivity.handleIntentAction and every NotificationReceiver notificationId sentinel check, trace notification ID producers and NotificationsTest, then add a pure helper/test for explicit extra presence with negative, -1, zero, and absent cases.
