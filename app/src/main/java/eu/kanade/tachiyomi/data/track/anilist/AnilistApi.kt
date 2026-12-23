package eu.kanade.tachiyomi.data.track.anilist

import android.net.Uri
import androidx.core.net.toUri
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.apollographql.apollo.network.okHttpClient
import eu.kanade.tachiyomi.animesource.model.Credit
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack
import eu.kanade.tachiyomi.data.track.anilist.dto.ALUser
import eu.kanade.tachiyomi.ui.discover.DailyALActivityEntry
import eu.kanade.tachiyomi.ui.discover.DailyALMediaDetails
import eu.kanade.tachiyomi.ui.discover.DailyALProfileStats
import eu.kanade.tachiyomi.ui.discover.DailyALUserListEntry
import eu.kanade.tachiyomi.ui.discover.DailyALFilterState
import eu.kanade.tachiyomi.data.track.anilist.dto.ALAnime
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.doubleOrNull
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import eu.kanade.tachiyomi.network.dataOrElse
import eu.kanade.tachiyomi.network.interceptor.rateLimit
import eu.kanade.tachiyomi.util.lang.htmlDecode
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import mihon.graphql.anilist.AniListAddAnimeMutation
import mihon.graphql.anilist.AniListAddMangaMutation
import mihon.graphql.anilist.AniListDeleteMangaMutation
import mihon.graphql.anilist.AniListGetAnimeDetailsQuery
import mihon.graphql.anilist.AniListGetAnimeMetadataQuery
import mihon.graphql.anilist.AniListGetCurrentUserQuery
import mihon.graphql.anilist.AniListGetLibAnimeQuery
import mihon.graphql.anilist.AniListGetLibMangaQuery
import mihon.graphql.anilist.AniListGetMangaDetailsQuery
import mihon.graphql.anilist.AniListGetMangaMetadataQuery
import mihon.graphql.anilist.AniListGetPopularAnimeQuery
import mihon.graphql.anilist.AniListGetPopularMangaQuery
import mihon.graphql.anilist.AniListSearchAnimeQuery
import mihon.graphql.anilist.AniListSearchCastQuery
import mihon.graphql.anilist.AniListSearchMangaQuery
import mihon.graphql.anilist.AniListUpdateAnimeMutation
import mihon.graphql.anilist.AniListUpdateMangaMutation
import mihon.graphql.anilist.type.FuzzyDateInput
import okhttp3.OkHttpClient
import tachiyomi.core.common.util.system.logcat
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

class AnilistApi(
    val trackerId: Long,
    val client: OkHttpClient,
    interceptor: AnilistInterceptor,
) {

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

    suspend fun getMangaDetails(id: Int): MangaTrackSearch? {
        return graphQlClient
            .query(
                AniListGetMangaDetailsQuery(manga_id = id),
            )
            .execute()
            .dataOrElse(
                errorLog = "AniList: Failed to get manga details",
                default = { null },
            ) {
                it.Page?.media
                    ?.firstOrNull()
                    ?.toTrackSearch(trackerId)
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


    /**
     * Executes authenticated GraphQL operations for Discover's richer AniList workspace.
     */
    private suspend fun executeDiscoverQuery(
        query: String,
        variables: JsonObject = buildJsonObject {},
    ): JsonObject = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("query", query)
            put("variables", variables)
        }
        val request = Request.Builder()
            .url("https://graphql.anilist.co")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        authClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("AniList request failed (${response.code})")
            }
            val root = Json.parseToJsonElement(body).jsonObject
            val error = root["errors"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("message")?.jsonPrimitive?.contentOrNull
            if (error != null) throw IllegalStateException(error)
            root["data"]?.jsonObject ?: throw IllegalStateException("AniList returned no data")
        }
    }

    private fun JsonObject.value(name: String) = this[name]?.jsonPrimitive
    private fun JsonObject.string(name: String, fallback: String = "") =
        value(name)?.contentOrNull ?: fallback
    private fun JsonObject.long(name: String, fallback: Long = 0L) =
        value(name)?.longOrNull ?: fallback
    private fun JsonObject.int(name: String, fallback: Int = 0) =
        value(name)?.intOrNull ?: fallback
    private fun JsonObject.double(name: String, fallback: Double = 0.0) =
        value(name)?.doubleOrNull ?: fallback
    private fun JsonObject.obj(name: String) = this[name]?.jsonObject
    private fun JsonObject.array(name: String) = this[name]?.jsonArray ?: JsonArray(emptyList())

    private fun JsonObject.toUserListEntry(isManga: Boolean): DailyALUserListEntry {
        val media = obj("media") ?: JsonObject(emptyMap())
        val titleObject = media.obj("title")
        val title = titleObject?.string("userPreferred")
            ?: titleObject?.string("romaji")
            ?: "Unknown"
        val mediaId = media.long("id")
        return DailyALUserListEntry(
            entryId = long("id"),
            mediaId = mediaId,
            title = title,
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            scoreRaw = (double("score") * 10).toInt(),
            progress = int("progress"),
            status = string("status", "CURRENT"),
            format = media.string("format").ifBlank { null },
            mediaStatus = media.string("status").ifBlank { null },
            averageScore = media.int("averageScore", -1),
            totalEpisodes = if (isManga) media.int("chapters") else media.int("episodes"),
            isManga = isManga,
            trackingUrl = if (isManga) mangaUrl(mediaId) else animeUrl(mediaId),
            isPrivate = value("private")?.contentOrNull?.toBooleanStrictOrNull() ?: false,
        )
    }

    private suspend fun getUserList(status: String, isManga: Boolean): Result<List<DailyALUserListEntry>> =
        runCatching {
            val userId = getCurrentUser().id
            val type = if (isManga) "MANGA" else "ANIME"
            val data = executeDiscoverQuery(
                """
                query UserMediaList(${ '$' }userId: Int!, ${ '$' }type: MediaType!, ${ '$' }status: MediaListStatus) {
                  Page(perPage: 50) {
                    mediaList(userId: ${'$'}userId, type: ${'$'}type, status: ${'$'}status, sort: UPDATED_TIME_DESC) {
                      id status score progress private
                      media { id title { userPreferred romaji } coverImage { large }
                        format status averageScore episodes chapters }
                    }
                  }
                }
                """.trimIndent(),
                buildJsonObject {
                    put("userId", userId)
                    put("type", type)
                    put("status", status)
                },
            )
            data.obj("Page")?.array("mediaList").orEmpty()
                .mapNotNull { it.jsonObjectOrNull() }
                .map { it.toUserListEntry(isManga) }
        }

    suspend fun getUserAnimeList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = false)

    suspend fun getUserMangaList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = true)

    suspend fun updateMediaProgress(
        mediaId: Long,
        progress: Int,
        status: String? = null,
        score: Int? = null,
        startDate: String? = null,
        endDate: String? = null,
        isPrivate: Boolean? = null,
    ): Result<Unit> = runCatching {
        val start = startDate?.takeIf { it.isNotBlank() }?.split("-")
        val end = endDate?.takeIf { it.isNotBlank() }?.split("-")
        val query = """
            mutation UpdateMediaProgress(
              ${'$'}mediaId: Int!, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}userId: Int!, ${': MediaType!, ${'$'}status: MediaListStatus) {
                  Page(perPage: 50) {
                    mediaList(userId: ${'$'}userId, type: ${'$'}type, status: ${'$'}status, sort: UPDATED_TIME_DESC) {
                      id status score progress private
                      media { id title { userPreferred romaji } coverImage { large }
                        format status averageScore episodes chapters }
                    }
                  }
                }
                """.trimIndent(),
                buildJsonObject {
                    put("userId", userId)
                    put("type", type)
                    put("status", status)
                },
            )
            data.obj("Page")?.array("mediaList").orEmpty()
                .mapNotNull { it.jsonObjectOrNull() }
                .map { it.toUserListEntry(isManga) }
        }

    suspend fun getUserAnimeList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = false)

    suspend fun getUserMangaList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = true)

    suspend fun updateMediaProgress(
        mediaId: Long,
        progress: Int,
        status: String? = null,
        score: Int? = null,
        startDate: String? = null,
        endDate: String? = null,
        isPrivate: Boolean? = null,
    ): Result<Unit> = runCatching {
        val start = startDate?.takeIf { it.isNotBlank() }?.split("-")
        val end = endDate?.takeIf { it.isNotBlank() }?.split("-")
        val query = """
            mutation UpdateMediaProgress(
              ${'$'}mediaId: Int!, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}type: MediaType!, ${': MediaListStatus) {
                  Page(perPage: 50) {
                    mediaList(userId: ${'$'}userId, type: ${'$'}type, status: ${'$'}status, sort: UPDATED_TIME_DESC) {
                      id status score progress private
                      media { id title { userPreferred romaji } coverImage { large }
                        format status averageScore episodes chapters }
                    }
                  }
                }
                """.trimIndent(),
                buildJsonObject {
                    put("userId", userId)
                    put("type", type)
                    put("status", status)
                },
            )
            data.obj("Page")?.array("mediaList").orEmpty()
                .mapNotNull { it.jsonObjectOrNull() }
                .map { it.toUserListEntry(isManga) }
        }

    suspend fun getUserAnimeList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = false)

    suspend fun getUserMangaList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = true)

    suspend fun updateMediaProgress(
        mediaId: Long,
        progress: Int,
        status: String? = null,
        score: Int? = null,
        startDate: String? = null,
        endDate: String? = null,
        isPrivate: Boolean? = null,
    ): Result<Unit> = runCatching {
        val start = startDate?.takeIf { it.isNotBlank() }?.split("-")
        val end = endDate?.takeIf { it.isNotBlank() }?.split("-")
        val query = """
            mutation UpdateMediaProgress(
              ${'$'}mediaId: Int!, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}status: MediaListStatus) {
                  Page(perPage: 50) {
                    mediaList(userId: ${', type: ${'$'}type, status: ${'$'}status, sort: UPDATED_TIME_DESC) {
                      id status score progress private
                      media { id title { userPreferred romaji } coverImage { large }
                        format status averageScore episodes chapters }
                    }
                  }
                }
                """.trimIndent(),
                buildJsonObject {
                    put("userId", userId)
                    put("type", type)
                    put("status", status)
                },
            )
            data.obj("Page")?.array("mediaList").orEmpty()
                .mapNotNull { it.jsonObjectOrNull() }
                .map { it.toUserListEntry(isManga) }
        }

    suspend fun getUserAnimeList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = false)

    suspend fun getUserMangaList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = true)

    suspend fun updateMediaProgress(
        mediaId: Long,
        progress: Int,
        status: String? = null,
        score: Int? = null,
        startDate: String? = null,
        endDate: String? = null,
        isPrivate: Boolean? = null,
    ): Result<Unit> = runCatching {
        val start = startDate?.takeIf { it.isNotBlank() }?.split("-")
        val end = endDate?.takeIf { it.isNotBlank() }?.split("-")
        val query = """
            mutation UpdateMediaProgress(
              ${'$'}mediaId: Int!, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}userId, type: ${', status: ${'$'}status, sort: UPDATED_TIME_DESC) {
                      id status score progress private
                      media { id title { userPreferred romaji } coverImage { large }
                        format status averageScore episodes chapters }
                    }
                  }
                }
                """.trimIndent(),
                buildJsonObject {
                    put("userId", userId)
                    put("type", type)
                    put("status", status)
                },
            )
            data.obj("Page")?.array("mediaList").orEmpty()
                .mapNotNull { it.jsonObjectOrNull() }
                .map { it.toUserListEntry(isManga) }
        }

    suspend fun getUserAnimeList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = false)

    suspend fun getUserMangaList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = true)

    suspend fun updateMediaProgress(
        mediaId: Long,
        progress: Int,
        status: String? = null,
        score: Int? = null,
        startDate: String? = null,
        endDate: String? = null,
        isPrivate: Boolean? = null,
    ): Result<Unit> = runCatching {
        val start = startDate?.takeIf { it.isNotBlank() }?.split("-")
        val end = endDate?.takeIf { it.isNotBlank() }?.split("-")
        val query = """
            mutation UpdateMediaProgress(
              ${'$'}mediaId: Int!, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}type, status: ${', sort: UPDATED_TIME_DESC) {
                      id status score progress private
                      media { id title { userPreferred romaji } coverImage { large }
                        format status averageScore episodes chapters }
                    }
                  }
                }
                """.trimIndent(),
                buildJsonObject {
                    put("userId", userId)
                    put("type", type)
                    put("status", status)
                },
            )
            data.obj("Page")?.array("mediaList").orEmpty()
                .mapNotNull { it.jsonObjectOrNull() }
                .map { it.toUserListEntry(isManga) }
        }

    suspend fun getUserAnimeList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = false)

    suspend fun getUserMangaList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = true)

    suspend fun updateMediaProgress(
        mediaId: Long,
        progress: Int,
        status: String? = null,
        score: Int? = null,
        startDate: String? = null,
        endDate: String? = null,
        isPrivate: Boolean? = null,
    ): Result<Unit> = runCatching {
        val start = startDate?.takeIf { it.isNotBlank() }?.split("-")
        val end = endDate?.takeIf { it.isNotBlank() }?.split("-")
        val query = """
            mutation UpdateMediaProgress(
              ${'$'}mediaId: Int!, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}status, sort: UPDATED_TIME_DESC) {
                      id status score progress private
                      media { id title { userPreferred romaji } coverImage { large }
                        format status averageScore episodes chapters }
                    }
                  }
                }
                """.trimIndent(),
                buildJsonObject {
                    put("userId", userId)
                    put("type", type)
                    put("status", status)
                },
            )
            data.obj("Page")?.array("mediaList").orEmpty()
                .mapNotNull { it.jsonObjectOrNull() }
                .map { it.toUserListEntry(isManga) }
        }

    suspend fun getUserAnimeList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = false)

    suspend fun getUserMangaList(status: String): Result<List<DailyALUserListEntry>> =
        getUserList(status, isManga = true)

    suspend fun updateMediaProgress(
        mediaId: Long,
        progress: Int,
        status: String? = null,
        score: Int? = null,
        startDate: String? = null,
        endDate: String? = null,
        isPrivate: Boolean? = null,
    ): Result<Unit> = runCatching {
        val start = startDate?.takeIf { it.isNotBlank() }?.split("-")
        val end = endDate?.takeIf { it.isNotBlank() }?.split("-")
        val query = """
            mutation UpdateMediaProgress(
              ${': Int!, ${'$'}progress: Int, ${'$'}status: MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}mediaId: Int!, ${': Int, ${'$'}status: MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}progress: Int, ${': MediaListStatus, ${'$'}score: Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}status: MediaListStatus, ${': Int,
              ${'$'}startedAt: FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}score: Int,
              ${': FuzzyDateInput, ${'$'}completedAt: FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}startedAt: FuzzyDateInput, ${': FuzzyDateInput, ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}completedAt: FuzzyDateInput, ${': Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId, progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${', progress: ${'$'}progress, status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}mediaId, progress: ${', status: ${'$'}status, score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}progress, status: ${', score: ${'$'}score,
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}status, score: ${',
                startedAt: ${'$'}startedAt, completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}score,
                startedAt: ${', completedAt: ${'$'}completedAt, private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}startedAt, completedAt: ${', private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}completedAt, private: ${'
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${'$'}id: Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}private
              ) { id }
            }
        """.trimIndent()
        executeDiscoverQuery(query, buildJsonObject {
            put("mediaId", mediaId.toInt())
            put("progress", progress)
            status?.let { put("status", it) }
            score?.let { put("score", it) }
            isPrivate?.let { put("private", it) }
            start?.let { parts ->
                put("startedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
            end?.let { parts ->
                put("completedAt", buildJsonObject {
                    parts.getOrNull(0)?.toIntOrNull()?.let { put("year", it) }
                    parts.getOrNull(1)?.toIntOrNull()?.let { put("month", it) }
                    parts.getOrNull(2)?.toIntOrNull()?.let { put("day", it) }
                })
            }
        })
    }

    suspend fun deleteMediaListEntry(entryId: Long): Result<Unit> = runCatching {
        executeDiscoverQuery(
            """
            mutation DeleteMediaListEntry(${': Int!) {
              DeleteMediaListEntry(id: ${'$'}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}id: Int!) {
              DeleteMediaListEntry(id: ${') { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${'$'}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}id) { deleted }
            }
            """.trimIndent(),
            buildJsonObject { put("id", entryId.toInt()) },
        )
    }

    suspend fun getUserProfileStats(): Result<DailyALProfileStats> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListProfileStats {
              Viewer {
                name avatar { large } bannerImage
                statistics {
                  anime {
                    count episodesWatched minutesWatched meanScore
                    statuses { status count }
                    scores { score count }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val viewer = data.obj("Viewer") ?: JsonObject(emptyMap())
        val anime = viewer.obj("statistics")?.obj("anime") ?: JsonObject(emptyMap())
        val statuses = anime.array("statuses").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.string("status") to it.int("count") }
        val scores = anime.array("scores").mapNotNull { it.jsonObjectOrNull() }
            .associate { it.int("score") to it.int("count") }
        DailyALProfileStats(
            userName = viewer.string("name"),
            avatarUrl = viewer.obj("avatar")?.string("large")?.ifBlank { null },
            bannerUrl = viewer.string("bannerImage").ifBlank { null },
            animeDaysWatched = anime.int("minutesWatched") / 1440.0,
            meanScore = anime.double("meanScore"),
            totalEpisodes = anime.int("episodesWatched"),
            totalEntries = anime.int("count"),
            statusDistribution = statuses,
            scoreDistribution = scores,
        )
    }

    suspend fun getUserActivityFeed(): Result<List<DailyALActivityEntry>> = runCatching {
        val userId = getCurrentUser().id
        val data = executeDiscoverQuery(
            """
            query AniListActivity(${': Int!) {
              Page(perPage: 30) {
                activities(userId: ${'$'}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}userId: Int!) {
              Page(perPage: 30) {
                activities(userId: ${', sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${'$'}search: String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}userId, sort: ID_DESC) {
                  ... on ListActivity {
                    status progress createdAt
                    media { id title { userPreferred } coverImage { large } }
                  }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject { put("userId", userId) },
        )
        data.obj("Page")?.array("activities").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .mapNotNull { activity ->
                val media = activity.obj("media") ?: return@mapNotNull null
                DailyALActivityEntry(
                    mediaId = media.long("id"),
                    mediaTitle = media.obj("title")?.string("userPreferred") ?: "Unknown",
                    mediaCoverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
                    status = activity.string("status"),
                    progress = activity.string("progress"),
                    createdAt = activity.long("createdAt"),
                )
            }
    }

    suspend fun searchAdvanced(filter: DailyALFilterState): Result<List<ALAnime>> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListAdvancedSearch(
              ${': String, ${'$'}genres: [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}search: String, ${': [String], ${'$'}excludedGenres: [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}genres: [String], ${': [String],
              ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}excludedGenres: [String],
              ${': MediaFormat, ${'$'}status: MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}format: MediaFormat, ${': MediaStatus, ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}status: MediaStatus, ${': MediaSeason,
              ${'$'}seasonYear: Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}season: MediaSeason,
              ${': Int, ${'$'}minScore: Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}seasonYear: Int, ${': Int, ${'$'}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}minScore: Int, ${': [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${'$'}search, genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}sort: [MediaSort]
            ) {
              Page(perPage: 50) {
                media(
                  type: ANIME, search: ${', genre_in: ${'$'}genres, genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}search, genre_in: ${', genre_not_in: ${'$'}excludedGenres,
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}genres, genre_not_in: ${',
                  format: ${'$'}format, status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}excludedGenres,
                  format: ${', status: ${'$'}status, season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}format, status: ${', season: ${'$'}season, seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}status, season: ${', seasonYear: ${'$'}seasonYear,
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}season, seasonYear: ${',
                  averageScore_greater: ${'$'}minScore, sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}seasonYear,
                  averageScore_greater: ${', sort: ${'$'}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}minScore, sort: ${'
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${'$'}id: Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}sort
                ) {
                  id title { userPreferred } coverImage { large } description format status
                  startDate { year month day } episodes averageScore
                  studios(isMain: true) { edges { isMain node { name } } }
                }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                filter.query.takeIf { it.isNotBlank() }?.let { put("search", it) }
                if (filter.includedGenres.isNotEmpty()) put("genres", JsonArray(filter.includedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                if (filter.excludedGenres.isNotEmpty()) put("excludedGenres", JsonArray(filter.excludedGenres.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                filter.format?.let { put("format", it) }
                filter.status?.let { put("status", it) }
                filter.season?.let { put("season", it) }
                filter.seasonYear?.let { put("seasonYear", it) }
                filter.minScore?.let { put("minScore", it) }
                put("sort", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(filter.sortBy))))
            },
        )
        data.obj("Page")?.array("media").orEmpty()
            .mapNotNull { it.jsonObjectOrNull() }
            .map { media ->
                val title = media.obj("title")?.string("userPreferred") ?: "Unknown"
                val date = media.obj("startDate") ?: JsonObject(emptyMap())
                val studios = media.obj("studios")?.array("edges").orEmpty()
                    .mapNotNull { it.jsonObjectOrNull() }
                    .mapNotNull { it.obj("node")?.string("name")?.takeIf(String::isNotBlank) }
                    .map { eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosEdge(true, eu.kanade.tachiyomi.data.track.anilist.dto.ALStudiosNode(it)) }
                ALAnime(
                    remoteId = media.long("id"),
                    title = title,
                    imageUrl = media.obj("coverImage")?.string("large") ?: "",
                    description = media.string("description").ifBlank { null },
                    format = media.string("format"),
                    publishingStatus = media.string("status"),
                    startDateFuzzy = runCatching {
                        java.time.LocalDate.of(date.int("year"), date.int("month", 1), date.int("day", 1))
                            .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    }.getOrDefault(0L),
                    totalEpisodes = media.long("episodes"),
                    averageScore = media.int("averageScore", -1),
                    studios = eu.kanade.tachiyomi.data.track.anilist.dto.ALStudios(studios),
                )
            }
    }

    suspend fun getDeepMediaDetails(mediaId: Long, isAnime: Boolean): Result<DailyALMediaDetails> = runCatching {
        val data = executeDiscoverQuery(
            """
            query AniListMediaDetails(${': Int!, ${'$'}type: MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}id: Int!, ${': MediaType!) {
              Media(id: ${'$'}id, type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}type: MediaType!) {
              Media(id: ${', type: ${'$'}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}id, type: ${') {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
}type) {
                id title { userPreferred romaji native } coverImage { large } bannerImage
                format episodes duration status season seasonYear meanScore popularity description
                genres tags { name } trailer { site id }
              }
            }
            """.trimIndent(),
            buildJsonObject {
                put("id", mediaId.toInt())
                put("type", if (isAnime) "ANIME" else "MANGA")
            },
        )
        val media = data.obj("Media") ?: throw IllegalStateException("AniList media not found")
        val title = media.obj("title") ?: JsonObject(emptyMap())
        val trailer = media.obj("trailer")
        DailyALMediaDetails(
            id = media.long("id"),
            title = title.string("userPreferred", title.string("romaji", "Unknown")),
            romajiTitle = title.string("romaji").ifBlank { null },
            nativeTitle = title.string("native").ifBlank { null },
            coverUrl = media.obj("coverImage")?.string("large")?.ifBlank { null },
            bannerUrl = media.string("bannerImage").ifBlank { null },
            format = media.string("format").ifBlank { null },
            episodes = media.int("episodes").takeIf { it > 0 },
            duration = media.int("duration").takeIf { it > 0 },
            status = media.string("status").ifBlank { null },
            season = media.string("season").ifBlank { null },
            seasonYear = media.int("seasonYear").takeIf { it > 0 },
            meanScore = media.int("meanScore").takeIf { it > 0 },
            popularity = media.int("popularity").takeIf { it > 0 },
            synopsis = media.string("description").ifBlank { null },
            genres = media.array("genres").mapNotNull { it.jsonPrimitive.contentOrNull },
            tags = media.array("tags").mapNotNull { it.jsonObjectOrNull()?.string("name")?.ifBlank { null } },
            trailerUrl = when (trailer?.string("site")) {
                "youtube" -> "https://www.youtube.com/watch?v=${trailer.string("id")}"
                else -> trailer?.string("id")?.ifBlank { null }
            },
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()


    private fun createFuzzyDate(dateValue: Long): FuzzyDateInput {
        // all absent/null
        if (dateValue == 0L) return FuzzyDateInput()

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
