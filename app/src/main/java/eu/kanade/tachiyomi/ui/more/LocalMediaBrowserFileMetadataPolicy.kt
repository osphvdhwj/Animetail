package eu.kanade.tachiyomi.ui.more

/** Builds the ordered, optional metadata labels shown under a SAF file name. */
internal object LocalMediaBrowserFileMetadataPolicy {
    fun labels(
        displayType: String,
        sizeLabel: String?,
        modifiedLabel: String?,
    ): List<String> = buildList {
        displayType.trim().takeIf(String::isNotEmpty)?.let(::add)
        sizeLabel?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
        modifiedLabel?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
    }
}
