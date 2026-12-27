# Episode/chapter timestamp visibility static proxy

## Inspected source
- `app/src/main/java/eu/kanade/presentation/entries/anime/AnimeScreen.kt`
- `app/src/main/java/eu/kanade/presentation/entries/anime/components/AnimeEpisodeListItem.kt`
- `app/src/main/java/eu/kanade/presentation/entries/manga/MangaScreen.kt`
- `app/src/main/java/eu/kanade/presentation/entries/manga/components/MangaChapterListItem.kt`
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt`
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsAppearanceScreen.kt`

## Verified assertions
1. Anime and Manga timestamp preferences default to visible.
2. Both preferences are exposed as Appearance screen switches.
3. AnimeScreen collects showEpisodeTimestamps in both list/grid item paths.
4. AnimeScreen passes null for episode date when the preference is disabled.
5. MangaScreen collects showChapterTimestamps and passes null for chapter date when disabled.
6. AnimeEpisodeListItem displays date only when non-null; watch progress and scanlator are rendered independently.
7. MangaChapterListItem displays date only when non-null; read progress and scanlator are rendered independently.
8. Both screen callsites continue to pass progress and scanlator values independently of timestamp visibility.

Static proxy result: 8/8 assertions passed.

## Finding and correction
Anime timestamp visibility was already wired. MangaScreen previously always passed relativeDateTimeText and never observed showChapterTimestamps, so the Manga setting was inert. MangaScreen now observes the persisted preference and passes null when disabled, preserving read progress and scanlator metadata. CHANGELOG.md's feature claim now matches both Anime and Manga paths.

## Limitations
No Compose UI/JUnit/Gradle/device test was run. Static source assertions only; item 219 tracks runtime screenshot/Compose verification.


## Current session re-audit (2026-12-27)

8/8 source assertions passed again: default-visible preferences, Appearance switches, Anime list/grid collection and null date propagation, Manga null date propagation, and independent progress/scanlator rendering in both item components. No code change was required.

Compose screenshots and device rendering remain unverified; runtime item 260.
