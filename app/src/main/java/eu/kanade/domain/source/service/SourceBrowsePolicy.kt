package eu.kanade.domain.source.service

internal enum class BrowseSourceKind {
    ANIME,
    MANGA,
}

internal fun <T> groupBrowseSources(
    sources: List<T>,
    sort: SourcePreferences.BrowseSourceSort,
    lastUsedKey: String,
    pinnedKey: String,
    language: (T) -> String,
    isLastUsed: (T) -> Boolean,
    isPinned: (T) -> Boolean,
): Map<String, List<T>> = sources.groupBy { source ->
    when {
        isLastUsed(source) -> lastUsedKey
        sort == SourcePreferences.BrowseSourceSort.PINNED_FIRST && isPinned(source) -> pinnedKey
        else -> language(source)
    }
}

internal fun <T> sortBrowseSourceGroups(
    groups: Map<String, List<T>>,
    sort: SourcePreferences.BrowseSourceSort,
    lastUsedKey: String,
    pinnedKey: String,
    name: (T) -> String,
): List<Map.Entry<String, List<T>>> = groups.entries.sortedWith(
    compareBy<Map.Entry<String, List<T>>> { entry ->
        when (entry.key) {
            lastUsedKey -> 0
            pinnedKey -> if (sort == SourcePreferences.BrowseSourceSort.PINNED_FIRST) 1 else 2
            else -> 2
        }
    }.thenBy { entry ->
        when (sort) {
            SourcePreferences.BrowseSourceSort.NAME ->
                entry.value.minOfOrNull { name(it).lowercase() }.orEmpty()
            SourcePreferences.BrowseSourceSort.LANGUAGE,
            SourcePreferences.BrowseSourceSort.PINNED_FIRST,
            -> entry.key.ifEmpty { "\uFFFF" }
        }
    }.thenBy { it.key },
)

internal fun <T> sortBrowseSources(
    sources: List<T>,
    sort: SourcePreferences.BrowseSourceSort,
    name: (T) -> String,
    language: (T) -> String,
    isPinned: (T) -> Boolean,
): List<T> = when (sort) {
    SourcePreferences.BrowseSourceSort.NAME -> sources.sortedBy { name(it).lowercase() }
    SourcePreferences.BrowseSourceSort.LANGUAGE -> sources.sortedWith(
        compareBy<T>({ language(it) }, { name(it).lowercase() }),
    )
    SourcePreferences.BrowseSourceSort.PINNED_FIRST -> sources.sortedWith(
        compareByDescending<T> { isPinned(it) }.thenBy { name(it).lowercase() },
    )
}

internal fun toggleCollapsedSourceSection(
    collapsedSections: Set<String>,
    key: String,
): Set<String> = if (key in collapsedSections) collapsedSections - key else collapsedSections + key

internal fun browseSourceSectionKey(
    kind: BrowseSourceKind,
    language: String,
    isCategory: Boolean = false,
): String = when (kind) {
    BrowseSourceKind.ANIME -> "anime:${if (isCategory) "category" else "language"}:$language"
    BrowseSourceKind.MANGA -> "manga:language:$language"
}

internal fun matchesBrowseSourceSearch(
    query: String,
    name: String,
    language: String,
    displayLanguage: String,
): Boolean {
    val normalizedQuery = query.trim()
    return normalizedQuery.isEmpty() ||
        name.contains(normalizedQuery, ignoreCase = true) ||
        language.contains(normalizedQuery, ignoreCase = true) ||
        displayLanguage.contains(normalizedQuery, ignoreCase = true)
}
