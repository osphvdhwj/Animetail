package eu.kanade.tachiyomi.ui.more

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class LocalMediaBrowserDocumentOperationResult(
    val succeeded: Int,
    val failed: Int,
    val failedSources: List<Uri> = emptyList(),
)

internal object LocalMediaBrowserDocumentOperations {

    suspend fun delete(
        resolver: ContentResolver,
        sources: List<Uri>,
    ): LocalMediaBrowserDocumentOperationResult {
        require(sources.isNotEmpty()) { "Select at least one item." }
        var succeeded = 0
        var failed = 0
        val failedSources = mutableListOf<Uri>()
        sources.forEach { source ->
            currentCoroutineContext().ensureActive()
            val result = runCatching {
                require(source.scheme == "content") { "Invalid source item." }
                check(DocumentsContract.deleteDocument(resolver, source)) {
                    "The storage provider refused to delete this item."
                }
            }
            if (result.isSuccess) {
                succeeded++
            } else {
                val error = result.exceptionOrNull()
                if (error is kotlinx.coroutines.CancellationException) throw error
                failed++
                failedSources += source
            }
        }
        return LocalMediaBrowserDocumentOperationResult(succeeded, failed, failedSources)
    }

    suspend fun execute(
        resolver: ContentResolver,
        sources: List<Uri>,
        sourceParent: Uri?,
        destinationParent: Uri,
        destinationDocumentUri: Uri,
        operation: String,
        destinationDocumentId: String?,
    ): LocalMediaBrowserDocumentOperationResult {
        require(operation == "copy" || operation == "move") { "Unsupported file operation." }
        require(sources.isNotEmpty()) { "Select at least one item." }
        require(destinationParent.scheme == "content") { "Invalid destination folder." }
        if (operation == "move") require(sourceParent?.scheme == "content") { "Invalid source folder." }

        var succeeded = 0
        var failed = 0
        val failedSources = mutableListOf<Uri>()
        sources.forEach { source ->
            currentCoroutineContext().ensureActive()
            val result = runCatching {
                require(source.scheme == "content") { "Invalid source item." }
                val sourceId = DocumentsContract.getDocumentId(source)
                val destinationIsDescendant = runCatching {
                    DocumentsContract.isChildDocument(resolver, source, destinationDocumentUri)
                }.getOrDefault(destinationDocumentId?.startsWith("$sourceId/") == true)
                require(sourceId != destinationDocumentId && !destinationIsDescendant) {
                    "Cannot copy or move a folder into itself or one of its subfolders."
                }

                val destination = if (operation == "move") {
                    DocumentsContract.moveDocument(resolver, source, sourceParent!!, destinationParent)
                } else {
                    DocumentsContract.copyDocument(resolver, source, destinationParent)
                }
                destination ?: error("The storage provider does not support this operation.")
            }
            if (result.isSuccess) {
                succeeded++
            } else {
                val error = result.exceptionOrNull()
                if (error is kotlinx.coroutines.CancellationException) throw error
                failed++
                failedSources += source
            }
        }
        return LocalMediaBrowserDocumentOperationResult(succeeded, failed, failedSources)
    }
}
