package eu.kanade.presentation.more.settings.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.BorderStyle
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Gradient
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.design.AppearanceBlurQuality
import tachiyomi.presentation.core.design.AppearanceFontFamily
import tachiyomi.presentation.core.design.AppearanceFontWeight
import tachiyomi.presentation.core.design.AppearanceMotionSpeed
import tachiyomi.presentation.core.design.AppearanceStyle
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/**
 * Central page for glass, blur, motion, effect, visibility, and font tweaks.
 * Every switch writes to a shared preference that the theme provides through composition locals.
 */
object AppearanceGlassMotionsScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_liquid_glass_motions

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val uiPreferences = remember { context.appGraph.uiPreferences }

        return listOf(
            getLiquidGlassGroup(uiPreferences),
            getEffectsGroup(uiPreferences),
            getMotionsGroup(uiPreferences),
            getTextGroup(uiPreferences),
        )
    }

    @Composable
    private fun getLiquidGlassGroup(uiPreferences: UiPreferences): Preference.PreferenceGroup {
        val blurIntensity by uiPreferences.appearanceBlurIntensity.collectAsState()
        val blurTintAlpha by uiPreferences.blurTintAlpha.collectAsState()

        return Preference.PreferenceGroup(
            title = "Liquid Glass",
            icon = Icons.Outlined.BlurOn,
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.appearanceStyle,
                    entries = mapOf(
                        AppearanceStyle.STANDARD to "Standard",
                        AppearanceStyle.FROSTED_GLASS to "Frosted glass",
                        AppearanceStyle.LIQUID_GLASS to "Liquid glass",
                        AppearanceStyle.FROST_LIQUID to "Frost + Liquid glass",
                    ),
                    title = "Glass style",
                    subtitle = "%s",
                    icon = Icons.Outlined.Palette,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.blurEnabled,
                    title = "Blur",
                    subtitle = "Turn backdrop blur on or off for every area",
                    icon = Icons.Outlined.BlurOn,
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = blurIntensity,
                    title = stringResource(MR.strings.pref_blur_intensity),
                    valueRange = 0..48,
                    steps = 47,
                    subtitle = "$blurIntensity dp",
                    icon = Icons.Outlined.Opacity,
                    onValueChanged = {
                        uiPreferences.appearanceBlurIntensity.set(it)
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.blurQuality,
                    entries = mapOf(
                        AppearanceBlurQuality.AUTO to stringResource(MR.strings.pref_blur_quality_auto),
                        AppearanceBlurQuality.PERFORMANCE to stringResource(MR.strings.pref_blur_quality_performance),
                        AppearanceBlurQuality.QUALITY to stringResource(MR.strings.pref_blur_quality_quality),
                    ),
                    title = stringResource(MR.strings.pref_blur_quality),
                    icon = Icons.Outlined.Speed,
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = (blurTintAlpha * 100).toInt(),
                    title = stringResource(MR.strings.pref_blur_tint_alpha),
                    valueRange = 0..100,
                    steps = 99,
                    subtitle = "${(blurTintAlpha * 100).toInt()}%",
                    icon = Icons.Outlined.Gradient,
                    onValueChanged = {
                        uiPreferences.blurTintAlpha.set(it / 100f)
                        true
                    },
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.blurApplyNavigation,
                    title = stringResource(MR.strings.pref_blur_apply_nav),
                    icon = Icons.Outlined.Navigation,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.blurApplyTopBar,
                    title = stringResource(MR.strings.pref_blur_apply_topbar),
                    icon = Icons.Outlined.ViewAgenda,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.blurApplyCards,
                    title = stringResource(MR.strings.pref_blur_apply_cards),
                    icon = Icons.Outlined.GridView,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.blurApplyControls,
                    title = stringResource(MR.strings.pref_blur_apply_controls),
                    icon = Icons.Outlined.TouchApp,
                ),
            ),
        )
    }

    @Composable
    private fun getEffectsGroup(uiPreferences: UiPreferences): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = "Effects & Visibility",
            icon = Icons.Outlined.AutoAwesome,
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearanceGlassGloss,
                    title = "Glass gloss highlight",
                    subtitle = "Glossy highlight on liquid glass surfaces",
                    icon = Icons.Outlined.AutoAwesome,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearanceGlassBorder,
                    title = "Specular glass border",
                    subtitle = "Bright rim on liquid glass surfaces",
                    icon = Icons.Outlined.BorderStyle,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearanceGlassShadow,
                    title = "Surface shadows",
                    subtitle = "Show drop shadows on cards and glass islands",
                    icon = Icons.Outlined.Layers,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearanceHighContrast,
                    title = "Stronger borders and contrast",
                    subtitle = "Raise border thickness and surface opacity for clearer edges",
                    icon = Icons.Outlined.Contrast,
                ),
            ),
        )
    }

    @Composable
    private fun getMotionsGroup(uiPreferences: UiPreferences): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = "Motions",
            icon = Icons.Outlined.Animation,
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearanceMotionEffects,
                    title = "Motion and gesture animations",
                    subtitle = "Turn app-wide motion effects on or off",
                    icon = Icons.Outlined.Animation,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.appearanceMotionSpeed,
                    entries = mapOf(
                        AppearanceMotionSpeed.SUBTLE to "Subtle",
                        AppearanceMotionSpeed.NORMAL to "Normal",
                        AppearanceMotionSpeed.EXPRESSIVE to "Expressive",
                    ),
                    title = "Motion strength",
                    subtitle = "%s",
                    icon = Icons.Outlined.Speed,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearancePressBounce,
                    title = "Press bounce",
                    subtitle = "Scale controls slightly when pressed",
                    icon = Icons.Outlined.TouchApp,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearanceRoundedTabs,
                    title = "Rounded tabs",
                    subtitle = "Use capsule shapes for tabs and chips",
                    icon = Icons.Outlined.RoundedCorner,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearanceCompactChips,
                    title = "Compact filter chips",
                    subtitle = "Use smaller padding on filter chips",
                    icon = Icons.Outlined.Compress,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.appearanceSearchAnimation,
                    title = "Search bar animation",
                    subtitle = "Animate the search field focus and open transition",
                    icon = Icons.Outlined.Search,
                ),
            ),
        )
    }

    @Composable
    private fun getTextGroup(uiPreferences: UiPreferences): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = "Text",
            icon = Icons.Outlined.TextFields,
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.appearanceFontFamily,
                    entries = mapOf(
                        AppearanceFontFamily.DEFAULT to "Default",
                        AppearanceFontFamily.SANS_SERIF to "Sans serif",
                        AppearanceFontFamily.SERIF to "Serif",
                        AppearanceFontFamily.MONOSPACE to "Monospace",
                    ),
                    title = "Font family",
                    subtitle = "%s",
                    icon = Icons.Outlined.TextFields,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.appearanceFontWeight,
                    entries = mapOf(
                        AppearanceFontWeight.DEFAULT to "Default",
                        AppearanceFontWeight.MEDIUM to "Medium",
                        AppearanceFontWeight.BOLD to "Bold",
                    ),
                    title = "Font weight",
                    subtitle = "%s",
                    icon = Icons.Outlined.FormatSize,
                ),
            ),
        )
    }
}

