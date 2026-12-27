package eu.kanade.tachiyomi.ui.player

/**
 * Restores the previous episode before applying an external-player result.
 *
 * A partial saved-state pair is unsafe: applying the result against the singleton's old episode
 * could write playback progress to the wrong row.
 */
internal suspend fun dispatchExternalPlayerResult(
    restoredIds: Pair<Long, Long>?,
    hasPartialSavedState: Boolean,
    restore: suspend (animeId: Long, episodeId: Long) -> Boolean,
    onResult: () -> Unit,
) {
    if (hasPartialSavedState) return

    val canApplyResult = restoredIds?.let { (animeId, episodeId) ->
        restore(animeId, episodeId)
    } ?: true

    if (canApplyResult) onResult()
}
