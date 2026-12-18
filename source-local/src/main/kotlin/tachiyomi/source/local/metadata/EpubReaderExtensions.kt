package tachiyomi.source.local.metadata

import eu.kanade.tachiyomi.source.EpubMetadataParserBridge
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import mihon.core.archive.EpubReader
import org.json.JSONObject

private data class EpubMetadata(
    val title: String?,
    val author: String?,
    val description: String?,
    val publisher: String?,
    val creator: String?,
    val dateEpochMillis: Long?,
)

/**
 * Fills manga and chapter metadata using this epub file's metadata.
 *
 * Package discovery and XML serialization remain in Kotlin; deterministic XML
 * interpretation and date normalization are handled by the required Rust core.
 * Missing optional elements (including title) leave existing model values unchanged.
 */
fun EpubReader.fillMetadata(manga: SManga, chapter: SChapter) {
    val ref = getPackageHref()
    val doc = getPackageDocument(ref)
    val packageDocumentXml = doc.outerHtml()
    val encodedMetadata = EpubMetadataParserBridge.parse(packageDocumentXml) ?: return
    val json = JSONObject(encodedMetadata)
    val metadata = EpubMetadata(
        title = json.optNullableString("title"),
        author = json.optNullableString("author"),
        description = json.optNullableString("description"),
        publisher = json.optNullableString("publisher"),
        creator = json.optNullableString("creator"),
        dateEpochMillis = if (json.isNull("dateEpochMillis")) null else json.optLong("dateEpochMillis"),
    )

    metadata.author?.let { manga.author = it }
    metadata.description?.let { manga.description = it }
    metadata.title?.let { chapter.name = it }

    if (metadata.publisher != null) {
        chapter.scanlator = metadata.publisher
    } else if (metadata.creator != null) {
        chapter.scanlator = metadata.creator
    }

    metadata.dateEpochMillis?.let { chapter.date_upload = it }
}

private fun JSONObject.optNullableString(name: String): String? =
    if (isNull(name)) null else optString(name).takeIf { has(name) }
