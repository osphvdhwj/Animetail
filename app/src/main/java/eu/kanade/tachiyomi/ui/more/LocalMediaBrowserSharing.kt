package eu.kanade.tachiyomi.ui.more

import android.content.ClipData
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri

/** Builds the Android Sharesheet request for files selected in the SAF browser. */
internal object LocalMediaBrowserSharing {
    fun validateSources(sources: List<Uri>) {
        require(sources.isNotEmpty()) { "Select at least one file to share." }
        require(sources.all { it.scheme == "content" }) { "Only content-provider files can be shared." }
        require(sources.distinctBy(Uri::toString).size == sources.size) { "The share selection contains duplicates." }
    }

    fun resolveMimeType(types: List<String?>): String {
        if (types.isEmpty() || types.any { it.isNullOrBlank() }) return "*/*"
        val concreteTypes = types.filterNotNull().map(String::trim).distinct()
        return concreteTypes.singleOrNull() ?: "*/*"
    }

    fun resolveMimeType(resolver: ContentResolver, sources: List<Uri>): String =
        resolveMimeType(sources.map { source -> runCatching { resolver.getType(source) }.getOrNull() })

    fun createChooserIntent(
        resolver: ContentResolver,
        sources: List<Uri>,
        chooserTitle: CharSequence? = null,
    ): Intent {
        validateSources(sources)
        val mimeType = resolveMimeType(resolver, sources)
        val shareIntent = if (sources.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, sources.single())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(sources))
            }
        }
        // ClipData.newUri queries the provider again for its MIME type. Reuse the resolved
        // type so a provider failure cannot undo the wildcard fallback above.
        val clip = ClipData("Shared files", arrayOf(mimeType), ClipData.Item(sources.first()))
        sources.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        shareIntent.clipData = clip
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(
            shareIntent,
            chooserTitle ?: if (sources.size == 1) "Share file" else "Share ${sources.size} files",
        )
    }
}
