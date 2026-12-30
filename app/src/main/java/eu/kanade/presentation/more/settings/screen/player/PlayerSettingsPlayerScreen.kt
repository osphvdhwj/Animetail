package eu.kanade.presentation.more.settings.screen.player

import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PictureInPicture
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import eu.kanade.core.preference.asState
import eu.kanade.domain.base.BasePreferences
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.player.AMNIS
import eu.kanade.tachiyomi.ui.player.JUST_PLAYER
import eu.kanade.tachiyomi.ui.player.MPV_KT
import eu.kanade.tachiyomi.ui.player.MPV_KT_PREVIEW
import eu.kanade.tachiyomi.ui.player.MPV_PLAYER
import eu.kanade.tachiyomi.ui.player.MPV_REMOTE
import eu.kanade.tachiyomi.ui.player.MX_PLAYER
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_FREE
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_PRO
import eu.kanade.tachiyomi.ui.player.NEXT_PLAYER
import eu.kanade.tachiyomi.ui.player.PlayerOrientation
import eu.kanade.tachiyomi.ui.player.SeekbarStyle
import eu.kanade.tachiyomi.ui.player.VLC_PLAYER
import eu.kanade.tachiyomi.ui.player.WEB_VIDEO_CASTER
import eu.kanade.tachiyomi.ui.player.X_PLAYER
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.LocalHttpServerHolder
import eu.kanade.tachiyomi.util.LocalHttpServerService
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.text.NumberFormat

object PlayerSettingsPlayerScreen : Screen(), SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_internal

    @Composable
    override fun getPreferences(): List<Preference> {
        val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
        val basePreferences = remember { Injekt.get<BasePreferences>() }
        val deviceSupportsPip = basePreferences.deviceHasPip
        val localHttpServerHolder = remember { Injekt.get<LocalHttpServerHolder>() }

        return listOfNotNull(
            getPlaybackGroup(playerPreferences),
            getControlsGroup(playerPreferences),
            getControlsAndButtonsGroup(playerPreferences),
            getDisplayGroup(playerPreferences),
            getIntroSkipGroup(playerPreferences),
            if (deviceSupportsPip) getPipGroup(playerPreferences) else null,
            getHosterGroup(playerPreferences),
            getCastGroup(playerPreferences),
            geCastServerGroup(localHttpServerHolder),
            getExternalPlayerGroup(
                playerPreferences = playerPreferences,
                basePreferences = basePreferences,
            ),
        )
    }

    @Composable
    private fun getPlaybackGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = "Playback",
            icon = Icons.Outlined.PlayCircle,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.progressPreference(),
                    entries = persistentMapOf(
                        1.00F to stringResource(AYMR.strings.pref_progress_100),
                        0.95F to stringResource(AYMR.strings.pref_progress_95),
                        0.90F to stringResource(AYMR.strings.pref_progress_90),
                        0.85F to stringResource(AYMR.strings.pref_progress_85),
                        0.80F to stringResource(AYMR.strings.pref_progress_80),
                        0.75F to stringResource(AYMR.strings.pref_progress_75),
                        0.70F to stringResource(AYMR.strings.pref_progress_70),
                    ),
                    title = stringResource(AYMR.strings.pref_progress_mark_as_seen),
                    icon = Icons.Outlined.Timer,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.preserveWatchingPosition(),
                    title = stringResource(AYMR.strings.pref_preserve_watching_position),
                    icon = Icons.Outlined.History,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.defaultPlayerOrientationType(),
                    entries = PlayerOrientation.entries.associateWith {
                        stringResource(it.titleRes)
                    }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_category_player_orientation),
                    icon = Icons.Outlined.ScreenRotation,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.rememberLastVideo(),
                    title = stringResource(TLMR.strings.pref_remember_last_video),
                    subtitle = stringResource(TLMR.strings.pref_remember_last_video_summary),
                    icon = Icons.Outlined.History,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.rememberTrackChoices(),
                    title = stringResource(TLMR.strings.pref_remember_track_choices),
                    subtitle = stringResource(TLMR.strings.pref_remember_track_choices_summary),
                    icon = Icons.Outlined.Audiotrack,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.preloadNextEpisode(),
                    title = stringResource(TLMR.strings.pref_preload_next_episode),
                    subtitle = stringResource(TLMR.strings.pref_preload_next_episode_summary),
                    icon = Icons.Outlined.PlayCircle,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.switchOnFailure(),
                    title = "Auto-switch video on playback failure",
                    subtitle = "Try the best remaining server or quality when playback fails.",
                    icon = Icons.Outlined.Refresh,
                ),
            ),
        )
    }

    @Composable
    private fun getControlsGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val allowGestures = playerPreferences.allowGestures()
        val showLoading = playerPreferences.showLoadingCircle()
        val showChapter = playerPreferences.showCurrentChapter()
        val rememberPlayerBrightness = playerPreferences.rememberPlayerBrightness()
        val rememberPlayerVolume = playerPreferences.rememberPlayerVolume()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_controls),
            icon = Icons.Outlined.Tune,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = allowGestures,
                    title = stringResource(AYMR.strings.pref_controls_allow_gestures_in_panels),
                    icon = Icons.Outlined.TouchApp,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showLoading,
                    title = stringResource(AYMR.strings.pref_controls_show_loading),
                    icon = Icons.Outlined.Timer,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showChapter,
                    title = stringResource(AYMR.strings.pref_controls_show_chapter_indicator),
                    subtitle = stringResource(AYMR.strings.pref_controls_show_chapter_indicator_info),
                    icon = Icons.Outlined.Subtitles,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = rememberPlayerBrightness,
                    title = stringResource(AYMR.strings.pref_remember_brightness),
                    icon = Icons.Outlined.BrightnessMedium,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = rememberPlayerVolume,
                    title = stringResource(AYMR.strings.pref_remember_volume),
                    icon = Icons.Outlined.VolumeUp,
                ),
            ),
        )
    }

    @Composable
    private fun getControlsAndButtonsGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = "Controls & Buttons",
            icon = Icons.Outlined.Gesture,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.compactPortraitControls(),
                    title = "Compact portrait controls",
                    subtitle = "Collapse secondary top-bar buttons in portrait so the title and primary controls stay clear",
                    icon = Icons.Outlined.Smartphone,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showDecoderButton(),
                    title = "Show decoder button",
                    icon = Icons.Outlined.Memory,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showAutoPlayButton(),
                    title = "Show auto-play toggle",
                    icon = Icons.Outlined.PlayCircle,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showLockButton(),
                    title = "Show lock controls button",
                    icon = Icons.Outlined.Lock,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showRotateButton(),
                    title = "Show screen rotation button",
                    icon = Icons.Outlined.ScreenRotation,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showSpeedButton(),
                    title = "Show playback speed button",
                    icon = Icons.Outlined.Speed,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showRepeatButton(),
                    title = "Show repeat button",
                    icon = Icons.Outlined.Repeat,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showAbLoopButton(),
                    title = "Show A-B loop button",
                    icon = Icons.Outlined.RepeatOne,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showSnapshotButton(),
                    title = "Show snapshot button",
                    icon = Icons.Outlined.PhotoCamera,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.showAspectButton(),
                    title = "Show aspect ratio button",
                    icon = Icons.Outlined.AspectRatio,
                ),
            ),
        )
    }

    @Composable
    private fun getHosterGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val showFailure = playerPreferences.showFailedHosters()
        val showEmpty = playerPreferences.showEmptyHosters()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_hosters),
            icon = Icons.Outlined.Language,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = showFailure,
                    title = stringResource(AYMR.strings.pref_hosters_show_failure),
                    icon = Icons.Outlined.VisibilityOff,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showEmpty,
                    title = stringResource(AYMR.strings.pref_hosters_show_empty),
                    icon = Icons.Outlined.Visibility,
                ),
            ),
        )
    }

    @Composable
    private fun getDisplayGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val fullScreen = playerPreferences.playerFullscreen()
        val hideControls = playerPreferences.hideControls()
        val displayVol = playerPreferences.displayVolPer()
        val showSystemBar = playerPreferences.showSystemStatusBar()
        val reduceMotion = playerPreferences.reduceMotion()
        val hideTime = playerPreferences.playerTimeToDisappear()

        val panelOpacityPref = playerPreferences.panelOpacity()
        val panelOpacity by panelOpacityPref.collectAsState()
        val numberFormat = remember { NumberFormat.getPercentInstance() }

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_display),
            icon = Icons.Outlined.Visibility,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = fullScreen,
                    title = stringResource(AYMR.strings.pref_player_fullscreen),
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
                    icon = Icons.Outlined.Fullscreen,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = hideControls,
                    title = stringResource(AYMR.strings.pref_player_hide_controls),
                    icon = Icons.Outlined.VisibilityOff,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = displayVol,
                    title = stringResource(AYMR.strings.pref_controls_display_volume_percentage),
                    icon = Icons.Outlined.VolumeUp,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showSystemBar,
                    title = stringResource(AYMR.strings.pref_show_system_bar),
                    icon = Icons.Outlined.Tune,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = reduceMotion,
                    title = stringResource(AYMR.strings.pref_reduce_motion),
                    icon = Icons.Outlined.Speed,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.seekbarStyle(),
                    entries = SeekbarStyle.entries.associateWith { it.title }.toPersistentMap(),
                    title = "Seekbar style",
                    icon = Icons.Outlined.Tune,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.hidePlayerButtonsBackground(),
                    title = "Hide player button backgrounds",
                    subtitle = "Remove the translucent circular background behind player overlay buttons",
                    icon = Icons.Outlined.VisibilityOff,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = hideTime,
                    entries = listOf(500, 1000, 1500, 2000, 2500, 3000, 3500, 4000, 4500, 5000).associateWith {
                        stringResource(AYMR.strings.pref_player_time_to_disappear_summary, it)
                    }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_player_time_to_disappear),
                    icon = Icons.Outlined.Timer,
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = panelOpacity,
                    valueRange = 0..100,
                    title = stringResource(AYMR.strings.pref_panel_opacity),
                    subtitle = numberFormat.format(panelOpacity / 100f),
                    icon = Icons.Outlined.Opacity,
                    onValueChanged = {
                        panelOpacityPref.set(it)
                        true
                    },
                ),
            ),
        )
    }

    @Composable
    private fun getIntroSkipGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val enableSkipIntro = playerPreferences.enableSkipIntro()
        val isIntroSkipEnabled by enableSkipIntro.collectAsState()

        val enableAutoAniSkip = playerPreferences.autoSkipIntro()
        val enableNetflixAniSkip = playerPreferences.enableNetflixStyleIntroSkip()
        val waitingTimeAniSkip = playerPreferences.waitingTimeIntroSkip()

        // AniSkip
        val enableAniSkip = playerPreferences.aniSkipEnabled()
        val disableAniSkipChapters = playerPreferences.disableAniSkipOnChapters()
        val isAniSkipEnabled by enableAniSkip.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_intro_skip),
            icon = Icons.Outlined.SkipNext,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableSkipIntro,
                    title = stringResource(AYMR.strings.pref_enable_intro_skip),
                    icon = Icons.Outlined.SkipNext,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableAutoAniSkip,
                    title = stringResource(AYMR.strings.pref_enable_auto_skip_ani_skip),
                    enabled = isIntroSkipEnabled,
                    icon = Icons.Outlined.FastForward,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableNetflixAniSkip,
                    title = stringResource(AYMR.strings.pref_enable_netflix_style_aniskip),
                    enabled = isIntroSkipEnabled,
                    icon = Icons.Outlined.FastForward,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = waitingTimeAniSkip,
                    entries = persistentMapOf(
                        5 to stringResource(AYMR.strings.pref_waiting_time_aniskip_5),
                        6 to stringResource(AYMR.strings.pref_waiting_time_aniskip_6),
                        7 to stringResource(AYMR.strings.pref_waiting_time_aniskip_7),
                        8 to stringResource(AYMR.strings.pref_waiting_time_aniskip_8),
                        9 to stringResource(AYMR.strings.pref_waiting_time_aniskip_9),
                        10 to stringResource(AYMR.strings.pref_waiting_time_aniskip_10),
                    ),
                    title = stringResource(AYMR.strings.pref_waiting_time_aniskip),
                    enabled = isIntroSkipEnabled,
                    icon = Icons.Outlined.Timer,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableAniSkip,
                    title = stringResource(AYMR.strings.pref_enable_aniskip),
                    enabled = isIntroSkipEnabled,
                    icon = Icons.Outlined.SkipNext,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = disableAniSkipChapters,
                    title = stringResource(AYMR.strings.pref_disable_aniskip_chapter),
                    enabled = isIntroSkipEnabled && isAniSkipEnabled,
                    icon = Icons.Outlined.Subtitles,
                ),
                Preference.PreferenceItem.InfoPreference(
                    title = stringResource(AYMR.strings.pref_category_player_aniskip_info),
                    enabled = isIntroSkipEnabled,
                ),
            ),
        )
    }

    @Composable
    private fun getPipGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val enablePip = playerPreferences.enablePip()
        val pipEpisodeToasts = playerPreferences.pipEpisodeToasts()
        val pipOnExit = playerPreferences.pipOnExit()
        val pipReplaceWithPrevious = playerPreferences.pipReplaceWithPrevious()

        val isPipEnabled by enablePip.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_pip),
            icon = Icons.Outlined.PictureInPicture,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enablePip,
                    title = stringResource(AYMR.strings.pref_enable_pip),
                    icon = Icons.Outlined.PictureInPicture,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = pipEpisodeToasts,
                    title = stringResource(AYMR.strings.pref_pip_episode_toasts),
                    enabled = isPipEnabled,
                    icon = Icons.Outlined.Subtitles,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = pipOnExit,
                    title = stringResource(AYMR.strings.pref_pip_on_exit),
                    enabled = isPipEnabled,
                    icon = Icons.Outlined.PlayArrow,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = pipReplaceWithPrevious,
                    title = stringResource(AYMR.strings.pref_pip_replace_with_previous),
                    enabled = isPipEnabled,
                    icon = Icons.Outlined.Repeat,
                ),
            ),
        )
    }

    @Composable
    private fun getCastGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val enableCast = playerPreferences.enableCast()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_category_cast),
            icon = Icons.Outlined.Cast,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableCast,
                    title = stringResource(TLMR.strings.pref_enable_cast),
                    icon = Icons.Outlined.Cast,
                ),
            ),
        )
    }

    @Composable
    private fun getExternalPlayerGroup(
        playerPreferences: PlayerPreferences,
        basePreferences: BasePreferences,
    ): Preference.PreferenceGroup {
        val alwaysUseExternalPlayer = playerPreferences.alwaysUseExternalPlayer()
        val externalPlayerPreference = playerPreferences.externalPlayerPreference()

        val pm = basePreferences.context.packageManager
        val installedPackages = pm.getInstalledPackages(0)
        val supportedPlayers = installedPackages.filter { it.packageName in externalPlayers }

        val packageNames = supportedPlayers.map { it.packageName }
        val packageNamesReadable = supportedPlayers
            .map { pm.getApplicationLabel(it.applicationInfo!!).toString() }

        val packageNamesMap: Map<String, String> =
            packageNames.zip(packageNamesReadable)
                .toMap()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_external_player),
            icon = Icons.Outlined.OpenInNew,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = alwaysUseExternalPlayer,
                    title = stringResource(AYMR.strings.pref_always_use_external_player),
                    icon = Icons.Outlined.OpenInNew,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = externalPlayerPreference,
                    entries = (mapOf("" to "None") + packageNamesMap).toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_external_player_preference),
                    icon = Icons.Outlined.PlayArrow,
                ),
            ),
        )
    }

    @Composable
    private fun geCastServerGroup(
        localHttpServerHolder: LocalHttpServerHolder,
    ): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_category_castserver),
            icon = Icons.Outlined.Dns,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.EditTextPreference(
                    preference = localHttpServerHolder.port(),
                    title = stringResource(TLMR.strings.pref_cast_server_port),
                    icon = Icons.Outlined.Dns,
                    onValueChanged = {
                        try {
                            Integer.parseInt(it)
                            LocalHttpServerService.stop()
                            true
                        } catch (e: Exception) {
                            false
                        }
                    },
                ),
            ),
        )
    }
}

val externalPlayers = listOf(
    MPV_PLAYER,
    MX_PLAYER,
    MX_PLAYER_FREE,
    MX_PLAYER_PRO,
    VLC_PLAYER,
    MPV_KT,
    MPV_KT_PREVIEW,
    MPV_REMOTE,
    JUST_PLAYER,
    NEXT_PLAYER,
    X_PLAYER,
    WEB_VIDEO_CASTER,
    AMNIS,
)
