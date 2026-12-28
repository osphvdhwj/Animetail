package eu.kanade.tachiyomi.ui.player.settings

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.ui.player.PlayerOrientation
import eu.kanade.tachiyomi.ui.player.SeekbarStyle
import eu.kanade.tachiyomi.ui.player.VideoAspect
import eu.kanade.tachiyomi.ui.more.LocalVideoViewMode
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum

@Inject
@SingleIn(AppScope::class)
class PlayerPreferences(
    private val preferenceStore: PreferenceStore,
) {
    fun preserveWatchingPosition() = preferenceStore.getBoolean(
        "pref_preserve_watching_position",
        false,
    )
    fun progressPreference() = preferenceStore.getFloat("pref_progress_preference", 0.85F)
    fun rememberLastVideo() = preferenceStore.getBoolean("pref_remember_last_video", true)
    fun rememberTrackChoices() = preferenceStore.getBoolean("pref_remember_track_choices", true)
    fun preloadNextEpisode() = preferenceStore.getBoolean("pref_preload_next_episode", true)
    fun defaultPlayerOrientationType() = preferenceStore.getEnum(
        "pref_default_player_orientation_type_key",
        PlayerOrientation.Video,
    )

    // Controls

    fun allowGestures() = preferenceStore.getBoolean("pref_allow_gestures_in_panels", false)
    fun showLoadingCircle() = preferenceStore.getBoolean("pref_show_loading", true)
    fun showCurrentChapter() = preferenceStore.getBoolean("pref_show_current_chapter", true)
    fun rememberPlayerBrightness() = preferenceStore.getBoolean("pref_remember_brightness", false)
    fun playerBrightnessValue() = preferenceStore.getFloat("player_brightness_value", -1.0F)
    fun rememberPlayerVolume() = preferenceStore.getBoolean("pref_remember_volume", false)
    fun playerVolumeValue() = preferenceStore.getFloat("player_volume_value", -1.0F)

    fun showDoubleTapOvals() = preferenceStore.getBoolean("show_double_tap_ovals", true)
    fun showSeekIcon() = preferenceStore.getBoolean("show_seek_icons", true)
    fun showSeekTimeWhileSeeking() = preferenceStore.getBoolean("show_seek_time_while_seeking", true)

    // Hoster

    fun showFailedHosters() = preferenceStore.getBoolean("pref_show_failed_hosters", false)
    fun showEmptyHosters() = preferenceStore.getBoolean("pref_show_empty_hosters", false)

    // Display

    fun playerFullscreen() = preferenceStore.getBoolean("player_fullscreen", true)
    fun hideControls() = preferenceStore.getBoolean("player_hide_controls", false)
    fun displayVolPer() = preferenceStore.getBoolean("pref_display_vol_as_per", true)
    fun showSystemStatusBar() = preferenceStore.getBoolean("pref_show_system_status_bar", false)
    fun reduceMotion() = preferenceStore.getBoolean("pref_reduce_motion", false)
    fun seekbarStyle() = preferenceStore.getEnum("pref_player_seekbar_style", SeekbarStyle.Wavy)
    fun hidePlayerButtonsBackground() = preferenceStore.getBoolean("pref_hide_player_buttons_background", false)
    fun compactPortraitControls() = preferenceStore.getBoolean("pref_compact_portrait_controls", true)
    fun holdSpeedSliderExpanded() = preferenceStore.getBoolean("pref_hold_speed_slider_expanded", false)
    fun showDecoderButton() = preferenceStore.getBoolean("pref_show_decoder_button", true)
    fun showAutoPlayButton() = preferenceStore.getBoolean("pref_show_auto_play_button", true)
    fun showLockButton() = preferenceStore.getBoolean("pref_show_lock_button", true)
    fun showRotateButton() = preferenceStore.getBoolean("pref_show_rotate_button", true)
    fun showSpeedButton() = preferenceStore.getBoolean("pref_show_speed_button", true)
    fun showRepeatButton() = preferenceStore.getBoolean("pref_show_repeat_button", true)
    fun showAbLoopButton() = preferenceStore.getBoolean("pref_show_ab_loop_button", true)
    fun showSnapshotButton() = preferenceStore.getBoolean("pref_show_snapshot_button", true)
    fun showAspectButton() = preferenceStore.getBoolean("pref_show_aspect_button", true)
    fun playerTimeToDisappear() = preferenceStore.getInt("pref_player_time_to_disappear", 4000)
    fun panelOpacity() = preferenceStore.getInt("pref_panel_opacity", 60)

    // Skip intro button

    fun enableSkipIntro() = preferenceStore.getBoolean("pref_enable_skip_intro", true)
    fun autoSkipIntro() = preferenceStore.getBoolean("pref_enable_auto_skip_ani_skip", false)
    fun enableNetflixStyleIntroSkip() = preferenceStore.getBoolean(
        "pref_enable_netflixStyle_aniskip",
        false,
    )
    fun waitingTimeIntroSkip() = preferenceStore.getInt("pref_waiting_time_aniskip", 5)
    fun aniSkipEnabled() = preferenceStore.getBoolean("pref_enable_ani_skip", false)
    fun disableAniSkipOnChapters() = preferenceStore.getBoolean("pref_disabled_ani_skip_chapters", true)

    // PiP

    fun enablePip() = preferenceStore.getBoolean("pref_enable_pip", true)
    fun pipEpisodeToasts() = preferenceStore.getBoolean("pref_pip_episode_toasts", true)
    fun pipOnExit() = preferenceStore.getBoolean("pref_pip_on_exit", false)
    fun pipReplaceWithPrevious() = preferenceStore.getBoolean("pip_replace_with_previous", false)

    // External player

    fun enableCast() = preferenceStore.getBoolean("pref_enable_cast", false)

    fun alwaysUseExternalPlayer() = preferenceStore.getBoolean(
        "pref_always_use_external_player",
        false,
    )
    fun externalPlayerPreference() = preferenceStore.getString("external_player_preference", "")

    // Local video browser
    fun localVideoGridView() = preferenceStore.getBoolean("pref_local_video_grid_view", false)
    fun localVideoSortOrder() = preferenceStore.getString("pref_local_video_sort_order", "recent")
    fun localVideoFolderSortOrder() = preferenceStore.getString("pref_local_video_folder_sort_order", "")
    fun localVideoVideoSortOrder() = preferenceStore.getString("pref_local_video_video_sort_order", "")
    fun localVideoViewMode() = preferenceStore.getEnum("pref_local_video_view_mode", LocalVideoViewMode.ALBUM)
    fun localVideoFolderGridColumns() = preferenceStore.getInt("pref_local_video_folder_grid_columns", localVideoGridColumns().get().coerceIn(1, 10))
    fun localVideoVideoGridColumns() = preferenceStore.getInt("pref_local_video_video_grid_columns", localVideoGridColumns().get().coerceIn(1, 10))
    fun localVideoFolderFields() = preferenceStore.getStringSet(
        "pref_local_video_folder_fields",
        setOf("full_name", "total_videos", "total_duration", "folder_size"),
    )
    fun localVideoVideoFields() = preferenceStore.getStringSet(
        "pref_local_video_video_fields",
        setOf("full_name", "path", "size", "duration"),
    )
    fun localVideoRecentHistory() = preferenceStore.getString("pref_local_video_recent_history", "")
    fun localVideoPlaylists() = preferenceStore.getString("pref_local_video_playlists", "")
    fun localVideoResumePositions() = preferenceStore.getString("pref_local_video_resume_positions", "")
    fun localVideoResumePlaybackEnabled() = preferenceStore.getBoolean("pref_local_video_resume_playback_enabled", true)
    fun localVideoPlaybackQueue() = preferenceStore.getString("pref_local_video_playback_queue", "")
    fun localVideoPlayVisibleQueue() = preferenceStore.getBoolean("pref_local_video_play_visible_queue", true)
    fun localVideoManageTreeUri() = preferenceStore.getString("pref_local_video_manage_tree_uri", "")
    fun localVideoShowThumbnails() = preferenceStore.getBoolean("pref_local_video_show_thumbnails", true)
    fun localVideoShowFileSize() = preferenceStore.getBoolean("pref_local_video_show_file_size", true)
    fun localVideoShowDuration() = preferenceStore.getBoolean("pref_local_video_show_duration", true)
    fun localVideoShowProgress() = preferenceStore.getBoolean("pref_local_video_show_progress", true)
    fun localVideoShowFolderPath() = preferenceStore.getBoolean("pref_local_video_show_folder_path", true)
    fun localVideoShowResolution() = preferenceStore.getBoolean("pref_local_video_show_resolution", false)
    fun localVideoShowDate() = preferenceStore.getBoolean("pref_local_video_show_date", false)
    fun localVideoAutoScrollLastPlayed() = preferenceStore.getBoolean("pref_local_video_auto_scroll_last_played", false)
    fun localVideoGridColumns() = preferenceStore.getInt("pref_local_video_grid_columns", 2)
    fun localVideoBlacklistedFolders() = preferenceStore.getStringSet("pref_local_video_blacklisted_folders", emptySet())
    fun localVideoHideDotFolders() = preferenceStore.getBoolean("pref_local_video_hide_dot_folders", true)
    fun localVideoRememberLastFolder() = preferenceStore.getBoolean("pref_local_video_remember_last_folder", true)
    fun localVideoLastFolderPath() = preferenceStore.getString("pref_local_video_last_folder_path", "")
    fun blacklistedVideoUris() = preferenceStore.getStringSet("blacklisted_video_uris", emptySet())

    // Non-preferences

    fun playerSpeed() = preferenceStore.getFloat("pref_player_speed", 1f)
    fun speedPresets() = preferenceStore.getStringSet(
        "default_speed_presets",
        setOf("0.25", "0.5", "0.75", "1.0", "1.25", "1.5", "1.75", "2.0", "2.5", "3.0", "3.5", "4.0"),
    )
    fun invertDuration() = preferenceStore.getBoolean("invert_duration", false)
    fun aspectState() = preferenceStore.getEnum("pref_player_aspect_state", VideoAspect.Fit)

    // Old

    fun autoplayEnabled() = preferenceStore.getBoolean("pref_auto_play_enabled", false)

    fun switchOnFailure() = preferenceStore.getBoolean("pref_switch_on_failure", true)
}
