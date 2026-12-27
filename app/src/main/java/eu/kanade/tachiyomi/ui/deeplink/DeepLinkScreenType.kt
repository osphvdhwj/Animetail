package eu.kanade.tachiyomi.ui.deeplink

enum class DeepLinkScreenType {
    ANIME,
    MANGA,
}

/** Defaults generic search intents to Anime while preserving an explicit media type. */
internal fun resolveDeepLinkScreenType(value: String?): DeepLinkScreenType =
    value?.let { runCatching { DeepLinkScreenType.valueOf(it) }.getOrNull() } ?: DeepLinkScreenType.ANIME
