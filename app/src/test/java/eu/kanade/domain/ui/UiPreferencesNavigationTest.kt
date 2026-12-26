package eu.kanade.domain.ui

import android.content.SharedPreferences
import eu.kanade.domain.ui.model.NavBarStyle
import eu.kanade.domain.ui.model.NavPillDensity
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.tachiyomi.util.system.DeviceUtil
import eu.kanade.tachiyomi.util.system.isDynamicColorAvailable
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import io.mockk.unmockkStatic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.AndroidPreferenceStore
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.presentation.core.design.AppearanceStyle

class UiPreferencesNavigationTest {

    @BeforeEach
    fun setUp() {
        mockkStatic("eu.kanade.tachiyomi.util.system.DeviceUtilExtensionsKt")
        every { DeviceUtil.isDynamicColorAvailable } returns false
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic("eu.kanade.tachiyomi.util.system.DeviceUtilExtensionsKt")
    }

    @Test
    fun `navigation keys and defaults remain stable for existing installs`() {
        val preferences = UiPreferences(MemoryPreferenceStore())

        preferences.navStyle.key() shouldBe "bottom_rail_nav_style"
        preferences.navStyle.defaultValue() shouldBe NavStyle.MOVE_HISTORY_TO_MORE
        preferences.navBarStyle.key() shouldBe "pref_nav_bar_style"
        preferences.navBarStyle.defaultValue() shouldBe NavBarStyle.STANDARD
        preferences.navPillDensity.key() shouldBe "pref_nav_pill_density"
        preferences.navPillDensity.defaultValue() shouldBe NavPillDensity.STANDARD
        preferences.startScreen.key() shouldBe "start_screen"
        preferences.startScreen.defaultValue() shouldBe StartScreen.HOME

        preferences.showNavAnime.defaultValue() shouldBe true
        preferences.showNavManga.defaultValue() shouldBe true
        preferences.showNavUpdates.defaultValue() shouldBe true
        preferences.showNavHistory.defaultValue() shouldBe false
        preferences.showNavDiscover.defaultValue() shouldBe true
        preferences.showNavBrowse.defaultValue() shouldBe true
        preferences.showHomeTab.defaultValue() shouldBe false
        preferences.bottomBarLabels.defaultValue() shouldBe true
    }

    @Test
    fun `valid persisted navigation enum names remain readable`() {
        val store = MemoryPreferenceStore(
            mapOf(
                "bottom_rail_nav_style" to "MOVE_BROWSE_TO_MORE",
                "pref_nav_bar_style" to "FLOATING_PILL",
                "pref_nav_pill_density" to "ICON_ONLY",
                "start_screen" to "HISTORY",
            ),
        )
        val preferences = UiPreferences(store)

        preferences.navStyle.get() shouldBe NavStyle.MOVE_BROWSE_TO_MORE
        preferences.navBarStyle.get() shouldBe NavBarStyle.FLOATING_PILL
        preferences.navPillDensity.get() shouldBe NavPillDensity.ICON_ONLY
        preferences.startScreen.get() shouldBe StartScreen.HISTORY

        preferences.navStyle.set(NavStyle.MOVE_UPDATES_TO_MORE)
        store.values["bottom_rail_nav_style"] shouldBe "MOVE_UPDATES_TO_MORE"
    }

    @Test
    fun `unknown persisted enum names fall back without deleting stored data`() {
        val store = MemoryPreferenceStore(
            mapOf(
                "bottom_rail_nav_style" to "REMOVED_NAV_STYLE",
                "pref_nav_bar_style" to "REMOVED_BAR_STYLE",
                "pref_nav_pill_density" to "REMOVED_DENSITY",
                "start_screen" to "REMOVED_START_SCREEN",
            ),
        )
        val preferences = UiPreferences(store)

        preferences.navStyle.get() shouldBe NavStyle.MOVE_HISTORY_TO_MORE
        preferences.navBarStyle.get() shouldBe NavBarStyle.STANDARD
        preferences.navPillDensity.get() shouldBe NavPillDensity.STANDARD
        preferences.startScreen.get() shouldBe StartScreen.HOME
        store.values["bottom_rail_nav_style"] shouldBe "REMOVED_NAV_STYLE"
    }

    @Test
    fun `legacy liquid glass appearance value migrates to frosted glass`() {
        val store = MemoryPreferenceStore(mapOf("appearance_style" to "LIQUID_GLASS"))
        val preferences = UiPreferences(store)

        preferences.appearanceStyle.get() shouldBe AppearanceStyle.FROSTED_GLASS
        store.values["appearance_style"] shouldBe AppearanceStyle.FROSTED_GLASS.name
    }

    private class MemoryPreferenceStore(
        initialValues: Map<String, Any?> = emptyMap(),
    ) : PreferenceStore {
        val values = initialValues.toMutableMap()

        override fun getString(key: String, defaultValue: String): Preference<String> =
            preference(key, defaultValue, { values[key] as? String ?: defaultValue }, { values[key] = it })

        override fun getLong(key: String, defaultValue: Long): Preference<Long> =
            preference(key, defaultValue, { values[key] as? Long ?: defaultValue }, { values[key] = it })

        override fun getInt(key: String, defaultValue: Int): Preference<Int> =
            preference(key, defaultValue, { values[key] as? Int ?: defaultValue }, { values[key] = it })

        override fun getFloat(key: String, defaultValue: Float): Preference<Float> =
            preference(key, defaultValue, { values[key] as? Float ?: defaultValue }, { values[key] = it })

        override fun getBoolean(key: String, defaultValue: Boolean): Preference<Boolean> =
            preference(key, defaultValue, { values[key] as? Boolean ?: defaultValue }, { values[key] = it })

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String, defaultValue: Set<String>): Preference<Set<String>> =
            preference(key, defaultValue, { values[key] as? Set<String> ?: defaultValue }, { values[key] = it })

        override fun <T> getObject(
            key: String,
            defaultValue: T,
            serializer: (T) -> String,
            deserializer: (String) -> T,
        ): Preference<T> = preference(
            key = key,
            defaultValue = defaultValue,
            read = { (values[key] as? String)?.let(deserializer) ?: defaultValue },
            write = { values[key] = serializer(it) },
        )

        override fun <T> getObjectFromInt(
            key: String,
            defaultValue: T,
            serializer: (T) -> Int,
            deserializer: (Int) -> T,
        ): Preference<T> = preference(
            key = key,
            defaultValue = defaultValue,
            read = { (values[key] as? Int)?.let(deserializer) ?: defaultValue },
            write = { values[key] = serializer(it) },
        )

        override fun <T> getObjectSetFromStringSet(
            key: String,
            defaultValue: Set<T>,
            serializer: (T) -> String,
            deserializer: (String) -> T?,
        ): Preference<Set<T>> = preference(
            key = key,
            defaultValue = defaultValue,
            read = { (values[key] as? Set<String>)?.mapNotNull(deserializer)?.toSet() ?: defaultValue },
            write = { values[key] = it.map(serializer).toSet() },
        )

        override fun getAll(): Map<String, *> = values

        private fun <T> preference(
            key: String,
            defaultValue: T,
            read: () -> T,
            write: (T) -> Unit,
        ): Preference<T> = object : Preference<T> {
            override fun key(): String = key
            override fun get(): T = read()
            override fun set(value: T) = write(value)
            override fun isSet(): Boolean = values.containsKey(key)
            override fun delete() {
                values.remove(key)
            }
            override fun defaultValue(): T = defaultValue
            override fun changes(): Flow<T> = flowOf(get())
            override fun stateIn(scope: CoroutineScope): StateFlow<T> = MutableStateFlow(get())
        }
    }

    @Test
    fun `AndroidPreferenceStore falls back for malformed navigation enums without repairing stored values`() {
        // Retain unknown values so a downgrade can recover them if the enum name becomes known again.
        val storedValues = mutableMapOf<String, Any>(
            "bottom_rail_nav_style" to "REMOVED_NAV_STYLE",
            "pref_nav_bar_style" to "REMOVED_BAR_STYLE",
            "pref_nav_pill_density" to 7,
            "start_screen" to "REMOVED_START_SCREEN",
        )
        val sharedPreferences = mockk<SharedPreferences>()
        every { sharedPreferences.getString(any(), any()) } answers {
            val key = firstArg<String>()
            val defaultValue = secondArg<String?>()
            val stored = storedValues[key]
            if (stored != null && stored !is String) throw ClassCastException("Unexpected preference type")
            stored as? String ?: defaultValue
        }
        every { sharedPreferences.contains(any()) } answers {
            storedValues.containsKey(firstArg<String>())
        }

        val preferences = UiPreferences(AndroidPreferenceStore(sharedPreferences))

        preferences.navStyle.get() shouldBe NavStyle.MOVE_HISTORY_TO_MORE
        preferences.navBarStyle.get() shouldBe NavBarStyle.STANDARD
        preferences.navPillDensity.get() shouldBe NavPillDensity.STANDARD
        preferences.startScreen.get() shouldBe StartScreen.HOME
        preferences.navStyle.isSet() shouldBe true
        preferences.navBarStyle.isSet() shouldBe true
        preferences.navPillDensity.isSet() shouldBe true
        preferences.startScreen.isSet() shouldBe true

        storedValues["bottom_rail_nav_style"] shouldBe "REMOVED_NAV_STYLE"
        storedValues["pref_nav_bar_style"] shouldBe "REMOVED_BAR_STYLE"
        storedValues["pref_nav_pill_density"] shouldBe 7
        storedValues["start_screen"] shouldBe "REMOVED_START_SCREEN"
        verify(exactly = 0) { sharedPreferences.edit() }
    }

}
