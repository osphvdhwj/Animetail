package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhotoFilter
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.player.Debanding
import eu.kanade.tachiyomi.ui.player.Decoder
import eu.kanade.tachiyomi.ui.player.settings.DecoderPreferences
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

object PlayerSettingsDecoderScreen : Screen(), SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_decoder

    @Composable
    override fun getPreferences(): List<Preference> {
        val decoderPreferences = remember { Injekt.get<DecoderPreferences>() }

        val tryHw = decoderPreferences.tryHWDecoding()
        val tryHwEnabled by tryHw.collectAsState()
        val preferredDecoder = decoderPreferences.preferredDecoder()
        val useGpuNext = decoderPreferences.gpuNext()
        val debanding = decoderPreferences.videoDebanding()
        val yuv420p = decoderPreferences.useYUV420P()
        val demuxerCacheMb = decoderPreferences.demuxerCacheSizeMb()

        return listOf(
            Preference.PreferenceGroup(
                title = "Decoding",
                icon = Icons.Outlined.Memory,
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = tryHw,
                        title = stringResource(AYMR.strings.pref_try_hw),
                        icon = Icons.Outlined.Memory,
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = preferredDecoder,
                        entries = Decoder.entries.minus(Decoder.SW).associateWith {
                            it.title
                        }.toImmutableMap(),
                        title = stringResource(TLMR.strings.pref_decoder_mode_title),
                        subtitle = stringResource(TLMR.strings.pref_decoder_mode_summary),
                        icon = Icons.Outlined.Tune,
                        enabled = tryHwEnabled,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = useGpuNext,
                        title = stringResource(AYMR.strings.pref_gpu_next_title),
                        subtitle = stringResource(AYMR.strings.pref_gpu_next_subtitle),
                        icon = Icons.Outlined.Memory,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = yuv420p,
                        title = stringResource(AYMR.strings.pref_use_yuv420p_title),
                        subtitle = stringResource(AYMR.strings.pref_use_yuv420p_subtitle),
                        icon = Icons.Outlined.Tune,
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = "Playback quality",
                icon = Icons.Outlined.PhotoFilter,
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.ListPreference(
                        preference = demuxerCacheMb,
                        entries = persistentMapOf(
                            0 to stringResource(TLMR.strings.pref_demuxer_cache_auto),
                            16 to "16 MB (Low RAM)",
                            32 to "32 MB",
                            64 to "64 MB",
                            128 to "128 MB",
                            256 to "256 MB",
                        ),
                        title = stringResource(TLMR.strings.pref_demuxer_cache_title),
                        subtitle = stringResource(TLMR.strings.pref_demuxer_cache_summary),
                        icon = Icons.Outlined.Storage,
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = debanding,
                        entries = Debanding.entries.associateWith {
                            when (it) {
                                Debanding.None -> stringResource(AYMR.strings.pref_debanding_none)
                                Debanding.CPU -> stringResource(AYMR.strings.pref_debanding_cpu)
                                Debanding.GPU -> stringResource(AYMR.strings.pref_debanding_gpu)
                            }
                        }.toImmutableMap(),
                        title = stringResource(AYMR.strings.pref_debanding_title),
                        icon = Icons.Outlined.PhotoFilter,
                    ),
                ),
            ),
        )
    }
}
