package eu.kanade.tachiyomi.ui.more

import android.net.Uri

/** Preflight rules for SAF document operations, independent of provider I/O. */
internal object LocalMediaBrowserDocumentOperationPolicy {
    fun validateDeleteRequest(sources: List<Uri>) {
        require(sources.isNotEmpty()) { "Select at least one item." }
        require(sources.all { it.scheme == "content" }) { "Invalid source item." }
        require(sources.distinctBy(Uri::toString).size == sources.size) {
            "The operation contains duplicate source items."
        }
    }

    /** Normalize and validate a single SAF display name before a provider mutation. */
    fun validatedDisplayName(rawName: String): String {
        val name = rawName.trim()
        require(name.isNotEmpty()) { "Enter a name." }
        require(name != "." && name != "..") { "This name is reserved." }
        require(name.none { it == '/' || it == '\\\\' || it.isISOControl() }) {
            "Names cannot contain path separators or control characters."
        }
        return name
    }

    fun validateCreateFolder(parent: Uri, rawName: String): String {
        require(parent.scheme == "content") { "Invalid destination folder." }
        return validatedDisplayName(rawName)
    }

    fun validateRename(target: Uri, rawName: String): String {
        require(target.scheme == "content") { "Invalid item to rename." }
        return validatedDisplayName(rawName)
    }

    fun validateRequest(
        sources: List<Uri>,
        sourceParent: Uri?,
        destinationParent: Uri,
        operation: String,
    ) {
        require(operation == "copy" || operation == "move") { "Unsupported file operation." }
        validateDeleteRequest(sources)
        require(destinationParent.scheme == "content") { "Invalid destination folder." }
        if (operation == "move") require(sourceParent?.scheme == "content") { "Invalid source folder." }
    }

    /** Require a path-segment boundary; "folder-copy" is not inside "folder". */
    fun isSameOrDescendant(sourceDocumentId: String, destinationDocumentId: String?): Boolean {
        if (destinationDocumentId == null) return false
        return destinationDocumentId == sourceDocumentId ||
            destinationDocumentId.startsWith("$sourceDocumentId/")
    }
}
