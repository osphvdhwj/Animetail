package eu.kanade.tachiyomi.data.track.anilist.dto

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.ZoneOffset

@Serializable
data class ALSearchItem(
    val id: Long,
    val title: ALItemTitle,
    val coverImage: ItemCover,
    val description: String?,
    val format: String? = null,
    val status: String? = null,
    val startDate: ALFuzzyDate = ALFuzzyDate(null, null, null),
    val chapters: Long? = null,
    val episodes: Long? = null,
    val averageScore: Int? = null,
    val staff: ALStaff? = null,
    val studios: ALStudios? = null,
    val countryOfOrigin: String = "",
) {
    fun toALManga(): ALManga = ALManga(
        remoteId = id,
        title = title.preferred,
        imageUrl = coverImage.large,
        description = description,
        format = if (format != null && format != "MANGA") {
            format.replace("_", "-")
        } else if (format == null) {
            "Unknown"
        } else {
            when (countryOfOrigin) {
                "KR" -> "Manhwa"
                "CN", "TW" -> "Manhua"
                else -> "Manga"
            }
        },
        publishingStatus = status ?: "",
        startDateFuzzy = startDate.toEpochMilli(),
        totalChapters = chapters ?: 0,
        averageScore = averageScore ?: -1,
        staff = staff ?: ALStaff(emptyList()),
    )

    fun toALAnime(): ALAnime = ALAnime(
        remoteId = id,
        title = title.preferred,
        imageUrl = coverImage.large,
        description = description,
        format = format?.replace("_", "-") ?: "",
        publishingStatus = status ?: "",
        startDateFuzzy = startDate.toEpochMilli(),
        totalEpisodes = episodes ?: 0,
        averageScore = averageScore ?: -1,
        studios = studios ?: ALStudios(emptyList()),
    )
}

@Serializable
data class ALItemTitle(
    val english: String? = null,
    val romaji: String? = null,
    val native: String? = null,
    val userPreferred: String,
) {
    val preferred: String
        get() {
            val lang = java.util.Locale.getDefault().language
            return if (lang == "ja") {
                native ?: userPreferred
            } else {
                english ?: userPreferred
            }
        }
}

@Serializable
data class ItemCover(
    val large: String,
)

@Serializable
data class ALStaff(
    val edges: List<ALStaffEdge>,
)

@Serializable
data class ALStaffEdge(
    val role: String = "",
    val id: Int = 0,
    val node: ALStaffNode,
)

@Serializable
data class ALStaffNode(
    val name: ALStaffName,
)

@Serializable
data class ALStaffName(
    val userPreferred: String? = null,
    val native: String? = null,
    val full: String? = null,
) {
    operator fun invoke(): String? {
        return userPreferred ?: full ?: native
    }
}

@Serializable
data class ALStudios(
    val edges: List<ALStudiosEdge>,
)

@Serializable
data class ALStudiosEdge(
    val isMain: Boolean,
    val node: ALStudiosNode,
)

@Serializable
data class ALStudiosNode(
    val name: String,
)


/** AniList date components returned by GraphQL. */
@Serializable
data class ALFuzzyDate(
    val year: Int? = null,
    val month: Int? = null,
    val day: Int? = null,
) {
    fun toEpochMilli(): Long {
        val y = year ?: return 0L
        val m = month ?: 1
        val d = day ?: 1
        return runCatching {
            LocalDate.of(y, m, d).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        }.getOrDefault(0L)
    }
}

/** Compact AniList catalogue model used by Discover's cache and filter screens. */
@Serializable
data class ALAnime(
    val remoteId: Long,
    val title: String,
    val imageUrl: String,
    val description: String? = null,
    val format: String = "",
    val publishingStatus: String = "",
    val startDateFuzzy: Long = 0L,
    val totalEpisodes: Long = 0L,
    val averageScore: Int = -1,
    val studios: ALStudios = ALStudios(emptyList()),
)

/** Compact AniList manga catalogue model used by Discover. */
@Serializable
data class ALManga(
    val remoteId: Long,
    val title: String,
    val imageUrl: String,
    val description: String? = null,
    val format: String = "",
    val publishingStatus: String = "",
    val startDateFuzzy: Long = 0L,
    val totalChapters: Long = 0L,
    val averageScore: Int = -1,
    val staff: ALStaff = ALStaff(emptyList()),
)
