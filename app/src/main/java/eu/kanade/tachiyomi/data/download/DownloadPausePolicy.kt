package eu.kanade.tachiyomi.data.download

internal fun shouldRunQueuedDownload(
    status: Int,
    downloadingStatus: Int,
    isPaused: Boolean,
): Boolean = !isPaused && status <= downloadingStatus

internal fun canPauseQueuedDownload(
    isPaused: Boolean,
    isCompleted: Boolean,
    isFailed: Boolean,
): Boolean = !isPaused && !isCompleted && !isFailed

internal fun canResumeQueuedDownload(
    isPaused: Boolean,
    isFailed: Boolean = false,
    isCompleted: Boolean = false,
): Boolean = isPaused && !isFailed && !isCompleted

internal fun shouldRestorePausedDownloadToQueue(
    isPaused: Boolean,
    isDownloaded: Boolean,
    isFailed: Boolean,
    wasCancelled: Boolean,
): Boolean = isPaused && !isDownloaded && !isFailed && wasCancelled
