# Animetail migration report

- Mode: **apply**
- Kotlin files scanned: **1238**
- Files changed: **24**
- Safe clickable migrations: **33**
- Remaining clickable calls (review candidates): **26**
- Raw dp literals (review candidates): **1121**
- Animation API calls (review candidates): **89**

## Changed files
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/components/AiringScheduleView.kt` (3 safe click migration(s))
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/components/DailyALDiscoverComponents.kt` (4 safe click migration(s))
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/components/GlobalAnimeFeaturesSheet.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/cast/CastMiniController.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/sheets/GenericTracksSheet.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/sheets/QualitySheet.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/home/HomeFeedCarousel.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/home/HomeFeedCards.kt` (2 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/browse/manga/MangaSourcesScreen.kt` (3 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/entries/manga/ChapterSettingsDialog.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/track/manga/MangaTrackInfoDialogHome.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/history/components/HistoryMediaCard.kt` (2 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/history/components/YouTubeRecentHistoryRail.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/advanced/ClearAnimeDatabaseScreen.kt` (1 safe click migration(s))
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/advanced/ClearDatabaseScreen.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/upcoming/manga/components/UpcomingItem.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/upcoming/anime/components/UpcomingItem.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/upcoming/components/calendar/CalendarDay.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/migration/config/AnimeMigrationConfigScreenSheet.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/migration/config/AnimeMigrationConfigScreen.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/migration/config/MangaMigrationConfigScreen.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/migration/config/MangaMigrationConfigScreenSheet.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/migration/list/AnimeMigrationListScreenContent.kt` (1 safe click migration(s))
- `app/src/main/java/mihon/feature/migration/list/MangaMigrationListScreenContent.kt` (1 safe click migration(s))

## Review policy

Only a simple `.clickable(onClick = callback)` call is automatically migrated. Calls with custom indication, interaction source, enabled state, role, labels, long-click behavior, or other arguments are left untouched. Raw dp and animation counts are audit signals, not automatic rewrite instructions.
