package eu.kanade.tachiyomi.data.track.anilist

import android.net.Uri
import androidx.core.net.toUri
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.apollographql.apollo.network.okHttpClient
import eu.kanade.tachiyomi.animesource.model.Credit
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.anilist.dto.ALAddEntryResult
import eu.kanade.tachiyomi.data.track.anilist.dto.ALAnimeMetadata
import eu.kanade.tachiyomi.data.track.anilist.dto.ALCurrentUserResult
import eu.kanade.tachiyomi.data.track.anilist.dto.ALProfileStatsResult
import eu.kanade.tachiyomi.data.track.anilist.dto.ALUserStats
import eu.kanade.tachiyomi.data.track.anilist.dto.ALMangaMetadata
import eu.kanade.tachiyomi.data.track.anilist.dto.ALOAuth
import eu.kanade.tachiyomi.data.track.anilist.dto.ALSearchResult
import eu.kanade.tachiyomi.data.track.anilist.dto.ALSearchItem
import eu.kanade.tachiyomi.data.track.anilist.dto.ALUserListEntryQueryResult
import eu.kanade.tachiyomi.data.track.anilist.dto.ALUserViewerData
import eu.kanade.tachiyomi.data.track.anilist.dto.ALAnime
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import eu.kanade.tachiyomi.network.dataOrElse
import eu.kanade.tachiyomi.network.interceptor.rateLimit
import eu.kanade.tachiyomi.network.jsonMime
import eu.kanade.tachiyomi.network.parseAs
import eu.kanade.tachiyomi.ui.discover.DailyALCharacterRole
import eu.kanade.tachiyomi.ui.discover.DailyALFilterState
import eu.kanade.tachiyomi.ui.discover.DailyALMediaDetails
import eu.kanade.tachiyomi.ui.discover.DailyALActivityEntry
import eu.kanade.tachiyomi.ui.discover.DailyALProfileStats
import eu.kanade.tachiyomi.ui.discover.DailyALUserListEntry
import eu.kanade.tachiyomi.ui.discover.DailyALRecommendation
import eu.kanade.tachiyomi.ui.discover.DailyALRelation
import eu.kanade.tachiyomi.ui.discover.DailyALReview
import eu.kanade.tachiyomi.ui.discover.DailyALStaffRole
import eu.kanade.tachiyomi.ui.discover.DailyALVoiceActor
import eu.kanade.tachiyomi.util.lang.htmlDecode
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import logcat.LogPriority
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import uy.kohesive.injekt.injectLazy
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

class AnilistApi(val client: OkHttpClient, val interceptor: AnilistInterceptor) {

    private val json: Json by injectLazy()

    private val authClient = client.newBuilder()
        .addInterceptor(interceptor)
        .rateLimit(permits = 25, period = 1.minutes)
        .build()

    private val publicClient = client.newBuilder()
        .rateLimit(permits = 85, period = 1.minutes)
        .build()

    private val graphQlClient by lazy {
        ApolloClient.Builder()
            .serverUrl("https://graphql.anilist.co")
            .okHttpClient(authClient)
            .dispatcher(Dispatchers.IO)
            // required to log the error body in dataOrElse, which also properly closes it
            .httpExposeErrorBody(true)
            .build()
    }

    suspend fun addLibManga(track: MangaTrack): MangaTrack {
        return graphQlClient
            .mutation(
                AniListAddMangaMutation(
                    manga_id = track.remote_id.toInt(),
                    progress = track.last_chapter_read.toInt(),
                    status = track.toApiStatus(),
                    private = track.private,
                ),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to add manga",
                default = { null },
            ) {
                it.SaveMediaListEntry?.id?.let { libraryId ->
                    track.library_id = libraryId.toLong()
                    track
                }
            }
            ?: throw Exception("Failed to add manga")
    }

    suspend fun updateLibManga(track: MangaTrack): MangaTrack {
        val libraryId = track.library_id
        requireNotNull(libraryId) { "AniList cannot update track with null library_id" }

        return graphQlClient
            .mutation(
                AniListUpdateMangaMutation(
                    library_id = libraryId.toInt(),
                    progress = track.last_chapter_read.toInt(),
                    status = track.toApiStatus(),
                    private = track.private,
                    score = track.score.toInt(),
                    startedAt = createFuzzyDate(track.started_reading_date),
                    completedAt = createFuzzyDate(track.finished_reading_date),
                ),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to update manga",
                default = { null },
            ) {
                it.SaveMediaListEntry?.id?.let { remoteLibraryId ->
                    track.library_id = remoteLibraryId.toLong()
                    track
                }
            }
            ?: throw Exception("Failed to update manga")
    }

    suspend fun deleteLibManga(track: DomainMangaTrack) {
        val libraryId = track.libraryId
        requireNotNull(libraryId) { "AniList cannot delete track with null library_id" }

        graphQlClient
            .mutation(
                AniListDeleteMangaMutation(library_id = libraryId.toInt()),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to delete manga",
                default = { null },
            ) {
                it.DeleteMediaListEntry?.deleted?.let { deleted ->
                    if (deleted) {
                        logcat { "AniList: Deleted manga ${track.libraryId} successfully" }
                    }
                }
            }
            ?: throw Exception("Failed to delete manga")
    }

    suspend fun addLibAnime(track: AnimeTrack): AnimeTrack {
        return graphQlClient
            .mutation(
                AniListAddAnimeMutation(
                    anime_id = track.remote_id.toInt(),
                    progress = track.last_episode_seen.toInt(),
                    status = track.toApiStatus(),
                    private = track.private,
                ),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to add anime",
                default = { null },
            ) {
                it.SaveMediaListEntry?.id?.let { libraryId ->
                    track.library_id = libraryId.toLong()
                    track
                }
            }
            ?: throw Exception("Failed to add anime")
    }

    suspend fun updateLibAnime(track: AnimeTrack): AnimeTrack {
        val libraryId = track.library_id
        requireNotNull(libraryId) { "AniList cannot update track with null library_id" }

        return graphQlClient
            .mutation(
                AniListUpdateAnimeMutation(
                    library_id = libraryId.toInt(),
                    progress = track.last_episode_seen.toInt(),
                    status = track.toApiStatus(),
                    private = track.private,
                    score = track.score.toInt(),
                    startedAt = createFuzzyDate(track.started_watching_date),
                    completedAt = createFuzzyDate(track.finished_watching_date),
                ),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to update anime",
                default = { null },
            ) {
                it.SaveMediaListEntry?.id?.let { remoteLibraryId ->
                    track.library_id = remoteLibraryId.toLong()
                    track
                }
            }
            ?: throw Exception("Failed to update anime")
    }

    /**
     * Upserts watch progress (and optionally score/status) for a media entry by its
     * AniList media id, without requiring an existing list entry id â€” AniList's
     * SaveMediaListEntry creates the entry when one doesn't exist yet.
     *
     * Used by the Discover profile progress editor.
     *
     * @return [Result.success] on a 2xx response, or the captured failure.
     */
    suspend fun updateMediaProgress(
        mediaId: Long,
        progress: Int,
        status: String? = null,
        score: Int? = null,
        startDate: String? = null,
        endDate: String? = null,
        isPrivate: Boolean? = null,
    ): Result<Unit> {
        return runCatching {
            withIOContext {
                val query = """
                |mutation UpsertProgress(${'$'}mediaId: Int, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}scoreRaw: Int, ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean) {
                    |SaveMediaListEntry(mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, scoreRaw: ${'$'}scoreRaw, startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private) {
                        |id
                        |progress
                        |status
                    |}
                |}
                |
                """.trimMargin()
                val payload = buildJsonObject {
                    put("query", query)
                    putJsonObject("variables") {
                        put("mediaId", mediaId)
                        put("progress", progress)
                        status?.let { put("status", it) }
                        score?.let { put("scoreRaw", it) }
                        startDate?.let { d -> d.split("-").takeIf { it.size == 3 }?.let { p -> putJsonObject("startedAt") { put("year", p[0].toInt()); put("month", p[1].toInt()); put("day", p[2].toInt()) } } }
                        endDate?.let { d -> d.split("-").takeIf { it.size == 3 }?.let { p -> putJsonObject("completedAt") { put("year", p[0].toInt()); put("month", p[1].toInt()); put("day", p[2].toInt()) } } }
                        isPrivate?.let { put("private", it) }
                    }
                }
                authClient.newCall(POST(API_URL, body = payload.toString().toRequestBody(jsonMime)))
                    .awaitSuccess()
            }
        }
    }

    suspend fun deleteLibAnime(track: DomainAnimeTrack) {
        val libraryId = track.libraryId
        requireNotNull(libraryId) { "AniList cannot delete track with null library_id" }

        graphQlClient
            .mutation(
                AniListDeleteMangaMutation(library_id = libraryId.toInt()),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to delete anime",
                default = { null },
            ) {
                it.DeleteMediaListEntry?.deleted?.let { deleted ->
                    if (deleted) {
                        logcat { "AniList: Deleted anime ${track.libraryId} successfully" }
                    }
                }
            }
            ?: throw Exception("Failed to delete anime")
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        withIOContext {
            val query = """
                |mutation DeleteMediaListEntry(${'$'}listId: Int) {
                |  DeleteMediaListEntry(id: ${'$'}listId) { deleted }
                |}
            """.trimMargin()
            val payload = buildJsonObject {
                put("query", query)
                putJsonObject("variables") { put("listId", entryId) }
            }
            authClient.newCall(POST(API_URL, body = payload.toString().toRequestBody(jsonMime))).awaitSuccess()
        }
    }
    suspend fun search(search: String): List<MangaTrackSearch> {
        return graphQlClient
            .query(
                AniListSearchMangaQuery(search = search),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Search failed",
                default = { emptyList() },
            ) {
                it.Page?.media
                    ?.mapNotNull { alManga -> alManga?.toTrackSearch(trackerId) }
                    ?: emptyList()
            }
    }

    suspend fun searchAnime(search: String): List<AnimeTrackSearch> {
        return graphQlClient
            .query(
                AniListSearchAnimeQuery(search = search),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Search anime failed",
                default = { emptyList() },
            ) {
                it.Page?.media
                    ?.mapNotNull { alAnime -> alAnime?.toTrackSearch(trackerId) }
                    ?: emptyList()
            }
    }

    suspend fun getTrendingAnime(page: Int): List<ALSearchItem> {
        return withIOContext {
            val query = """
            |query TrendingAnime(${'$'}page: Int) {
                |Page (page: ${'$'}page, perPage: 20) {
                    |media(type: ANIME, sort: [TRENDING_DESC, POPULARITY_DESC]) {
                        |id
                        |studios {
                            |edges {
                                |isMain
                                |node {
                                    |name
                                |}
                            |}
                        |}
                        |title {
                            |userPreferred
                        |}
                        |coverImage {
                            |large
                        |}
                        |format
                        |status
                        |episodes
                        |description
                        |startDate {
                            |year
                            |month
                            |day
                        |}
                        |averageScore
                    |}
                |}
            |}
            """.trimMargin()
            val payload = buildJsonObject {
                put("query", query)
                putJsonObject("variables") {
                    put("page", page)
                }
            }
            with(json) {
                client.newCall(
                    POST(
                        API_URL,
                        body = payload.toString().toRequestBody(jsonMime),
                    ),
                )
                    .awaitSuccess()
                    .parseAs<ALSearchResult>()
                    .data.page.media
            }
        }
    }

    suspend fun getTrendingManga(page: Int): List<ALSearchItem> {
        return withIOContext {
            val query = $$"""
            |query TrendingManga($page: Int) {
                |Page (page: $page, perPage: 20) {
                    |media(type: MANGA, format_not_in: [NOVEL], sort: [TRENDING_DESC, POPULARITY_DESC]) {
                        |id
                        |staff {
                            |edges {
                                |role
                                |id
                                |node {
                                    |name {
                                        |full
                                        |userPreferred
                                        |native
                                    |}
                                }
                            |}
                        |}
                        |title {
                            |userPreferred
                        |}
                        |coverImage {
                            |large
                        |}
                        |format
                        |countryOfOrigin
                        |status
                        |chapters
                        |description
                        |startDate {
                            |year
                            |month
                            |day
                        |}
                        |averageScore
                    |}
                |}
            |}
            """.trimMargin()
            val payload = buildJsonObject {
                put("query", query)
                putJsonObject("variables") {
                    put("page", page)
                }
            }
            with(json) {
                client.newCall(
                    POST(
                        API_URL,
                        body = payload.toString().toRequestBody(jsonMime),
                    ),
                )
                    .awaitSuccess()
                    .parseAs<ALSearchResult>()
                    .data.page.media
            }
        }
    }

    suspend fun getAiringSchedule(start: Long, end: Long, page: Int = 1): List<eu.kanade.tachiyomi.data.track.model.AiringEpisode> {
        return withIOContext {
            val query = $$"""
            |query AiringSchedule($start: Int, $end: Int, $page: Int) {
                |Page (page: $page, perPage: 40) {
                    |airingSchedules(airingAt_greater: $start, airingAt_lesser: $end, sort: TIME) {
                        |id
                        |airingAt
                        |episode
                        |media {
                            |id
                            |title {
                                |userPreferred
                                |english
                                |romaji
                            |}
                            |coverImage {
                                |large
                            |}
                            |format
                            |status
                            |episodes
                            |averageScore
                            |description
                        |}
                    |}
                |}
            |}
            """.trimMargin()
            val payload = buildJsonObject {
                put("query", query)
                putJsonObject("variables") {
                    put("start", start)
                    put("end", end)
                    put("page", page)
                }
            }
            with(json) {
                client.newCall(
                    POST(
                        API_URL,
                        body = payload.toString().toRequestBody(jsonMime),
                    ),
                )
                    .awaitSuccess()
                    .parseAs<eu.kanade.tachiyomi.data.track.anilist.dto.ALAiringScheduleResult>()
                    .data.Page.airingSchedules
                    .map { it.toAiringEpisode() }
            }
        }
    }

    suspend fun getAnimeDetails(id: Int): AnimeTrackSearch? {
        return graphQlClient
            .query(
                AniListGetAnimeDetailsQuery(anime_id = id),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to get anime details",
                default = { null },
            ) {
                it.Page?.media
                    ?.firstOrNull()
                    ?.toTrackSearch(trackerId)
            }
    }

    /** AniList `countryOfOrigin` (ISO 3166-1, e.g. `JP`) of the anime with the given AniList id. */
    suspend fun getAnimeCountryOfOrigin(id: Long): String? {
        return graphQlClient
            .query(
                AniListGetAnimeDetailsQuery(anime_id = id.toInt()),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to get anime country of origin",
                default = { null },
            ) {
                it.Page?.media
                    ?.firstOrNull()
                    ?.animeFragment
                    ?.countryOfOrigin
            }
    }

    suspend fun getMangaDetails(id: Int): MangaTrackSearch? {
        return withIOContext {
            val query = $$"""
            |query Search($manga_id: Int) {
                |Page (perPage: 1) {
                    |media(id: $manga_id, type: MANGA, format_not_in: [NOVEL]) {
                        |id
                        |staff {
                            |edges {
                                |role
                                |id
                                |node {
                                    |name {
                                        |full
                                        |userPreferred
                                        |native
                                    |}
                                |}
                            |}
                        |}
                        |title {
                            |english
                            |romaji
                            |native
                            |userPreferred
                        |}
                        |coverImage {
                            |large
                        |}
                        |format
                        |status
                        |chapters
                        |description
                        |startDate {
                            |year
                            |month
                            |day
                        |}
                        |averageScore
                    |}
                |}
            |}
            |
            """.trimMargin()

            val payload = buildJsonObject {
                put("query", query)
                putJsonObject("variables") {
                    put("manga_id", id)
                }
            }

            with(json) {
                authClient.newCall(
                    POST(
                        API_URL,
                        body = payload.toString().toRequestBody(jsonMime),
                    ),
                )
                    .awaitSuccess()
                    .parseAs<ALSearchResult>()
                    .data.page.media
                    .firstOrNull()
                    ?.toALManga()
                    ?.toTrack()
            }
        }
    }

    suspend fun getPopularAnime(): List<AnimeTrackSearch> {
        return graphQlClient
            .query(
                AniListGetPopularAnimeQuery(),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to get popular anime",
                default = { emptyList() },
            ) {
                it.Page?.media
                    ?.mapNotNull { item -> item?.toTrackSearch(trackerId) }
                    ?: emptyList()
            }
    }

    suspend fun getPopularManga(): List<MangaTrackSearch> {
        return graphQlClient
            .query(
                AniListGetPopularMangaQuery(),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to get popular manga",
                default = { emptyList() },
            ) {
                it.Page?.media
                    ?.mapNotNull { item -> item?.toTrackSearch(trackerId) }
                    ?: emptyList()
            }
    }

    suspend fun findLibManga(track: MangaTrack, userId: Int): MangaTrack? {
        return graphQlClient
            .query(
                AniListGetLibMangaQuery(
                    user_id = userId,
                    manga_id = track.remote_id.toInt(),
                ),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to find manga in library",
                default = { null },
            ) {
                it.Page?.mediaList
                    ?.firstOrNull()
                    ?.toTrack(trackerId)
            }
    }

    suspend fun findLibAnime(track: AnimeTrack, userid: Int): AnimeTrack? {
        return graphQlClient
            .query(
                AniListGetLibAnimeQuery(
                    user_id = userid,
                    anime_id = track.remote_id.toInt(),
                ),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to find anime in library",
                default = { null },
            ) {
                it.Page?.mediaList
                    ?.firstOrNull()
                    ?.toTrack(trackerId)
            }
    }

    suspend fun getLibAnime(track: AnimeTrack, userId: Int): AnimeTrack =
        findLibAnime(track, userId) ?: throw Exception("Could not find anime")

    suspend fun getCurrentUser(): ALUser {
        return graphQlClient
            .query(AniListGetCurrentUserQuery())
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to get current user",
                default = { null },
            ) {
                it.Viewer?.toALUser()
            }
            ?: throw Exception("Failed to get AniList user data")
    }

    suspend fun getAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata {
        return graphQlClient
            .query(
                AniListGetAnimeMetadataQuery(anime_id = track.remoteId.toInt()),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to get anime metadata",
                default = { null },
            ) {
                val media = it.Media ?: return@dataOrElse null
                TrackAnimeMetadata(
                    remoteId = media.id.toLong(),
                    title = media.title?.userPreferred ?: "",
                    thumbnailUrl = media.coverImage?.large ?: "",
                    description = media.description?.htmlDecode()?.ifEmpty { null },
                    authors = media.staff?.edges
                        ?.filter { it?.role == "Original Creator" }
                        ?.mapNotNull { it?.node?.name?.userPreferred }
                        ?.joinToString(", ")
                        ?.ifEmpty { null },
                    artists = media.studios?.edges
                        ?.filter { it?.isMain == true }
                        ?.mapNotNull { it?.node?.name }
                        ?.takeIf { it.isNotEmpty() }
                        ?.joinToString(", ")
                        ?: media.studios?.edges?.mapNotNull { it?.node?.name }?.joinToString(", ") ?: "",
                )
            }
            ?: throw Exception("Failed to get anime metadata")
    }

    suspend fun getMangaMetadata(track: DomainMangaTrack): TrackMangaMetadata {
        return graphQlClient
            .query(
                AniListGetMangaMetadataQuery(manga_id = track.remoteId.toInt()),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to get manga metadata",
                default = { null },
            ) {
                val media = it.Media ?: return@dataOrElse null
                TrackMangaMetadata(
                    remoteId = media.id.toLong(),
                    title = media.title?.userPreferred ?: "",
                    thumbnailUrl = media.coverImage?.large ?: "",
                    description = media.description?.htmlDecode()?.ifEmpty { null },
                    authors = media.staff?.edges
                        ?.filter { it?.role == "Story" || it?.role == "Story & Art" }
                        ?.mapNotNull { it?.node?.name?.userPreferred }
                        ?.joinToString(", ")
                        ?.ifEmpty { null },
                    artists = media.staff?.edges
                        ?.filter { it?.role == "Art" || it?.role == "Story & Art" }
                        ?.mapNotNull { it?.node?.name?.userPreferred }
                        ?.joinToString(", ")
                        ?.ifEmpty { null },
                )
            }
            ?: throw Exception("Failed to get manga metadata")
    }

    /**
     * Fetch cast (characters with voice actors and staff) from AniList by title search.
     * Returns null on error or empty results.
     */
    suspend fun fetchCastByTitle(title: String?): List<Credit>? {
        if (title.isNullOrBlank()) return null

        return graphQlClient
            .query(
                AniListSearchCastQuery(query = title),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to fetch cast",
                default = { null },
            ) {
                val first = it.Page?.media?.firstOrNull() ?: return@dataOrElse null
                val credits = mutableListOf<Credit>()

                first.characters?.edges?.forEach { edge ->
                    val charName = edge?.node?.name?.userPreferred
                    val charImage = edge?.node?.image?.large
                    val vaNames = mutableListOf<String>()
                    var vaImage: String? = null
                    edge?.voiceActors?.forEach { va ->
                        val vaName = va?.name?.userPreferred
                        val vaLang = va?.languageV2
                        if (!vaName.isNullOrBlank()) {
                            vaNames.add(if (!vaLang.isNullOrBlank()) "$vaName ($vaLang)" else vaName)
                        }
                        if (vaImage == null) {
                            vaImage = va?.image?.large
                        }
                    }
                    val roleText = vaNames.joinToString(", ")
                    var finalImage = charImage ?: vaImage
                    if (!finalImage.isNullOrBlank() && finalImage.startsWith("//")) {
                        finalImage = "https:$finalImage"
                    }
                    if (!charName.isNullOrBlank()) {
                        credits.add(
                            Credit(
                                name = charName,
                                role = roleText.ifBlank { null },
                                character = charName,
                                image_url = finalImage,
                            ),
                        )
                    }
                }

                first.staff?.edges?.forEach { sedge ->
                    val srole = sedge?.role
                    val sname = sedge?.node?.name?.userPreferred
                    var sImage = sedge?.node?.image?.large
                    if (!sImage.isNullOrBlank() && sImage.startsWith("//")) sImage = "https:$sImage"
                    if (!sname.isNullOrBlank()) {
                        credits.add(Credit(name = sname, role = srole, image_url = sImage))
                    }
                }

                credits.ifEmpty { null }
            }
    }

    suspend fun getProfileStats(userId: Int): ALUserStats {
        return withIOContext {
            val query = """
            |query (${'$'}userId: Int) {
                |User(id: ${'$'}userId) {
                    |id
                    |name
                    |avatar {
                        |large
                    |}
                    |bannerImage
                    |statistics {
                        |anime {
                            |count
                            |episodesWatched
                            |minutesWatched
                            |meanScore
                        |}
                        |manga {
                            |count
                            |chaptersRead
                            |volumesRead
                            |meanScore
                        |}
                    |}
                |}
            |}
            """.trimMargin()
            val payload = buildJsonObject {
                put("query", query)
                putJsonObject("variables") {
                    put("userId", userId)
                }
            }
            with(json) {
                authClient.newCall(
                    POST(
                        API_URL,
                        body = payload.toString().toRequestBody(jsonMime),
                    ),
                )
                    .awaitSuccess()
                    .parseAs<ALProfileStatsResult>()
                    .data.user
            }
        }
    }

    /**
     * Retrieves comprehensive deep media details from AniList ported from DailyAL's rich media graph.
     *
     * Constructs a single round-trip GraphQL query requesting core media metadata, characters with
     * voice actors, production staff, relations, recommendations, reviews, and trailer.
     *
     * @param mediaId AniList media identifier.
     * @param isAnime Whether the target media is an anime (true) or manga (false).
     * @return [Result] containing [DailyALMediaDetails] on success, or exception on failure.
     */
    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean = true): Result<DailyALMediaDetails> {
        return withIOContext {
            runCatching {
                val query = """
                |query DeepMediaDetails(${'$'}id: Int, ${'$'}type: MediaType) {
                |  Media(id: ${'$'}id, type: ${'$'}type) {
                |    id
                |    title {
                |      userPreferred
                |      romaji
                |      english
                |      native
                |    }
                |    coverImage {
                |      extraLarge
                |      large
                |    }
                |    bannerImage
                |    format
                |    status
                |    episodes
                |    duration
                |    season
                |    seasonYear
                |    meanScore
                |    averageScore
                |    popularity
                |    rankings {
                |      rank
                |      allTime
                |      type
                |    }
                |    description(asHtml: false)
                |    genres
                |    tags {
                |      name
                |    }
                |    trailer {
                |      id
                |      site
                |    }
                |    characters(sort: [ROLE, RELEVANCE, ID], perPage: 25) {
                |      edges {
                |        role
                |        node {
                |          id
                |          name {
                |            userPreferred
                |            full
                |            native
                |          }
                |          image {
                |            large
                |          }
                |        }
                |        voiceActors(sort: [RELEVANCE, ID]) {
                |          id
                |          name {
                |            userPreferred
                |            full
                |            native
                |          }
                |          language
                |          image {
                |            large
                |          }
                |        }
                |      }
                |    }
                |    staff(sort: [RELEVANCE, ID], perPage: 25) {
                |      edges {
                |        role
                |        node {
                |          id
                |          name {
                |            userPreferred
                |            full
                |          }
                |          image {
                |            large
                |          }
                |        }
                |      }
                |    }
                |    relations {
                |      edges {
                |        relationType(version: 2)
                |        node {
                |          id
                |          title {
                |            userPreferred
                |            romaji
                |            english
                |          }
                |          format
                |          status
                |          coverImage {
                |            large
                |          }
                |          meanScore
                |        }
                |      }
                |    }
                |    recommendations(sort: [RATING_DESC], perPage: 15) {
                |      nodes {
                |        id
                |        rating
                |        mediaRecommendation {
                |          id
                |          title {
                |            userPreferred
                |            romaji
                |            english
                |          }
                |          coverImage {
                |            large
                |          }
                |          meanScore
                |        }
                |      }
                |    }
                |    reviews(sort: [RATING_DESC], perPage: 10) {
                |      nodes {
                |        id
                |        summary
                |        body(asHtml: false)
                |        score
                |        rating
                |        user {
                |          name
                |          avatar {
                |            large
                |          }
                |        }
                |      }
                |    }
                |  }
                |}
                """.trimMargin()

                val payload = buildJsonObject {
                    put("query", query)
                    putJsonObject("variables") {
                        put("id", mediaId.toInt())
                        put("type", if (isAnime) "ANIME" else "MANGA")
                    }
                }

                val okClient = try {
                    if (interceptor.anilist.isLoggedIn) authClient else publicClient
                } catch (_: Exception) {
                    publicClient
                }

                val responseBody = okClient.newCall(
                    POST(
                        API_URL,
                        body = payload.toString().toRequestBody(jsonMime),
                    ),
                ).awaitSuccess().body.string()

                val jsonElement = json.parseToJsonElement(responseBody)
                val mediaObj = jsonElement.jsonObject["data"].asJsonObjectOrNull?.get("Media").asJsonObjectOrNull
                    ?: throw IllegalStateException("Media data missing in AniList response for id=$mediaId")

                parseDeepMediaDetails(mediaObj, mediaId)
            }.onFailure { e ->
                logcat(LogPriority.ERROR, e) { "DailyAL: Error fetching deep media details for mediaId=$mediaId" }
            }
        }
    }

    /**
     * Executes an advanced multi-parameter search query matching DailyAL's rich filtering capabilities.
     *
     * Supports filtering by free-text keywords, genre inclusion/exclusion, format, status, season,
     * release year, minimum score threshold, and sorting criteria.
     *
     * @param filter The active [DailyALFilterState] specifying search constraints.
     * @param page Page index for paginated browsing (1-based).
     * @return [Result] containing list of [ALAnime] entries, or error on failure.
     */
    suspend fun searchAdvanced(filter: DailyALFilterState, page: Int = 1): Result<List<ALAnime>> {
        return withIOContext {
            runCatching {
                val variableDefs = mutableListOf(
                    "${'$'}page: Int",
                    "${'$'}perPage: Int",
                )
                val mediaArgs = mutableListOf(
                    "type: ANIME",
                )

                if (filter.query.isNotBlank()) {
                    variableDefs.add("${'$'}search: String")
                    mediaArgs.add("search: ${'$'}search")
                }
                if (filter.includedGenres.isNotEmpty()) {
                    variableDefs.add("${'$'}genre_in: [String]")
                    mediaArgs.add("genre_in: ${'$'}genre_in")
                }
                if (filter.excludedGenres.isNotEmpty()) {
                    variableDefs.add("${'$'}genre_not_in: [String]")
                    mediaArgs.add("genre_not_in: ${'$'}genre_not_in")
                }
                if (!filter.format.isNullOrBlank()) {
                    variableDefs.add("${'$'}format_in: [MediaFormat]")
                    mediaArgs.add("format_in: ${'$'}format_in")
                }
                if (!filter.status.isNullOrBlank()) {
                    variableDefs.add("${'$'}status_in: [MediaStatus]")
                    mediaArgs.add("status_in: ${'$'}status_in")
                }
                if (!filter.season.isNullOrBlank()) {
                    variableDefs.add("${'$'}season: MediaSeason")
                    mediaArgs.add("season: ${'$'}season")
                }
                if (filter.seasonYear != null && filter.seasonYear > 0) {
                    variableDefs.add("${'$'}seasonYear: Int")
                    mediaArgs.add("seasonYear: ${'$'}seasonYear")
                }
                if (filter.minScore != null && filter.minScore > 0) {
                    variableDefs.add("${'$'}averageScore_greater: Int")
                    mediaArgs.add("averageScore_greater: ${'$'}averageScore_greater")
                }
                variableDefs.add("${'$'}sort: [MediaSort]")
                mediaArgs.add("sort: ${'$'}sort")

                val query = """
                |query AdvancedSearch(${variableDefs.joinToString(", ")}) {
                |  Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                |    media(${mediaArgs.joinToString(", ")}) {
                |      id
                |      title {
                |        userPreferred
                |        romaji
                |        english
                |        native
                |      }
                |      coverImage {
                |        large
                |      }
                |      description
                |      format
                |      status
                |      startDate {
                |        year
                |        month
                |        day
                |      }
                |      episodes
                |      averageScore
                |      studios(isMain: true) {
                |        edges {
                |          isMain
                |          node {
                |            name
                |          }
                |        }
                |      }
                |    }
                |  }
                |}
                """.trimMargin()

                val payload = buildJsonObject {
                    put("query", query)
                    putJsonObject("variables") {
                        put("page", page)
                        put("perPage", 25)
                        if (filter.query.isNotBlank()) {
                            put("search", filter.query.trim())
                        }
                        if (filter.includedGenres.isNotEmpty()) {
                            put(
                                "genre_in",
                                kotlinx.serialization.json.JsonArray(
                                    filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) },
                                ),
                            )
                        }
                        if (filter.excludedGenres.isNotEmpty()) {
                            put(
                                "genre_not_in",
                                kotlinx.serialization.json.JsonArray(
                                    filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) },
                                ),
                            )
                        }
                        if (!filter.format.isNullOrBlank()) {
                            val formatVal = filter.format.replace("-", "_").uppercase()
                            put(
                                "format_in",
                                kotlinx.serialization.json.JsonArray(
                                    listOf(kotlinx.serialization.json.JsonPrimitive(formatVal)),
                                ),
                            )
                        }
                        if (!filter.status.isNullOrBlank()) {
                            val statusVal = filter.status.uppercase()
                            put(
                                "status_in",
                                kotlinx.serialization.json.JsonArray(
                                    listOf(kotlinx.serialization.json.JsonPrimitive(statusVal)),
                                ),
                            )
                        }
                        if (!filter.season.isNullOrBlank()) {
                            put("season", filter.season.uppercase())
                        }
                        if (filter.seasonYear != null && filter.seasonYear > 0) {
                            put("seasonYear", filter.seasonYear)
                        }
                        if (filter.minScore != null && filter.minScore > 0) {
                            put("averageScore_greater", filter.minScore)
                        }
                        val sortEnum = when (filter.sortBy.uppercase()) {
                            "SCORE_DESC" -> "SCORE_DESC"
                            "TRENDING_DESC" -> "TRENDING_DESC"
                            "START_DATE_DESC" -> "START_DATE_DESC"
                            "TITLE_ROMAJI" -> "TITLE_ROMAJI"
                            else -> "POPULARITY_DESC"
                        }
                        put(
                            "sort",
                            kotlinx.serialization.json.JsonArray(
                                listOf(kotlinx.serialization.json.JsonPrimitive(sortEnum)),
                            ),
                        )
                    }
                }

                with(json) {
                    publicClient.newCall(
                        POST(
                            API_URL,
                            body = payload.toString().toRequestBody(jsonMime),
                        ),
                    )
                        .awaitSuccess()
                        .parseAs<ALSearchResult>()
                        .data.page.media
                        .map { it.toALAnime() }
                }
            }.onFailure { e ->
                logcat(LogPriority.ERROR, e) { "DailyAL: Error executing advanced search with query='${filter.query}'" }
            }
        }
    }

    /**
     * Queries profile metrics and watch statistics for the currently authenticated AniList user.
     *
     * Ported from DailyAL's user profile dashboard to display total watch time, mean score,
     * status breakdown, and score distribution histogram.
     *
     * @return [Result] containing [DailyALProfileStats] on success, or failure if unauthenticated or network error.
     */
    suspend fun getUserProfileStats(): Result<DailyALProfileStats> {
        return withIOContext {
            runCatching {
                val query = """
                |query CurrentUserStats {
                |  Viewer {
                |    id
                |    name
                |    avatar {
                |      large
                |    }
                |    bannerImage
                |    statistics {
                |      anime {
                |        count
                |        meanScore
                |        minutesWatched
                |        episodesWatched
                |        statuses {
                |          status
                |          count
                |        }
                |        scores {
                |          score
                |          count
                |        }
                |      }
                |    }
                |  }
                |}
                """.trimMargin()

                val payload = buildJsonObject {
                    put("query", query)
                }

                val responseBody = authClient.newCall(
                    POST(
                        API_URL,
                        body = payload.toString().toRequestBody(jsonMime),
                    ),
                ).awaitSuccess().body.string()

                val jsonElement = json.parseToJsonElement(responseBody)
                val viewer = jsonElement.jsonObject["data"].asJsonObjectOrNull?.get("Viewer").asJsonObjectOrNull
                    ?: throw IllegalStateException("Viewer data missing or user not authenticated with AniList")

                val userName = viewer["name"]?.jsonPrimitive?.contentOrNull ?: "AniList User"
                val avatarUrl = viewer["avatar"].asJsonObjectOrNull?.get("large")?.jsonPrimitive?.contentOrNull
                val bannerUrl = viewer["bannerImage"]?.jsonPrimitive?.contentOrNull

                val animeStats = viewer["statistics"].asJsonObjectOrNull?.get("anime").asJsonObjectOrNull
                val count = animeStats?.get("count")?.jsonPrimitive?.intOrNull ?: 0
                val meanScore = animeStats?.get("meanScore")?.jsonPrimitive?.doubleOrNull ?: 0.0
                val minutesWatched = animeStats?.get("minutesWatched")?.jsonPrimitive?.longOrNull ?: 0L
                val daysWatched = if (minutesWatched > 0) {
                    (minutesWatched / 1440.0 * 10.0).roundToLong() / 10.0
                } else {
                    0.0
                }
                val episodesWatched = animeStats?.get("episodesWatched")?.jsonPrimitive?.intOrNull ?: 0

                val statusMap = mutableMapOf<String, Int>()
                animeStats?.get("statuses").asJsonArrayOrNull?.forEach { elem ->
                    val sObj = elem.asJsonObjectOrNull ?: return@forEach
                    val status = sObj["status"]?.jsonPrimitive?.contentOrNull
                    val c = sObj["count"]?.jsonPrimitive?.intOrNull ?: 0
                    if (status != null) {
                        statusMap[status] = c
                    }
                }

                val scoreMap = mutableMapOf<Int, Int>()
                animeStats?.get("scores").asJsonArrayOrNull?.forEach { elem ->
                    val sObj = elem.asJsonObjectOrNull ?: return@forEach
                    val score = sObj["score"]?.jsonPrimitive?.intOrNull
                    val c = sObj["count"]?.jsonPrimitive?.intOrNull ?: 0
                    if (score != null) {
                        scoreMap[score] = c
                    }
                }

                DailyALProfileStats(
                    userName = userName,
                    avatarUrl = avatarUrl,
                    bannerUrl = bannerUrl,
                    animeDaysWatched = daysWatched,
                    meanScore = meanScore,
                    totalEpisodes = episodesWatched,
                    totalEntries = count,
                    statusDistribution = statusMap,
                    scoreDistribution = scoreMap,
                )
            }.onFailure { e ->
                logcat(LogPriority.ERROR, e) { "DailyAL: Failed to retrieve user profile statistics from AniList" }
            }
        }
    }

    /**
     * Fetches a slice of the authenticated user's anime list for a given status
     * (CURRENT, PLANNING, COMPLETED, PAUSED, DROPPED), most recently updated first.
     *
     * Powers the Discover profile's "My Lists" browser with inline editing.
     */
    suspend fun getUserAnimeList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isAnime = true)

    /**
     * Fetches a slice of the authenticated user's manga list for a given status,
     * most recently updated first.
     */
    suspend fun getUserMangaList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isAnime = false)

    private suspend fun getUserList(status: String, isAnime: Boolean): Result<List<DailyALUserListEntry>> {
        return withIOContext {
            runCatching {
                if (!interceptor.anilist.isLoggedIn) {
                    throw IllegalStateException("Not logged in to AniList")
                }
                val viewerId = getCurrentUser().id
                val query = """
                |query UserList(${'$'}userId: Int, ${'$'}status: MediaListStatus, ${'$'}type: MediaType) {
                |  MediaListCollection(userId: ${'$'}userId, status: ${'$'}status, type: ${'$'}type, sort: UPDATED_TIME_DESC) {
                |    lists {
                |      entries {
                |        id
                |        score(format: POINT_100)
                |        progress
                |        status
                |        media {
                |          id
                |          title {
                |            romaji
                |            userPreferred
                |          }
                |          coverImage { medium }
                |          format
                |          status
                |          averageScore
                |          episodes
                |          chapters
                |        }
                |      }
                |    }
                |  }
                |}
                """.trimMargin()
                val payload = buildJsonObject {
                    put("query", query)
                    putJsonObject("variables") {
                        put("userId", viewerId)
                        put("status", status)
                        put("type", if (isAnime) "ANIME" else "MANGA")
                    }
                }
                val responseBody = authClient.newCall(
                    POST(API_URL, body = payload.toString().toRequestBody(jsonMime)),
                ).awaitSuccess().body.string()

                val jsonElement = json.parseToJsonElement(responseBody)
                val errors = jsonElement.jsonObject["errors"].asJsonArrayOrNull
                val errorMsg = errors?.mapNotNull { it.asJsonObjectOrNull?.get("message")?.jsonPrimitive?.contentOrNull }
                    ?.firstOrNull()
                if (errorMsg != null) {
                    throw IllegalStateException("AniList UserList error: $errorMsg")
                }
                val collection = jsonElement.jsonObject["data"].asJsonObjectOrNull
                    ?.get("MediaListCollection").asJsonObjectOrNull
                    ?: return@runCatching emptyList()

                val allEntries = collection["lists"].asJsonArrayOrNull.orEmpty()
                    .flatMap { listElem ->
                        listElem.asJsonObjectOrNull?.get("entries").asJsonArrayOrNull.orEmpty()
                    }
                allEntries.mapNotNull { elem ->
                    val entry = elem.asJsonObjectOrNull ?: return@mapNotNull null
                    val media = entry["media"].asJsonObjectOrNull ?: return@mapNotNull null
                    val total = if (isAnime) {
                        media["episodes"]?.jsonPrimitive?.intOrNull ?: 0
                    } else {
                        media["chapters"]?.jsonPrimitive?.intOrNull ?: 0
                    }
                    val titleObj = media["title"].asJsonObjectOrNull
                    DailyALUserListEntry(
                        entryId = entry["id"]?.jsonPrimitive?.longOrNull ?: 0L,
                        mediaId = media["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null,
                        title = titleObj?.get("userPreferred")?.jsonPrimitive?.contentOrNull
                            ?: titleObj?.get("romaji")?.jsonPrimitive?.contentOrNull
                            ?: "Unknown",
                        coverUrl = media["coverImage"].asJsonObjectOrNull?.get("medium")?.jsonPrimitive?.contentOrNull,
                        progress = entry["progress"]?.jsonPrimitive?.intOrNull ?: 0,
                        totalEpisodes = total,
                        scoreRaw = entry["score"]?.jsonPrimitive?.intOrNull ?: 0,
                        status = entry["status"]?.jsonPrimitive?.contentOrNull ?: status,
                        format = media["format"]?.jsonPrimitive?.contentOrNull,
                        mediaStatus = media["status"]?.jsonPrimitive?.contentOrNull,
                        averageScore = media["averageScore"]?.jsonPrimitive?.intOrNull ?: -1,
                        isManga = !isAnime,
                    )
                }
            }
        }
    }
    /**
     * Fetches the authenticated user's recent list activity (watching/reading
     * updates), newest first, for the Discover profile's activity feed.
     */
    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> {
        return withIOContext {
            runCatching {
                val viewerId = getCurrentUser().id
                val query = """
                |query UserActivity(${'$'}userId: Int) {
                |  Page(perPage: 15) {
                |    activities(userId: ${'$'}userId, sort: ID_DESC) {
                |      ... on ListActivity {
                |        status
                |        progress
                |        createdAt
                |        media {
                |          id
                |          title { romaji }
                |          coverImage { medium }
                |        }
                |      }
                |    }
                |  }
                |}
                """.trimMargin()
                val payload = buildJsonObject {
                    put("query", query)
                    putJsonObject("variables") {
                        put("userId", viewerId)
                    }
                }

                val responseBody = authClient.newCall(
                    POST(
                        API_URL,
                        body = payload.toString().toRequestBody(jsonMime),
                    ),
                ).awaitSuccess().body.string()

                val jsonElement = json.parseToJsonElement(responseBody)
                val page = jsonElement.jsonObject["data"].asJsonObjectOrNull
                    ?.get("Page").asJsonObjectOrNull
                    ?: return@runCatching emptyList()

                page["activities"].asJsonArrayOrNull.orEmpty().mapNotNull { elem ->
                    val activity = elem.asJsonObjectOrNull ?: return@mapNotNull null
                    val media = activity["media"].asJsonObjectOrNull ?: return@mapNotNull null
                    val status = activity["status"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    DailyALActivityEntry(
                        mediaId = media["id"]?.jsonPrimitive?.longOrNull ?: 0L,
                        mediaTitle = media["title"].asJsonObjectOrNull?.get("romaji")
                            ?.jsonPrimitive?.contentOrNull ?: "Unknown",
                        mediaCoverUrl = media["coverImage"].asJsonObjectOrNull?.get("medium")
                            ?.jsonPrimitive?.contentOrNull,
                        status = status,
                        progress = activity["progress"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        createdAt = activity["createdAt"]?.jsonPrimitive?.longOrNull ?: 0L,
                    )
                }
            }.onFailure { e ->
                logcat(LogPriority.ERROR, e) { "DailyAL: Failed to retrieve user activity feed from AniList" }
            }
        }
    }

    private fun parseDeepMediaDetails(media: JsonObject, requestedId: Long): DailyALMediaDetails {
        val id = media["id"]?.jsonPrimitive?.longOrNull ?: requestedId
        val titleObj = media["title"].asJsonObjectOrNull
        val userPreferred = titleObj?.get("userPreferred")?.jsonPrimitive?.contentOrNull
        val english = titleObj?.get("english")?.jsonPrimitive?.contentOrNull
        val romaji = titleObj?.get("romaji")?.jsonPrimitive?.contentOrNull
        val native = titleObj?.get("native")?.jsonPrimitive?.contentOrNull
        val displayTitle = userPreferred ?: english ?: romaji ?: native ?: "Unknown"

        val coverImg = media["coverImage"].asJsonObjectOrNull
        val coverUrl = coverImg?.get("extraLarge")?.jsonPrimitive?.contentOrNull
            ?: coverImg?.get("large")?.jsonPrimitive?.contentOrNull
        val bannerUrl = media["bannerImage"]?.jsonPrimitive?.contentOrNull
        val format = media["format"]?.jsonPrimitive?.contentOrNull
        val status = media["status"]?.jsonPrimitive?.contentOrNull
        val episodes = media["episodes"]?.jsonPrimitive?.intOrNull
        val duration = media["duration"]?.jsonPrimitive?.intOrNull
        val season = media["season"]?.jsonPrimitive?.contentOrNull
        val seasonYear = media["seasonYear"]?.jsonPrimitive?.intOrNull
        val meanScore = media["meanScore"]?.jsonPrimitive?.intOrNull
            ?: media["averageScore"]?.jsonPrimitive?.intOrNull
        val popularity = media["popularity"]?.jsonPrimitive?.intOrNull

        val rank = media["rankings"].asJsonArrayOrNull?.firstOrNull().asJsonObjectOrNull?.get("rank")?.jsonPrimitive?.intOrNull
        val synopsis = media["description"]?.jsonPrimitive?.contentOrNull?.htmlDecode()
        val genres = media["genres"].asJsonArrayOrNull?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
        val tags = media["tags"].asJsonArrayOrNull?.mapNotNull { it.asJsonObjectOrNull?.get("name")?.jsonPrimitive?.contentOrNull } ?: emptyList()

        val trailerObj = media["trailer"].asJsonObjectOrNull
        val trailerId = trailerObj?.get("id")?.jsonPrimitive?.contentOrNull
        val trailerSite = trailerObj?.get("site")?.jsonPrimitive?.contentOrNull
        val trailerUrl = when {
            trailerId == null -> null
            trailerSite.equals("youtube", ignoreCase = true) -> "https://www.youtube.com/watch?v=$trailerId"
            trailerSite.equals("dailymotion", ignoreCase = true) -> "https://www.dailymotion.com/video/$trailerId"
            else -> trailerId
        }

        // Characters
        val characters = media["characters"].asJsonObjectOrNull?.get("edges").asJsonArrayOrNull?.mapNotNull { edgeElem ->
            val edge = edgeElem.asJsonObjectOrNull ?: return@mapNotNull null
            val role = edge["role"]?.jsonPrimitive?.contentOrNull ?: "SUPPORTING"
            val charNode = edge["node"].asJsonObjectOrNull ?: return@mapNotNull null
            val charId = charNode["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            val charNameObj = charNode["name"].asJsonObjectOrNull
            val charName = charNameObj?.get("userPreferred")?.jsonPrimitive?.contentOrNull
                ?: charNameObj?.get("full")?.jsonPrimitive?.contentOrNull
                ?: "Unknown Character"
            val charNative = charNameObj?.get("native")?.jsonPrimitive?.contentOrNull
            val charImage = charNode["image"].asJsonObjectOrNull?.get("large")?.jsonPrimitive?.contentOrNull

            val voiceActors = edge["voiceActors"].asJsonArrayOrNull?.mapNotNull { vaElem ->
                val vaNode = vaElem.asJsonObjectOrNull ?: return@mapNotNull null
                val vaId = vaNode["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                val vaNameObj = vaNode["name"].asJsonObjectOrNull
                val vaName = vaNameObj?.get("userPreferred")?.jsonPrimitive?.contentOrNull
                    ?: vaNameObj?.get("full")?.jsonPrimitive?.contentOrNull
                    ?: "Unknown Voice Actor"
                val vaNative = vaNameObj?.get("native")?.jsonPrimitive?.contentOrNull
                val vaLang = vaNode["language"]?.jsonPrimitive?.contentOrNull ?: "Japanese"
                val vaImage = vaNode["image"].asJsonObjectOrNull?.get("large")?.jsonPrimitive?.contentOrNull
                DailyALVoiceActor(
                    id = vaId,
                    name = vaName,
                    nativeName = vaNative,
                    language = vaLang,
                    imageUrl = vaImage,
                )
            } ?: emptyList()

            DailyALCharacterRole(
                id = charId,
                name = charName,
                nativeName = charNative,
                imageUrl = charImage,
                role = role,
                voiceActors = voiceActors,
            )
        } ?: emptyList()

        // Staff
        val staff = media["staff"].asJsonObjectOrNull?.get("edges").asJsonArrayOrNull?.mapNotNull { edgeElem ->
            val edge = edgeElem.asJsonObjectOrNull ?: return@mapNotNull null
            val role = edge["role"]?.jsonPrimitive?.contentOrNull ?: "Staff"
            val staffNode = edge["node"].asJsonObjectOrNull ?: return@mapNotNull null
            val staffId = staffNode["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            val staffNameObj = staffNode["name"].asJsonObjectOrNull
            val staffName = staffNameObj?.get("userPreferred")?.jsonPrimitive?.contentOrNull
                ?: staffNameObj?.get("full")?.jsonPrimitive?.contentOrNull
                ?: "Unknown Staff"
            val staffImage = staffNode["image"].asJsonObjectOrNull?.get("large")?.jsonPrimitive?.contentOrNull
            DailyALStaffRole(
                id = staffId,
                name = staffName,
                role = role,
                imageUrl = staffImage,
            )
        } ?: emptyList()

        // Relations
        val relations = media["relations"].asJsonObjectOrNull?.get("edges").asJsonArrayOrNull?.mapNotNull { edgeElem ->
            val edge = edgeElem.asJsonObjectOrNull ?: return@mapNotNull null
            val relationType = edge["relationType"]?.jsonPrimitive?.contentOrNull ?: "RELATED"
            val relNode = edge["node"].asJsonObjectOrNull ?: return@mapNotNull null
            val relId = relNode["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            val relTitleObj = relNode["title"].asJsonObjectOrNull
            val relTitle = relTitleObj?.get("userPreferred")?.jsonPrimitive?.contentOrNull
                ?: relTitleObj?.get("romaji")?.jsonPrimitive?.contentOrNull
                ?: relTitleObj?.get("english")?.jsonPrimitive?.contentOrNull
                ?: "Unknown Related"
            val relFormat = relNode["format"]?.jsonPrimitive?.contentOrNull
            val relStatus = relNode["status"]?.jsonPrimitive?.contentOrNull
            val relCover = relNode["coverImage"].asJsonObjectOrNull?.get("large")?.jsonPrimitive?.contentOrNull
            val relScore = relNode["meanScore"]?.jsonPrimitive?.intOrNull
            DailyALRelation(
                id = relId,
                title = relTitle,
                format = relFormat,
                status = relStatus,
                relationType = relationType,
                coverUrl = relCover,
                meanScore = relScore,
            )
        } ?: emptyList()

        // Recommendations
        val recommendations = media["recommendations"].asJsonObjectOrNull?.get("nodes").asJsonArrayOrNull?.mapNotNull { nodeElem ->
            val recNode = nodeElem.asJsonObjectOrNull ?: return@mapNotNull null
            val rating = recNode["rating"]?.jsonPrimitive?.intOrNull ?: 0
            val recMedia = recNode["mediaRecommendation"].asJsonObjectOrNull ?: return@mapNotNull null
            val recMediaId = recMedia["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            val recTitleObj = recMedia["title"].asJsonObjectOrNull
            val recTitle = recTitleObj?.get("userPreferred")?.jsonPrimitive?.contentOrNull
                ?: recTitleObj?.get("romaji")?.jsonPrimitive?.contentOrNull
                ?: recTitleObj?.get("english")?.jsonPrimitive?.contentOrNull
                ?: "Recommended Media"
            val recCover = recMedia["coverImage"].asJsonObjectOrNull?.get("large")?.jsonPrimitive?.contentOrNull
            val recScore = recMedia["meanScore"]?.jsonPrimitive?.intOrNull
            DailyALRecommendation(
                id = recMediaId,
                title = recTitle,
                coverUrl = recCover,
                meanScore = recScore,
                ratingCount = rating,
            )
        } ?: emptyList()

        // Reviews
        val reviews = media["reviews"].asJsonObjectOrNull?.get("nodes").asJsonArrayOrNull?.mapNotNull { nodeElem ->
            val revNode = nodeElem.asJsonObjectOrNull ?: return@mapNotNull null
            val revId = revNode["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            val summary = revNode["summary"]?.jsonPrimitive?.contentOrNull
            val body = revNode["body"]?.jsonPrimitive?.contentOrNull ?: ""
            val score = revNode["score"]?.jsonPrimitive?.intOrNull ?: 0
            val rating = revNode["rating"]?.jsonPrimitive?.intOrNull ?: 0
            val userObj = revNode["user"].asJsonObjectOrNull
            val userName = userObj?.get("name")?.jsonPrimitive?.contentOrNull ?: "Anonymous"
            val userAvatar = userObj?.get("avatar").asJsonObjectOrNull?.get("large")?.jsonPrimitive?.contentOrNull
            DailyALReview(
                id = revId,
                summary = summary,
                body = body,
                score = score,
                rating = rating,
                userName = userName,
                userAvatarUrl = userAvatar,
            )
        } ?: emptyList()

        return DailyALMediaDetails(
            id = id,
            title = displayTitle,
            romajiTitle = romaji,
            nativeTitle = native,
            coverUrl = coverUrl,
            bannerUrl = bannerUrl,
            format = format,
            episodes = episodes,
            duration = duration,
            status = status,
            season = season,
            seasonYear = seasonYear,
            meanScore = meanScore,
            popularity = popularity,
            rank = rank,
            synopsis = synopsis,
            genres = genres,
            tags = tags,
            trailerUrl = trailerUrl,
            characters = characters,
            staff = staff,
            relations = relations,
            recommendations = recommendations,
            reviews = reviews,
        )
    }

    private fun createDate(dateValue: Long): JsonObject {
        if (dateValue == 0L) {
            return buildJsonObject {
                put("year", JsonNull)
                put("month", JsonNull)
                put("day", JsonNull)
            }
        }

        val dateTime = Instant.fromEpochMilliseconds(dateValue).toLocalDateTime(TimeZone.currentSystemDefault())
        return FuzzyDateInput(
            year = Optional.present(dateTime.year),
            month = Optional.present(dateTime.month.number),
            day = Optional.present(dateTime.day),
        )
    }

    companion object {
        private const val CLIENT_ID = "18376"
        private const val API_URL = "https://graphql.anilist.co/"
        private const val BASE_URL = "https://anilist.co/api/v2/"
        private const val BASE_MANGA_URL = "https://anilist.co/manga/"
        private const val BASE_ANIME_URL = "https://anilist.co/anime/"

        fun mangaUrl(mediaId: Long): String {
            return BASE_MANGA_URL + mediaId
        }

        fun animeUrl(mediaId: Long): String {
            return BASE_ANIME_URL + mediaId
        }

        fun authUrl(): Uri = "${BASE_URL}oauth/authorize".toUri().buildUpon()
            .appendQueryParameter("client_id", CLIENT_ID)
            .appendQueryParameter("response_type", "token")
            .build()
    }
}

private val JsonElement?.asJsonObjectOrNull: JsonObject?
    get() = this as? JsonObject

private val JsonElement?.asJsonArrayOrNull: JsonArray?
    get() = this as? JsonArray
