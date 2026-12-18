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

    private val videoExtensions = setOf("3g2", "3gp", "asf", "avi", "divx", "flv", "m2ts", "m4v", "mkv", "mov", "mp4", "mpeg", "mpg", "mts", "ogv", "ts", "webm", "wmv")
    private val audioExtensions = setOf("aac", "aiff", "alac", "amr", "ape", "flac", "m4a", "mid", "midi", "mp3", "oga", "ogg", "opus", "wav", "wma")
    private val imageExtensions = setOf("avif", "bmp", "gif", "heic", "heif", "jpeg", "jpg", "png", "svg", "tif", "tiff", "webp")
    private val documentExtensions = setOf("csv", "doc", "docx", "epub", "htm", "html", "json", "md", "odf", "odg", "odp", "ods", "odt", "pdf", "ppt", "pptx", "rtf", "srt", "sub", "tar", "txt", "vtt", "xls", "xlsx", "xml", "zip", "7z", "rar", "gz", "bz2")

    fun matches(filter: String, mimeType: String, isDirectory: Boolean): Boolean =
        matches(filter, mimeType, isDirectory, "")

    fun matches(filter: String, mimeType: String, isDirectory: Boolean, displayName: String): Boolean {
        if (isDirectory || filter == "all") return true
        val mime = mimeType.substringBefore(';').trim().lowercase()
        val extension = displayName.substringAfterLast('.', "").lowercase()
        val video = mime.startsWith("video/") || (mime == "application/octet-stream" && extension in videoExtensions)
        val audio = mime.startsWith("audio/") || (mime == "application/octet-stream" && extension in audioExtensions)
        val image = mime.startsWith("image/") || (mime == "application/octet-stream" && extension in imageExtensions)
        val document = mime in documentTypes || (mime == "application/octet-stream" && extension in documentExtensions)
        return when (filter) {
            "video" -> video
            "audio" -> audio
            "image" -> image
            "documents" -> document
            "other" -> !video && !audio && !image && !document
            else -> true
        }
    }
}
