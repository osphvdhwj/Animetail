package eu.kanade.domain.source.service

internal enum class BrowseSourceKind {
    ANIME,
    MANGA,
}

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
