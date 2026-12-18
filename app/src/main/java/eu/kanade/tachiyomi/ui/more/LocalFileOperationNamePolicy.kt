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

        val safe = truncate(cleaned, MAX_NAME_LENGTH)
        return safe.takeIf { it.isNotBlank() && it != "." && it != ".." }
            ?: truncate(fallback, MAX_NAME_LENGTH).ifBlank { "file" }
    }

    /**
     * Reserves a case-insensitively unique name without exceeding the provider-safe
     * length limit. The extension is retained when possible and the stem is shortened
     * to make room for the collision suffix.
     */
    fun uniqueName(name: String, existingNames: Collection<String>): String {
        val boundedName = truncate(name, MAX_NAME_LENGTH)
        val occupied = existingNames.mapTo(HashSet()) { it.lowercase() }
        if (boundedName.lowercase() !in occupied) return boundedName

        val extensionStart = boundedName.lastIndexOf('.').takeIf { it > 0 } ?: boundedName.length
        val stem = boundedName.substring(0, extensionStart)
        val extension = boundedName.substring(extensionStart)
        var suffix = 1
        while (true) {
            val suffixText = " ($suffix)"
            val extensionBudget = (MAX_NAME_LENGTH - suffixText.length).coerceAtLeast(0)
            val boundedExtension = truncate(extension, extensionBudget)
            val stemBudget = (MAX_NAME_LENGTH - suffixText.length - boundedExtension.length).coerceAtLeast(0)
            val candidate = truncate(stem, stemBudget) + suffixText + boundedExtension
            if (candidate.lowercase() !in occupied) return candidate
            suffix++
        }
    }

    /** Truncates by UTF-16 length without leaving an unpaired high surrogate. */
    private fun truncate(value: String, maxLength: Int): String {
        if (maxLength <= 0 || value.isEmpty()) return ""
        if (value.length <= maxLength) return value
        var end = maxLength
        if (value[end - 1].isHighSurrogate() && value[end].isLowSurrogate()) end--
        return value.substring(0, end)
    }
}
