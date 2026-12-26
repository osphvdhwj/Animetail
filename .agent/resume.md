# Resume checkpoint

Active item: - [ ] 124. Audit PendingIntent identity and stale-extra collisions across notification, widget, and shortcut producers. Files: app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt, app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationHandler.kt, app/src/main/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJob.kt, presentation-widget/src/main/java/tachiyomi/presentation/widget/entries/anime/AnimeUpdatesGridGlanceReceiver.kt, presentation-widget/src/main/java/tachiyomi/presentation/widget/entries/manga/MangaUpdatesGridGlanceReceiver.kt, app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt. Verify: compare request codes, action/data/component identity, update/cancel flags, and extras for two different Anime/Manga entries; add tests for stale IDs not opening the wrong item.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationHandler.kt
- app/src/main/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJob.kt
- presentation-widget/src/main/java/tachiyomi/presentation/widget/entries/anime/AnimeUpdatesGridGlanceReceiver.kt
- presentation-widget/src/main/java/tachiyomi/presentation/widget/entries/manga/MangaUpdatesGridGlanceReceiver.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt

Last passing checks:
- Item 123 launcher shortcut ID static proxy: 11/11 assertions passed; evidence in .agent/shortcut-id-compat-static-proxy.md.
- Item 122 deep-link intent routing static proxy: 13/13 assertions passed; evidence in .agent/deeplink-intent-routing-static-proxy.md.
- Item 121 grouped notification dismissal static proxy: 17/17 assertions passed; evidence in .agent/grouped-notification-dismissal-static-proxy.md.
- Item 120 notification ID extra-presence static proxy: 10/10 assertions passed; evidence in .agent/notification-id-extra-static-proxy.md.
- Item 118/119 hidden Browse extension destination static proxy: 16/16 assertions passed; evidence in .agent/hidden-browse-extension-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 124; trace every PendingIntent.getActivity/getBroadcast/getService producer and receiver consumer in the listed files plus Anime/Manga widget click paths; compare requestCode, component, action, data, flags, and extra sets for two different Anime/Manga IDs and identify any same-identity stale-extra overwrite before changing code.
