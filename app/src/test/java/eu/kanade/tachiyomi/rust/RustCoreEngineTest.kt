package eu.kanade.tachiyomi.rust

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RustCoreEngineTest {
    @Test
    fun `lifecycle sync trigger distinguishes launch from resume`() {
        // On the first process start, app-start owns the trigger.
        assertTrue(RustCoreEngine.evaluateLifecycleSyncTriggerKotlin(
            isResume = false,
            syncEnabled = true,
            syncOnAppResume = false,
            syncOnAppStart = true,
        ))
        assertFalse(RustCoreEngine.evaluateLifecycleSyncTriggerKotlin(
            isResume = false,
            syncEnabled = true,
            syncOnAppResume = true,
            syncOnAppStart = false,
        ))

        // Later ON_START events are resumes and must not replay the launch trigger.
        assertTrue(RustCoreEngine.evaluateLifecycleSyncTriggerKotlin(
            isResume = true,
            syncEnabled = true,
            syncOnAppResume = true,
            syncOnAppStart = false,
        ))
        assertFalse(RustCoreEngine.evaluateLifecycleSyncTriggerKotlin(
            isResume = true,
            syncEnabled = true,
            syncOnAppResume = false,
            syncOnAppStart = true,
        ))
        assertFalse(RustCoreEngine.evaluateLifecycleSyncTriggerKotlin(
            isResume = true,
            syncEnabled = false,
            syncOnAppResume = true,
            syncOnAppStart = true,
        ))
    }

    @Test
    fun `library format classifiers preserve precedence`() {
        assertEquals(listOf(0, 1, 2, 3, 4), listOf("OVA movie", "OVA", "web special", "especial", "unknown").map { RustCoreEngine.classifyLibraryFormatKotlin(it, true) })
        assertEquals(listOf(5, 6, 7, 8, 9), listOf("light novel webtoon", "manhua novel", "light novel", "one-shot", "unknown").map { RustCoreEngine.classifyLibraryFormatKotlin(it, false) })
    }


    @Test
    fun `tracker status mapping matches native contract and JVM fallback`() {
        val cases = listOf(
            Triple(1L, 1L, 0), Triple(1L, 11L, 1), Triple(1L, 7L, 2), Triple(1L, 17L, 3),
            Triple(1L, 6L, 4), Triple(1L, 16L, 5), Triple(2L, 6L, 2), Triple(2L, 16L, 3),
            Triple(3L, 15L, 5), Triple(4L, 6L, 2), Triple(5L, 3L, 0), Triple(5L, 1L, 4),
            Triple(6L, 2L, 0), Triple(6L, 3L, 7), Triple(7L, 0L, 0), Triple(7L, 4L, 6),
            Triple(101L, 1L, 1), Triple(101L, 5L, 5), Triple(200L, 11L, 1), Triple(200L, 15L, 5),
        )
        for ((tracker, status, expected) in cases) {
            assertEquals(expected, RustCoreEngine.parseTrackerStatusKotlin(tracker, status))
        }
        assertEquals(-1, RustCoreEngine.parseTrackerStatusKotlin(999L, 1L))
        assertEquals(-1, RustCoreEngine.parseTrackerStatusKotlin(6L, 1L))
    }

    @Test
    fun `continuous tracker progress stops at first unread entry`() {
        assertEquals(2.0, RustCoreEngine.continuousProgressKotlin(
            doubleArrayOf(1.0, 2.0, 3.0, 4.0), intArrayOf(1, 1, 0, 1),
        ))
        assertEquals(0.0, RustCoreEngine.continuousProgressKotlin(doubleArrayOf(1.0, 2.0), intArrayOf(0, 1)))
        assertEquals(1.0, RustCoreEngine.continuousProgressKotlin(doubleArrayOf(1.0, 2.0), intArrayOf(1)))
        assertEquals(0.0, RustCoreEngine.continuousProgressKotlin(doubleArrayOf(Double.NaN, 2.0), intArrayOf(1, 1)))
        assertEquals(1.0, RustCoreEngine.continuousProgressKotlin(doubleArrayOf(1.0, Double.POSITIVE_INFINITY, 3.0), intArrayOf(1, 1, 1)))
        assertEquals(1.0, RustCoreEngine.continuousProgressKotlin(doubleArrayOf(1.0, Double.NaN, 3.0), intArrayOf(1, 1, 1)))
        assertEquals(0.0, RustCoreEngine.continuousProgressKotlin(doubleArrayOf(), intArrayOf()))
    }

    @Test
    fun `eligible tracker planner preserves login and progress guard semantics`() {
        assertArrayEquals(intArrayOf(0, 3), RustCoreEngine.planEligibleTrackerIndicesKotlin(
            intArrayOf(1, 1, 0, 1), doubleArrayOf(2.0, 5.0, 0.0, 1.0), 3.0,
        ))
        assertArrayEquals(intArrayOf(0), RustCoreEngine.planEligibleTrackerIndicesKotlin(
            intArrayOf(1), doubleArrayOf(2.0), Double.NaN,
        ))
        assertArrayEquals(intArrayOf(), RustCoreEngine.planEligibleTrackerIndicesKotlin(
            intArrayOf(0), doubleArrayOf(0.0), 1.0,
        ))
    }

    @Test
    fun `tracker progress planner selects only unseen entries up to remote progress`() {
        assertArrayEquals(intArrayOf(1, 2), RustCoreEngine.planTrackProgressUpdateIndicesKotlin(
            doubleArrayOf(1.0, 2.0, 3.0, 4.0), intArrayOf(1, 0, 0, 1), 3.0,
        ))
        assertArrayEquals(intArrayOf(), RustCoreEngine.planTrackProgressUpdateIndicesKotlin(
            doubleArrayOf(1.0, 2.0), intArrayOf(0, 0), Double.NaN,
        ))
        assertArrayEquals(intArrayOf(0), RustCoreEngine.planTrackProgressUpdateIndicesKotlin(
            doubleArrayOf(1.0, Double.NaN, 3.0), intArrayOf(0, 0, 0), 2.0,
        ))
    }

    @Test
    fun `Android startup contract rejects a missing native engine on the host JVM`() {
        assertFalse(RustCoreEngine.isNativeActive)
        val error = try {
            RustCoreEngine.requireNative()
            null
        } catch (failure: IllegalStateException) {
            failure
        }
        assertTrue(error != null, "Startup must reject a missing Rust native library")
        assertTrue(error?.message?.contains("refusing to start without the native backend") == true)
    }

    @Test
    fun `library string grouping selection matches exact tags and preserves order`() {
        assertArrayEquals(intArrayOf(0, 2), RustCoreEngine.filterLibraryStringIndicesKotlin(listOf("Action", "Drama", "Action", "Comedy"), "Action"))
        assertArrayEquals(intArrayOf(), RustCoreEngine.filterLibraryStringIndicesKotlin(listOf("Action"), "action"))
        assertArrayEquals(intArrayOf(), RustCoreEngine.filterLibraryStringIndicesKotlin(emptyList(), "Action"))
    }

    @Test
    fun `library numeric grouping selection preserves original item order`() {
        assertArrayEquals(
            intArrayOf(1, 4),
            RustCoreEngine.filterLibraryValueIndicesKotlin(longArrayOf(9, 4, 9, 2, 4), 4L),
        )
        assertArrayEquals(
            intArrayOf(),
            RustCoreEngine.filterLibraryValueIndicesKotlin(longArrayOf(1, 2, 3), 99L),
        )
        assertArrayEquals(
            intArrayOf(),
            RustCoreEngine.filterLibraryValueIndicesKotlin(longArrayOf(), 1L),
        )
    }

    @Test
    fun `backup restore ordering puts new entries first and newest first`() {
        val result = RustCoreEngine.sortBackupEntryIndicesKotlin(
            backupSourceIds = longArrayOf(1, 1, 2, 1, 2),
            backupUrls = arrayOf("old", "new", "local", "same", "new2"),
            backupModifiedAt = longArrayOf(10, 30, 100, 30, 20),
            localSourceIds = longArrayOf(1, 2),
            localUrls = arrayOf("same", "local"),
        )
        assertArrayEquals(intArrayOf(1, 4, 0, 2, 3), result)
    }

    @Test
    fun `library category selection matches direct and global include exclude semantics`() {
        assertArrayEquals(
            intArrayOf(0, 2),
            RustCoreEngine.filterLibraryCategoryIndicesKotlin(
                longArrayOf(1, 2, 1, 3), 1L, longArrayOf(2), longArrayOf(1),
            ),
        )
        assertArrayEquals(
            intArrayOf(1, 3),
            RustCoreEngine.filterLibraryCategoryIndicesKotlin(
                longArrayOf(1, 2, 3, 2, 4), -1L, longArrayOf(2, 3), longArrayOf(3),
            ),
        )
        assertArrayEquals(
            intArrayOf(0, 2),
            RustCoreEngine.filterLibraryCategoryIndicesKotlin(
                longArrayOf(1, 2, 3), -1L, longArrayOf(), longArrayOf(2),
            ),
        )
        assertArrayEquals(
            intArrayOf(),
            RustCoreEngine.filterLibraryCategoryIndicesKotlin(
                longArrayOf(), -1L, longArrayOf(), longArrayOf(),
            ),
        )
    }

    @Test
    fun `planChapterSync Kotlin fallback preserves first matches and original URL retention`() {
        val plan = RustCoreEngine.planChapterSyncKotlin(
            matchSourceUrls = listOf("new", "existing", "shared"),
            retainedSourceUrls = listOf("existing", "shared"),
            dbUrls = listOf("existing", "removed", "shared", "shared"),
        )

        assertArrayEquals(intArrayOf(-1, 0, 2, 0, 1, 0, 0), plan)
        assertArrayEquals(
            intArrayOf(-1, 1),
            RustCoreEngine.planChapterSyncKotlin(listOf("fresh"), listOf("fresh"), emptyList()),
        )
    }
    @Test
    fun `planSeasonSync Kotlin fallback preserves first matches and removal flags`() {
        val plan = RustCoreEngine.planSeasonSyncKotlin(
            sourceUrls = listOf("new", "existing", "shared"),
            dbUrls = listOf("existing", "removed", "shared", "shared"),
        )

        assertArrayEquals(intArrayOf(-1, 0, 2, 0, 1, 0, 0), plan)
        assertArrayEquals(intArrayOf(1), RustCoreEngine.planSeasonSyncKotlin(emptyList(), listOf("gone")))
        assertArrayEquals(intArrayOf(-1), RustCoreEngine.planSeasonSyncKotlin(listOf("fresh"), emptyList()))
    }

    @Test
    fun `related anime planning deduplicates within groups excludes current and applies per group limit`() {
        val plan = RustCoreEngine.planRelatedAnimeGroupsKotlin(
            groupSizes = intArrayOf(5, 2, 1),
            urls = listOf("self", "a", "a", "b", "c", "self", "d", "self"),
            currentUrl = "self",
            maxPerGroup = 2,
        )
        assertArrayEquals(intArrayOf(2, 0, 2, 1, 3, 1, 1, 6), plan)
        assertArrayEquals(
            intArrayOf(0),
            RustCoreEngine.planRelatedAnimeGroupsKotlin(intArrayOf(), emptyList(), "self", 10),
        )
        assertArrayEquals(
            intArrayOf(0),
            RustCoreEngine.planRelatedAnimeGroupsKotlin(intArrayOf(1), listOf("a"), "self", 0),
        )
    }

    @Test
    fun `fuzzyScore matches exact prefix substring and ranks above mid-title match`() {
        val exact = RustCoreEngine.fuzzyScore("naruto", "Naruto")
        val prefix = RustCoreEngine.fuzzyScore("naruto", "Naruto Shippuden")
        val midWordBoundary = RustCoreEngine.fuzzyScore("naruto", "Boruto: Naruto Next Generations")
        val unrelated = RustCoreEngine.fuzzyScore("naruto", "Bleach")

        assertEquals(1.0f, exact, 0.0001f)
        assertTrue(prefix > midWordBoundary, "prefix ($prefix) should beat mid ($midWordBoundary)")
        assertTrue(midWordBoundary >= 0.85f, "mid word-boundary score was $midWordBoundary")
        assertTrue(unrelated < 0.55f, "unrelated score was $unrelated")
    }

    @Test
    fun `fuzzyScore supports multi-token typos compact punctuation and Unicode`() {
        assertTrue(RustCoreEngine.fuzzyScore("attack titan", "Attack on Titan") >= 0.85f)
        assertTrue(RustCoreEngine.fuzzyScore("fireren", "Sousou no Frieren") >= 0.70f)
        assertTrue(RustCoreEngine.fuzzyScore("steinsgate", "Steins;Gate") >= 0.90f)
        assertTrue(RustCoreEngine.fuzzyScore("CAFÉ", "café terrace") >= 0.85f)
        assertTrue(RustCoreEngine.fuzzyScore("進撃", "進撃の巨人") >= 0.85f)
    }

    @Test
    fun `fuzzyScore honors negative exclusions unless escaped`() {
        assertEquals(0.0f, RustCoreEngine.fuzzyScore("naruto -boruto", "Boruto: Naruto Next Generations"))
        assertTrue(RustCoreEngine.fuzzyScore("naruto -boruto", "Naruto Shippuden") >= 0.85f)
        assertTrue(RustCoreEngine.fuzzyScore("\\-zero", "Re:-Zero") >= 0.85f)
        assertEquals(0.0f, RustCoreEngine.fuzzyScore("-filler", "Naruto"))
        assertEquals(0.0f, RustCoreEngine.fuzzyScore("   ", "Naruto"))
    }

    @Test
    fun `rankIndices sorts descending by relevance and breaks ties stably`() {
        val candidates = listOf(
            "Boruto: Naruto Next Generations",
            "Bleach",
            "Naruto Shippuden",
            "Naruto",
        )
        assertArrayEquals(intArrayOf(3, 2, 0), RustCoreEngine.rankIndices("naruto", candidates, 0.62f))

        val ties = listOf("One Piece", "One Piece", "One Piece")
        assertArrayEquals(intArrayOf(0, 1, 2), RustCoreEngine.rankIndices("one piece", ties, 0.5f))
        assertArrayEquals(intArrayOf(), RustCoreEngine.rankIndices("", candidates, 0.0f))
    }

    @Test
    fun `canonicalTitle strips brackets season part cour noise and normalizes punctuation`() {
        assertEquals(
            "frieren beyond journeys end",
            RustCoreEngine.canonicalTitle("[SubsPlease] Frieren: Beyond Journey's End (2023) - Season 1"),
        )
        assertEquals(
            "attack on titan",
            RustCoreEngine.canonicalTitle("Attack on Titan Season 3 Part 2 (Final)"),
        )
        assertEquals(
            "jujutsu kaisen",
            RustCoreEngine.canonicalTitle("Jujutsu Kaisen 2nd Season Cour 1"),
        )
        assertEquals(
            "bleach thousand year blood war",
            RustCoreEngine.canonicalTitle("Bleach: Thousand-Year Blood War Part II"),
        )
        assertEquals(
            "solo leveling",
            RustCoreEngine.canonicalTitle("[[Group]] Solo Leveling (2024) (TV) Season 2"),
        )
        assertEquals("mob psycho 100", RustCoreEngine.canonicalTitle("Mob Psycho 100"))
        assertEquals("steins gate 0", RustCoreEngine.canonicalTitle("Steins;Gate 0"))
        assertEquals("café terrace", RustCoreEngine.canonicalTitle("Café Terrace!!"))
        assertEquals("進撃の巨人", RustCoreEngine.canonicalTitle("進撃の巨人 (2013)"))
        assertEquals("title with unclosed bracket", RustCoreEngine.canonicalTitle("Title with (unclosed bracket"))
        assertEquals("", RustCoreEngine.canonicalTitle("   "))
    }

    @Test
    fun `fastHash64 matches Rust FNV-1a fmix64 reference vector deterministically`() {
        val h1 = RustCoreEngine.fastHash64("Frieren: Beyond Journey's End")
        val h2 = RustCoreEngine.fastHash64("Frieren: Beyond Journey's End")
        val h3 = RustCoreEngine.fastHash64("Frieren: Beyond Journey's End ")

        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertNotEquals(RustCoreEngine.fastHash64("a"), RustCoreEngine.fastHash64("b"))
        // Exact 64-bit golden vector verified against cargo test in rust/animetail_core
        assertEquals(0x040f_ae6f_1cc5_549aL, RustCoreEngine.fastHash64("animetail"))
    }

    private data class TestEntry(val title: String, val tags: Set<String> = emptySet())

    @Test
    fun `filterAndRankByRelevance preserves exact matches sorts by relevance and honors exclusions`() {
        val items = listOf(
            TestEntry("Boruto: Naruto Next Generations", setOf("Action")),
            TestEntry("Bleach", setOf("Action")),
            TestEntry("Narutp Chronicle", setOf("Action")),
            TestEntry("Naruto Shippuden", setOf("Action")),
            TestEntry("Naruto", setOf("Comedy")),
        )

        val ranked = RustCoreEngine.filterAndRankByRelevance(
            query = "naruto",
            items = items,
            minScore = 0.62f,
            titleSelector = { it.title },
            exactMatchPredicate = { it.title.contains("naruto", ignoreCase = true) },
            exactTitlePredicate = { it.title.contains("naruto", ignoreCase = true) },
            negativeExclusionPredicate = { !it.tags.contains("Comedy") },
        ).map { it.title }

        // Exact title matches ordered by Rust score ("Naruto", "Naruto Shippuden", "Boruto...")
        // followed by typo fuzzy match ("Narutp Chronicle")
        assertEquals(
            listOf(
                "Naruto",
                "Naruto Shippuden",
                "Boruto: Naruto Next Generations",
                "Narutp Chronicle",
            ),
            ranked,
        )

        // When negative exclusion blocks fuzzy match on Comedy item
        val withoutComedy = RustCoreEngine.filterAndRankByRelevance(
            query = "narutp",
            items = listOf(TestEntry("Naruto", setOf("Comedy")), TestEntry("Naruto Shippuden", setOf("Action"))),
            minScore = 0.62f,
            titleSelector = { it.title },
            exactMatchPredicate = { false },
            exactTitlePredicate = { false },
            negativeExclusionPredicate = { !it.tags.contains("Comedy") },
        ).map { it.title }
        assertEquals(listOf("Naruto Shippuden"), withoutComedy)
    }

    @Test
    fun `extractMediaNumber and naturalSortIndices match Rust backend semantics`() {
        assertEquals(12.5f, RustCoreEngine.extractMediaNumber("[SubsPlease] Frieren - 12.5 (1080p)"), 0.001f)
        assertEquals(17.0f, RustCoreEngine.extractMediaNumber("Attack on Titan S03E17 1080p"), 0.001f)
        assertEquals(42.0f, RustCoreEngine.extractMediaNumber("Ch. 42: Awakening"), 0.001f)
        assertEquals(108.0f, RustCoreEngine.extractMediaNumber("Episode 108 - Finale"), 0.001f)
        assertEquals(
            -1.0f,
            RustCoreEngine.extractMediaNumber("Episode 999999999999999999999999999999999999999"),
            0.001f,
        )
        assertEquals(-1.0f, RustCoreEngine.extractMediaNumber("Special OVA"), 0.001f)

        val items = listOf("Ep 10", "ep 2", "Ep 1", "Ep 100")
        assertArrayEquals(intArrayOf(2, 1, 0, 3), RustCoreEngine.naturalSortIndices(items))

        assertTrue(
            RustCoreEngine.matchesExtensionQuery(
                query = "aniwve",
                names = listOf("AniWave", "AniWaveTV"),
                urls = listOf("https://aniwave.to"),
                ids = listOf(12345L),
            ),
        )
        assertTrue(
            RustCoreEngine.matchesExtensionQuery(
                query = "12345",
                names = listOf("AniWave"),
                ids = listOf(12345L),
            ),
        )
        assertFalse(
            RustCoreEngine.matchesExtensionQuery(
                query = "mangadex",
                names = listOf("AniWave"),
                urls = listOf("https://aniwave.to"),
            ),
        )

        assertEquals("frieren beyond journeys end", RustCoreEngine.canonicalMatchKey("[SubsPlease] Frieren: Beyond Journey's End (2023)"))
        assertEquals("!!!", RustCoreEngine.canonicalMatchKey("!!!"))

        val historyEntries = listOf("Season 10" to 1.0, "Season 2" to 5.0, "Season 2" to 2.0)
        val sortedHistory = RustCoreEngine.naturalSortedBy(
            items = historyEntries,
            titleSelector = { it.first },
            secondaryNumberSelector = { it.second },
        )
        assertEquals(listOf("Season 2" to 2.0, "Season 2" to 5.0, "Season 10" to 1.0), sortedHistory)

        val remote = listOf(
            1L to "Boruto: Naruto Next Generations",
            2L to "Bleach",
            1L to "Boruto: Naruto Next Generations",
            3L to "Naruto",
        )
        val rankedRemote = RustCoreEngine.dedupeAndRankRemoteResults(
            query = "naruto",
            items = remote,
            remoteIdSelector = { it.first },
            titleSelector = { it.second },
        )
        assertEquals(listOf(3L to "Naruto", 1L to "Boruto: Naruto Next Generations", 2L to "Bleach"), rankedRemote)

        val parsedEpisodes = RustCoreEngine.batchParseEntryNumbers(
            mediaTitle = "Frieren",
            entryNames = listOf("[SubsPlease] Frieren - 01v2 (1080p)", "Frieren 12.5", "Ep 3"),
            existingNumbers = doubleArrayOf(-1.0, -1.0, 99.0),
            isAnime = true,
        )
        assertArrayEquals(doubleArrayOf(1.0, 12.5, 99.0), parsedEpisodes, 0.001)

        val sanitizedNativeEpisodes = RustCoreEngine.batchParseEntryNumbers(
            mediaTitle = "Frieren",
            entryNames = listOf("Episode 12", "Episode 13", "Episode 14"),
            existingNumbers = doubleArrayOf(Double.POSITIVE_INFINITY, Double.NaN, Double.NEGATIVE_INFINITY),
            isAnime = true,
        )
        assertArrayEquals(doubleArrayOf(12.0, 13.0, 14.0), sanitizedNativeEpisodes, 0.001)

        val sanitizedFallbackEpisodes = RustCoreEngine.batchParseEntryNumbersKotlin(
            mediaTitle = "Frieren",
            entryNames = listOf("Episode 12", "Episode 13", "Episode 14"),
            existingNumbers = doubleArrayOf(Double.POSITIVE_INFINITY, Double.NaN, Double.NEGATIVE_INFINITY),
            isAnime = true,
        )
        assertArrayEquals(doubleArrayOf(12.0, 13.0, 14.0), sanitizedFallbackEpisodes, 0.001)

        val genreCandidates = listOf(
            "Romance, Drama",
            "Action, Slice of Life",
            "Action, Fantasy, Adventure, Drama",
            "Fantasy, Adventure",
        )
        val rankedByGenre = RustCoreEngine.rankByGenreAffinity(
            targetGenres = "Action, Fantasy, Adventure",
            items = genreCandidates,
            genreSelector = { it },
        )
        assertEquals(
            listOf(
                "Action, Fantasy, Adventure, Drama",
                "Fantasy, Adventure",
                "Action, Slice of Life",
            ),
            rankedByGenre,
        )

        val topTags = RustCoreEngine.topTagCounts(
            rawTagLists = listOf("Action, Fantasy / Adventure", "action, Drama", "Fantasy, Sci-Fi", "Action"),
            topN = 2,
        )
        assertEquals(listOf("Action" to 3, "Fantasy" to 2), topTags)

        val hist = RustCoreEngine.scoreHistogram10(doubleArrayOf(8.5, 8.1, 10.0, 0.0, Double.NaN, 12.0, 1.0))
        assertEquals(mapOf(1 to 1, 8 to 2, 10 to 2), hist)

        val kotlinHist = RustCoreEngine.scoreHistogram10Kotlin(
            doubleArrayOf(8.5, 8.1, 10.0, 0.0, Double.NaN, 12.0, 1.0, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY),
        )
        assertArrayEquals(intArrayOf(1, 0, 0, 0, 0, 0, 0, 2, 0, 2), kotlinHist)

        val chapterTypes = RustCoreEngine.classifyChapterTypes(
            listOf("OP 1", "Part A", "Ending Credits", "Recap", "Mixed OP"),
        )
        assertArrayEquals(intArrayOf(1, 0, 2, 3, 4), chapterTypes)

        val pickedTrack = RustCoreEngine.pickPreferredTrackIndex(
            trackNames = listOf("English [Signs & Songs]", "English [Full Subtitles]", "Japanese"),
            trackLangs = listOf("eng", "eng", "jpn"),
            prefLangSpecs = listOf("eng|en|english|english"),
            whitelist = listOf("full"),
            blacklist = listOf("signs"),
        )
        assertEquals(1, pickedTrack)

        assertEquals(1, RustCoreEngine.classifyMediaKind("Your Name Movie", "Drama", "AnimePahe", true))
        assertEquals(2, RustCoreEngine.classifyMediaKind("Breaking Bad", "Drama", "TMDB", true))
        assertEquals(0, RustCoreEngine.classifyMediaKind("Frieren", "Fantasy", "AniWave", true))
        assertEquals(0, RustCoreEngine.classifyMediaKind("Frieren", "Fantasy", "AniWaveTV", true))
        assertEquals(2, RustCoreEngine.classifyMediaKind("Frieren", "Fantasy", "Viki TV", true))
        assertEquals(
            0,
            RustCoreEngine.classifyMediaKind("Your Lie in April", "Drama, Music, Romance", "AnimePahe", true),
        )
        assertEquals(
            2,
            RustCoreEngine.classifyMediaKind("Crash Landing on You", "Dorama, Romance", "AnimePahe", true),
        )
        assertEquals(4, RustCoreEngine.classifyMediaKind("Solo Leveling", "Manhwa, Action", "", false))
        assertEquals(7, RustCoreEngine.classifyMediaKind("Mushoku Tensei", "Light Novel", "", false))

        val mergedChapters = RustCoreEngine.mergeTimelineChapters(
            playerNames = listOf("Invalid NaN", "Part A", "Negative", "Beyond duration"),
            playerStarts = floatArrayOf(Float.NaN, 120f, -1f, 2000f),
            playerTypes = intArrayOf(0, 0, 0, 0),
            playerIndices = intArrayOf(0, 1, 2, 3),
            stampNames = listOf("Opening", "NaN stamp", "Reverse stamp"),
            stampStarts = doubleArrayOf(10.0, Double.NaN, 120.0),
            stampEnds = doubleArrayOf(100.0, 200.0, 100.0),
            stampTypes = intArrayOf(1, 1, 1),
            durationSec = 1420,
        )
        assertEquals(4, mergedChapters.size)
        assertEquals(10f, mergedChapters[1].start, 0.001f)
        assertEquals(-2, mergedChapters[1].index)

        val tick = RustCoreEngine.evaluatePlaybackTick(
            positionSec = 15f,
            durationSec = 1420f,
            chapterStarts = floatArrayOf(0f, 10f, 100f),
            chapterTypes = intArrayOf(0, 1, 0),
            introSkipEnabled = true,
            autoSkip = false,
            netflixStyle = true,
            waitingSkipIntro = 5,
            defaultWaitingTime = 5,
            watchedProgressThreshold = 0.85f,
        )
        assertEquals(1, tick.activeChapterIndex)
        assertEquals(2, tick.skipUiMode)
        assertEquals(4, tick.nextWaitingTime)

        val minCountdown = RustCoreEngine.evaluatePlaybackTick(
            positionSec = 15f,
            durationSec = 1420f,
            chapterStarts = floatArrayOf(0f, 10f, 100f),
            chapterTypes = intArrayOf(0, 1, 0),
            introSkipEnabled = true,
            autoSkip = false,
            netflixStyle = true,
            waitingSkipIntro = Int.MIN_VALUE,
            defaultWaitingTime = 5,
            watchedProgressThreshold = 0.85f,
        )
        assertEquals(Int.MIN_VALUE, minCountdown.nextWaitingTime)
    }

    @Test
    fun `evaluateABLoopToggle handles mark A, guard B, mark B, and clear`() {
        val markA = RustCoreEngine.evaluateABLoopToggle(null, null, 12.5)
        assertEquals(1, markA.action)
        assertEquals(12.5, markA.nextA!!, 0.0001)

        val guardB = RustCoreEngine.evaluateABLoopToggle(12.5, null, 10.0)
        assertEquals(0, guardB.action)

        val markB = RustCoreEngine.evaluateABLoopToggle(12.5, null, 25.0)
        assertEquals(2, markB.action)
        assertEquals(25.0, markB.nextB!!, 0.0001)

        val clear = RustCoreEngine.evaluateABLoopToggle(12.5, 25.0, 18.0)
        assertEquals(3, clear.action)
        assertEquals(null, clear.nextA)
        assertEquals(null, clear.nextB)
    }

    @Test
    fun `parseMpvConfOptionNames strips flags, ignores inactive profiles, and deduplicates`() {
        val conf = """
            # comment
              --no-hwdec
            profile = gpu-hq # inline comment
            [high-quality]
            demuxer-max-bytes=512M
            [default]
            sub-pos=95
            --sub-pos=80
        """.trimIndent()
        val opts = RustCoreEngine.parseMpvConfOptionNames(conf)
        assertEquals(setOf("hwdec", "profile", "sub-pos"), opts)
    }

    @Test
    fun `computeVideoOutAspect and override compute rotation and stretch ratios`() {
        val rot90 = RustCoreEngine.computeVideoOutAspect(16.0 / 9.0, 90)
        assertEquals(9.0 / 16.0, rot90, 0.0001)
        assertEquals(0.0, RustCoreEngine.computeVideoOutAspect(0.0, 0), 0.0001)

        val stretch = RustCoreEngine.computeVideoAspectOverride(2, 1920, 1080)
        assertEquals(1920.0 / 1080.0, stretch.videoAspectOverride, 0.0001)
        assertEquals(0.0, stretch.panscan, 0.0001)
    }

    @Test
    fun `gesture seek, boost volume, pinch zoom, and seek accumulation work identically`() {
        val seek = RustCoreEngine.evaluateHorizontalSeekDrag(100, 100f, 300f, 50f, 150f, 5f, 100)
        assertTrue(seek.shouldApply)
        assertEquals(115, seek.targetSec)
        assertEquals(15, seek.deltaFromStartSec)

        val boost = RustCoreEngine.evaluateVerticalDrag(
            isBrightness = false,
            origBrightness = 0.5f,
            origVol = 15,
            origMpvVol = 100,
            curVol = 15,
            curMpvVol = 100,
            maxVol = 15,
            boostCap = 50,
            startY = 0f,
            mpvStartY = 0f,
            curY = 400f,
            deltaY = -10f,
            sensPercent = 100,
        )
        assertEquals(2, boost.mode)
        assertTrue(boost.initMpvStartY)

        val zoom = RustCoreEngine.computePinchZoomLog2(0.0, 2.0f)
        assertEquals(1.0, zoom, 0.0001)

        val acc = RustCoreEngine.evaluateSeekAccumulation(50f, 1200f, 10, 15, isAbsolute = false)
        assertEquals(25, acc.nextAccum)
        assertTrue(acc.isForward)
        assertEquals(3, RustCoreEngine.evaluateHoldSpeedDrag(3, Float.NaN, 100f, 5))
        assertEquals(3, RustCoreEngine.evaluateHoldSpeedDrag(3, 100f, Float.POSITIVE_INFINITY, 5))
        assertEquals(0, RustCoreEngine.evaluateHoldSpeedDrag(-3, Float.NaN, 0f, 5))

        val invalidDrag = RustCoreEngine.evaluateHorizontalSeekDrag(
            100,
            100f,
            300f,
            Float.NaN,
            150f,
            5f,
            100,
        )
        assertFalse(invalidDrag.shouldApply)

        val extremeDrag = RustCoreEngine.evaluateHorizontalSeekDrag(
            Int.MIN_VALUE,
            1f,
            10f,
            0f,
            Float.MAX_VALUE,
            1f,
            100,
        )
        assertEquals(0, extremeDrag.targetSec)
        assertEquals(Int.MAX_VALUE, extremeDrag.deltaFromStartSec)

        val saturated = RustCoreEngine.evaluateSeekAccumulation(
            10f,
            100f,
            Int.MAX_VALUE,
            1,
            isAbsolute = false,
        )
        assertEquals(Int.MAX_VALUE, saturated.nextAccum)

        val nonFinitePosition = RustCoreEngine.evaluateSeekAccumulation(
            Float.NaN,
            100f,
            0,
            20,
            isAbsolute = true,
        )
        assertEquals(20, nonFinitePosition.nextAccum)
    }

    @Test
    fun `thumbnail tile lookup, hoster selection, playlist filter, lua parser, and completion work`() {
        val tileIdx = RustCoreEngine.findThumbnailTileIndex(longArrayOf(0L, 5000L, 10000L, 20000L), 12500L)
        assertEquals(2, tileIdx)
        assertEquals(-1, RustCoreEngine.findThumbnailTileIndex(longArrayOf(5000L), 1000L))

        val best = RustCoreEngine.selectBestHosterVideo(
            hosterIndices = intArrayOf(0, 0, 1),
            videoIndices = intArrayOf(0, 1, 0),
            preferred = intArrayOf(0, 1, 0),
            hasUrl = intArrayOf(1, 1, 1),
            states = intArrayOf(0, 3, 2),
        )
        assertEquals(Pair(0, 0), best)

        val kept = RustCoreEngine.filterPlaylistIndices(
            episodeIds = longArrayOf(10L, 20L, 30L),
            flagsBitmask = intArrayOf(1, 0, 1),
            selectedEpisodeId = 20L,
            unseenMode = 1,
            downloadedMode = 0,
            bookmarkedMode = 0,
            fillermarkedMode = 0,
        )
        assertEquals(listOf(0, 2, 1), kept.toList())

        val lua = RustCoreEngine.parseLuaInvocation("user-data/aniyomi/seek_by_with_text", "\"15|Skip +15s\"")
        assertEquals(10, lua.opCode)
        assertEquals(listOf("15", "Skip +15s"), lua.args)

        val post = RustCoreEngine.evaluatePostCompleteDecisions(
            currentEpIdx = 3,
            playlistLen = 10,
            removeAfterSeenSlots = 2,
            downloadAheadAmount = 3,
            incognito = false,
            hasTrackers = true,
            autoUpdateTrack = true,
            markDupEnabled = true,
            isNetworkStream = false,
        )
        assertTrue(post.shouldUpdateTrack)
        assertEquals(1, post.deleteTargetIndex)
        assertTrue(post.shouldMarkDuplicates)
        assertTrue(post.canDownloadAhead)
        assertEquals(85, RustCoreEngine.computeSkipIntroLength(85, 0, false))
        assertEquals(0, RustCoreEngine.computeSkipIntroLength(85, 60, true))
    }

    @Test
    fun `library filtering, sorting, and update restriction evaluation work via RustEngine`() {
        val kept = RustCoreEngine.filterLibraryIndices(
            flagsBitmask = intArrayOf(0b000011, 0b000111, 0b010010, 0b100001),
            filterModes = intArrayOf(1, 1, 0, 0, 0, 0, 0),
            itemTrackMasks = longArrayOf(0b01L, 0b10L, 0b01L, 0b01L),
            includedTrackMask = 0b01L,
            excludedTrackMask = 0b10L,
        )
        assertEquals(listOf(0), kept.toList())

        val z = longArrayOf(0L, 0L, 0L)
        val f = doubleArrayOf(0.0, 0.0, 0.0)
        val asc = RustCoreEngine.sortLibraryIndices(
            titles = listOf("Beta", "Alpha", "Zero"),
            lastViewed = z,
            lastUpdate = z,
            unviewedCount = longArrayOf(5L, 2L, 0L),
            totalCount = z,
            latestUpload = z,
            fetchedAt = z,
            dateAdded = z,
            trackerScore = f,
            airingAt = z,
            sortType = 3,
            ascending = true,
        )
        assertEquals(listOf(1, 0, 2), asc.toList())

        val desc = RustCoreEngine.sortLibraryIndices(
            titles = listOf("Beta", "Alpha", "Zero"),
            lastViewed = z,
            lastUpdate = z,
            unviewedCount = longArrayOf(5L, 2L, 0L),
            totalCount = z,
            latestUpload = z,
            fetchedAt = z,
            dateAdded = z,
            trackerScore = f,
            airingAt = z,
            sortType = 3,
            ascending = false,
        )
        assertEquals(listOf(0, 1, 2), desc.toList())

        val updateRes = RustCoreEngine.evaluateLibraryUpdateFilters(
            flagsBitmask = intArrayOf(0b00000, 0b00011, 0b00101, 0b01001, 0b10001, 0b00001),
            restrictionsMask = 0b1111,
        )
        assertEquals(listOf(1, 2, 3, 4, 5, 0), updateRes.toList())
    }

    @Test
    fun `reader filtering, page tick, download scheduling, and updates selection work via RustEngine`() {
        val keptChapters = RustCoreEngine.filterReaderChapterIndices(
            chapterIds = longArrayOf(1L, 2L, 3L),
            flagsBitmask = intArrayOf(1, 0, 1),
            selectedChapterId = 1L,
            skipRead = true,
            skipFiltered = false,
            downloadedOnly = false,
            unreadMode = 0,
            downloadedMode = 0,
            bookmarkedMode = 0,
        )
        assertEquals(listOf(1, 0), keptChapters.toList())

        val tick = RustCoreEngine.evaluateReaderPageTick(
            pageIndex = 19,
            pageNumber = 20,
            totalPages = 20,
            pageHasError = false,
            incognito = false,
            removeAfterReadSlots = 2,
            downloadAheadAmount = 3,
            currentChapIdx = 5,
            totalChapters = 10,
            isDownloadedLoader = true,
            markDupEnabled = true,
        )
        assertTrue(tick.shouldSaveProgress)
        assertTrue(tick.markComplete)
        assertEquals(3, tick.deleteTargetIndex)
        assertTrue(tick.shouldDownloadAhead)

        val extremeCleanup = RustCoreEngine.evaluateReaderPageTick(
            pageIndex = 19,
            pageNumber = 20,
            totalPages = 20,
            pageHasError = false,
            incognito = false,
            removeAfterReadSlots = Int.MAX_VALUE,
            downloadAheadAmount = 0,
            currentChapIdx = Int.MIN_VALUE,
            totalChapters = 10,
            isDownloadedLoader = false,
            markDupEnabled = false,
        )
        assertEquals(-1, extremeCleanup.deleteTargetIndex)

        val dlIndices = RustCoreEngine.selectActiveDownloadIndices(
            sourceIds = longArrayOf(10L, 10L, 10L, 20L, 30L, 40L),
            statuses = intArrayOf(1, 1, 1, 2, 1, 1),
            maxActiveStatus = 2,
            maxSources = 2,
            maxPerSource = 2,
        )
        assertEquals(listOf(0, 1, 3), dlIndices.toList())

        val shift1 = RustCoreEngine.computeShiftSelectionRange(
            itemIds = longArrayOf(100L, 101L, 102L, 103L, 104L),
            selectedIds = longArrayOf(),
            selectedIndex = 1,
            selected = true,
            fromLongPress = true,
            startPos = -1,
            endPos = -1,
        )
        assertEquals(1, shift1.newStartPos)
        assertEquals(setOf(101L), shift1.selectedIds)

        val shift2 = RustCoreEngine.computeShiftSelectionRange(
            itemIds = longArrayOf(100L, 101L, 102L, 103L, 104L),
            selectedIds = shift1.selectedIds.toLongArray(),
            selectedIndex = 4,
            selected = true,
            fromLongPress = true,
            startPos = shift1.newStartPos,
            endPos = shift1.newEndPos,
        )
        assertEquals(4, shift2.newEndPos)
        assertEquals(setOf(101L, 102L, 103L, 104L), shift2.selectedIds)
    }

    @Test
    fun `entries filtering, duplicate chapter removal, feed sorting, sync merge, and aniskip parsing work via RustEngine`() {
        val keptEp = RustCoreEngine.filterAndSortMediaItems(
            flagsBitmask = intArrayOf(0b1001, 0b1000, 0b0001),
            filterModes = intArrayOf(1, 0, 0, 0),
            sortType = 0,
            sortDescending = true,
            sourceOrders = longArrayOf(30L, 10L, 20L),
            numbers = doubleArrayOf(1.0, 2.0, 3.0),
            uploadDates = longArrayOf(0L, 0L, 0L),
            names = emptyList(),
        )
        assertEquals(listOf(2, 0), keptEp.toList())

        val dedup = RustCoreEngine.removeDuplicateChapterIndices(
            chapterNumbers = doubleArrayOf(1.0, 1.0, 2.0, 2.0),
            chapterIds = longArrayOf(10L, 11L, 20L, 21L),
            scanlators = listOf("GroupA", "GroupB", "GroupA", "GroupB"),
            currentChapterId = 11L,
            currentScanlator = "GroupA",
        )
        assertEquals(listOf(1, 2), dedup.toList())

        val feeds = RustCoreEngine.filterAndSortFeedSources(
            sourceIds = longArrayOf(1L, 2L, 3L),
            names = listOf("Zeta", "Alpha", "Beta"),
            langs = listOf("en", "en", "jp"),
            enabledLangs = setOf("en"),
            disabledIds = emptySet(),
            pinnedIds = setOf(1L),
        )
        assertEquals(listOf(0, 1), feeds.toList())

        val merged = RustCoreEngine.mergeVersionedKeyPairs(
            localKeys = listOf("a", "b"),
            localVersions = longArrayOf(5L, 2L),
            remoteKeys = listOf("b", "c"),
            remoteVersions = longArrayOf(9L, 1L),
            strictGt = false,
        )
        assertEquals(3, merged.size)
        assertEquals(0, merged[0].choice)
        assertEquals(3, merged[1].choice)
        assertEquals(1, merged[2].choice)

        val restore = RustCoreEngine.resolveRestoreItemStates(
            localUrls = listOf("u1", "u2"),
            localFlags = intArrayOf(0b1001, 0b0010),
            localCompHashes = longArrayOf(11L, 22L),
            remoteUrls = listOf("u1", "u2", "u3"),
            remoteFlags = intArrayOf(0b0000, 0b0001, 0b0000),
            remoteCompHashes = longArrayOf(99L, 88L, 77L),
            isSync = false,
        )
        assertEquals(2, restore[0].action)
        assertTrue(restore[0].nextSeenOrRead)
        assertTrue(restore[0].useLocalPos)
        assertEquals(1, restore[2].action)

        val aniJson = """
            {
                "found" : true,
                "note": "ignore { braces } and escaped quote: \"",
                "results": [
                    {"skipType":"op","interval":{"startTime":85.5e0,"endTime":175.0},"note":"} ] {"},
                    {"skipType":"ed","interval":{"startTime":-1,"endTime":4}},
                    {"skipType":"ed","interval":{"startTime":180,"endTime":200}}
                ]
            }
        """.trimIndent()
        val stamps = RustCoreEngine.parseAniSkipResponse(aniJson)
        assertEquals(2, stamps.size)
        assertEquals(0, stamps[0].skipTypeCode)
        assertEquals(85.5, stamps[0].startTime, 0.001)
        assertEquals(175.0, stamps[0].endTime, 0.001)
        assertEquals(1, stamps[1].skipTypeCode)
        assertTrue(
            RustCoreEngine.parseAniSkipResponse("""{"found":false,"results":[]}""").isEmpty(),
        )
        assertEquals(
            52991L,
            RustCoreEngine.extractAnilistMalId(
                """{"note":"\"idMal\":123","data":{"Media":{"idMal" : 52991}}}""",
            ),
        )
        assertEquals(0L, RustCoreEngine.extractAnilistMalId("""{"note":"\"idMal\":12"}"""))
    }

    @Test
    fun `startup plan, image loader config, chromium stack check, and lifecycle sync work via RustEngine`() {
        val plan1 = RustCoreEngine.evaluateStartupPlan(
            sdkInt = 28,
            packageName = "app.pkg",
            processName = "app.pkg:webview",
            isDebugBuild = false,
            verboseLogging = false,
            syncEnabled = true,
            syncOnAppStart = true,
        )
        assertTrue(plan1.useWebviewSuffix)
        assertTrue(plan1.installConscrypt)
        assertEquals(2, plan1.logPriorityCode)
        assertTrue(plan1.shouldSyncOnStart)

        val img = RustCoreEngine.evaluateImageLoaderConfig(
            animatorDurationScale = 0.5f,
            isLowRam = true,
            verboseLogging = true,
        )
        assertEquals(150, img.crossfadeMs)
        assertTrue(img.allowRgb565)
        assertTrue(img.enableDebugLogger)

        assertTrue(
            RustCoreEngine.shouldSpoofChromiumPackageName(
                listOf("java.lang.Thread", "org.chromium.base.BuildInfo"),
                listOf("getStackTrace", "getPackageName"),
            ),
        )
        assertTrue(RustCoreEngine.evaluateLifecycleSyncTrigger(isStart = true, syncEnabled = true, syncOnAppResume = true, syncOnAppStart = false))
    }

    @Test
    fun `batch fuzzy scores match scalar scoring and preserve candidate order`() {
        val candidates = arrayOf("Naruto", "Naruto Shippuden", "", "Bleach")
        val batch = RustCoreEngine.batchFuzzyScores("naruto", candidates)
        assertEquals(candidates.size, batch.size)
        candidates.forEachIndexed { index, candidate ->
            assertEquals(RustCoreEngine.fuzzyScore("naruto", candidate), batch[index], 0.0001f)
        }
        assertArrayEquals(FloatArray(candidates.size), RustCoreEngine.batchFuzzyScores("", candidates), 0.0001f)
    }

    @Test
    fun `batchCanonicalHashes and filterHistoryIndices match Rust semantics`() {
        val hashes = RustCoreEngine.batchCanonicalHashes(
            listOf("[SubsPlease] Frieren (2023)", "Frieren - Season 1", "Mob Psycho 100"),
        )
        assertEquals(3, hashes.size)
        assertEquals(hashes[0], hashes[1])
        assertTrue(hashes[0] != hashes[2])

        val days = longArrayOf(100L, Long.MIN_VALUE, Long.MIN_VALUE, 95L, Long.MIN_VALUE, 80L, Long.MIN_VALUE)
        assertEquals(listOf(0, 1, 2, 3, 4), RustCoreEngine.filterHistoryIndices(days, 95L).toList())
        assertEquals(listOf(0, 1, 2), RustCoreEngine.filterHistoryIndices(days, 100L).toList())
        assertTrue(RustCoreEngine.filterHistoryIndices(days, 101L).isEmpty())
    }

    @Test
    fun `main activity splash, changelog, and intent routing work via RustEngine`() {
        assertFalse(RustCoreEngine.evaluateSplashKeepOnScreen(300L, ready = true))
        assertTrue(RustCoreEngine.evaluateSplashKeepOnScreen(1200L, ready = false))
        assertFalse(RustCoreEngine.evaluateSplashKeepOnScreen(2000L, ready = true))
        assertFalse(RustCoreEngine.evaluateSplashKeepOnScreen(3000L, ready = false))
        assertTrue(RustCoreEngine.shouldShowChangelog(didMigration = true, isDebug = false))
        assertFalse(RustCoreEngine.shouldShowChangelog(didMigration = true, isDebug = true))

        val res = RustCoreEngine.resolveMainIntent(
            action = "android.intent.action.SEARCH",
            mimeType = "",
            dataScheme = "",
            dataHost = "",
            dataUri = "",
            hasVideoExt = false,
            shortcutKind = 0,
            hasMangaExtra = false,
            hasAnimeExtra = false,
            searchQuery = "Frieren",
            searchFilter = "",
            searchType = "ANIME",
        )
        assertEquals(9, res.opCode)
        assertEquals(listOf("ANIME", "Frieren"), res.args)

        val extStore = RustCoreEngine.resolveMainIntent(
            action = "android.intent.action.VIEW",
            mimeType = "",
            dataScheme = "animetail",
            dataHost = "extension-store",
            dataUri = "animetail://extension-store?url=x",
            hasVideoExt = false,
            shortcutKind = 0,
            hasMangaExtra = false,
            hasAnimeExtra = false,
            searchQuery = "",
            searchFilter = "",
            searchType = "",
        )
        assertEquals(14, extStore.opCode)
    }

    @Test
    fun `storage path sanitization and deep migration search work via RustEngine`() {
        assertEquals("(invalid)", RustCoreEngine.buildValidFilename("  ...  "))
        assertEquals("Re_Zero _ Ep_1_", RustCoreEngine.buildValidFilename("Re:Zero / Ep*1?"))
        assertEquals("e980b2e69283", RustCoreEngine.buildValidFilename("進撃", 240, disallowNonAscii = true))

        val epName = RustCoreEngine.getMediaItemDirName(
            itemName = "Episode 12",
            scanlator = "SubsPlease",
            itemUrl = "https://ep/12",
            isManga = false,
            includeHash = true,
            disallowNonAscii = false,
        )
        assertTrue(epName.startsWith("SubsPlease_Episode 12_"))
        assertEquals(
            6,
            RustCoreEngine.getValidMediaDirNames("Ep 1", null, "https://ep/1", isManga = false, includeHash = true, disallowNonAscii = false).size,
        )
        val chNames = RustCoreEngine.getValidMediaDirNames(
            itemName = "Ch. 5",
            scanlator = "Scan",
            itemUrl = "https://ch/5",
            isManga = true,
            includeHash = true,
            disallowNonAscii = false,
        )
        assertEquals(10, chNames.size)
        assertTrue(chNames[1].endsWith(".cbz"))

        val cleaned = RustCoreEngine.cleanDeepSearchTitle("[Subs] Solo Leveling (TV) - Arise - глава 2")
        assertEquals("solo leveling arise", cleaned)
        assertEquals(
            listOf("solo leveling arise", "leveling arise", "leveling", "solo leveling", "solo"),
            RustCoreEngine.buildDeepSearchQueries(cleaned),
        )
    }


    @Test
    fun parseSeasonNumberUsesDomainCompatibleFallback() {
        assertEquals(2.0, RustCoreEngine.parseSeasonNumber("Boku no Hero Academia", "Boku.no.Hero.Academia.S02.1080p-ITH"))
        assertEquals(12.5, RustCoreEngine.parseSeasonNumber("One Piece", "One Piece 12.5"))
        assertEquals(12.97, RustCoreEngine.parseSeasonNumber("One Piece", "One Piece 12 special"))
        assertEquals(7.0, RustCoreEngine.parseSeasonNumber("Show", "Season 2", 7.0))
        assertEquals(-2.0, RustCoreEngine.parseSeasonNumber("Show", "Season 2", -2.0))
    }


    @Test
    fun batchSeasonRecognitionPreservesOrderAndExistingValues() {
        assertArrayEquals(
            doubleArrayOf(1.0, 8.0, -2.0),
            RustCoreEngine.batchParseSeasonNumbersKotlin(
                "Show",
                listOf("Show Season 1", "Show Season 2", "Show Season 3"),
                doubleArrayOf(-1.0, 8.0, -2.0),
            ),
            0.001,
        )
    }

}
