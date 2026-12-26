package eu.kanade.tachiyomi.ui.more

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.app.NotificationCompat
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf

/** Durable SAF copy/move worker. Source deletion is intentionally left to a user-approved UI flow. */
class LocalVideoCopyWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val treeUri = inputData.getString(KEY_TREE_URI)?.let(Uri::parse) ?: return Result.failure()
        val sourceStrings = LocalFileOperationRequest.parseSourceUris(inputData.getStringArray(KEY_SOURCE_URIS))
            ?: return Result.failure()
        val sources = sourceStrings.map(Uri::parse)
        val operation = inputData.getString(KEY_OPERATION) ?: OPERATION_COPY
        val operationId = inputData.getString(KEY_OPERATION_ID) ?: id.toString()
        // Reject malformed work before creating a journal entry or touching destination storage.
        if (!LocalFileOperationRequest.isValid(
                treeUri.toString(),
                sources.map(Uri::toString),
                operation,
                operationId,
            )
        ) return Result.failure()
        return try {
            val preferences = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val operationStore = LocalFileOperationStore(applicationContext)
            operationStore.ensureOperation(
                operationId,
                operation,
                treeUri.toString(),
                sources.map { it.toString() },
            )
            val completedSources = operationStore.getCompletedSources(operationId)
            journal("running", completedSources.size, sources.size, null, treeUri.toString(), sources.joinToString("\n") { it.toString() }, operation)
            preferences.edit().putString("operation_id", operationId).commit()
            setForegroundAsync(foregroundInfo(operation, completedSources.size, sources.size, LocalFileOperationNotification.preparing(operation))).get()
            val completed = mutableListOf<String>()
            for (source in sources) {
                if (isStopped) return retryAfterStop(operationId, sources, operation, treeUri)
                if (source.toString() in completedSources) {
                    completed += source.toString()
                    setProgressAsync(workDataOf(KEY_COMPLETED to completedSources.size, KEY_TOTAL to sources.size))
                    continue
                }
                journal("running", completedSources.size, sources.size, null, treeUri.toString(), sources.joinToString("\n") { it.toString() }, operation)
                val destinationName = copyOne(
                    applicationContext.contentResolver,
                    treeUri,
                    source,
                    operationStore,
                    operationId,
                    operation,
                    completedSources,
                    sources,
                )
                // SQLite is the source of truth for recovery. Commit it before mirroring
                // progress into preferences so a crash cannot leave a false "completed" entry.
                operationStore.markSourceCompleted(operationId, source.toString(), destinationName)
                completed += destinationName
                completedSources += source.toString()
                check(
                    preferences.edit()
                        .putString("completed_sources", completedSources.joinToString("\n"))
                        .commit(),
                ) { "Could not persist local file operation progress." }
                setProgressAsync(workDataOf(KEY_COMPLETED to completedSources.size, KEY_TOTAL to sources.size))
                setForegroundAsync(foregroundInfo(operation, completedSources.size, sources.size, destinationName)).get()
            }
            journal(
                if (operation == OPERATION_MOVE) "awaiting_delete_consent" else "completed",
                completed.size,
                sources.size,
                null,
                treeUri.toString(),
                sources.joinToString("\n") { it.toString() },
                operation,
            )
            Result.success(workDataOf(
                KEY_COMPLETED to completed.size,
                KEY_TOTAL to sources.size,
                KEY_OPERATION to operation,
                KEY_SOURCE_URIS to sources.joinToString("\n") { it.toString() },
            ))
        } catch (error: SecurityException) {
            // SQLite is authoritative; the preferences mirror can lag after a crash.
            runCatching {
                journal(
                    "needs_permission",
                    operationStoreCompletedCount(operationId),
                    sources.size,
                    error.message,
                    treeUri.toString(),
                    sources.joinToString("\n") { it.toString() },
                    operation,
                )
            }.onFailure(error::addSuppressed)
            Result.failure(workDataOf(KEY_ERROR to (error.message ?: "Storage permission was revoked")))
        } catch (error: Exception) {
            if (isStopped) {
                retryAfterStop(operationId, sources, operation, treeUri, error)
            } else {
                runCatching {
                    journal(
                        "interrupted",
                        operationStoreCompletedCount(operationId),
                        sources.size,
                        error.message,
                        treeUri.toString(),
                        sources.joinToString("\n") { it.toString() },
                        operation,
                    )
                }.onFailure(error::addSuppressed)
                if (runAttemptCount < 3) Result.retry()
                else Result.failure(workDataOf(KEY_ERROR to (error.message ?: "Copy failed")))
            }
        }
    }

    private fun retryAfterStop(
        operationId: String,
        sources: List<Uri>,
        operation: String,
        treeUri: Uri,
        cause: Exception? = null,
    ): Result {
        val interrupted = java.io.InterruptedIOException("File operation cancelled")
        cause?.let(interrupted::addSuppressed)
        runCatching {
            journal(
                "interrupted",
                operationStoreCompletedCount(operationId),
                sources.size,
                interrupted.message,
                treeUri.toString(),
                sources.joinToString("\n") { it.toString() },
                operation,
            )
        }.onFailure { journalError ->
            interrupted.addSuppressed(journalError)
            android.util.Log.w("LocalVideoCopyWorker", "Could not persist interrupted file-operation state", interrupted)
        }
        return Result.retry()
    }

    private fun operationStoreCompletedCount(operationId: String): Int =
        LocalFileOperationStore(applicationContext).getCompletedSources(operationId).size

    private fun foregroundInfo(operation: String, done: Int, total: Int, current: String, currentBytes: Long? = null, totalBytes: Long? = null): ForegroundInfo {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "File operations", NotificationManager.IMPORTANCE_LOW))
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(LocalFileOperationNotification.title(operation))
            .setContentText(LocalFileOperationNotification.progress(done, total, current, currentBytes, totalBytes))
            .setProgress(LocalFileOperationNotification.progressMaximum(done, total, totalBytes), LocalFileOperationNotification.progressValue(done, total, currentBytes, totalBytes), LocalFileOperationNotification.isIndeterminate(totalBytes))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else ForegroundInfo(NOTIFICATION_ID, notification)
    }

    private fun journal(
        state: String,
        completed: Int,
        total: Int,
        error: String?,
        treeUri: String = "",
        sourceUris: String = "",
        operation: String = "",
    ) {
        val preferences = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val operationId = inputData.getString(KEY_OPERATION_ID) ?: id.toString()
        // SQLite is the recovery source of truth. Do not hide journal failures:
        // reporting progress without persisting its state would make recovery unreliable.
        LocalFileOperationStore(applicationContext).updateState(operationId, state, error)
        val editor = preferences.edit()
            .putString("state", state).putInt("completed", completed).putInt("total", total)
            .putString("error", error)
            .putLong("updated_at", System.currentTimeMillis())
        if (treeUri.isNotBlank()) editor.putString("tree_uri", treeUri)
        if (sourceUris.isNotBlank()) editor.putString("source_uris", sourceUris)
        if (operation.isNotBlank()) editor.putString("operation", operation)
        editor.apply()
    }

    private fun copyOne(
        resolver: ContentResolver,
        treeUri: Uri,
        sourceUri: Uri,
        operationStore: LocalFileOperationStore,
        operationId: String,
        operation: String,
        completedSources: MutableSet<String>,
        sources: List<Uri>,
    ): String {
        require(sourceUri.scheme == "content") { "Only content URIs can be copied in background." }
        val parentId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId)
        val sourceMetadata = resolver.query(
            sourceUri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                val displayName = if (nameColumn >= 0 && !cursor.isNull(nameColumn)) {
                    cursor.getString(nameColumn).orEmpty()
                } else {
                    ""
                }
                val size = if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) {
                    cursor.getLong(sizeColumn)
                } else {
                    null
                }
                displayName to size
            } else null
        }
        val fallbackName = "video-${sourceUri.toString().hashCode().toUInt().toString(16)}"
        val name = LocalFileOperationNamePolicy.sanitize(sourceMetadata?.first, fallbackName)
        val sourceSize = sourceMetadata?.second
        val existing = childNames(resolver, treeUri, parentId)
        var uniqueName = operationStore.getDestinationName(operationId, sourceUri.toString())
        if (uniqueName.isNullOrBlank()) {
            existing += operationStore.getReservedDestinationNames(operationId, sourceUri.toString())
            uniqueName = LocalFileOperationNamePolicy.uniqueName(name, existing)
            operationStore.reserveDestinationName(operationId, sourceUri.toString(), uniqueName)
            uniqueName = operationStore.getDestinationName(operationId, sourceUri.toString()) ?: uniqueName
        }

        if (uniqueName in existing) {
            val existingUri = findChildDocument(resolver, treeUri, parentId, uniqueName)
                ?: error("Destination entry exists but cannot be inspected: $uniqueName")
            val destinationSize = resolver.query(
                existingUri,
                arrayOf(DocumentsContract.Document.COLUMN_SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                val sizeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                if (cursor.moveToFirst() && sizeColumn >= 0 && !cursor.isNull(sizeColumn)) {
                    cursor.getLong(sizeColumn)
                } else {
                    null
                }
            }
            if (sourceSize == null || destinationSize == null || destinationSize == sourceSize) {
                val sourceDigest = sha256(resolver, sourceUri)
                val destinationDigest = sha256(resolver, existingUri)
                if (sourceDigest.contentEquals(destinationDigest)) return uniqueName
            }
            error("A destination file named '$uniqueName' already exists but its contents do not match the source. No file was overwritten.")
        }

        val partialName = ".animetail-partial-${operationId.take(8)}-${sourceUri.toString().hashCode().toUInt().toString(16)}"
        findChildDocument(resolver, treeUri, parentId, partialName)?.let { stalePartial ->
            val deleted = DocumentsContract.deleteDocument(resolver, stalePartial)
            check(deleted) {
                "Cannot remove an interrupted temporary copy. No new temporary file was created."
            }
        }
        val partial = DocumentsContract.createDocument(
            resolver,
            parentUri,
            resolver.getType(sourceUri) ?: "application/octet-stream",
            partialName,
        ) ?: error("Destination provider refused temporary file creation.")
        var finalizedUri: Uri? = null
        try {
            resolver.openInputStream(sourceUri)?.use { source ->
                val output = resolver.openOutputStream(partial, "w")
                    ?: error("Cannot write destination file.")
                output.use { target ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var copiedBytes = 0L
                    var lastProgressBytes = 0L
                    var lastProgressAt = SystemClock.elapsedRealtime()
                    setProgressAsync(workDataOf(KEY_CURRENT_BYTES to 0L, KEY_TOTAL_BYTES to (sourceSize ?: -1L), KEY_CURRENT_SOURCE to name))
                    while (true) {
                        if (isStopped) throw java.io.InterruptedIOException("File operation cancelled")
                        val count = source.read(buffer)
                        if (count < 0) break
                        target.write(buffer, 0, count)
                        copiedBytes += count
                        val progressNow = SystemClock.elapsedRealtime()
                        if (LocalFileOperationByteProgress.shouldReport(copiedBytes, lastProgressBytes, progressNow, lastProgressAt)) {
                            lastProgressBytes = copiedBytes
                            lastProgressAt = progressNow
                            setProgressAsync(workDataOf(KEY_CURRENT_BYTES to copiedBytes, KEY_TOTAL_BYTES to (sourceSize ?: -1L), KEY_CURRENT_SOURCE to name))
                            setForegroundAsync(foregroundInfo(operation, completedSources.size, sources.size, name, copiedBytes, sourceSize))
                        }
                    }
                    target.flush()
                    setProgressAsync(workDataOf(KEY_CURRENT_BYTES to copiedBytes, KEY_TOTAL_BYTES to (sourceSize ?: copiedBytes), KEY_CURRENT_SOURCE to name))
                }
            } ?: error("Cannot read source file.")
            if (isStopped) throw java.io.InterruptedIOException("File operation cancelled")

            // Verify the completed temporary document before publishing it under its final name.
            // A provider can report successful writes while storing fewer bytes than requested.
            val sourceDigest = sha256(resolver, sourceUri)
            val partialDigest = sha256(resolver, partial)
            check(sourceDigest.contentEquals(partialDigest)) {
                "Temporary copy verification failed. The incomplete file will not be finalized."
            }
            if (isStopped) throw java.io.InterruptedIOException("File operation cancelled")

            val renamedUri = DocumentsContract.renameDocument(resolver, partial, uniqueName)
                ?: error("Destination provider could not finalize the copied file.")
            finalizedUri = renamedUri
            // Verify the document again through its final URI. Some document providers
            // transform or re-materialize content during rename/finalization.
            val finalizedDigest = sha256(resolver, renamedUri)
            check(sourceDigest.contentEquals(finalizedDigest)) {
                "Final destination verification failed. The copied file may be incomplete."
            }
            val actualName = resolver.query(
                renamedUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
            } ?: uniqueName
            // SAF providers may silently choose a different name when a collision occurs.
            // Persist the provider's actual name so a retry can verify, rather than duplicate, it.
            operationStore.updateDestinationName(operationId, sourceUri.toString(), actualName)
            return actualName
        } catch (error: Exception) {
            // If rename succeeded but final verification failed, the temporary URI no
            // longer identifies the published document. Remove both possible artifacts.
            listOfNotNull(finalizedUri, partial).distinct().forEach { artifact ->
                try {
                    val deleted = DocumentsContract.deleteDocument(resolver, artifact)
                    if (!deleted) {
                        error.addSuppressed(
                            IllegalStateException("Could not remove an incomplete destination artifact: $artifact"),
                        )
                    }
                } catch (cleanupError: Exception) {
                    error.addSuppressed(cleanupError)
                }
            }
            throw error
        }
    }

    private fun sha256(resolver: ContentResolver, uri: Uri): ByteArray {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val input = resolver.openInputStream(uri)
            ?: error("Cannot read file while verifying an interrupted copy.")
        input.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                if (isStopped) throw java.io.InterruptedIOException("File verification cancelled")
                val count = stream.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest()
    }

    private fun findChildDocument(
        resolver: ContentResolver,
        treeUri: Uri,
        parentId: String,
        displayName: String,
    ): Uri? {
        val children = resolver.query(
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId),
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            null,
            null,
            null,
        ) ?: error("Destination provider could not list child documents.")
        children.use { cursor ->
            val idColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            check(idColumn >= 0 && nameColumn >= 0) {
                "Destination provider omitted document ID or display-name metadata."
            }
            while (cursor.moveToNext()) {
                if (!cursor.isNull(nameColumn) && cursor.getString(nameColumn) == displayName) {
                    val documentId = cursor.getString(idColumn)
                    check(documentId.isNotBlank()) {
                        "Destination provider returned a child without a document ID."
                    }
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                }
            }
        }
        return null
    }

    private fun childNames(resolver: ContentResolver, treeUri: Uri, parentId: String): MutableSet<String> {
        val names = mutableSetOf<String>()
        val children = resolver.query(
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId),
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        ) ?: error("Destination provider could not list child documents.")
        children.use { cursor ->
            val column = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            check(column >= 0) {
                "Destination provider omitted child display-name metadata; refusing to assume the folder is empty."
            }
            while (cursor.moveToNext()) {
                if (!cursor.isNull(column)) names += cursor.getString(column)
            }
        }
        return names
    }

    companion object {
        const val KEY_TREE_URI = "tree_uri"
        const val KEY_SOURCE_URIS = "source_uris"
        const val KEY_COMPLETED = "completed"
        const val KEY_TOTAL = "total"
        const val KEY_CURRENT_BYTES = "current_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_CURRENT_SOURCE = "current_source"
        const val KEY_ERROR = "error"
        const val KEY_OPERATION = "operation"
        const val KEY_OPERATION_ID = "operation_id"
        const val OPERATION_COPY = "copy"
        const val OPERATION_MOVE = "move"
        const val CHANNEL_ID = "local_file_operations"
        const val NOTIFICATION_ID = 7314
        const val PREFS_NAME = "local_file_operation_journal"

        fun input(
            treeUri: String,
            sourceUris: List<String>,
            operation: String = OPERATION_COPY,
            operationId: String = java.util.UUID.randomUUID().toString(),
        ): Data = Data.Builder()
            .putString(KEY_TREE_URI, treeUri)
            .putStringArray(KEY_SOURCE_URIS, sourceUris.toTypedArray())
            .putString(KEY_OPERATION, operation)
            .putString(KEY_OPERATION_ID, operationId)
            .build()
    }
}
