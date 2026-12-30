package eu.kanade.presentation.more.settings.screen.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.domain.ui.model.IosMotionSpeed
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.util.system.IosCapability
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.design.IosCapabilityTier
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/**
 * Advanced iOS Mode settings. Every change applies live because the theme layer observes
 * these preferences directly.
 */
object IosModeSettingsScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_ios_mode_advanced

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val uiPreferences = remember { context.appGraph.uiPreferences }
        val tier = remember(context) { IosCapability.detectTier(context) }
        val systemMotionAllowed = remember(context) { IosCapability.areSystemAnimationsAllowed(context) }
        val forceEnable by uiPreferences.iosForceEnable.collectAsState()
        val effectiveTier = if (forceEnable) IosCapabilityTier.TIER_2 else tier

        val noteRes = when {
            !systemMotionAllowed -> MR.strings.pref_ios_mode_reduced_motion
            effectiveTier == IosCapabilityTier.TIER_2 -> MR.strings.pref_ios_mode_tier_2
            effectiveTier == IosCapabilityTier.TIER_1 -> MR.strings.pref_ios_mode_tier_1
            else -> MR.strings.pref_ios_mode_tier_0
        }

        return listOf(
            Preference.PreferenceGroup(
                title = stringResource(MR.strings.pref_ios_mode),
                preferenceItems = listOf(
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(MR.strings.pref_ios_mode),
                        subtitle = stringResource(noteRes),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.iosMotion,
                        title = stringResource(MR.strings.pref_ios_motion),
                        subtitle = stringResource(MR.strings.pref_ios_motion_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.iosGlass,
                        title = stringResource(MR.strings.pref_ios_glass),
                        subtitle = stringResource(MR.strings.pref_ios_glass_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.iosHaptics,
                        title = stringResource(MR.strings.pref_ios_haptics),
                        subtitle = stringResource(MR.strings.pref_ios_haptics_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.iosSharedElements,
                        title = stringResource(MR.strings.pref_ios_shared_elements),
                        subtitle = stringResource(MR.strings.pref_ios_shared_elements_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.iosHeaderCollapse,
                        title = stringResource(MR.strings.pref_ios_header_collapse),
                        subtitle = stringResource(MR.strings.pref_ios_header_collapse_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.iosStaggerEntrances,
                        title = stringResource(MR.strings.pref_ios_stagger_entrances),
                        subtitle = stringResource(MR.strings.pref_ios_stagger_entrances_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.iosParallax,
                        title = stringResource(MR.strings.pref_ios_parallax),
                        subtitle = stringResource(MR.strings.pref_ios_parallax_summary),
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = uiPreferences.iosMotionSpeed,
                        entries = mapOf(
                            IosMotionSpeed.HALF to stringResource(MR.strings.pref_ios_animation_speed_half),
                            IosMotionSpeed.NORMAL to stringResource(MR.strings.pref_ios_animation_speed_normal),
                            IosMotionSpeed.FAST to stringResource(MR.strings.pref_ios_animation_speed_fast),
                        ),
                        title = stringResource(MR.strings.pref_ios_animation_speed),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.iosForceEnable,
                        title = stringResource(MR.strings.pref_ios_force_enable),
                        subtitle = stringResource(MR.strings.pref_ios_force_enable_summary),
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(MR.strings.pref_ios_mode),
                        subtitle = stringResource(MR.strings.pref_ios_mode_note),
                    ),
                ),
            ),
        )
    }
}

