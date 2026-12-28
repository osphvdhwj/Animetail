package eu.kanade.tachiyomi.data.download.manga

import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload

/** Pure decisions shared by the downloader and focused JVM tests. */
internal fun mangaDownloadSelectionStatus(status: Int, isPaused: Boolean): Int =
    if (isPaused) MangaDownload.State.ERROR.value else status

internal fun mangaDownloadStatusAfterCancellation(
    status: MangaDownload.State,
    isPaused: Boolean,
): MangaDownload.State =
    if (isPaused && status == MangaDownload.State.DOWNLOADING) MangaDownload.State.QUEUE else status

internal fun canPauseMangaDownload(isInQueue: Boolean, status: MangaDownload.State): Boolean =
    isInQueue && status != MangaDownload.State.DOWNLOADED && status != MangaDownload.State.ERROR

internal fun canResumeMangaDownload(
    isInQueue: Boolean,
    isPaused: Boolean,
    status: MangaDownload.State,
): Boolean =
    isInQueue && isPaused && status != MangaDownload.State.DOWNLOADED && status != MangaDownload.State.ERROR

internal fun isTemporaryMangaPageFile(fileName: String): Boolean = fileName.endsWith(".tmp")

internal fun isReusableMangaPageFile(fileName: String, pagePrefix: String): Boolean =
    !isTemporaryMangaPageFile(fileName) &&
        (fileName.startsWith("$pagePrefix.") || fileName.startsWith("${pagePrefix}__001."))

internal fun shouldWindDownMangaWorker(hasRunnableDownloads: Boolean): Boolean = !hasRunnableDownloads
