# Episode/chapter timestamp visibility static proxy

## Inspected source
- `app/src/main/java/eu/kanade/presentation/entries/anime/AnimeScreen.kt`
- `app/src/main/java/eu/kanade/presentation/entries/manga/MangaScreen.kt`
- `app/src/main/java/eu/kanade/presentation/entries/manga/components/MangaChapterListItem.kt`
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt`
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsAppearanceScreen.kt`

## Verified assertions
1. AnimeScreen collects showEpisodeTimestamps.
2. AnimeScreen passes null for episode date when the preference is disabled.
3. MangaScreen collects showChapterTimestamps.
4. MangaScreen passes null for chapter date when the preference is disabled.
5. MangaChapterListItem accepts nullable date and omits timestamp text when null.
6. Both preferences default to visible and are exposed as settings toggles.

Static proxy result: 6/6 assertions passed.

## Finding and correction
Anime timestamp visibility was already wired. MangaScreen always passed relativeDateTimeText and never observed showChapterTimestamps, so the Manga setting was inert. MangaScreen now observes the persisted preference and passes null when disabled, preserving read progress and scanlator metadata. CHANGELOG.md's existing feature claim now matches both Anime and Manga paths.

## Limitations
No Compose UI/JUnit/Gradle/device test was run. Static source assertions only.
