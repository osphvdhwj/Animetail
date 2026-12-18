package eu.kanade.tachiyomi.source

/**
 * Narrow source-module boundary for deterministic local-media format classification.
 *
 * The app installs the Rust-backed implementation during startup. Keeping this
 * contract in source-api avoids a source-local -> app dependency cycle.
 */
object LocalFormatClassifierBridge {
    const val DIRECTORY = 0
    const val ZIP = 1
    const val RAR = 2
    const val EPUB = 3
    const val UNKNOWN = 4
    const val OTHER_ARCHIVE = 5

    @Volatile
    private var classifier: ((Boolean, String?, ByteArray?) -> Int)? = null

    fun install(classifier: (Boolean, String?, ByteArray?) -> Int) {
        this.classifier = classifier
    }

    fun classify(isDirectory: Boolean, extension: String?, magicPrefix: ByteArray?): Int =
        classifier?.invoke(isDirectory, extension, magicPrefix) ?: UNKNOWN
}
