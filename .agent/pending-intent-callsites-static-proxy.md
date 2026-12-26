# PendingIntent callsite identity static proxy

Audited commit: 70341eb8845d4b6397a46232517b894435994dfa

## Callsite inventory

- NotificationReceiver.kt: 25 PendingIntent.getActivity/getBroadcast calls.
  - Six download queue controls and two library-update cancellation controls use distinct actions and carry no extras.
  - Two extension entry points use distinct shortcut actions and carry no extras.
  - Reader/player, grouped Manga/Anime content, mark-read/mark-viewed, chapter/episode downloads, and generic Manga/Anime entries use media-specific stable data URIs with full IDs.
  - Sync/restore cancellation uses notificationId as requestCode.
  - Share-image and backup share use URI-derived requestCode plus the complete URI in Intent.data.
  - Error-log viewer uses ACTION_VIEW with URI and text/plain MIME.
- NotificationHandler.kt: 6 PendingIntent.getActivity calls.
  - Three MainActivity operations use distinct shortcut actions.
  - Image, APK install, and URL viewers include URI data (and MIME where applicable).
- AiringNotificationJob.kt: 1 PendingIntent.getActivity call with a per-Anime data URI.
- Glance widgets: 4 actionStartActivity producers.
  - Anime and Manga update widgets use distinct shortcut actions and the full entry ID as an Intent category.
  - Locked Anime and Manga widgets intentionally share the same explicit MainActivity/no-extra operation; sharing the token is behaviorally equivalent and cannot overwrite per-entry extras.

## Assertions

1. NotificationReceiver callsite count is 25.
2. NotificationHandler callsite count is 6.
3. AiringNotificationJob callsite count is 1.
4. NotificationReceiver PendingIntents all use FLAG_IMMUTABLE.
5. Queue and update cancellation broadcasts use distinct actions and no extras.
6. Extension shortcut intents use distinct actions.
7. Share-image identity includes URI data and URI-derived request code.
8. Backup-share identity includes URI data and URI-derived request code.
9. Error-log viewer includes URI and MIME type.
10. Reader/player intents include full entry and child IDs.
11. Grouped content intents separate Manga and Anime IDs.
12. Mark/read/viewed/download broadcasts use media-specific data identity.
13. Generic Manga and Anime entry intents use separate data identity.
14. Sync and restore cancellation use notification ID request codes.
15. NotificationHandler MainActivity operations use distinct actions.
16. NotificationHandler external viewers use URI data.
17. Airing content intent has a per-Anime data URI.
18. Anime update widget includes full Anime ID category.
19. Manga update widget includes full Manga ID category.
20. Locked Anime/Manga widgets share one no-extra MainActivity operation.
21. Tests cover a real Long.hashCode collision and full-ID Airing tags.
22. GitHub code-search index was unavailable; repository-wide completeness remains a limitation.

Static proxy result: 22/22 assertions passed.

## Limitations

The GitHub code-search endpoint returned no indexed matches for PendingIntent/getActivity/getBroadcast/getService. The inventory is therefore scoped to notification, airing, and widget producers discovered by path inspection; it is not a repository-wide grep. No local shell, Android runtime, emulator, or PendingIntent.equals test was available. Treat this audit as PARTIAL, not a repo-wide proof.
