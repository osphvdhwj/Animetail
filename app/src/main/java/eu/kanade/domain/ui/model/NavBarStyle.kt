package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR

/** Bottom navigation bar presentation styles. */
enum class NavBarStyle(val titleRes: StringResource) {
    STANDARD(MR.strings.pref_bottom_bar_style_standard),
    FLOATING_PILL(MR.strings.pref_bottom_bar_style_floating),
}
