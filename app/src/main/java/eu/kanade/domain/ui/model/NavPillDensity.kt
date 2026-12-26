package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR

/** Visual density presets for the floating bottom navigation bar. */
enum class NavPillDensity(val titleRes: StringResource) {
    COMPACT(MR.strings.pref_bottom_bar_density_compact),
    STANDARD(MR.strings.pref_bottom_bar_density_standard),
    ICON_ONLY(MR.strings.pref_bottom_bar_density_icon_only),
}
