# PendingIntent hash-collision static proxy

## Producer inventory

Inspected all PendingIntent creation sites in:
- NotificationReceiver.kt: 25 calls
- NotificationHandler.kt: 6 calls
- AiringNotificationJob.kt: 1 call

Total: 32 producers.

### NotificationReceiver (25)

1. resumeDownloadsPendingBroadcast — fixed request code 0; unique ACTION_RESUME_DOWNLOADS.
2. pauseDownloadsPendingBroadcast — fixed request code 0; unique ACTION_PAUSE_DOWNLOADS.
3. clearDownloadsPendingBroadcast — fixed request code 0; unique ACTION_CLEAR_DOWNLOADS.
4. resumeAnimeDownloadsPendingBroadcast — fixed request code 0; unique ACTION_RESUME_ANIME_DOWNLOADS.
5. pauseAnimeDownloadsPendingBroadcast — fixed request code 0; unique ACTION_PAUSE_ANIME_DOWNLOADS.
6. clearAnimeDownloadsPendingBroadcast — fixed request code 0; unique ACTION_CLEAR_ANIME_DOWNLOADS.
7. shareImagePendingBroadcast — URI hash request code; Intent.data is the complete URI.
8. openChapterPendingActivity (reader) — Manga ID hash request code; data includes media kind, full Manga ID, and chapter ID.
9. openEpisodePendingActivity (player) — Anime ID hash request code; data includes media kind, full Anime ID, and episode ID.
10. openChapterPendingActivity (update info) — Manga ID hash request code; data includes media kind and full Manga ID.
11. openEpisodePendingActivity (update info) — Anime ID hash request code; data includes media kind and full Anime ID.
12. markAsReadPendingBroadcast — Manga ID hash request code; data includes media kind and full Manga ID.
13. markAsViewedPendingBroadcast — Anime ID hash request code; data includes media kind and full Anime ID.
14. downloadChaptersPendingBroadcast — Manga ID hash request code; data includes media kind and full Manga ID.
15. openEntryPendingActivity — Manga ID hash request code; data includes media kind and full Manga ID.
16. openAnimeEntryPendingActivity — Anime ID hash request code; data includes media kind and full Anime ID.
17. cancelLibraryUpdatePendingBroadcast — fixed request code 0; unique ACTION_CANCEL_LIBRARY_UPDATE.
18. cancelAnimelibUpdatePendingBroadcast — fixed request code 0; unique ACTION_CANCEL_ANIME_LIBRARY_UPDATE.
19. cancelSyncPendingBroadcast — exact Int notification ID as request code (not a hash).
20. openExtensionsPendingActivity — fixed request code 0; unique SHORTCUT_EXTENSIONS action.
21. openAnimeExtensionsPendingActivity — fixed request code 0; unique SHORTCUT_ANIMEEXTENSIONS action.
22. shareBackupPendingActivity — URI hash request code; Intent.data contains the complete original URI.
23. openErrorLogPendingActivity — fixed request code 0; setDataAndType contains the complete URI and text MIME type.
24. cancelRestorePendingBroadcast — exact Int notification ID as request code (not a hash).
25. downloadEpisodesPendingBroadcast — Anime ID hash request code; data includes media kind and full Anime ID.

### NotificationHandler (6)

1. openDownloadManagerPendingActivity — fixed request code 0; unique SHORTCUT_DOWNLOADS action.
2. openAnimeStoragePendingActivity — fixed request code 0; unique SHORTCUT_ANIME_STORAGE action.
3. openAnimeDownloadManagerPendingActivity — fixed request code 0; unique SHORTCUT_ANIME_DOWNLOADS action.
4. openImagePendingActivity — fixed request code 0; setDataAndType includes the complete URI and image MIME type.
5. installApkPendingActivity — fixed request code 0; setDataAndType includes the complete URI and APK MIME type.
6. openUrl — fixed request code 0; Intent constructor includes the complete URL as data.

### AiringNotificationJob (1)

1. notifyAiring — Anime ID hash request code; Intent.data is notificationPendingIntentData("anime-airing", anime.id), which includes the complete Long ID.

## Collision tests

- Existing notification identity test proves `1L` and `4_294_967_296L` have equal Java hash codes while media-entry data URIs differ.
- Existing backup-share test proves the distinct Aa/BB URI strings have equal Java hash codes while complete data strings differ.
- Added an Airing-specific test proving colliding Anime ID hashes still produce distinct `anime-airing` data URIs.

## Static assertions

1. All 32 PendingIntent creation sites were enumerated.
2. All URI-hash request-code producers carry full URI data.
3. All Long-ID hash request-code producers carry full ID in data.
4. Reader/player producers also include the chapter/episode item ID.
5. Media-specific kinds distinguish Manga and Anime intents.
6. shareImagePendingBroadcast uses the original URI directly as data.
7. shareBackupPendingActivity uses the full URI helper as data.
8. openErrorLogPendingActivity uses setDataAndType.
9. NotificationHandler image, APK, and URL intents retain full URI data.
10. Fixed-code download queue actions are unique.
11. Fixed-code library cancel actions are unique.
12. Fixed-code extension navigation actions are unique.
13. Sync and restore cancellation use exact Int request codes, not hash codes.
14. Airing uses the shared full-ID data URI helper.
15. Long hash collision regression is present.
16. Backup URI hash collision regression is present.
17. Airing-specific Long hash collision regression is present.
18. No CI/workflow files or APK build paths were touched.
19. No producer uses FLAG_MUTABLE.

Static proxy result: 19/19 assertions passed. The post-commit parser found 13 hash-based request-code producers among the 32 total creation sites; every one retains full identity in Intent.data.

## Limitations

JUnit and Android PendingIntent token equality were not executed because no local Gradle runner or Android runtime/emulator was available. Intent.filterEquals identity is verified from source fields and pure URI-string regression helpers, not by instantiating framework PendingIntents.
