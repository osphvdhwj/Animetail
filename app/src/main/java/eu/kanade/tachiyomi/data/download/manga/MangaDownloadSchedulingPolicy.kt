package eu.kanade.tachiyomi.data.download.manga

internal fun shouldResumeMangaDownloads(
    isOnline: Boolean,
    isWifi: Boolean,
    onlyOnWifi: Boolean,
    isPaused: Boolean,
    isRunning: Boolean,
    hasPendingDownloads: Boolean,
): Boolean =
    isOnline &&
        (!onlyOnWifi || isWifi) &&
        !isPaused &&
        !isRunning &&
        hasPendingDownloads

internal fun shouldRestartMangaSourceJobs(currentPageLimit: Int, newPageLimit: Int): Boolean =
    currentPageLimit != newPageLimit
