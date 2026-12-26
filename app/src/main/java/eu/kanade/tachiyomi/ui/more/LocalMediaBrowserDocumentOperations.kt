package eu.kanade.tachiyomi.ui.more

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal data class LocalMediaBrowserDocumentOperationResult(
    val succeeded: Int,
    val failed: Int,
    val failedSources: List<Uri> = emptyList(),
)

internal suspend fun <T> runApprovedDocumentOperation(block: suspend () -> T): T {
    currentCoroutineContext().ensureActive()
    return withContext(NonCancellable) { block() }
}

internal object LocalMediaBrowserDocumentOperations {

    suspend fun createFolder(
        resolver: ContentResolver,
        parent: Uri,
        rawName: String,
    ): Uri {
        val name = LocalMediaBrowserDocumentOperationPolicy.validateCreateFolder(parent, rawName)
        return DocumentsContract.createDocument(
            resolver,
            parent,
            DocumentsContract.Document.MIME_TYPE_DIR,
            name,
        ) ?: error("The storage provider refused folder creation.")
    }

    suspend fun rename(
        resolver: ContentResolver,
        target: Uri,
        rawName: String,
    ): Uri {
        val name = LocalMediaBrowserDocumentOperationPolicy.validateRename(target, rawName)
        return DocumentsContract.renameDocument(resolver, target, name)
            ?: error("The storage provider does not support renaming this item.")
    }

    suspend fun delete(
        resolver: ContentResolver,
        sources: List<Uri>,
    ): LocalMediaBrowserDocumentOperationResult {
        LocalMediaBrowserDocumentOperationPolicy.validateDeleteRequest(sources)
        return runApprovedDocumentOperation {
            var succeeded = 0
            var failed = 0
            val failedSources = mutableListOf<Uri>()
            sources.forEach { source ->
                val result = runCatching {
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
            LocalMediaBrowserDocumentOperationResult(succeeded, failed, failedSources)
        }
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
        LocalMediaBrowserDocumentOperationPolicy.validateRequest(
            sources = sources,
            sourceParent = sourceParent,
            destinationParent = destinationParent,
            operation = operation,
        )

        return runApprovedDocumentOperation {
            var succeeded = 0
            var failed = 0
            val failedSources = mutableListOf<Uri>()
            sources.forEach { source ->
                val result = runCatching {
                    val sourceId = DocumentsContract.getDocumentId(source)
                    val destinationIsDescendant = runCatching {
                        DocumentsContract.isChildDocument(resolver, source, destinationDocumentUri)
                    }.getOrDefault(
                        LocalMediaBrowserDocumentOperationPolicy.isSameOrDescendant(sourceId, destinationDocumentId),
                    )
                    require(
                        !LocalMediaBrowserDocumentOperationPolicy.isSameOrDescendant(sourceId, destinationDocumentId) &&
                            !destinationIsDescendant,
                    ) {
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
            LocalMediaBrowserDocumentOperationResult(succeeded, failed, failedSources)
        }
    }
}
