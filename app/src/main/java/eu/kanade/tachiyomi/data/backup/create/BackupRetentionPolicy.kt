package eu.kanade.tachiyomi.data.backup.create

internal fun <T> autoBackupFilesToPrune(
    files: List<T>,
    maxBackups: Int,
    fileName: (T) -> String?,
): List<T> {
    require(maxBackups >= 0)
    return files.sortedByDescending(fileName).drop(maxBackups)
}

internal fun shouldDeleteIncompleteBackup(isValidated: Boolean): Boolean = !isValidated

internal fun <T> rotateValidatedAutoBackups(
    files: List<T>,
    maxBackups: Int,
    fileName: (T) -> String?,
    delete: (T) -> Unit,
    updateTimestamp: () -> Unit,
    onMaintenanceFailure: (Exception) -> Unit,
) {
    try {
        autoBackupFilesToPrune(files, maxBackups, fileName).forEach(delete)
        updateTimestamp()
    } catch (cancellation: kotlinx.coroutines.CancellationException) {
        throw cancellation
    } catch (maintenanceError: Exception) {
        onMaintenanceFailure(maintenanceError)
    }
}

/** Deletes only an unvalidated output and reports both thrown and false-return cleanup failures. */
internal fun <T> cleanupIncompleteBackup(
    file: T?,
    isValidated: Boolean,
    delete: (T) -> Boolean,
    onFailure: (Exception) -> Unit,
) {
    if (file == null || !shouldDeleteIncompleteBackup(isValidated)) return
    try {
        if (!delete(file)) onFailure(java.io.IOException("Failed to delete incomplete backup file"))
    } catch (cancellation: kotlinx.coroutines.CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        onFailure(error)
    }
}
