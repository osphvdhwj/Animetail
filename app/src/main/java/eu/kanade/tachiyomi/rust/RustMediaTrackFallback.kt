package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting

/** Pure Kotlin language, whitelist, and blacklist selection for media tracks. */
internal object RustMediaTrackFallback {
    internal fun pickPreferredTrackIndexKotlin(
        trackNames: List<String>,
        trackLangs: List<String>,
        prefLangSpecs: List<String>,
        whitelist: List<String>,
        blacklist: List<String>,
    ): Int {
        if (trackNames.isEmpty() || prefLangSpecs.isEmpty()) return -1
        val namesLower = trackNames.map { it.lowercase() }
        val langsLower = trackLangs.map { it.lowercase() }
        val blackLower = blacklist.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val whiteLower = whitelist.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        val chosenSpec = prefLangSpecs.firstOrNull { spec ->
            trackNames.indices.any { i ->
                trackMatchesLangKotlin(namesLower[i], langsLower.getOrElse(i) { "" }, spec)
            }
        } ?: return -1

        val matching = trackNames.indices.filter { i ->
            val name = namesLower[i]
            val lang = langsLower.getOrElse(i) { "" }
            blackLower.none { name.contains(it) } && trackMatchesLangKotlin(name, lang, chosenSpec)
        }
        if (matching.isEmpty()) return -1

        return matching.firstOrNull { i ->
            val name = namesLower[i]
            whiteLower.any { name.contains(it) }
        } ?: matching[0]
    }

    private fun trackMatchesLangKotlin(nameLower: String, langLower: String, spec: String): Boolean {
        val parts = spec.split('|')
        val iso3 = parts.getOrElse(0) { "" }.trim()
        val iso2 = parts.getOrElse(1) { "" }.trim()
        val english = parts.getOrElse(2) { "" }.trim()
        val local = parts.getOrElse(3) { "" }.trim()
        if (local.isNotEmpty() && nameLower.contains(local)) return true
        if (english.isNotEmpty() && nameLower.contains(english)) return true
        if (langLower.isNotEmpty()) {
            val tokens = langLower.split(Regex("[^a-z0-9]+"))
            if (tokens.any { (iso3.isNotEmpty() && it == iso3) || (iso2.isNotEmpty() && it == iso2) }) {
                return true
            }
        }
        return false
    }
}
