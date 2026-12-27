package mihon.core.migration.migrations

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.domain.library.service.LibraryPreferences

@Inject
@ContributesIntoSet(AppScope::class)
class MigrateSortingModeMigration(
    private val context: Context,
    private val libraryPreferences: LibraryPreferences,
) : Migration {
    override val version = 64f

    // Switch to sort per category.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val values = prefs.all
        val mangaKey = libraryPreferences.mangaSortingMode.key()
        val animeKey = libraryPreferences.animeSortingMode.key()
        val legacyDirection = values[LEGACY_SORTING_DIRECTION_KEY]

        val mangaSortingMode = migratedMangaSortingMode(values[mangaKey], legacyDirection)
        val animeSortingMode = migratedAnimeSortingMode(values[animeKey], legacyDirection)

        check(
            commitSortingModeMigration(
                preferences = prefs,
                mangaKey = mangaKey,
                mangaSortingMode = mangaSortingMode,
                animeKey = animeKey,
                animeSortingMode = animeSortingMode,
            ),
        ) {
            "Failed to commit sorting mode migration"
        }

        return true
    }
}

internal const val LEGACY_SORTING_DIRECTION_KEY = "library_sorting_ascending"

internal fun migratedMangaSortingMode(value: Any?, legacyDirection: Any?): String {
    val type = when (value) {
        is Int -> when (value) {
            0 -> "ALPHABETICAL"
            1 -> "LAST_READ"
            2 -> "LAST_MANGA_UPDATE"
            3 -> "UNREAD_COUNT"
            4 -> "TOTAL_CHAPTERS"
            6 -> "LATEST_CHAPTER"
            8 -> "CHAPTER_FETCH_DATE"
            7 -> "DATE_ADDED"
            else -> "ALPHABETICAL"
        }

        is String -> when (value.substringBefore(',')) {
            "ALPHABETICAL" -> "ALPHABETICAL"
            "LAST_READ" -> "LAST_READ"
            "LAST_CHECKED", "LAST_MANGA_UPDATE" -> "LAST_MANGA_UPDATE"
            "UNREAD", "UNREAD_COUNT" -> "UNREAD_COUNT"
            "TOTAL_CHAPTERS" -> "TOTAL_CHAPTERS"
            "LATEST_CHAPTER" -> "LATEST_CHAPTER"
            "DATE_FETCHED", "CHAPTER_FETCH_DATE" -> "CHAPTER_FETCH_DATE"
            "DATE_ADDED" -> "DATE_ADDED"
            "TRACKER_MEAN" -> "TRACKER_MEAN"
            "RANDOM" -> "RANDOM"
            else -> "ALPHABETICAL"
        }

        else -> "ALPHABETICAL"
    }
    return "$type,${migratedSortingDirection(value, legacyDirection)}"
}

internal fun migratedAnimeSortingMode(value: Any?, legacyDirection: Any?): String {
    val type = when (value) {
        is Int -> when (value) {
            0 -> "ALPHABETICAL"
            1 -> "LAST_SEEN"
            2 -> "LAST_ANIME_UPDATE"
            3 -> "UNSEEN_COUNT"
            4 -> "TOTAL_EPISODES"
            6 -> "LATEST_EPISODE"
            8 -> "EPISODE_FETCH_DATE"
            7 -> "DATE_ADDED"
            else -> "ALPHABETICAL"
        }

        is String -> when (value.substringBefore(',')) {
            "ALPHABETICAL" -> "ALPHABETICAL"
            "LAST_SEEN" -> "LAST_SEEN"
            "LAST_CHECKED", "LAST_MANGA_UPDATE", "LAST_ANIME_UPDATE" -> "LAST_ANIME_UPDATE"
            "UNSEEN", "UNREAD", "UNREAD_COUNT", "UNSEEN_COUNT" -> "UNSEEN_COUNT"
            "TOTAL_EPISODES" -> "TOTAL_EPISODES"
            "LATEST_EPISODE" -> "LATEST_EPISODE"
            "DATE_FETCHED", "CHAPTER_FETCH_DATE", "EPISODE_FETCH_DATE" -> "EPISODE_FETCH_DATE"
            "DATE_ADDED" -> "DATE_ADDED"
            "TRACKER_MEAN" -> "TRACKER_MEAN"
            "AIRING_TIME" -> "AIRING_TIME"
            "RANDOM" -> "RANDOM"
            else -> "ALPHABETICAL"
        }

        else -> "ALPHABETICAL"
    }
    return "$type,${migratedSortingDirection(value, legacyDirection)}"
}

private fun migratedSortingDirection(value: Any?, legacyDirection: Any?): String {
    val serializedDirection = (value as? String)?.substringAfter(',', missingDelimiterValue = "")
    return when {
        serializedDirection == "ASCENDING" || serializedDirection == "DESCENDING" -> serializedDirection
        legacyDirection == false || legacyDirection == "DESCENDING" -> "DESCENDING"
        else -> "ASCENDING"
    }
}

internal fun commitSortingModeMigration(
    preferences: SharedPreferences,
    mangaKey: String,
    mangaSortingMode: String,
    animeKey: String,
    animeSortingMode: String,
): Boolean {
    val editor = preferences.edit()
    editor.putString(mangaKey, mangaSortingMode)
    editor.putString(animeKey, animeSortingMode)
    editor.remove(LEGACY_SORTING_DIRECTION_KEY)
    return editor.commit()
}
