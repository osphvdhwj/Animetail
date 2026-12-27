package mihon.core.migration.migrations

import android.content.SharedPreferences
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlinx.coroutines.test.runTest
import eu.kanade.domain.source.service.SourcePreferences
import mihon.core.migration.MigrationContext
import mihon.domain.extension.model.ContentWarning
import tachiyomi.core.common.preference.AndroidPreferenceStore

class MigrationUtilsTest {
    private val values = mutableMapOf<String, Any?>()
    private val preferenceStore = AndroidPreferenceStore(InMemorySharedPreferences(values))

    @Test
    fun `missing destination receives legacy value and old key is deleted`() {
        values["pref_mangasync_interval"] = "12"

        replacePreferences(
            preferenceStore = preferenceStore,
            filterPredicate = { it.key.startsWith("pref_mangasync_") },
            newKey = { "private_$it" },
        )

        assertEquals("12", values["private_pref_mangasync_interval"])
        assertFalse("pref_mangasync_interval" in values)
    }

    @Test
    fun `existing destination wins and legacy key is removed`() {
        values["pref_mangasync_interval"] = "legacy"
        values["private_pref_mangasync_interval"] = "current"

        replacePreferences(
            preferenceStore = preferenceStore,
            filterPredicate = { it.key.startsWith("pref_mangasync_") },
            newKey = { "private_$it" },
        )

        assertEquals("current", values["private_pref_mangasync_interval"])
        assertFalse("pref_mangasync_interval" in values)
        replacePreferences(
            preferenceStore = preferenceStore,
            filterPredicate = { it.key.startsWith("pref_mangasync_") },
            newKey = { "private_$it" },
        )
        assertEquals("current", values["private_pref_mangasync_interval"])
    }

    @Test
    fun `incompatible destination keeps both values for recovery`() {
        values["pref_mangasync_interval"] = "legacy"
        values["private_pref_mangasync_interval"] = 12

        replacePreferences(
            preferenceStore = preferenceStore,
            filterPredicate = { it.key.startsWith("pref_mangasync_") },
            newKey = { "private_$it" },
        )

        assertEquals("legacy", values["pref_mangasync_interval"])
        assertEquals(12, values["private_pref_mangasync_interval"])
        assertTrue("pref_mangasync_interval" in values)
    }

    @Test
    fun `colliding source keys preserve the first deterministic destination and unrelated values`() {
        values["legacy_b"] = "second"
        values["legacy_a"] = "first"
        values["unrelated_preference"] = "untouched"

        replacePreferences(
            preferenceStore = preferenceStore,
            filterPredicate = { it.key.startsWith("legacy_") },
            newKey = { "shared_destination" },
        )

        assertEquals("first", values["shared_destination"])
        assertFalse("legacy_a" in values)
        assertFalse("legacy_b" in values)
        assertEquals("untouched", values["unrelated_preference"])
    }

    @Test
    fun `identity destination leaves the source value intact`() {
        values["unchanged_key"] = "preserve"

        replacePreferences(
            preferenceStore = preferenceStore,
            filterPredicate = { it.key == "unchanged_key" },
            newKey = { it },
        )

        assertEquals("preserve", values["unchanged_key"])
    }

    @Test
    fun `invalid string set values and incompatible string set destinations retain legacy data`() {
        values["legacy_invalid_set"] = setOf(1, 2)
        values["legacy_valid_set"] = setOf("valid")
        values["private_legacy_valid_set"] = setOf(1)

        replacePreferences(
            preferenceStore = preferenceStore,
            filterPredicate = { it.key.startsWith("legacy_") },
            newKey = { "private_$it" },
        )

        assertEquals(setOf(1, 2), values["legacy_invalid_set"])
        assertFalse("private_legacy_invalid_set" in values)
        assertEquals(setOf("valid"), values["legacy_valid_set"])
        assertEquals(setOf(1), values["private_legacy_valid_set"])
    }

    @Test
    fun `content warning migration preserves an existing destination preference`() = runTest {
        values["show_nsfw_source"] = false
        val sourcePreferences = SourcePreferences(preferenceStore)
        sourcePreferences.enabledContentWarnings.set(setOf(ContentWarning.NSFW))

        val migration = ContentWarningMigration(preferenceStore, sourcePreferences)
        assertTrue(migration(MigrationContext(dryrun = false, previousVersion = 29)))

        assertEquals(setOf(ContentWarning.NSFW), sourcePreferences.enabledContentWarnings.get())
        assertFalse("show_nsfw_source" in values)
    }

    @Test
    fun `content warning migration applies legacy restriction when destination is unset`() = runTest {
        values["show_nsfw_source"] = false
        val sourcePreferences = SourcePreferences(preferenceStore)

        val migration = ContentWarningMigration(preferenceStore, sourcePreferences)
        assertTrue(migration(MigrationContext(dryrun = false, previousVersion = 29)))

        assertEquals(setOf(ContentWarning.SAFE), sourcePreferences.enabledContentWarnings.get())
        assertFalse("show_nsfw_source" in values)
    }
}

private class InMemorySharedPreferences(
    private val values: MutableMap<String, Any?>,
) : SharedPreferences {
    override fun getAll(): Map<String, *> = values.toMap()
    override fun getString(key: String, defValue: String?) = values[key] as? String ?: defValue
    override fun getStringSet(key: String, defValues: Set<String>?) = values[key] as? Set<String> ?: defValues
    override fun getInt(key: String, defValue: Int) = values[key] as? Int ?: defValue
    override fun getLong(key: String, defValue: Long) = values[key] as? Long ?: defValue
    override fun getFloat(key: String, defValue: Float) = values[key] as? Float ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue
    override fun contains(key: String) = key in values
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val changes = mutableMapOf<String, Any?>()
        private var clearRequested = false

        override fun putString(key: String, value: String?) = apply { changes[key] = value }
        override fun putStringSet(key: String, values: Set<String>?) = apply { changes[key] = values }
        override fun putInt(key: String, value: Int) = apply { changes[key] = value }
        override fun putLong(key: String, value: Long) = apply { changes[key] = value }
        override fun putFloat(key: String, value: Float) = apply { changes[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { changes[key] = value }
        override fun remove(key: String) = apply { changes[key] = null }
        override fun clear() = apply { clearRequested = true }

        override fun commit(): Boolean {
            if (clearRequested) values.clear()
            changes.forEach { (key, value) ->
                if (value == null) values.remove(key) else values[key] = value
            }
            return true
        }

        override fun apply() {
            commit()
        }
    }
}
