package tachiyomi.domain.category.model

import java.io.Serializable

/**
 * Target media type for category preloaded options.
 */
enum class CategoryMediaTarget {
    ANIME,
    MANGA,
    ALL,
}

/**
 * Group / classification for preloaded category options for clean separation.
 */
enum class CategoryPreloadGroup(
    val title: String,
    val description: String,
) {
    CUSTOM(
        title = "Custom User Entry",
        description = "Create a custom named category or specific anime franchise",
    ),
    ANIME_TYPE(
        title = "Anime Types & Formats",
        description = "Separate by broadcast format (TV Series, Movies, OVA, ONA, Specials)",
    ),
    HENTAI(
        title = "Hentai & 18+ Adult",
        description = "Dedicated separation for adult and mature content",
    ),
    HENTAI_TYPE(
        title = "Hentai Subtypes",
        description = "Granular classification for adult media (Vanilla, Doujinshi, 3D/CGI, Uncensored)",
    ),
    MANGA_MANHWA_TYPE(
        title = "Manhwa, Manga & Webtoons",
        description = "Regional and publishing formats (Manhwa, Manhua, Manga, Webtoons, Light Novels)",
    ),
    WATCH_READ_STATUS(
        title = "Library Status",
        description = "Standard progress separation (Watching/Reading, Completed, Plan to Watch/Read)",
    ),
    DEMOGRAPHICS_GENRES(
        title = "Demographics & Genres",
        description = "Audience demographics and popular genres (Shonen, Seinen, Isekai, Romance)",
    ),
}

/**
 * Represents a predefined / preloaded category option ready for instant creation
 * and library separation.
 */
data class CategoryPreloadOption(
    val id: String,
    val name: String,
    val group: CategoryPreloadGroup,
    val target: CategoryMediaTarget,
    val description: String = "",
    val isCustomInput: Boolean = false,
) : Serializable

object CategoryPreloadOptions {

    val ALL_OPTIONS: List<CategoryPreloadOption> = listOf(
        // Custom user input template
        CategoryPreloadOption(
            id = "custom_anime",
            name = "Custom Anime Name",
            group = CategoryPreloadGroup.CUSTOM,
            target = CategoryMediaTarget.ANIME,
            description = "Custom user-entered category or specific anime franchise name",
            isCustomInput = true,
        ),
        CategoryPreloadOption(
            id = "custom_manga",
            name = "Custom Manga Name",
            group = CategoryPreloadGroup.CUSTOM,
            target = CategoryMediaTarget.MANGA,
            description = "Custom user-entered category or specific manga/manhwa title",
            isCustomInput = true,
        ),

        // Anime Types & Formats
        CategoryPreloadOption(
            id = "anime_type_tv",
            name = "TV Series",
            group = CategoryPreloadGroup.ANIME_TYPE,
            target = CategoryMediaTarget.ANIME,
            description = "Episodic broadcast television anime series",
        ),
        CategoryPreloadOption(
            id = "anime_type_movie",
            name = "Anime Movies",
            group = CategoryPreloadGroup.ANIME_TYPE,
            target = CategoryMediaTarget.ANIME,
            description = "Feature-length theatrical films and animated movies",
        ),
        CategoryPreloadOption(
            id = "anime_type_ova_ona",
            name = "OVA & ONA",
            group = CategoryPreloadGroup.ANIME_TYPE,
            target = CategoryMediaTarget.ANIME,
            description = "Original Video Animation and web-released series",
        ),
        CategoryPreloadOption(
            id = "anime_type_specials",
            name = "Anime Specials",
            group = CategoryPreloadGroup.ANIME_TYPE,
            target = CategoryMediaTarget.ANIME,
            description = "Side stories, bonus episodes, recaps, and special releases",
        ),
        CategoryPreloadOption(
            id = "anime_type_airing",
            name = "Airing / Seasonal",
            group = CategoryPreloadGroup.ANIME_TYPE,
            target = CategoryMediaTarget.ANIME,
            description = "Currently broadcasting seasonal anime",
        ),

        // Hentai & 18+ Adult
        CategoryPreloadOption(
            id = "hentai_general_anime",
            name = "Hentai",
            group = CategoryPreloadGroup.HENTAI,
            target = CategoryMediaTarget.ANIME,
            description = "Adult 18+ anime and animations",
        ),
        CategoryPreloadOption(
            id = "hentai_general_manga",
            name = "Hentai",
            group = CategoryPreloadGroup.HENTAI,
            target = CategoryMediaTarget.MANGA,
            description = "Adult 18+ manga and doujinshi",
        ),
        CategoryPreloadOption(
            id = "ecchi_anime",
            name = "Ecchi",
            group = CategoryPreloadGroup.HENTAI,
            target = CategoryMediaTarget.ANIME,
            description = "Mature, fanservice, and border-line content",
        ),
        CategoryPreloadOption(
            id = "ecchi_manga",
            name = "Ecchi & Smut",
            group = CategoryPreloadGroup.HENTAI,
            target = CategoryMediaTarget.MANGA,
            description = "Mature, spicy, and smut reading material",
        ),

        // Hentai Subtypes
        CategoryPreloadOption(
            id = "hentai_type_vanilla",
            name = "Vanilla Hentai",
            group = CategoryPreloadGroup.HENTAI_TYPE,
            target = CategoryMediaTarget.ALL,
            description = "Wholesome, romance-focused adult content",
        ),
        CategoryPreloadOption(
            id = "hentai_type_doujinshi",
            name = "Doujinshi",
            group = CategoryPreloadGroup.HENTAI_TYPE,
            target = CategoryMediaTarget.ALL,
            description = "Independent and fan-published adult releases",
        ),
        CategoryPreloadOption(
            id = "hentai_type_3d_cgi",
            name = "3D / CGI Animation",
            group = CategoryPreloadGroup.HENTAI_TYPE,
            target = CategoryMediaTarget.ANIME,
            description = "3D animated and CGI adult productions",
        ),
        CategoryPreloadOption(
            id = "hentai_type_uncensored",
            name = "Uncensored",
            group = CategoryPreloadGroup.HENTAI_TYPE,
            target = CategoryMediaTarget.ALL,
            description = "Uncensored releases and decensored editions",
        ),
        CategoryPreloadOption(
            id = "hentai_type_yaoi_bl",
            name = "Yaoi / BL (18+)",
            group = CategoryPreloadGroup.HENTAI_TYPE,
            target = CategoryMediaTarget.ALL,
            description = "Boys Love adult content",
        ),
        CategoryPreloadOption(
            id = "hentai_type_yuri_gl",
            name = "Yuri / GL (18+)",
            group = CategoryPreloadGroup.HENTAI_TYPE,
            target = CategoryMediaTarget.ALL,
            description = "Girls Love adult content",
        ),

        // Manhwa, Manga & Webtoons ("Manva, etc..")
        CategoryPreloadOption(
            id = "format_manhwa",
            name = "Manhwa",
            group = CategoryPreloadGroup.MANGA_MANHWA_TYPE,
            target = CategoryMediaTarget.MANGA,
            description = "Korean full-color webtoons and comic series",
        ),
        CategoryPreloadOption(
            id = "format_manhua",
            name = "Manhua",
            group = CategoryPreloadGroup.MANGA_MANHWA_TYPE,
            target = CategoryMediaTarget.MANGA,
            description = "Chinese comics and cultivation/martial arts webtoons",
        ),
        CategoryPreloadOption(
            id = "format_manga",
            name = "Manga",
            group = CategoryPreloadGroup.MANGA_MANHWA_TYPE,
            target = CategoryMediaTarget.MANGA,
            description = "Traditional Japanese black-and-white comic series",
        ),
        CategoryPreloadOption(
            id = "format_webtoons",
            name = "Webtoons",
            group = CategoryPreloadGroup.MANGA_MANHWA_TYPE,
            target = CategoryMediaTarget.MANGA,
            description = "Long-strip digital scrolling comics",
        ),
        CategoryPreloadOption(
            id = "format_light_novels",
            name = "Light Novels",
            group = CategoryPreloadGroup.MANGA_MANHWA_TYPE,
            target = CategoryMediaTarget.MANGA,
            description = "Japanese light novels, web novels, and prose fiction",
        ),
        CategoryPreloadOption(
            id = "format_porhwa",
            name = "18+ Manhwa / Porhwa",
            group = CategoryPreloadGroup.MANGA_MANHWA_TYPE,
            target = CategoryMediaTarget.MANGA,
            description = "Adult full-color Korean webtoons",
        ),

        // Status Separation (Watching / Reading)
        CategoryPreloadOption(
            id = "status_currently_watching",
            name = "Currently Watching",
            group = CategoryPreloadGroup.WATCH_READ_STATUS,
            target = CategoryMediaTarget.ANIME,
            description = "Anime in active viewing progress",
        ),
        CategoryPreloadOption(
            id = "status_currently_reading",
            name = "Currently Reading",
            group = CategoryPreloadGroup.WATCH_READ_STATUS,
            target = CategoryMediaTarget.MANGA,
            description = "Manga and manhwa in active reading progress",
        ),
        CategoryPreloadOption(
            id = "status_plan_to_watch",
            name = "Plan to Watch",
            group = CategoryPreloadGroup.WATCH_READ_STATUS,
            target = CategoryMediaTarget.ANIME,
            description = "Queued anime bookmarked for future viewing",
        ),
        CategoryPreloadOption(
            id = "status_plan_to_read",
            name = "Plan to Read",
            group = CategoryPreloadGroup.WATCH_READ_STATUS,
            target = CategoryMediaTarget.MANGA,
            description = "Queued manga bookmarked for future reading",
        ),
        CategoryPreloadOption(
            id = "status_completed_anime",
            name = "Completed Anime",
            group = CategoryPreloadGroup.WATCH_READ_STATUS,
            target = CategoryMediaTarget.ANIME,
            description = "Finished viewing",
        ),
        CategoryPreloadOption(
            id = "status_completed_manga",
            name = "Completed Manga",
            group = CategoryPreloadGroup.WATCH_READ_STATUS,
            target = CategoryMediaTarget.MANGA,
            description = "Finished reading",
        ),

        // Demographics & Genres
        CategoryPreloadOption(
            id = "genre_shonen",
            name = "Shonen",
            group = CategoryPreloadGroup.DEMOGRAPHICS_GENRES,
            target = CategoryMediaTarget.ALL,
            description = "Action-oriented youth demographic",
        ),
        CategoryPreloadOption(
            id = "genre_seinen",
            name = "Seinen",
            group = CategoryPreloadGroup.DEMOGRAPHICS_GENRES,
            target = CategoryMediaTarget.ALL,
            description = "Mature demographic themes, psychological, and dark fantasy",
        ),
        CategoryPreloadOption(
            id = "genre_isekai",
            name = "Isekai & Fantasy",
            group = CategoryPreloadGroup.DEMOGRAPHICS_GENRES,
            target = CategoryMediaTarget.ALL,
            description = "Reincarnation, other-world adventures, and fantasy worlds",
        ),
        CategoryPreloadOption(
            id = "genre_romance",
            name = "Romance & Slice of Life",
            group = CategoryPreloadGroup.DEMOGRAPHICS_GENRES,
            target = CategoryMediaTarget.ALL,
            description = "Romantic comedy, school life, and everyday drama",
        ),
    )

    fun getOptionsFor(target: CategoryMediaTarget): List<CategoryPreloadOption> {
        return ALL_OPTIONS.filter { it.target == target || it.target == CategoryMediaTarget.ALL }
    }

    fun getOptionsByGroup(target: CategoryMediaTarget): Map<CategoryPreloadGroup, List<CategoryPreloadOption>> {
        return getOptionsFor(target).groupBy { it.group }
    }

    fun getDefaultAnimePresets(): List<String> {
        return listOf(
            "Currently Watching",
            "TV Series",
            "Anime Movies",
            "OVA & ONA",
            "Hentai",
            "Plan to Watch",
        )
    }

    fun getDefaultMangaPresets(): List<String> {
        return listOf(
            "Currently Reading",
            "Manhwa",
            "Manga",
            "Manhua",
            "18+ Manhwa / Porhwa",
            "Plan to Read",
        )
    }

    /**
     * Smart category suggestion based on title and genre tags.
     */
    fun suggestCategories(title: String, genres: List<String>, isAnime: Boolean): List<CategoryPreloadOption> {
        val target = if (isAnime) CategoryMediaTarget.ANIME else CategoryMediaTarget.MANGA
        val options = getOptionsFor(target)
        val normalizedTitle = title.lowercase()
        val normalizedGenres = genres.map { it.lowercase() }

        val suggestions = mutableListOf<CategoryPreloadOption>()

        val isHentai = normalizedGenres.any { it.contains("hentai") || it.contains("erotica") || it.contains("adult") || it.contains("doujin") }
        if (isHentai) {
            options.find { it.name == "Hentai" }?.let { suggestions.add(it) }
            if (normalizedGenres.any { it.contains("vanilla") }) {
                options.find { it.name == "Vanilla Hentai" }?.let { suggestions.add(it) }
            }
            if (normalizedGenres.any { it.contains("uncensored") }) {
                options.find { it.name == "Uncensored" }?.let { suggestions.add(it) }
            }
        }

        if (!isAnime) {
            if (normalizedGenres.any { it.contains("manhwa") } || normalizedTitle.contains("manhwa")) {
                options.find { it.name == "Manhwa" }?.let { suggestions.add(it) }
                if (isHentai) {
                    options.find { it.name.contains("Porhwa") }?.let { suggestions.add(it) }
                }
            } else if (normalizedGenres.any { it.contains("manhua") } || normalizedTitle.contains("manhua")) {
                options.find { it.name == "Manhua" }?.let { suggestions.add(it) }
            } else if (normalizedGenres.any { it.contains("webtoon") }) {
                options.find { it.name == "Webtoons" }?.let { suggestions.add(it) }
            } else if (normalizedGenres.any { it.contains("novel") }) {
                options.find { it.name == "Light Novels" }?.let { suggestions.add(it) }
            } else {
                options.find { it.name == "Manga" }?.let { suggestions.add(it) }
            }
        } else {
            if (normalizedTitle.contains("movie") || normalizedGenres.any { it.contains("movie") }) {
                options.find { it.name == "Anime Movies" }?.let { suggestions.add(it) }
            } else if (normalizedTitle.contains("ova") || normalizedTitle.contains("ona")) {
                options.find { it.name == "OVA & ONA" }?.let { suggestions.add(it) }
            } else {
                options.find { it.name == "TV Series" }?.let { suggestions.add(it) }
            }
        }

        return suggestions.distinctBy { it.name }
    }
}
