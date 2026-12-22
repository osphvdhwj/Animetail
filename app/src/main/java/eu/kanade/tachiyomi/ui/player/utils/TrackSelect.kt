package eu.kanade.tachiyomi.ui.player.utils

import androidx.core.os.LocaleListCompat
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.rust.RustCoreEngine
import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import java.util.Locale

@Inject
class TrackSelect(
    private val subtitlePreferences: SubtitlePreferences,
    private val audioPreferences: AudioPreferences,
) {

    fun getPreferredTrackIndex(tracks: List<VideoTrack>, subtitle: Boolean = true): VideoTrack? {
        if (tracks.isEmpty()) return null

        val prefLangs = if (subtitle) {
            subtitlePreferences.preferredSubLanguages().get().split(",")
        } else {
            audioPreferences.preferredAudioLanguages().get()
        }.split(",").map(String::trim).filter(String::isNotEmpty)

        val whitelist = if (subtitle) {
            subtitlePreferences.subtitleWhitelist().get()
        } else {
            ""
        }.split(",").map(String::trim).filter(String::isNotEmpty)

        val blacklist = if (subtitle) {
            subtitlePreferences.subtitleBlacklist().get()
        } else {
            ""
        }.split(",").map(String::trim).filter(String::isNotEmpty)

        val locales = prefLangs.map(Locale::forLanguageTag).ifEmpty {
            listOfNotNull(LocaleListCompat.getDefault()[0])
        }
        val prefLangSpecs = locales.map { locale ->
            val iso3 = runCatching { locale.isO3Language }.getOrDefault("").lowercase()
            val iso2 = locale.language.lowercase()
            val english = locale.getDisplayName(Locale.ENGLISH).substringBefore(" (").lowercase()
            val local = locale.getDisplayName(locale).lowercase()
            "$iso3|$iso2|$english|$local"
        }

        val idx = RustCoreEngine.pickPreferredTrackIndex(
            trackNames = tracks.map { it.name },
            trackLangs = tracks.map { it.language.orEmpty() },
            prefLangSpecs = prefLangSpecs,
            whitelist = whitelist,
            blacklist = blacklist,
        )
        return tracks.getOrNull(idx)
    }
}
