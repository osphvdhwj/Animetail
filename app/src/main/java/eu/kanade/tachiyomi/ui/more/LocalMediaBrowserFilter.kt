package eu.kanade.tachiyomi.ui.more

/** MIME-based SAF filters shared by the browser and its tests. Folders remain navigable in every filter. */
internal object LocalMediaBrowserFilter {
    private val documentTypes = setOf(
        "application/pdf", "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-word.document.macroenabled.12",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-powerpoint",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "application/rtf", "application/epub+zip", "application/x-mobipocket-ebook",
        "application/vnd.oasis.opendocument.text",
        "application/vnd.oasis.opendocument.spreadsheet",
        "application/vnd.oasis.opendocument.presentation",
        "text/plain", "text/markdown", "text/csv", "text/html", "text/xml",
        "application/json", "application/xml",
        "application/zip", "application/x-7z-compressed", "application/x-rar-compressed",
        "application/x-tar", "application/gzip", "application/x-bzip2",
        "application/x-subrip", "text/vtt", "application/x-ass",
    )

    fun matches(filter: String, mimeType: String, isDirectory: Boolean): Boolean {
        if (isDirectory || filter == "all") return true
        val mime = mimeType.substringBefore(';').trim().lowercase()
        return when (filter) {
            "video" -> mime.startsWith("video/")
            "audio" -> mime.startsWith("audio/")
            "image" -> mime.startsWith("image/")
            "documents" -> mime in documentTypes
            "other" -> !mime.startsWith("video/") && !mime.startsWith("audio/") &&
                !mime.startsWith("image/") && mime !in documentTypes
            else -> true
        }
    }
}
