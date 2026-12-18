package eu.kanade.tachiyomi.ui.more

/**
 * Produces safe, deterministic destination names for SAF copy operations.
 *
 * Providers differ in how they interpret separators and trailing dots/spaces. Normalize
 * those characters before collision checks so a retry always reserves the same name.
 */
internal object LocalFileOperationNamePolicy {
    private const val MAX_NAME_LENGTH = 240

    fun sanitize(candidate: String?, fallback: String): String {
        val cleaned = candidate.orEmpty()
            .map { character ->
                when {
                    character == '/' || character == '\\' -> '_'
                    character.code < 0x20 || character.code == 0x7f -> '_'
                    else -> character
                }
            }
            .joinToString("")
            .trim()
            .trimEnd('.')

        val safe = cleaned.take(MAX_NAME_LENGTH)
        return safe.takeIf { it.isNotBlank() && it != "." && it != ".." }
            ?: fallback.take(MAX_NAME_LENGTH).ifBlank { "file" }
    }

    fun uniqueName(name: String, existingNames: Collection<String>): String {
        val occupied = existingNames.mapTo(HashSet()) { it.lowercase() }
        if (name.lowercase() !in occupied) return name

        val extensionStart = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        val stem = name.substring(0, extensionStart)
        val extension = name.substring(extensionStart)
        var suffix = 1
        while (true) {
            val candidate = "$stem ($suffix)$extension"
            if (candidate.lowercase() !in occupied) return candidate
            suffix++
        }
    }
}
