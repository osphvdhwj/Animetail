package eu.kanade.tachiyomi.ui.download.library.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A season is hidden when its parent belongs to a hidden category, so [parentId] is checked too. */
internal fun isDownloadVisible(id: Long, hiddenIds: Set<Long>, parentId: Long? = null): Boolean =
    id !in hiddenIds && (parentId == null || parentId !in hiddenIds)

/**
 * Titles that may be shown. Nothing comes out until [hiddenIds] has emitted, so a hidden entry never shows up while
 * the ids are still loading. [changes] only makes the result emit again.
 */
internal fun <T> visibleDownloads(
    titles: Flow<List<T>>,
    changes: Flow<*>,
    hiddenIds: Flow<Set<Long>>,
    id: (T) -> Long,
    parentId: (T) -> Long?,
): Flow<List<T>> = combine(titles, changes, hiddenIds) { all, _, hidden ->
    all.filter { isDownloadVisible(id(it), hidden, parentId(it)) }
}

/** Same as [visibleDownloads] for one title, which is null when it doesn't exist or can't be shown. */
internal fun <T> visibleDownload(
    title: Flow<T?>,
    changes: Flow<*>,
    hiddenIds: Flow<Set<Long>>,
    id: (T) -> Long,
    parentId: (T) -> Long?,
): Flow<T?> = combine(title, changes, hiddenIds) { entry, _, hidden ->
    entry?.takeIf { isDownloadVisible(id(it), hidden, parentId(it)) }
}
