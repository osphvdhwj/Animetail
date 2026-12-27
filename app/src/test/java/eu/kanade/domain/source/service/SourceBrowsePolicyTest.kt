package eu.kanade.domain.source.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import org.junit.jupiter.api.Test

class SourceBrowsePolicyTest {

    private data class TestSource(
        val name: String,
        val language: String,
        val pinned: Boolean = false,
        val lastUsed: Boolean = false,
    )

    @Test
    fun `name sort orders source names case insensitively and stably`() {
        val sources = listOf(
            TestSource("zeta", "en"),
            TestSource("Alpha", "en"),
            TestSource("alpha", "en"),
            TestSource("Beta", "en"),
        )

        assertEquals(
            listOf("Alpha", "alpha", "Beta", "zeta"),
            sortBrowseSources(
                sources,
                SourcePreferences.BrowseSourceSort.NAME,
                TestSource::name,
                TestSource::language,
                TestSource::pinned,
            ).map(TestSource::name),
        )
    }

    @Test
    fun `language sort orders groups by language and names within each group`() {
        val sources = listOf(
            TestSource("Zeta", "ja"),
            TestSource("Beta", "en"),
            TestSource("Alpha", "en"),
        )
        val groups = groupBrowseSources(
            sources = sources,
            sort = SourcePreferences.BrowseSourceSort.LANGUAGE,
            lastUsedKey = "last_used",
            pinnedKey = "pinned",
            language = TestSource::language,
            isLastUsed = TestSource::lastUsed,
            isPinned = TestSource::pinned,
        )
        val ordered = sortBrowseSourceGroups(
            groups,
            SourcePreferences.BrowseSourceSort.LANGUAGE,
            "last_used",
            "pinned",
            TestSource::name,
        )

        assertEquals(listOf("en", "ja"), ordered.map { it.key })
        assertEquals(listOf("Alpha", "Beta"), sortBrowseSources(
            ordered.first().value,
            SourcePreferences.BrowseSourceSort.LANGUAGE,
            TestSource::name,
            TestSource::language,
            TestSource::pinned,
        ).map(TestSource::name))
    }

    @Test
    fun `name sort orders language sections by their first sorted source`() {
        val groups = mapOf(
            "en" to listOf(TestSource("Zeta", "en")),
            "ja" to listOf(TestSource("Alpha", "ja")),
            "fr" to listOf(TestSource("Mike", "fr")),
        )

        assertEquals(
            listOf("ja", "fr", "en"),
            sortBrowseSourceGroups(
                groups,
                SourcePreferences.BrowseSourceSort.NAME,
                "last_used",
                "pinned",
                TestSource::name,
            ).map { it.key },
        )
    }

    @Test
    fun `pinned first groups pinned sources after last used and before languages`() {
        val sources = listOf(
            TestSource("Zulu", "en", pinned = true),
            TestSource("Last", "ja", lastUsed = true),
            TestSource("Alpha", "en"),
            TestSource("Beta", "fr"),
        )
        val groups = groupBrowseSources(
            sources = sources,
            sort = SourcePreferences.BrowseSourceSort.PINNED_FIRST,
            lastUsedKey = "last_used",
            pinnedKey = "pinned",
            language = TestSource::language,
            isLastUsed = TestSource::lastUsed,
            isPinned = TestSource::pinned,
        )
        val ordered = sortBrowseSourceGroups(
            groups,
            SourcePreferences.BrowseSourceSort.PINNED_FIRST,
            "last_used",
            "pinned",
            TestSource::name,
        )

        assertEquals(listOf("last_used", "pinned", "en", "fr"), ordered.map { it.key })
        assertEquals(listOf("Zulu"), ordered[1].value.map(TestSource::name))
    }

    @Test
    fun `pinned sources stay in their language groups unless pinned first is selected`() {
        val sources = listOf(
            TestSource("Pinned", "ja", pinned = true),
            TestSource("Regular", "en"),
        )

        val nameGroups = groupBrowseSources(
            sources,
            SourcePreferences.BrowseSourceSort.NAME,
            "last_used",
            "pinned",
            TestSource::language,
            TestSource::lastUsed,
            TestSource::pinned,
        )
        assertTrue("ja" in nameGroups)
        assertFalse("pinned" in nameGroups)
    }

    @Test
    fun `collapsed section toggle adds removes and preserves unrelated keys`() {
        val initial = setOf("anime:language:en", "manga:language:ja")
        val collapsed = toggleCollapsedSourceSection(initial, "anime:category:Drama")

        assertEquals(initial + "anime:category:Drama", collapsed)
        assertEquals(initial, toggleCollapsedSourceSection(collapsed, "anime:category:Drama"))
    }

    @Test
    fun `Anime category and language keys do not collide with Manga keys`() {
        val animeLanguage = browseSourceSectionKey(BrowseSourceKind.ANIME, "en")
        val animeCategory = browseSourceSectionKey(BrowseSourceKind.ANIME, "en", isCategory = true)
        val mangaLanguage = browseSourceSectionKey(BrowseSourceKind.MANGA, "en")

        assertEquals("anime:language:en", animeLanguage)
        assertEquals("anime:category:en", animeCategory)
        assertEquals("manga:language:en", mangaLanguage)
        assertTrue(setOf(animeLanguage, animeCategory, mangaLanguage).size == 3)
    }

    @Test
    fun `Last Used and Pinned collapse keys are namespaced by media kind`() {
        val animeLastUsed = browseSourceSectionKey(BrowseSourceKind.ANIME, "last_used")
        val mangaLastUsed = browseSourceSectionKey(BrowseSourceKind.MANGA, "last_used")
        val animePinned = browseSourceSectionKey(BrowseSourceKind.ANIME, "pinned")
        val mangaPinned = browseSourceSectionKey(BrowseSourceKind.MANGA, "pinned")

        assertNotEquals(animeLastUsed, mangaLastUsed)
        assertNotEquals(animePinned, mangaPinned)
    }

    @Test
    fun `source search trims query and matches name language or localized language`() {
        assertTrue(matchesBrowseSourceSearch("  ALPHA  ", "Alpha Manga", "en", "English"))
        assertTrue(matchesBrowseSourceSearch(" ja ", "Manga", "ja", "Japanese"))
        assertTrue(matchesBrowseSourceSearch("english", "Manga", "en", "English"))
        assertTrue(matchesBrowseSourceSearch("   ", "Manga", "en", "English"))
        assertFalse(matchesBrowseSourceSearch("drama", "Manga", "en", "English"))
    }
}


    @Test
    fun `source sort default and selected value survive SourcePreferences recreation`() {
        val store = PersistentFakePreferenceStore()
        val first = SourcePreferences(store)

        assertEquals(SourcePreferences.BrowseSourceSort.NAME, first.browseSourceSort.get())
        assertFalse(first.browseSourceSort.isSet())
        first.browseSourceSort.set(SourcePreferences.BrowseSourceSort.PINNED_FIRST)

        val recreated = SourcePreferences(store)
        assertEquals(SourcePreferences.BrowseSourceSort.PINNED_FIRST, recreated.browseSourceSort.get())
        assertEquals("pref_browse_source_sort", recreated.browseSourceSort.key())
    }

    @Test
    fun `collapsed section set persists add remove and media scoped keys`() {
        val store = PersistentFakePreferenceStore()
        val first = SourcePreferences(store)
        val keys = setOf(
            browseSourceSectionKey(BrowseSourceKind.ANIME, "en"),
            browseSourceSectionKey(BrowseSourceKind.ANIME, "Drama", isCategory = true),
            browseSourceSectionKey(BrowseSourceKind.MANGA, "en"),
            browseSourceSectionKey(BrowseSourceKind.ANIME, "last_used"),
            browseSourceSectionKey(BrowseSourceKind.MANGA, "last_used"),
            browseSourceSectionKey(BrowseSourceKind.ANIME, "pinned"),
            browseSourceSectionKey(BrowseSourceKind.MANGA, "pinned"),
        )

        assertTrue(first.browseSourceCollapsedSections.get().isEmpty())
        first.browseSourceCollapsedSections.set(keys)
        val recreated = SourcePreferences(store)
        assertEquals(keys, recreated.browseSourceCollapsedSections.get())
        assertEquals("pref_browse_source_collapsed_sections", recreated.browseSourceCollapsedSections.key())

        val categoryKey = browseSourceSectionKey(BrowseSourceKind.ANIME, "Drama", isCategory = true)
        recreated.browseSourceCollapsedSections.set(
            toggleCollapsedSourceSection(recreated.browseSourceCollapsedSections.get(), categoryKey),
        )
        val afterExpand = SourcePreferences(store).browseSourceCollapsedSections.get()
        assertEquals(keys - categoryKey, afterExpand)

        val mangaPinned = browseSourceSectionKey(BrowseSourceKind.MANGA, "pinned")
        val afterToggle = toggleCollapsedSourceSection(afterExpand, mangaPinned)
        SourcePreferences(store).browseSourceCollapsedSections.set(afterToggle)
        val persisted = SourcePreferences(store).browseSourceCollapsedSections.get()
        assertFalse(mangaPinned in persisted)
        assertTrue(browseSourceSectionKey(BrowseSourceKind.ANIME, "pinned") in persisted)
        assertTrue(browseSourceSectionKey(BrowseSourceKind.ANIME, "last_used") in persisted)
        assertTrue(browseSourceSectionKey(BrowseSourceKind.MANGA, "last_used") in persisted)
    }

    private class PersistentFakePreferenceStore : PreferenceStore {
        private val values = mutableMapOf<String, Any>()

        override fun getString(key: String, defaultValue: String) = pref(key, defaultValue)
        override fun getLong(key: String, defaultValue: Long) = pref(key, defaultValue)
        override fun getInt(key: String, defaultValue: Int) = pref(key, defaultValue)
        override fun getFloat(key: String, defaultValue: Float) = pref(key, defaultValue)
        override fun getBoolean(key: String, defaultValue: Boolean) = pref(key, defaultValue)

        override fun getStringSet(key: String, defaultValue: Set<String>): Preference<Set<String>> =
            pref(key, defaultValue.toSet(), read = { (it as? Set<*>)?.filterIsInstance<String>()?.toSet() })

        override fun <T> getObject(
            key: String,
            defaultValue: T,
            serializer: (T) -> String,
            deserializer: (String) -> T,
        ): Preference<T> = pref(
            key,
            defaultValue,
            read = { (it as? String)?.let(deserializer) },
            write = { serializer(it) },
        )

        override fun <T> getObjectFromInt(
            key: String,
            defaultValue: T,
            serializer: (T) -> Int,
            deserializer: (Int) -> T,
        ): Preference<T> = pref(
            key,
            defaultValue,
            read = { (it as? Int)?.let(deserializer) },
            write = { serializer(it) },
        )

        override fun <T> getObjectSetFromStringSet(
            key: String,
            defaultValue: Set<T>,
            serializer: (T) -> String,
            deserializer: (String) -> T?,
        ): Preference<Set<T>> = pref(
            key,
            defaultValue,
            read = { raw -> (raw as? Set<*>)?.filterIsInstance<String>()?.mapNotNull(deserializer)?.toSet() },
            write = { set -> set.map(serializer).toSet() },
        )

        override fun getAll(): Map<String, *> = values.toMap()

        private fun <T> pref(
            key: String,
            defaultValue: T,
            read: (Any?) -> T? = { it as? T },
            write: (T) -> Any = { it as Any },
        ): Preference<T> = object : Preference<T> {
            override fun key() = key
            override fun get(): T = read(values[key]) ?: defaultValue
            override fun set(value: T) { values[key] = write(value) }
            override fun isSet() = key in values
            override fun delete() { values.remove(key) }
            override fun defaultValue() = defaultValue
            override fun changes(): Flow<T> = flow { emit(get()) }
            override fun stateIn(scope: CoroutineScope) =
                changes().stateIn(scope, SharingStarted.Eagerly, get())
        }
    }
