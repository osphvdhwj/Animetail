package eu.kanade.domain.track.store

import android.content.Context
import android.content.SharedPreferences
import eu.kanade.domain.track.anime.store.DelayedAnimeTrackingStore
import eu.kanade.domain.track.manga.store.DelayedMangaTrackingStore
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DelayedTrackingStoreTest {

    @Test
    fun `anime store rejects invalid incoming positions before writing`() {
        val preferences = FakeSharedPreferences()
        val store = DelayedAnimeTrackingStore(contextFor(animePreferences = preferences))

        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1.0).forEach {
            store.addAnime(trackId = 42L, lastEpisodeSeen = it)
        }

        assertTrue(preferences.all.isEmpty())
    }

    @Test
    fun `anime store replaces malformed prior progress with valid progress`() {
        val preferences = FakeSharedPreferences(mapOf("42" to "malformed"))
        val store = DelayedAnimeTrackingStore(contextFor(animePreferences = preferences))

        store.addAnime(trackId = 42L, lastEpisodeSeen = 2.5)

        assertEquals(2.5f, preferences.all["42"])
    }

    @Test
    fun `anime store never regresses valid queued progress`() {
        val preferences = FakeSharedPreferences(mapOf("42" to 4f))
        val store = DelayedAnimeTrackingStore(contextFor(animePreferences = preferences))

        store.addAnime(trackId = 42L, lastEpisodeSeen = 3.0)

        assertEquals(4f, preferences.all["42"])
    }

    @Test
    fun `anime store returns valid entries around malformed neighbors`() {
        val preferences = FakeSharedPreferences(
            linkedMapOf(
                "7" to 2.5f,
                "bad-key" to "4.0",
                "8" to "malformed",
                "9" to 3.5f,
            ),
        )
        val store = DelayedAnimeTrackingStore(contextFor(animePreferences = preferences))

        assertEquals(
            listOf(
                DelayedAnimeTrackingStore.DelayedAnimeTrackingItem(7L, 2.5f),
                DelayedAnimeTrackingStore.DelayedAnimeTrackingItem(9L, 3.5f),
            ),
            store.getAnimeItems(),
        )
    }

    @Test
    fun `manga store rejects invalid incoming positions before writing`() {
        val preferences = FakeSharedPreferences()
        val store = DelayedMangaTrackingStore(contextFor(mangaPreferences = preferences))

        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1.0).forEach {
            store.addManga(trackId = 42L, lastChapterRead = it)
        }

        assertTrue(preferences.all.isEmpty())
    }

    @Test
    fun `manga store replaces malformed prior progress with valid progress`() {
        val preferences = FakeSharedPreferences(mapOf("42" to "malformed"))
        val store = DelayedMangaTrackingStore(contextFor(mangaPreferences = preferences))

        store.addManga(trackId = 42L, lastChapterRead = 2.5)

        assertEquals(2.5f, preferences.all["42"])
    }

    @Test
    fun `manga store never regresses valid queued progress`() {
        val preferences = FakeSharedPreferences(mapOf("42" to 4f))
        val store = DelayedMangaTrackingStore(contextFor(mangaPreferences = preferences))

        store.addManga(trackId = 42L, lastChapterRead = 3.0)

        assertEquals(4f, preferences.all["42"])
    }

    @Test
    fun `manga store returns valid entries around malformed neighbors`() {
        val preferences = FakeSharedPreferences(
            linkedMapOf(
                "7" to 2.5f,
                "bad-key" to "4.0",
                "8" to "malformed",
                "9" to 3.5f,
            ),
        )
        val store = DelayedMangaTrackingStore(contextFor(mangaPreferences = preferences))

        assertEquals(
            listOf(
                DelayedMangaTrackingStore.DelayedTrackingItem(7L, 2.5f),
                DelayedMangaTrackingStore.DelayedTrackingItem(9L, 3.5f),
            ),
            store.getMangaItems(),
        )
    }

    private fun contextFor(
        animePreferences: SharedPreferences = FakeSharedPreferences(),
        mangaPreferences: SharedPreferences = FakeSharedPreferences(),
    ): Context = mockk<Context>().also { context ->
        every {
            context.getSharedPreferences("tracking_queue_anime", Context.MODE_PRIVATE)
        } returns animePreferences
        every {
            context.getSharedPreferences("tracking_queue_manga", Context.MODE_PRIVATE)
        } returns mangaPreferences
    }

    @Test
    fun `Anime and Manga queues isolate identical numeric track IDs`() {
        val animePreferences = FakeSharedPreferences()
        val mangaPreferences = FakeSharedPreferences()
        val context = contextFor(animePreferences, mangaPreferences)
        val animeStore = DelayedAnimeTrackingStore(context)
        val mangaStore = DelayedMangaTrackingStore(context)

        animeStore.addAnime(trackId = 42L, lastEpisodeSeen = 5.0)
        mangaStore.addManga(trackId = 42L, lastChapterRead = 12.0)

        assertEquals(5f, animePreferences.all["42"])
        assertEquals(12f, mangaPreferences.all["42"])

        animeStore.removeAnimeItem(42L)
        assertEquals(12f, mangaPreferences.all["42"])
        assertEquals(emptyList<DelayedAnimeTrackingStore.DelayedAnimeTrackingItem>(), animeStore.getAnimeItems())
        assertEquals(12f, mangaStore.getMangaItems().single().lastChapterRead)
    }


    @Test
    fun `Anime conditional removal preserves progress queued after the sync snapshot`() {
        val preferences = FakeSharedPreferences()
        val store = DelayedAnimeTrackingStore(contextFor(animePreferences = preferences))

        store.addAnime(42L, 10.0)
        store.addAnime(42L, 12.0)
        store.removeAnimeItem(42L, syncedPosition = 10.0)

        assertEquals(12f, preferences.all["42"])
        store.removeAnimeItem(42L, syncedPosition = 12.0)
        assertTrue(preferences.all.isEmpty())
    }

    @Test
    fun `Manga conditional removal preserves progress queued after the sync snapshot`() {
        val preferences = FakeSharedPreferences()
        val store = DelayedMangaTrackingStore(contextFor(mangaPreferences = preferences))

        store.addManga(42L, 10.0)
        store.addManga(42L, 12.0)
        store.removeMangaItem(42L, syncedPosition = 10.0)

        assertEquals(12f, preferences.all["42"])
        store.removeMangaItem(42L, syncedPosition = 12.0)
        assertTrue(preferences.all.isEmpty())
    }

    @Test
    fun `legacy import commits only a non regressing Anime position`() {
        val preferences = FakeSharedPreferences(mapOf("42" to 8f))
        val store = DelayedAnimeTrackingStore(contextFor(animePreferences = preferences))

        assertTrue(store.importLegacyItem(42L, 5f))
        assertTrue(store.importLegacyItem(42L, 10f))
        assertEquals(10f, preferences.all["42"])
    }

    @Test
    fun `legacy import commits only a non regressing Manga position`() {
        val preferences = FakeSharedPreferences(mapOf("42" to 8f))
        val store = DelayedMangaTrackingStore(contextFor(mangaPreferences = preferences))

        assertTrue(store.importLegacyItem(42L, 5f))
        assertTrue(store.importLegacyItem(42L, 10f))
        assertEquals(10f, preferences.all["42"])
    }

    private class FakeSharedPreferences(
        initialValues: Map<String, Any?> = emptyMap(),
    ) : SharedPreferences {
        private val values = initialValues.toMutableMap()

        override fun getAll(): MutableMap<String, *> = values.toMutableMap()

        override fun getString(key: String, defValue: String?): String? = values[key] as? String ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? =
            values[key] as? MutableSet<String> ?: defValues

        override fun getInt(key: String, defValue: Int): Int = values[key] as? Int ?: defValue

        override fun getLong(key: String, defValue: Long): Long = values[key] as? Long ?: defValue

        override fun getFloat(key: String, defValue: Float): Float = values[key] as? Float ?: defValue

        override fun getBoolean(key: String, defValue: Boolean): Boolean = values[key] as? Boolean ?: defValue

        override fun contains(key: String): Boolean = key in values

        override fun edit(): SharedPreferences.Editor = FakeEditor()

        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit

        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit

        private inner class FakeEditor : SharedPreferences.Editor {
            private val updates = mutableMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(key: String, value: String?): SharedPreferences.Editor = apply {
                if (value == null) remove(key) else updates[key] = value
            }

            override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (values == null) remove(key) else updates[key] = values.toSet()
            }

            override fun putInt(key: String, value: Int): SharedPreferences.Editor = apply {
                updates[key] = value
            }

            override fun putLong(key: String, value: Long): SharedPreferences.Editor = apply {
                updates[key] = value
            }

            override fun putFloat(key: String, value: Float): SharedPreferences.Editor = apply {
                updates[key] = value
            }

            override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = apply {
                updates[key] = value
            }

            override fun remove(key: String): SharedPreferences.Editor = apply {
                updates.remove(key)
                removals += key
            }

            override fun clear(): SharedPreferences.Editor = apply {
                clearAll = true
                updates.clear()
                removals.clear()
            }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) values.clear()
                removals.forEach(values::remove)
                values.putAll(updates)
            }
        }
    }
}
