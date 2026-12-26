package eu.kanade.tachiyomi.data.backup.create

internal fun <T> autoBackupFilesToPrune(
    files: List<T>,
    maxBackups: Int,
    fileName: (T) -> String?,
): List<T> {
    require(maxBackups >= 0)
    return files.sortedByDescending(fileName).drop(maxBackups)
}
