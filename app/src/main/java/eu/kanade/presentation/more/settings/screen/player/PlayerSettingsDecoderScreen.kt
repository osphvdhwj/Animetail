package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.player.Debanding
import eu.kanade.tachiyomi.ui.player.Decoder
import eu.kanade.tachiyomi.ui.player.settings.DecoderPreferences
import eu.kanade.tachiyomi.ui.player.shaders.Anime4KShaderCatalog
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Serializable
data object PlayerSettingsDecoderScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_decoder

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val decoderPreferences = remember { context.appGraph.decoderPreferences }

        val tryHw = decoderPreferences.tryHWDecoding()
        val tryHwEnabled by tryHw.collectAsState()
        val preferredDecoder = decoderPreferences.preferredDecoder()
        val useGpuNext = decoderPreferences.gpuNext()
        val debanding = decoderPreferences.videoDebanding()
        val yuv420p = decoderPreferences.useYUV420P()
        val demuxerCacheMb = decoderPreferences.demuxerCacheSizeMb()
        val playerPreferences = remember { context.appGraph.playerPreferences }
        val anime4kPreset = playerPreferences.anime4kPreset()
        val selectedAnime4kPreset by anime4kPreset.collectAsState()
        val anime4kQuality = playerPreferences.anime4kQuality()

        return listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = tryHw,
                title = stringResource(AYMR.strings.pref_try_hw),
            ),
            Preference.PreferenceItem.ListPreference(
                preference = preferredDecoder,
                entries = Decoder.entries.minus(Decoder.SW).associateWith {
                    it.title
                }.toImmutableMap(),
                title = stringResource(TLMR.strings.pref_decoder_mode_title),
                subtitle = stringResource(TLMR.strings.pref_decoder_mode_summary),
                enabled = tryHwEnabled,
            ),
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
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = useGpuNext,
                title = stringResource(AYMR.strings.pref_gpu_next_title),
                subtitle = stringResource(AYMR.strings.pref_gpu_next_subtitle),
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
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = yuv420p,
                title = stringResource(AYMR.strings.pref_use_yuv420p_title),
                subtitle = stringResource(AYMR.strings.pref_use_yuv420p_subtitle),
            ),
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.pref_anime4k_category),
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.ListPreference(
                        preference = anime4kPreset,
                        entries = mapOf(
                            Anime4KShaderCatalog.Preset.OFF to stringResource(TLMR.strings.pref_anime4k_off),
                            Anime4KShaderCatalog.Preset.A to "A",
                            Anime4KShaderCatalog.Preset.B to "B",
                            Anime4KShaderCatalog.Preset.C to "C",
                            Anime4KShaderCatalog.Preset.A_PLUS to "A+",
                            Anime4KShaderCatalog.Preset.B_PLUS to "B+",
                            Anime4KShaderCatalog.Preset.C_PLUS to "C+",
                        ).toImmutableMap(),
                        title = stringResource(TLMR.strings.pref_anime4k_preset),
                        subtitle = stringResource(TLMR.strings.pref_anime4k_preset_summary),
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = anime4kQuality,
                        entries = mapOf(
                            Anime4KShaderCatalog.Quality.FAST to stringResource(TLMR.strings.pref_anime4k_quality_fast),
                            Anime4KShaderCatalog.Quality.BALANCED to stringResource(TLMR.strings.pref_anime4k_quality_balanced),
                            Anime4KShaderCatalog.Quality.HIGH to stringResource(TLMR.strings.pref_anime4k_quality_high),
                        ).toImmutableMap(),
                        title = stringResource(TLMR.strings.pref_anime4k_quality),
                        subtitle = stringResource(TLMR.strings.pref_anime4k_quality_summary),
                        enabled = selectedAnime4kPreset != Anime4KShaderCatalog.Preset.OFF,
                    ),
                ),
            ),
        )
    }
}
