package eu.kanade.tachiyomi.source

/**
 * Narrow source-module boundary for deterministic EPUB metadata parsing.
 *
 * The app installs the Rust-backed implementation during startup. Keeping this
 * contract in source-api avoids a source-local -> app dependency cycle.
 */
object EpubMetadataParserBridge {
    @Volatile
    private var parser: ((String) -> String?)? = null

    fun install(parser: (String) -> String?) {
        this.parser = parser
    }

    fun parse(packageDocumentXml: String): String? =
        parser?.invoke(packageDocumentXml)
}
