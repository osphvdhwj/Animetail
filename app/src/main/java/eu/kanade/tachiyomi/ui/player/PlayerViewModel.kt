/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/*
 * Code is a mix between PlayerViewModel from mpvKt and the former
 * PlayerViewModel from Aniyomi.
 */
package eu.kanade.tachiyomi.ui.player

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.LruCache
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.entries.anime.interactor.SetAnimeViewerFlags
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.domain.items.episode.model.toDbEpisode
import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.domain.track.anime.interactor.TrackEpisode
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.more.settings.screen.player.custombutton.CustomButtonFetchState
import eu.kanade.presentation.more.settings.screen.player.custombutton.getButtons
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SerializableHoster.Companion.toHosterList
import eu.kanade.tachiyomi.animesource.model.ThumbnailInfo
import eu.kanade.tachiyomi.animesource.model.TileInfo
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.cache.AnimeBackgroundCache
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import eu.kanade.tachiyomi.data.database.models.anime.Episode
import eu.kanade.tachiyomi.data.database.models.anime.EpisodeImpl
import eu.kanade.tachiyomi.data.database.models.anime.isRecognizedNumber
import eu.kanade.tachiyomi.data.database.models.anime.toDomainEpisode
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadCache
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.saver.Image
import eu.kanade.tachiyomi.data.saver.ImageSaver
import eu.kanade.tachiyomi.data.saver.Location
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.anilist.Anilist
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList
import eu.kanade.tachiyomi.ui.more.LocalVideoRecentHistoryPolicy
import eu.kanade.tachiyomi.ui.more.LocalVideoResumePolicy
import eu.kanade.tachiyomi.ui.player.controls.components.IndexedSegment
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.getChangedAt
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.loader.EpisodeStreamCache
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.ui.player.loader.LastPlayedVideo
import eu.kanade.tachiyomi.ui.player.loader.LastPlayedVideoStore
import eu.kanade.tachiyomi.ui.player.loader.RememberedTrack
import eu.kanade.tachiyomi.ui.player.loader.RememberedTracks
import eu.kanade.tachiyomi.ui.player.loader.RememberedTracksStore
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamSource
import eu.kanade.tachiyomi.ui.player.settings.DecoderPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.utils.AniSkipApi
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils.Companion.chapterTypeFromRustCode
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils.Companion.getStringRes
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils.Companion.toRustCode
import eu.kanade.tachiyomi.ui.player.utils.EpisodeCompletionTracker
import eu.kanade.tachiyomi.ui.player.utils.EpisodeProgressSaver
import eu.kanade.tachiyomi.ui.player.utils.PlaybackEarlyEndDetector
import eu.kanade.tachiyomi.ui.player.utils.PlaybackStallDetector
import eu.kanade.tachiyomi.ui.player.utils.TrackSelect
import eu.kanade.tachiyomi.ui.reader.SaveImageNotifier
import eu.kanade.tachiyomi.util.editBackground
import eu.kanade.tachiyomi.util.editCover
import eu.kanade.tachiyomi.util.editThumbnail
import eu.kanade.tachiyomi.util.episode.filterDownloadedEpisodes
import eu.kanade.tachiyomi.util.lang.byteSize
import eu.kanade.tachiyomi.util.lang.takeBytes
import eu.kanade.tachiyomi.util.storage.DiskUtil
import eu.kanade.tachiyomi.util.storage.cacheImageDir
import eu.kanade.tachiyomi.util.system.toast
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.runBlocking
import logcat.LogPriority
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.custombuttons.interactor.GetCustomButtons
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.anime.interactor.UpsertAnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.interactor.UpdateEpisode
import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.items.episode.service.getEpisodeSort
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.source.local.entries.anime.isLocal
import tachiyomi.source.local.image.anime.LocalAnimeBackgroundManager
import tachiyomi.source.local.image.anime.LocalAnimeCoverManager
import tachiyomi.source.local.image.anime.LocalEpisodeThumbnailManager
import java.io.File
import java.io.InputStream
import java.util.Date
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.time.Duration.Companion.seconds
private const val NETWORK_STREAM_ANIME_ID = Long.MIN_VALUE + 101
private const val NETWORK_STREAM_EPISODE_ID = Long.MIN_VALUE + 102
private const val STALL_TIMEOUT_SECONDS = 10

@AssistedInject
class PlayerViewModel(
    @Assisted private val savedState: SavedStateHandle,
    private val context: Context,
    private val sourceManager: AnimeSourceManager,
    private val downloadManager: AnimeDownloadManager,
    private val imageSaver: ImageSaver,
    private val downloadPreferences: DownloadPreferences,
    private val trackPreferences: TrackPreferences,
    private val trackEpisode: TrackEpisode,
    private val getAnime: GetAnime,
    private val getNextEpisodes: GetNextEpisodes,
    private val getEpisodesByAnimeId: GetEpisodesByAnimeId,
    private val getAnimeCategories: GetAnimeCategories,
    private val getTracks: GetAnimeTracks,
    private val upsertHistory: UpsertAnimeHistory,
    private val updateEpisode: UpdateEpisode,
    private val setAnimeViewerFlags: SetAnimeViewerFlags,
    internal val playerPreferences: PlayerPreferences,
    internal val gesturePreferences: GesturePreferences,
    internal val decoderPreferences: DecoderPreferences,
    private val basePreferences: BasePreferences,
    private val getCustomButtons: GetCustomButtons,
    private val trackSelect: TrackSelect,
    private val getIncognitoState: GetAnimeIncognitoState,
    private val libraryPreferences: LibraryPreferences,
    uiPreferences: UiPreferences,
    private val downloadCache: AnimeDownloadCache,
    private val updateAnime: UpdateAnime,
    private val coverCache: AnimeCoverCache,
    private val backgroundCache: AnimeBackgroundCache,
    private val localAnimeCoverManager: LocalAnimeCoverManager,
    private val localAnimeBackgroundManager: LocalAnimeBackgroundManager,
    private val localEpisodeThumbnailManager: LocalEpisodeThumbnailManager,
    private val trackerManager: TrackerManager,
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(PlayerViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): PlayerViewModel {
            return create(extras.createSavedStateHandle())
        }

        fun create(@Assisted savedState: SavedStateHandle): PlayerViewModel
    }

    val cachePath: String = context.cacheDir.path

    val mpv = MPV(context.applicationContext) {
        it.setOptionString("config", "yes")
        it.setOptionString("config-dir", context.filesDir.resolve(PlayerActivity.MPV_DIR).toString())
        it.setOptionString("gpu-shader-cache-dir", cachePath)
        it.setOptionString("icc-cache-dir", cachePath)
        it.setOptionString("keep-open", "yes")
    }

    private val eventChannel = Channel<Event>(capacity = 64)
    val eventFlow = eventChannel.receiveAsFlow()

    // Persist explicit track picks in order, even if the player closes immediately afterwards.
    private val trackChoiceWrites = Channel<() -> Unit>(Channel.UNLIMITED).also { writes ->
        ProcessLifecycleOwner.get().lifecycleScope.launchIO { for (write in writes) write() }
    }

    private val audioManager by lazy { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    private val _currentPlaylist = MutableStateFlow<List<Episode>>(emptyList())
    val currentPlaylist = _currentPlaylist.asStateFlow()

    private val _isStopped = MutableStateFlow(false)
    val isStopped = _isStopped.asStateFlow()

    private val _hasPreviousEpisode = MutableStateFlow(false)
    val hasPreviousEpisode = _hasPreviousEpisode.asStateFlow()

    private val _hasNextEpisode = MutableStateFlow(false)
    val hasNextEpisode = _hasNextEpisode.asStateFlow()

    private val _currentEpisode = MutableStateFlow<Episode?>(null)
    val currentEpisode = _currentEpisode.asStateFlow()

    private val _currentAnime = MutableStateFlow<Anime?>(null)
    val currentAnime = _currentAnime.asStateFlow()

    private val _currentSource = MutableStateFlow<AnimeSource?>(null)
    val currentSource = _currentSource.asStateFlow()

    private val _isEpisodeOnline = MutableStateFlow(false)
    val isEpisodeOnline = _isEpisodeOnline.asStateFlow()

    private val _isLoadingEpisode = MutableStateFlow(false)
    val isLoadingEpisode = _isLoadingEpisode.asStateFlow()

    private val _currentDecoder = MutableStateFlow(getDecoderFromValue(mpv.getPropertyString("hwdec") ?: ""))
    val currentDecoder = _currentDecoder.asStateFlow()

    val mediaTitle = MutableStateFlow("")
    val animeTitle = MutableStateFlow("")

    val isLoading = MutableStateFlow(true)
    val playbackSpeed = MutableStateFlow(playerPreferences.playerSpeed().get())
    val isHoldingSpeed = MutableStateFlow(false)
    val isHoldSpeedLocked = MutableStateFlow(false)
    private var preHoldSpeed: Float? = null

    val videoZoomScale = MutableStateFlow(1f)
    private var videoPanX: Double = 0.0
    private var videoPanY: Double = 0.0

    val loopFileEnabled = MutableStateFlow(false)
    val mirrorHorizontal = MutableStateFlow(false)
    val flipVertical = MutableStateFlow(false)
    val nightModeEnabled = MutableStateFlow(false)
    private val mpvClosed = AtomicBoolean(false)

    private val _subtitleTracks = MutableStateFlow<List<VideoTrack>>(emptyList())
    val subtitleTracks = _subtitleTracks.asStateFlow()
    private val _selectedSubtitles = MutableStateFlow(Pair(-1, -1))
    val selectedSubtitles = _selectedSubtitles.asStateFlow()

    private val _audioTracks = MutableStateFlow<List<VideoTrack>>(emptyList())
    val audioTracks = _audioTracks.asStateFlow()
    private val _selectedAudio = MutableStateFlow(-1)
    val selectedAudio = _selectedAudio.asStateFlow()

    val isLoadingTracks = MutableStateFlow(true)
    val isCasting = MutableStateFlow(false)

    private val _hosterList = MutableStateFlow<List<Hoster>>(emptyList())
    val hosterList = _hosterList.asStateFlow()
    private val _isLoadingHosters = MutableStateFlow(true)
    val isLoadingHosters = _isLoadingHosters.asStateFlow()
    private val _hosterState = MutableStateFlow<List<HosterState>>(emptyList())
    val hosterState = _hosterState.asStateFlow()
    private val _hosterExpandedList = MutableStateFlow<List<Boolean>>(emptyList())
    val hosterExpandedList = _hosterExpandedList.asStateFlow()
    private val _selectedHosterVideoIndex = MutableStateFlow(Pair(-1, -1))
    val selectedHosterVideoIndex = _selectedHosterVideoIndex.asStateFlow()
    private val _currentVideo = MutableStateFlow<Video?>(null)
    val currentVideo = _currentVideo.asStateFlow()

    private val _chapters = MutableStateFlow<List<IndexedSegment>>(emptyList())
    val chapters = _chapters.asStateFlow()
    private val _currentChapter = MutableStateFlow<IndexedSegment?>(null)
    val currentChapter = _currentChapter.asStateFlow()
    private val _skipIntroText = MutableStateFlow<String?>(null)
    val skipIntroText = _skipIntroText.asStateFlow()

    private val _pos = MutableStateFlow(0f)
    val pos = _pos.asStateFlow()
    private var lastEmittedAt = 0L
    private var lastEmittedPos = 0f

    private val stallDetector = PlaybackStallDetector(STALL_TIMEOUT_SECONDS)
    private val earlyEndDetector = PlaybackEarlyEndDetector()
    private var stallWatchdogJob: Job? = null
    private var detectorPreparedForLoad = false

    private var castProgressJob: Job? = null
    private val _seekPosition = MutableStateFlow(0f)
    val seekPosition = _seekPosition.asStateFlow()

    private val _isSeeking = MutableStateFlow(false)
    val isSeeking = _isSeeking.asStateFlow()

    private val _thumbnailImage = MutableStateFlow<ImageBitmap?>(null)
    val thumbnailImage = _thumbnailImage.asStateFlow()

    private val thumbnailInfo = MutableStateFlow<ThumbnailInfo?>(null)
    private val memoryClassMb = (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).memoryClass
    private val thumbnailTileCacheSizeBytes = minOf(24, memoryClassMb / 8).coerceAtLeast(4) * 1024 * 1024
    private val liveFrameCacheSizeBytes = minOf(16, memoryClassMb / 16).coerceAtLeast(4) * 1024 * 1024
    // Thread-safe byte-bounded cache sized to the app's device memory class.
    private val thumbnailTileCache = object : LruCache<Int, Bitmap>(thumbnailTileCacheSizeBytes) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }
    // Real frames are cached separately from source-provided trickplay sprite sheets.
    private val liveFrameCache = object : LruCache<Long, Bitmap>(liveFrameCacheSizeBytes) {
        override fun sizeOf(key: Long, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }
    private var liveFrameFetchJob: Job? = null
    // A retriever call is blocking and may outlive coroutine cancellation.
    // Serialize extraction so rapid scrubbing never starts parallel decoders.
    private val liveFrameExtractionMutex = Mutex()
    private var lastLiveFrameBucket = Long.MIN_VALUE
    private var liveFrameRenderedForBucket = Long.MIN_VALUE
    @Volatile
    private var liveFrameRequestId = 0L
    private var thumbnailFetchJob: Job? = null
    @Volatile
    private var inFlightThumbnailTileIndex: Int? = null
    @Volatile
    private var lastRenderedThumbnailKey: Long = -1L

    val duration = MutableStateFlow(0f)

    private val _readAhead = MutableStateFlow(0f)
    val readAhead = _readAhead.asStateFlow()

    private val _paused = MutableStateFlow(false)
    val paused = _paused.asStateFlow()

    // False because the video shouldn't start paused
    private val _pausedState = MutableStateFlow<Boolean?>(false)
    val pausedState = _pausedState.asStateFlow()

    private val _controlsShown = MutableStateFlow(!playerPreferences.hideControls().get())
    val controlsShown = _controlsShown.asStateFlow()
    private val _seekBarShown = MutableStateFlow(false)
    val seekBarShown = _seekBarShown.asStateFlow()
    private val _areControlsLocked = MutableStateFlow(false)
    val areControlsLocked = _areControlsLocked.asStateFlow()

    val playerUpdate = MutableStateFlow<PlayerUpdates>(PlayerUpdates.None)
    val isBrightnessSliderShown = MutableStateFlow(false)
    val isVolumeSliderShown = MutableStateFlow(false)
    val currentBrightness = MutableStateFlow(
        runCatching {
            Settings.System.getFloat(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
                .normalize(0f, 255f, 0f, 1f)
        }.getOrElse { 0f },
    )
    val currentVolume = MutableStateFlow(
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).getStreamVolume(AudioManager.STREAM_MUSIC),
    )
    val currentMPVVolume = MutableStateFlow(mpv.getPropertyInt("volume") ?: 100)
    var volumeBoostCap: Int = (mpv.getPropertyInt("volume-max") ?: 100) - 100

    // Pair(startingPosition, seekAmount)
    val gestureSeekAmount = MutableStateFlow<Pair<Int, Int>?>(null)

    val sheetShown = MutableStateFlow(Sheets.None)
    val panelShown = MutableStateFlow(Panels.None)
    val dialogShown = MutableStateFlow<Dialogs>(Dialogs.None)

    private val _dismissSheet = MutableStateFlow(false)
    val dismissSheet = _dismissSheet.asStateFlow()

    private val _seekText = MutableStateFlow<String?>(null)
    val seekText = _seekText.asStateFlow()
    private val _doubleTapSeekAmount = MutableStateFlow(0)
    val doubleTapSeekAmount = _doubleTapSeekAmount.asStateFlow()
    private val _isSeekingForwards = MutableStateFlow(false)
    val isSeekingForwards = _isSeekingForwards.asStateFlow()

    private var rustSessionId: Long = -1L
    private var timerJob: Job? = null
    private val _remainingTime = MutableStateFlow(0)
    val remainingTime = _remainingTime.asStateFlow()

    private val _abLoopState = MutableStateFlow(ABLoopState())
    val abLoopState = _abLoopState.asStateFlow()

    private val _customButtons = MutableStateFlow<CustomButtonFetchState>(CustomButtonFetchState.Loading)
    val customButtons = _customButtons.asStateFlow()

    private val _primaryButtonTitle = MutableStateFlow("")
    val primaryButtonTitle = _primaryButtonTitle.asStateFlow()

    private val _primaryButton = MutableStateFlow<CustomButton?>(null)
    val primaryButton = _primaryButton.asStateFlow()

    private fun setCustomButtons(buttons: List<CustomButton>) {
        _customButtons.update { _ -> CustomButtonFetchState.Success(buttons.toImmutableList()) }
        buttons.firstOrNull { it.isFavorite }?.let {
            _primaryButton.update { _ -> it }
            // If the button text is not empty, it has been set by a lua script in which
            // case we don't want to override it
            if (_primaryButtonTitle.value.isEmpty()) {
                setPrimaryCustomButtonTitle(it)
            }
        }
    }

    /**
     * Starts a sleep timer/cancels the current timer if [seconds] is less than 1.
     */
    fun startTimer(seconds: Int) {
        timerJob?.cancel()
        eu.kanade.tachiyomi.rust.RustCoreEngine.stepPlayerSleepTimer(rustSessionId, seconds.coerceAtLeast(0))
        _remainingTime.value = seconds
        if (seconds < 1) return
        timerJob = viewModelScope.launch {
            for (time in seconds downTo 0) {
                _remainingTime.value = time
                if (time > 0) {
                    delay(1000)
                    eu.kanade.tachiyomi.rust.RustCoreEngine.stepPlayerSleepTimer(rustSessionId, -1)
                }
            }
            pause()
            withUIContext { context.toast(AYMR.strings.toast_sleep_timer_ended) }
        }
    }

    /**
     * Cycles the MPV A-B loop: first call marks the loop start (A) at the current
     * position, second call marks the end (B) and starts looping, third call clears it.
     */
    fun toggleABLoop() {
        val current = _abLoopState.value
        val position = runCatching { mpv.getPropertyDouble("time-pos") }.getOrNull() ?: return
        val decision = eu.kanade.tachiyomi.rust.RustCoreEngine.toggleABLoopSession(rustSessionId, position)
            ?: eu.kanade.tachiyomi.rust.RustCoreEngine.evaluateABLoopToggle(current.pointA, current.pointB, position)
        when (decision.action) {
            1 -> {
                val nextA = decision.nextA ?: return
                runCatching { mpv.setPropertyDouble("ab-loop-a", nextA) }
                    .onSuccess { _abLoopState.value = ABLoopState(pointA = nextA) }
            }
            2 -> {
                val nextB = decision.nextB ?: return
                runCatching {
                    mpv.setPropertyDouble("ab-loop-b", nextB)
                    // Loop indefinitely once both points are set
                    mpv.setPropertyString("ab-loop-count", "inf")
                }.onSuccess { _abLoopState.value = ABLoopState(pointA = decision.nextA, pointB = nextB) }
            }
            3 -> clearABLoop()
        }
    }

    fun clearABLoop() {
        eu.kanade.tachiyomi.rust.RustCoreEngine.clearABLoopSession(rustSessionId)
        runCatching {
            mpv.setPropertyString("ab-loop-a", "no")
            mpv.setPropertyString("ab-loop-b", "no")
            mpv.setPropertyString("ab-loop-count", "0")
        }
        _abLoopState.value = ABLoopState()
    }

    fun isEpisodeOnline(): Boolean? {
        val anime = currentAnime.value ?: return null
        val episode = currentEpisode.value ?: return null
        val source = currentSource.value ?: return null
        return source is AnimeHttpSource &&
            !EpisodeLoader.isDownload(
                episode.toDomainEpisode()!!,
                anime,
            )
    }

    fun updateIsLoadingEpisode(value: Boolean) {
        _isLoadingEpisode.update { _ -> value }
    }

    private fun updateEpisodeList(episodeList: List<Episode>) {
        _currentPlaylist.update { _ -> filterEpisodeList(episodeList) }
    }

    fun getDecoder() {
        val current = mpv.getPropertyString("hwdec-current") ?: mpv.getPropertyString("hwdec") ?: ""
        _currentDecoder.update { getDecoderFromValue(current) }
    }

    fun updateDecoder(decoder: Decoder, persist: Boolean = true) {
        mpv.setPropertyString("hwdec", decoder.value)
        _currentDecoder.update { decoder }
        if (persist) {
            if (decoder == Decoder.SW) {
                decoderPreferences.tryHWDecoding().set(false)
            } else {
                decoderPreferences.tryHWDecoding().set(true)
                decoderPreferences.preferredDecoder().set(decoder)
            }
        }
    }

    val getTrackLanguage: (Int) -> String = {
        if (it != -1) {
            mpv.getPropertyString("track-list/$it/lang") ?: ""
        } else {
            context.stringResource(MR.strings.off)
        }
    }
    val getTrackTitle: (Int) -> String = {
        if (it != -1) {
            mpv.getPropertyString("track-list/$it/title") ?: ""
        } else {
            context.stringResource(MR.strings.off)
        }
    }
    val getTrackMPVId: (Int) -> Int = {
        if (it != -1) {
            mpv.getPropertyInt("track-list/$it/id") ?: -1
        } else {
            -1
        }
    }
    val getTrackType: (Int) -> String? = {
        mpv.getPropertyString("track-list/$it/type")
    }

    private var trackLoadingJob: Job? = null
    fun loadTracks() {
        trackLoadingJob?.cancel()
        trackLoadingJob = viewModelScope.launch {
            val possibleTrackTypes = listOf("audio", "sub")
            val subTracks = mutableListOf<VideoTrack>()
            val audioTracks = mutableListOf(
                VideoTrack(-1, context.stringResource(MR.strings.off), null),
            )
            try {
                val tracksCount = mpv.getPropertyInt("track-list/count") ?: 0
                for (i in 0..<tracksCount) {
                    val type = getTrackType(i)
                    if (!possibleTrackTypes.contains(type) || type == null) continue
                    when (type) {
                        "sub" -> subTracks.add(VideoTrack(getTrackMPVId(i), getTrackTitle(i), getTrackLanguage(i)))
                        "audio" -> audioTracks.add(VideoTrack(getTrackMPVId(i), getTrackTitle(i), getTrackLanguage(i)))
                        else -> error("Unrecognized track type")
                    }
                }
            } catch (e: NullPointerException) {
                logcat(LogPriority.ERROR) { "Couldn't load tracks, probably cause mpv was destroyed" }
                return@launch
            }
            _subtitleTracks.update { subTracks }
            _audioTracks.update { audioTracks }

            if (!isLoadingTracks.value) {
                onFinishLoadingTracks()
            }
        }
    }

    /**
     * When all subtitle/audio tracks are loaded, restore valid source choices first, then use the
     * existing preferred/first-track selection for any choice that is absent or no longer available.
         */
    fun onFinishLoadingTracks() {
        val remembered = rememberedTracksForPlayback()

        val rememberedSubtitle = remembered.subtitle
        val restoredSubtitle = when {
            rememberedSubtitle?.off == true -> {
                mpv.setPropertyBoolean("sid", false)
                mpv.setPropertyBoolean("secondary-sid", false)
                updateSubtitle(-1, -1)
                true
            }
            rememberedSubtitle != null -> {
                val track = rememberedSubtitle.findIn(subtitleTracks.value)
                if (track != null) {
                    mpv.setPropertyInt("sid", track.id)
                    mpv.setPropertyBoolean("secondary-sid", false)
                    updateSubtitle(track.id, -1)
                    true
                } else {
                    logcat(LogPriority.WARN) {
                        "Remembered subtitle track '${rememberedSubtitle.name}' is unavailable; using the preferred track"
                    }
                    false
                }
            }
            else -> false
        }

        if (!restoredSubtitle) {
            val preferredSubtitle = trackSelect.getPreferredTrackIndex(subtitleTracks.value)
            (preferredSubtitle ?: subtitleTracks.value.firstOrNull())?.let {
                mpv.setPropertyInt("sid", it.id)
                mpv.setPropertyBoolean("secondary-sid", false)
            }
        }

        val rememberedAudio = remembered.audio
        val audioTrack = rememberedAudio?.findIn(audioTracks.value.filter { it.id != -1 })
        val restoredAudio = if (audioTrack != null) {
            mpv.setPropertyInt("aid", audioTrack.id)
            updateAudio(audioTrack.id)
            true
        } else {
            if (rememberedAudio != null) {
                logcat(LogPriority.WARN) {
                    "Remembered audio track '${rememberedAudio.name}' is unavailable; using the preferred track"
                }
            }
            false
        }

        if (!restoredAudio) {
            val preferredAudio = trackSelect.getPreferredTrackIndex(audioTracks.value, subtitle = false)
            (preferredAudio ?: audioTracks.value.getOrNull(1))?.let {
                mpv.setPropertyInt("aid", it.id)
            }
        }

        isLoadingTracks.update { _ -> true }
        updateIsLoadingEpisode(false)
        setPausedState()
    }

    /**
     * Remembered tracks are source-wide, but must never affect local files, network streams,
     * disabled preference sessions, or incognito playback.
     */
    private fun rememberedTracksForPlayback(): RememberedTracks {
        if (incognitoMode || !playerPreferences.rememberTrackChoices().get()) return RememberedTracks()
        val source = currentSource.value as? AnimeHttpSource ?: return RememberedTracks()
        val videoUrl = currentVideo.value?.videoUrl ?: return RememberedTracks()
        if (LocalVideoRecentHistoryPolicy.isLocalUri(videoUrl)) return RememberedTracks()
        return RememberedTracksStore.shared(context).get(source.id)
    }

    @Immutable
    data class VideoTrack(
        val id: Int,
        val name: String,
        val language: String?,
    )

    fun loadChapters() {
        val count = mpv.getPropertyInt("chapter-list/count") ?: 0
        if (count <= 0) {
            updateChapters(emptyList())
            return
        }
        val rawTitles = ArrayList<String>(count)
        val rawTimes = IntArray(count)
        for (i in 0 until count) {
            rawTitles.add(mpv.getPropertyString("chapter-list/$i/title") ?: "")
            rawTimes[i] = mpv.getPropertyInt("chapter-list/$i/time") ?: 0
        }
        val types = eu.kanade.tachiyomi.rust.RustCoreEngine.classifyChapterTypes(rawTitles)
        val chapters = ArrayList<IndexedSegment>(count)
        for (i in 0 until count) {
            val chapterType = chapterTypeFromRustCode(types.getOrElse(i) { 0 })
            chapters.add(
                IndexedSegment(
                    name = rawTitles[i],
                    start = rawTimes[i].toFloat(),
                    color = if (chapterType == ChapterType.Other) {
                        androidx.compose.ui.graphics.Color.Unspecified
                    } else {
                        androidx.compose.ui.graphics.Color(0xFFD8BBDF)
                    },
                    index = 0,
                    chapterType = chapterType,
                ),
            )
        }
        updateChapters(chapters.sortedBy { it.start })
    }

    fun updateChapters(chapters: List<IndexedSegment>) {
        _chapters.update { _ -> chapters }
    }

    fun selectChapter(index: Int) {
        val time = chapters.value[index].start
        seekTo(time.toInt())
    }

    fun updateChapter(index: Long) {
        if (chapters.value.isEmpty() || index == -1L) return
        _currentChapter.update { chapters.value.getOrNull(index.toInt()) ?: return }
    }

    fun addAudio(uri: Uri) {
        val url = uri.toString()
        val isContentUri = url.startsWith("content://")
        val path = (if (isContentUri) uri.openContentFd(context) else url)
            ?: return
        val name = if (isContentUri) uri.getFileName(context) else null
        if (name == null) {
            mpv.command("audio-add", path, "cached")
        } else {
            mpv.command("audio-add", path, "cached", name)
        }
    }

    fun selectAudio(id: Int) {
        mpv.setPropertyInt("aid", id)
        val track = audioTracks.value.firstOrNull { it.id == id }?.takeIf { it.id != -1 } ?: return
        rememberTracks { it.copy(audio = RememberedTrack.of(track)) }
    }

    fun updateAudio(id: Int) {
        _selectedAudio.update { id }
    }

    fun addSubtitle(uri: Uri) {
        val url = uri.toString()
        val isContentUri = url.startsWith("content://")
        val path = (if (isContentUri) uri.openContentFd(context) else url)
            ?: return
        val name = if (isContentUri) uri.getFileName(context) else null
        if (name == null) {
            mpv.command("sub-add", path, "cached")
        } else {
            mpv.command("sub-add", path, "cached", name)
        }
    }

    fun selectSub(id: Int) {
        val selectedSubs = selectedSubtitles.value
        _selectedSubtitles.update {
            when (id) {
                selectedSubs.first -> Pair(selectedSubs.second, -1)

                selectedSubs.second -> Pair(selectedSubs.first, -1)

                else -> {
                    if (selectedSubs.first != -1) {
                        Pair(selectedSubs.first, id)
                    } else {
                        Pair(id, -1)
                    }
                }
            }
        }
        val (primary, secondary) = _selectedSubtitles.value
        if (secondary == -1) {
            mpv.setPropertyBoolean("secondary-sid", false)
        } else {
            mpv.setPropertyInt("secondary-sid", secondary)
        }
        if (primary == -1) {
            mpv.setPropertyBoolean("sid", false)
        } else {
            mpv.setPropertyInt("sid", primary)
        }
        val subtitle = subtitleTracks.value.firstOrNull { it.id == primary }
        rememberTracks {
            it.copy(subtitle = subtitle?.let(RememberedTrack::of) ?: RememberedTrack.OFF)
        }
    }

    /** Persists only explicit user picks; observer-driven/default track changes do not call this. */
    private fun rememberTracks(change: (RememberedTracks) -> RememberedTracks) {
        val source = currentSource.value as? AnimeHttpSource ?: return
        if (incognitoMode || !playerPreferences.rememberTrackChoices().get()) return
        trackChoiceWrites.trySend {
            RememberedTracksStore.shared(context).update(source.id, change)
        }
    }

    fun updateSubtitle(sid: Int, secondarySid: Int) {
        _selectedSubtitles.update { Pair(sid, secondarySid) }
    }

    private var lastLocalResumeWriteAt = 0L
    private var lastLocalResumeUri: String? = null
    private var lastLocalResumePosition = Long.MIN_VALUE
    private var localVideoPlaybackStarted = false
    private var lastRecentLocalVideoUri: String? = null
    private var historyRecordedEpisodeId: Long? = null
    private var loadedEpisodeId: Long? = null
    private val episodeCompletion = EpisodeCompletionTracker()

    fun recordLocalVideoPlaybackStarted(uri: Uri) {
        val encodedUri = Uri.encode(uri.toString())
        if (encodedUri == lastRecentLocalVideoUri) return
        val preference = playerPreferences.localVideoRecentHistory()
        preference.set(
            LocalVideoRecentHistoryPolicy.record(
                existing = preference.get(),
                encodedUri = encodedUri,
                encodedTitle = Uri.encode(
                    uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Local Video",
                ),
                timestampSeconds = System.currentTimeMillis() / 1000,
            ),
        )
        lastRecentLocalVideoUri = encodedUri
    }

    fun onVideoFileLoaded() {
        loadedEpisodeId = currentEpisode.value?.id
        if (incognitoMode || !playerPreferences.rememberLastVideo().get()) return
        val source = currentSource.value as? AnimeHttpSource ?: return
        val episode = currentEpisode.value ?: return
        val (hosterIndex, _) = selectedHosterVideoIndex.value
        val hoster = _hosterList.value.getOrNull(hosterIndex) ?: return
        val video = currentVideo.value ?: return
        LastPlayedVideoStore.shared(context).put(
            sourceId = source.id,
            episodeUrl = episode.url,
            video = LastPlayedVideo(hoster.hosterName, video.videoTitle),
        )
    }

    fun onPlaybackStarted() {
        if (isNetworkStreamSession) return
        val episode = currentEpisode.value ?: return
        val id = episode.id ?: return
        if (loadedEpisodeId != id || historyRecordedEpisodeId == id) return
        historyRecordedEpisodeId = id
        viewModelScope.launchNonCancellable {
            saveEpisodeHistory(episode)
        }
    }

    fun getLocalVideoResumePosition(uri: String): Long {
        val isLocalUri = uri.startsWith("content://", ignoreCase = true) ||
            uri.startsWith("file://", ignoreCase = true)
        val savedPosition = LocalVideoResumePolicy.read(
            playerPreferences.localVideoResumePositions().get(),
            Uri.encode(uri),
        )
        return if (
            LocalVideoResumePolicy.shouldRestore(
                enabled = playerPreferences.localVideoResumePlaybackEnabled().get(),
                isLocalUri = isLocalUri,
                savedPositionSeconds = savedPosition,
            )
        ) savedPosition else 0L
    }

    fun clearLocalVideoResumePosition(uri: String) {
        val encodedUri = Uri.encode(uri)
        playerPreferences.localVideoResumePositions().set(
            LocalVideoResumePolicy.remove(playerPreferences.localVideoResumePositions().get(), encodedUri).joinToString("\n"),
        )
        if (lastLocalResumeUri == uri) {
            lastLocalResumeUri = null
            lastLocalResumeWriteAt = 0L
            lastLocalResumePosition = Long.MIN_VALUE
        }
    }

    private fun persistLocalVideoResumePosition(
        uri: String,
        positionSeconds: Float,
        durationSeconds: Float = duration.value,
        force: Boolean = false,
        now: Long = System.currentTimeMillis(),
    ) {
        val isLocalUri = uri.startsWith("content://", ignoreCase = true) ||
            uri.startsWith("file://", ignoreCase = true)
        val safePosition = LocalVideoResumePolicy.safePosition(positionSeconds, durationSeconds)
        if (
            !LocalVideoResumePolicy.shouldPersist(
                enabled = playerPreferences.localVideoResumePlaybackEnabled().get(),
                isLocalUri = isLocalUri,
                playbackStarted = localVideoPlaybackStarted,
                force = force,
                previousUri = lastLocalResumeUri,
                currentUri = uri,
                previousPositionSeconds = lastLocalResumePosition,
                currentPositionSeconds = safePosition,
            )
        ) return

        val encodedUri = Uri.encode(uri)
        val preference = playerPreferences.localVideoResumePositions()
        val existing = preference.get()
        val updated = if (
            safePosition <= 0L || LocalVideoResumePolicy.isAtEnd(safePosition, durationSeconds)
        ) {
            LocalVideoResumePolicy.remove(existing, encodedUri)
        } else {
            LocalVideoResumePolicy.upsert(existing, encodedUri, safePosition)
        }
        preference.set(updated.joinToString("\n"))
        lastLocalResumeUri = uri
        lastLocalResumeWriteAt = now
        lastLocalResumePosition = safePosition
    }

    /**
     * Persists the current local video's position immediately for pause/stop/exit events.
     */
    fun persistCurrentLocalVideoResumePosition() {
        val uri = currentVideo.value?.videoUrl ?: return
        if (!uri.startsWith("content://", ignoreCase = true) && !uri.startsWith("file://", ignoreCase = true)) return
        val position = runCatching { mpv.getPropertyDouble("time-pos")?.toFloat() }.getOrNull() ?: _pos.value
        val safePosition = LocalVideoResumePolicy.safePosition(position, duration.value)
        persistLocalVideoResumePosition(uri, safePosition.toFloat(), force = true)
    }

    /** Called before a new file is handed to mpv, including the next local-playlist item. */
    fun onVideoHandedToPlayer() {
        localVideoPlaybackStarted = false
        stallWatchdogJob?.cancel()
        stallDetector.start()
        earlyEndDetector.start()
        detectorPreparedForLoad = true
    }

    /** Resets detector state for the next item advanced internally by mpv's local playlist. */
    fun onPlaybackFileLoaded() {
        if (detectorPreparedForLoad) return
        onVideoHandedToPlayer()
        onVideoStartSet(0f)
        startStallWatchdog()
    }

    /** Starts the startup watchdog; normal playback progress disables it in the detector. */
    fun startStallWatchdog() {
        if (!playerPreferences.switchOnFailure().get()) return
        stallWatchdogJob?.cancel()
        stallWatchdogJob = viewModelScope.launch {
            while (stallDetector.isActive) {
                delay(1.seconds)
                val pausedByUser = paused.value && !isLoadingEpisode.value
                if (!stallDetector.tick(pausedByUser)) continue

                val uri = currentVideo.value?.videoUrl
                if (uri != null &&
                    (uri.startsWith("content://", ignoreCase = true) || uri.startsWith("file://", ignoreCase = true))
                ) {
                    val safePosition = LocalVideoResumePolicy.safePosition(_pos.value, duration.value)
                    persistLocalVideoResumePosition(uri, safePosition.toFloat(), force = true)
                }
                eventChannel.trySend(Event.ShowToast("Playback stalled. Trying the next available video."))
                setCurrentVideoError()
                if (loadBestVideo()) return@launch
                runCatching { mpv.command("stop") }
                setIsStopped(true)
            }
        }
    }

    fun suspendStallWatchdog() {
        stallDetector.suspend()
    }

    fun resumeStallWatchdog() {
        stallDetector.resume()
    }

    fun onLoadingProgress() {
        stallDetector.onLoadingProgress()
    }

    fun onPlaybackRestart(position: Float, videoDuration: Float) {
        detectorPreparedForLoad = false
        localVideoPlaybackStarted = true
        stallDetector.onPlaybackRestart(position)
        earlyEndDetector.onPlaybackRestart(position, videoDuration)
        val uri = currentVideo.value?.videoUrl ?: return
        if (uri.startsWith("content://", ignoreCase = true) || uri.startsWith("file://", ignoreCase = true)) {
            val safePosition = LocalVideoResumePolicy.safePosition(position, videoDuration)
            persistLocalVideoResumePosition(uri, safePosition.toFloat(), videoDuration, force = true)
        }
    }

    fun onVideoStartSet(seconds: Float) {
        earlyEndDetector.onStartPosition(seconds)
    }

    /** Returns true when an unexpected early EOF was handled as a playback failure. */
    fun onEndOfFile(): Boolean {
        if (!earlyEndDetector.endedEarly(duration.value)) return false
        val uri = currentVideo.value?.videoUrl
        if (uri != null &&
            (uri.startsWith("content://", ignoreCase = true) || uri.startsWith("file://", ignoreCase = true))
        ) {
            val safePosition = LocalVideoResumePolicy.safePosition(_pos.value, duration.value)
            persistLocalVideoResumePosition(uri, safePosition.toFloat(), duration.value, force = true)
        }
        eventChannel.trySend(Event.ShowToast("The video ended before its expected duration."))
        setCurrentVideoError()
        if (!playerPreferences.switchOnFailure().get() || !loadBestVideo()) {
            setIsStopped(true)
        }
        return true
    }

    /** Returns false when mpv made an unexplained jump to EOF; callers must not process it as watched time. */
    fun updatePlayBackPos(pos: Float): Boolean {
        stallDetector.onPosition(pos)
        val videoDuration = duration.value
        if (!earlyEndDetector.onPosition(pos, videoDuration)) return false

        val safePosition = LocalVideoResumePolicy.safePosition(pos, videoDuration)
        onSecondReached(safePosition.toInt(), videoDuration.toInt())
        val now = System.currentTimeMillis()
        if (now - lastEmittedAt >= 150L || abs(safePosition - lastEmittedPos) > 2f) {
            lastEmittedAt = now
            lastEmittedPos = safePosition.toFloat()
            _pos.value = safePosition.toFloat()
        }

        val uri = currentVideo.value?.videoUrl
        if (uri != null &&
            (uri.startsWith("content://", ignoreCase = true) || uri.startsWith("file://", ignoreCase = true))
        ) {
            val changedByAtLeastFiveSeconds =
                lastLocalResumePosition == Long.MIN_VALUE || abs(safePosition - lastLocalResumePosition) >= 5L
            val isNewUri = uri != lastLocalResumeUri
            val minimumIntervalElapsed = now - lastLocalResumeWriteAt >= 30_000L
            if (isNewUri || (changedByAtLeastFiveSeconds && minimumIntervalElapsed)) {
                persistLocalVideoResumePosition(uri, safePosition.toFloat(), force = true, now = now)
            }
        }
        return true
    }

    fun updateSeekPos(pos: Float) {
        val safePosition = pos.coerceAtLeast(0f)
        _seekPosition.update { safePosition }

        // Extract a preview frame every half-second while scrubbing for responsive previews.
        // The separate retriever never moves the active MPV playback position.
        val frameBucket = (safePosition / 0.5f).toLong()
        if (frameBucket != lastLiveFrameBucket) {
            lastLiveFrameBucket = frameBucket
            liveFrameRenderedForBucket = Long.MIN_VALUE
            lastRenderedThumbnailKey = -1L
            val requestId = ++liveFrameRequestId
            val cachedFrame = liveFrameCache.get(frameBucket)
            if (cachedFrame != null && !cachedFrame.isRecycled) {
                liveFrameRenderedForBucket = frameBucket
                _thumbnailImage.update { cachedFrame.asImageBitmap() }
            } else {
                liveFrameFetchJob?.cancel()
                val video = currentVideo.value
                if (video != null) {
                    liveFrameFetchJob = viewModelScope.launchIO {
                        liveFrameExtractionMutex.withLock {
                            if (requestId != liveFrameRequestId) return@withLock
                            val frame = extractSeekPreviewFrame(video, safePosition)
                            if (frame != null && requestId == liveFrameRequestId) {
                                liveFrameCache.put(frameBucket, frame)
                                withUIContext {
                                    if (requestId == liveFrameRequestId && _isSeeking.value) {
                                        liveFrameRenderedForBucket = frameBucket
                                        _thumbnailImage.update { frame.asImageBitmap() }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Keep source-provided trickplay thumbnails as a fallback for streams
        // that MediaMetadataRetriever cannot decode (for example protected/HLS sources).
        val thumbInfo = thumbnailInfo.value ?: return
        if (thumbInfo.tileInfo.isEmpty()) return
        val sortedTimesMs = LongArray(thumbInfo.tileInfo.size) { thumbInfo.tileInfo[it].timeMs }
        val tileIdx = eu.kanade.tachiyomi.rust.RustCoreEngine.findThumbnailTileIndex(
            sortedTimesMs = sortedTimesMs,
            targetMs = (safePosition * 1000L).toLong(),
        )
        val info = thumbInfo.tileInfo.getOrNull(tileIdx) ?: return
        val tileBitmap = thumbnailTileCache.get(info.imageIndex)
        if (tileBitmap != null && !tileBitmap.isRecycled) {
            createThumbnail(tileBitmap, info)
        } else if (inFlightThumbnailTileIndex != info.imageIndex) {
            inFlightThumbnailTileIndex = info.imageIndex
            thumbnailFetchJob?.cancel()
            thumbnailFetchJob = viewModelScope.launchIO {
                val source = currentSource.value as? AnimeHttpSource ?: return@launchIO
                try {
                    val tileUrl = thumbInfo.imageTileUrls.getOrNull(info.imageIndex) ?: return@launchIO
                    val bitmap = source.getImageTile(tileUrl)
                    if (bitmap != null) {
                        thumbnailTileCache.put(info.imageIndex, bitmap)
                        withUIContext {
                            createThumbnail(bitmap, info)
                        }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    logcat(LogPriority.ERROR, e) { "Failed to fetch thumbnails tiles" }
                } finally {
                    if (inFlightThumbnailTileIndex == info.imageIndex) {
                        inFlightThumbnailTileIndex = null
                    }
                }
            }
        }
    }

    private fun extractSeekPreviewFrame(video: Video, positionSeconds: Float): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            val sourceUrl = video.videoUrl
            when {
                sourceUrl.startsWith("http://", ignoreCase = true) ||
                    sourceUrl.startsWith("https://", ignoreCase = true) -> {
                    val requestHeaders = video.headers?.toMultimap()
                        ?.mapValues { (_, values) -> values.joinToString("; ") }
                        ?: emptyMap()
                    retriever.setDataSource(sourceUrl, requestHeaders)
                }
                sourceUrl.startsWith("content://", ignoreCase = true) -> {
                    retriever.setDataSource(context, Uri.parse(sourceUrl))
                }
                sourceUrl.startsWith("file://", ignoreCase = true) -> {
                    val path = Uri.parse(sourceUrl).path ?: return null
                    retriever.setDataSource(path)
                }
                sourceUrl.isNotBlank() && sourceUrl != "null" -> retriever.setDataSource(sourceUrl)
                else -> return null
            }

            val frame = retriever.getFrameAtTime(
                (positionSeconds * 1_000_000L).toLong().coerceAtLeast(0L),
                MediaMetadataRetriever.OPTION_CLOSEST,
            ) ?: return null
            val scale = minOf(1f, 480f / frame.width.coerceAtLeast(1))
            val targetWidth = (frame.width * scale).toInt().coerceAtLeast(1)
            val targetHeight = (frame.height * scale).toInt().coerceAtLeast(1)
            if (targetWidth == frame.width && targetHeight == frame.height) {
                frame
            } else {
                Bitmap.createScaledBitmap(frame, targetWidth, targetHeight, true).also {
                    if (it !== frame) frame.recycle()
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun createThumbnail(tileBitmap: Bitmap, tileInfo: TileInfo) {
        if (liveFrameRenderedForBucket == lastLiveFrameBucket) return
        val key = (tileInfo.imageIndex.toLong() shl 40) or
            (tileInfo.x.toLong() shl 20) or
            tileInfo.y.toLong()
        if (key == lastRenderedThumbnailKey && _thumbnailImage.value != null) return
        if (tileInfo.x + tileInfo.width > tileBitmap.width ||
            tileInfo.y + tileInfo.height > tileBitmap.height
        ) {
            return
        }
        lastRenderedThumbnailKey = key
        val thumbnail = Bitmap.createBitmap(tileBitmap, tileInfo.x, tileInfo.y, tileInfo.width, tileInfo.height)
        _thumbnailImage.update { _ -> thumbnail.asImageBitmap() }
    }

    fun updateIsSeeking(value: Boolean) {
        _isSeeking.update { _ -> value }
        if (!value) {
            liveFrameRequestId++
            liveFrameFetchJob?.cancel()
            liveFrameFetchJob = null
            lastLiveFrameBucket = Long.MIN_VALUE
            liveFrameRenderedForBucket = Long.MIN_VALUE
            lastRenderedThumbnailKey = -1L
            _thumbnailImage.update { _ -> null }
        }
    }

    fun updateReadAhead(value: Long) {
        _readAhead.update { value.toFloat() }
    }

    private fun updatePausedState() {
        if (pausedState.value == null) {
            _pausedState.update { _ -> paused.value }
        }
    }

    private fun setPausedState() {
        pausedState.value?.let {
            if (it) {
                pause()
            } else {
                unpause()
            }

            _pausedState.update { _ -> null }
        }
    }

    fun pauseUnpause() {
        if (paused.value) {
            unpause()
        } else {
            pause()
        }
    }

    fun pause() {
        persistCurrentLocalVideoResumePosition()
        mpv.setPropertyBoolean("pause", true)
        _paused.update { true }
    }

    fun unpause() {
        mpv.setPropertyBoolean("pause", false)
        _paused.update { false }
    }

    fun showControls() {
        if (sheetShown.value != Sheets.None ||
            panelShown.value != Panels.None ||
            dialogShown.value != Dialogs.None
        ) {
            return
        }
        _controlsShown.update { true }
    }

    fun hideControls() {
        _controlsShown.update { false }
        _seekBarShown.update { false }
    }

    fun hideSeekBar() {
        _seekBarShown.update { false }
    }

    fun showSeekBar() {
        if (sheetShown.value != Sheets.None) return
        _seekBarShown.update { true }
    }

    fun lockControls() {
        clearGestureStates()
        _areControlsLocked.update { true }
    }

    fun unlockControls() {
        _areControlsLocked.update { false }
    }

    /** Clears transient gesture overlays, speed boosts, and seek previews safely. */
    fun clearGestureStates() {
        stopHoldSpeed(force = true)
        isHoldSpeedLocked.update { false }
        gestureSeekAmount.update { null }
        updateIsSeeking(false)
        hideSeekBar()
        isBrightnessSliderShown.update { false }
        isVolumeSliderShown.update { false }
        if (playerUpdate.value is PlayerUpdates.DoubleSpeed) {
            playerUpdate.update { PlayerUpdates.None }
        }
    }

    fun onMpvSpeedChanged(newSpeed: Float) {
        if (!isHoldingSpeed.value) {
            playbackSpeed.update { newSpeed }
        }
    }

    fun startHoldSpeed(holdSpeed: Float) {
        if (isHoldingSpeed.value) return
        isHoldSpeedLocked.update { false }
        preHoldSpeed = playbackSpeed.value
        isHoldingSpeed.update { true }
        val clamped = holdSpeed.coerceIn(0.25f, 5.0f)
        mpv.setPropertyDouble("speed", clamped.toDouble())
        playerUpdate.update { PlayerUpdates.DoubleSpeed(clamped.toDouble()) }
    }

    fun updateHoldSpeed(holdSpeed: Float) {
        if (!isHoldingSpeed.value) return
        val clamped = holdSpeed.coerceIn(0.25f, 5.0f)
        mpv.setPropertyDouble("speed", clamped.toDouble())
        playerUpdate.update { PlayerUpdates.DoubleSpeed(clamped.toDouble()) }
    }

    fun lockHoldSpeed() {
        if (isHoldingSpeed.value) isHoldSpeedLocked.update { true }
    }

    fun unlockHoldSpeed() {
        if (!isHoldSpeedLocked.value) return
        isHoldSpeedLocked.update { false }
        stopHoldSpeed(force = true)
    }

    fun stopHoldSpeed(force: Boolean = false) {
        if (!isHoldingSpeed.value || (isHoldSpeedLocked.value && !force)) return
        val restoreSpeed = preHoldSpeed ?: playbackSpeed.value
        isHoldingSpeed.update { false }
        preHoldSpeed = null
        mpv.setPropertyDouble("speed", restoreSpeed.toDouble())
        playbackSpeed.update { restoreSpeed }
        if (playerUpdate.value is PlayerUpdates.DoubleSpeed) {
            playerUpdate.update { PlayerUpdates.None }
        }
    }

    /**
     * Applies pinch-to-zoom scale and bounded pan offset in normalized mpv pan coordinates.
     */
    fun updateVideoPinchTransform(
        zoomFactor: Float,
        panDeltaX: Float,
        panDeltaY: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
    ) {
        if (!zoomFactor.isFinite() || zoomFactor <= 0f) return
        val currentZoomLog = mpv.getPropertyDouble("video-zoom") ?: 0.0
        val newZoomLog = eu.kanade.tachiyomi.rust.RustCoreEngine.computePinchZoomLog2(
            currentZoomLog2 = currentZoomLog,
            zoomFactor = zoomFactor,
        ).coerceIn(log2(0.5), log2(3.5))
        val newScale = 2.0.pow(newZoomLog).toFloat()
        mpv.setPropertyDouble("video-zoom", newZoomLog)
        videoZoomScale.update { newScale }

        if (newScale <= 1.02f) {
            if (videoPanX != 0.0 || videoPanY != 0.0) {
                videoPanX = 0.0
                videoPanY = 0.0
                mpv.setPropertyDouble("video-pan-x", 0.0)
                mpv.setPropertyDouble("video-pan-y", 0.0)
            }
        } else if (viewportWidthPx > 1f && viewportHeightPx > 1f) {
            val maxPan = ((newScale - 1f) / (2f * newScale)).toDouble().coerceIn(0.0, 0.45)
            videoPanX = (videoPanX + (panDeltaX / viewportWidthPx)).coerceIn(-maxPan, maxPan)
            videoPanY = (videoPanY + (panDeltaY / viewportHeightPx)).coerceIn(-maxPan, maxPan)
            mpv.setPropertyDouble("video-pan-x", videoPanX)
            mpv.setPropertyDouble("video-pan-y", videoPanY)
        }
    }

    fun resetVideoTransform() {
        videoPanX = 0.0
        videoPanY = 0.0
        videoZoomScale.update { 1f }
        runCatching {
            mpv.setPropertyDouble("video-zoom", 0.0)
            mpv.setPropertyDouble("video-pan-x", 0.0)
            mpv.setPropertyDouble("video-pan-y", 0.0)
        }
    }

    fun toggleLoopFile() {
        val next = !loopFileEnabled.value
        loopFileEnabled.update { next }
        mpv.setPropertyString("loop-file", if (next) "inf" else "no")
    }

    fun toggleMirrorHorizontal(mpvView: AniyomiMPVView) {
        val next = !mirrorHorizontal.value
        mirrorHorizontal.update { next }
        mpvView.applyVideoFilterChain(
            mirrorHorizontal = next,
            flipVertical = flipVertical.value,
        )
    }

    fun toggleFlipVertical(mpvView: AniyomiMPVView) {
        val next = !flipVertical.value
        flipVertical.update { next }
        mpvView.applyVideoFilterChain(
            mirrorHorizontal = mirrorHorizontal.value,
            flipVertical = next,
        )
    }

    fun toggleNightMode() {
        nightModeEnabled.update { !it }
    }

    fun frameStep(forward: Boolean) {
        if (!paused.value) pause()
        mpv.command(if (forward) "frame-step" else "frame-back-step")
    }

    @Immutable
    data class MediaInfoSnapshot(
        val resolution: String,
        val videoCodec: String,
        val audioCodec: String,
        val fps: String,
        val hwDecoder: String,
        val cacheDurationSec: Int,
        val pixelFormat: String,
    )

    fun getMediaInfoSnapshot(): MediaInfoSnapshot {
        val w = mpv.getPropertyInt("video-params/w") ?: 0
        val h = mpv.getPropertyInt("video-params/h") ?: 0
        val res = if (w > 0 && h > 0) "${w}x${h}" else "—"
        val vCodec = mpv.getPropertyString("video-codec")?.takeIf { it.isNotBlank() } ?: "—"
        val aCodec = mpv.getPropertyString("audio-codec-name")?.takeIf { it.isNotBlank() } ?: "—"
        val fpsVal = mpv.getPropertyDouble("estimated-vf-fps") ?: mpv.getPropertyDouble("container-fps") ?: 0.0
        val fps = if (fpsVal > 0.1) String.format(java.util.Locale.US, "%.2f fps", fpsVal) else "—"
        val hw = mpv.getPropertyString("hwdec-current")?.takeIf { it.isNotBlank() } ?: "SW"
        val cacheSec = mpv.getPropertyInt("demuxer-cache-duration") ?: 0
        val pixFmt = mpv.getPropertyString("video-params/pixelformat")?.takeIf { it.isNotBlank() } ?: "—"
        return MediaInfoSnapshot(
            resolution = res,
            videoCodec = vCodec,
            audioCodec = aCodec,
            fps = fps,
            hwDecoder = hw,
            cacheDurationSec = cacheSec.coerceAtLeast(0),
            pixelFormat = pixFmt,
        )
    }

    fun dismissSheet() {
        _dismissSheet.update { _ -> true }
    }

    private fun resetDismissSheet() {
        _dismissSheet.update { _ -> false }
    }

    fun showSheet(sheet: Sheets) {
        sheetShown.update { sheet }
        if (sheet == Sheets.None) {
            resetDismissSheet()
            showControls()
        } else {
            hideControls()
            panelShown.update { Panels.None }
            dialogShown.update { Dialogs.None }
        }
    }

    fun showPanel(panel: Panels) {
        panelShown.update { panel }
        if (panel == Panels.None) {
            showControls()
        } else {
            hideControls()
            sheetShown.update { Sheets.None }
            dialogShown.update { Dialogs.None }
        }
    }

    fun showDialog(dialog: Dialogs) {
        dialogShown.update { dialog }
        if (dialog == Dialogs.None) {
            showControls()
        } else {
            hideControls()
            sheetShown.update { Sheets.None }
            panelShown.update { Panels.None }
        }
    }

    fun seekBy(offset: Int, precise: Boolean = false) {
        earlyEndDetector.onSeekRequested()
        mpv.command("seek", offset.toString(), if (precise) "relative+exact" else "relative")
    }

    fun seekTo(position: Int, precise: Boolean = true) {
        val dur = mpv.getPropertyInt("duration")
        if (dur != null && dur > 0 && position !in 0..dur) return
        if (position < 0) return
        earlyEndDetector.onSeekRequested()
        mpv.command("seek", position.toString(), if (precise) "absolute" else "absolute+keyframes")
    }

    fun changeBrightnessTo(
        brightness: Float,
    ) {
        currentBrightness.update { _ -> brightness.coerceIn(-0.75f, 1f) }
    }

    fun displayBrightnessSlider() {
        isBrightnessSliderShown.update { true }
    }

    val maxVolume: Int get() = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    fun changeVolumeBy(change: Int) {
        val mpvVolume = mpv.getPropertyInt("volume") ?: 100
        if (volumeBoostCap > 0 && currentVolume.value == maxVolume) {
            if (mpvVolume == 100 && change < 0) changeVolumeTo(currentVolume.value + change)
            val finalMPVVolume = (mpvVolume + change).coerceAtLeast(100)
            if (finalMPVVolume in 100..volumeBoostCap + 100) {
                changeMPVVolumeTo(finalMPVVolume)
                return
            }
        }
        changeVolumeTo(currentVolume.value + change)
    }

    fun changeVolumeTo(volume: Int) {
        val newVolume = volume.coerceIn(0..maxVolume)
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            newVolume,
            0,
        )
        currentVolume.update { newVolume }
    }

    fun changeMPVVolumeTo(volume: Int) {
        mpv.setPropertyInt("volume", volume)
    }

    fun setMPVVolume(volume: Int) {
        if (volume != currentMPVVolume.value) displayVolumeSlider()
        currentMPVVolume.update { volume }
    }

    fun displayVolumeSlider() {
        isVolumeSliderShown.update { true }
    }

    fun setAutoPlay(value: Boolean) {
        val textRes = if (value) {
            AYMR.strings.enable_auto_play
        } else {
            AYMR.strings.disable_auto_play
        }
        playerUpdate.update { PlayerUpdates.ShowTextResource(textRes) }
        playerPreferences.autoplayEnabled().set(value)
    }

    @Suppress("DEPRECATION")
    fun changeVideoAspect(aspect: VideoAspect) {
        val dm = context.resources.displayMetrics
        val aspectMode = when (aspect) {
            VideoAspect.Fit -> 0
            VideoAspect.Crop -> 1
            VideoAspect.Stretch -> 2
        }
        val overrideResult = eu.kanade.tachiyomi.rust.RustCoreEngine.computeVideoAspectOverride(
            aspectMode = aspectMode,
            widthPx = dm.widthPixels,
            heightPx = dm.heightPixels,
        )
        mpv.setPropertyDouble("panscan", overrideResult.panscan)
        mpv.setPropertyDouble("video-aspect-override", overrideResult.videoAspectOverride)
        playerPreferences.aspectState().set(aspect)
        playerUpdate.update { PlayerUpdates.AspectRatio }
    }

    fun cycleScreenRotations() {
        val next = when (playerPreferences.defaultPlayerOrientationType().get()) {
            PlayerOrientation.Landscape,
            PlayerOrientation.ReverseLandscape,
            PlayerOrientation.SensorLandscape,
            -> PlayerOrientation.SensorPortrait

            else -> PlayerOrientation.SensorLandscape
        }
        playerPreferences.defaultPlayerOrientationType().set(next)
    }

    fun handleLuaInvocation(property: String, value: String) {
        val cmd = eu.kanade.tachiyomi.rust.RustCoreEngine.parseLuaInvocation(property, value)
        val data = cmd.args.firstOrNull() ?: ""
        when (cmd.opCode) {
            1 -> playerUpdate.update { PlayerUpdates.ShowText(data) }
            2 -> {
                when (data) {
                    "show" -> showControls()
                    "toggle" -> if (controlsShown.value) hideControls() else showControls()
                    "hide" -> {
                        sheetShown.update { Sheets.None }
                        panelShown.update { Panels.None }
                        dialogShown.update { Dialogs.None }
                        hideControls()
                    }
                }
            }
            3 -> {
                when (data) {
                    "subtitle_settings" -> showPanel(Panels.SubtitleSettings)
                    "subtitle_delay" -> showPanel(Panels.SubtitleDelay)
                    "audio_delay" -> showPanel(Panels.AudioDelay)
                    "video_filters" -> showPanel(Panels.VideoFilters)
                }
            }
            4 -> _primaryButtonTitle.update { _ -> data }
            5 -> {
                _customButtons.value.getButtons().firstOrNull { it.isFavorite }?.let {
                    setPrimaryCustomButtonTitle(it)
                }
            }
            6 -> {
                when (data) {
                    "n" -> changeEpisode(false)
                    "p" -> changeEpisode(true)
                }
            }
            7 -> {
                if (cmd.args.size >= 6) {
                    val (title, nameFormat, start, stop, step, pickerProperty) = cmd.args
                    val defaultValue = mpv.getPropertyInt(pickerProperty) ?: 0
                    showDialog(
                        Dialogs.IntegerPicker(
                            defaultValue = defaultValue,
                            minValue = start.toInt(),
                            maxValue = stop.toInt(),
                            step = step.toInt(),
                            nameFormat = nameFormat,
                            title = title,
                            onChange = { mpv.setPropertyInt(pickerProperty, it) },
                            onDismissRequest = { showDialog(Dialogs.None) },
                        ),
                    )
                }
            }
            8 -> {
                when (data) {
                    "pause" -> pause()
                    "unpause" -> unpause()
                    "pauseunpause" -> pauseUnpause()
                }
            }
            9 -> if (cmd.args.size >= 2) seekToWithText(cmd.args[0].toInt(), cmd.args[1])
            10 -> if (cmd.args.size >= 2) seekByWithText(cmd.args[0].toInt(), cmd.args[1])
            11 -> data.toIntOrNull()?.let { seekByWithText(it, null) }
            12 -> data.toIntOrNull()?.let { seekToWithText(it, null) }
            13 -> {
                fun showButton() {
                    if (_primaryButton.value == null) {
                        _primaryButton.update {
                            customButtons.value.getButtons().firstOrNull { it.isFavorite }
                        }
                    }
                }
                when (data) {
                    "show" -> showButton()
                    "hide" -> _primaryButton.update { null }
                    "toggle" -> if (_primaryButton.value == null) showButton() else _primaryButton.update { null }
                }
            }
            14 -> when (data) {
                "show" -> eventChannel.trySend(Event.SetKeyboardVisibility(true))
                "hide" -> eventChannel.trySend(Event.SetKeyboardVisibility(false))
                "toggle" -> eventChannel.trySend(Event.SetKeyboardVisibility(null))
            }
        }

        if (cmd.opCode != 0) {
            mpv.setPropertyString(property, "")
        }
    }

    private operator fun <T> List<T>.component6(): T = get(5)

    private val doubleTapToSeekDuration = gesturePreferences.skipLengthPreference().get()
    private val preciseSeek = gesturePreferences.playerSmoothSeek().get()
    private val showSeekBar = gesturePreferences.showSeekBar().get()

    private fun seekToWithText(seekValue: Int, text: String?) {
        val acc = eu.kanade.tachiyomi.rust.RustCoreEngine.evaluateSeekAccumulation(
            posSec = pos.value,
            durationSec = duration.value,
            currentAccum = _doubleTapSeekAmount.value,
            value = seekValue,
            isAbsolute = true,
        )
        _isSeekingForwards.value = acc.isForward
        _doubleTapSeekAmount.value = acc.nextAccum
        _seekText.update { _ -> text }
        seekTo(seekValue, preciseSeek)
        if (showSeekBar) showSeekBar()
    }

    private fun seekByWithText(value: Int, text: String?) {
        val acc = eu.kanade.tachiyomi.rust.RustCoreEngine.evaluateSeekAccumulation(
            posSec = pos.value,
            durationSec = duration.value,
            currentAccum = _doubleTapSeekAmount.value,
            value = value,
            isAbsolute = false,
        )
        _doubleTapSeekAmount.update { acc.nextAccum }
        _seekText.update { text }
        _isSeekingForwards.value = acc.isForward
        seekBy(value, preciseSeek)
        if (showSeekBar) showSeekBar()
    }

    fun updateSeekAmount(amount: Int) {
        _doubleTapSeekAmount.update { _ -> amount }
    }

    fun updateSeekText(value: String?) {
        _seekText.update { _ -> value }
    }

    fun leftSeek() {
        if (pos.value > 0) {
            _doubleTapSeekAmount.value -= doubleTapToSeekDuration
        }
        _isSeekingForwards.value = false
        seekBy(-doubleTapToSeekDuration, preciseSeek)
        if (showSeekBar) showSeekBar()
    }

    fun rightSeek() {
        if (pos.value < duration.value) {
            _doubleTapSeekAmount.value += doubleTapToSeekDuration
        }
        _isSeekingForwards.value = true
        seekBy(doubleTapToSeekDuration, preciseSeek)
        if (showSeekBar) showSeekBar()
    }

    /**
     * Reset state when changing episodes
     */
    fun resetState() {
        clearGestureStates()
        resetVideoTransform()
        loopFileEnabled.update { false }
        mirrorHorizontal.update { false }
        flipVertical.update { false }
        _pausedState.update { _ -> false }
        _hosterState.update { _ -> emptyList() }
        _hosterList.update { _ -> emptyList() }
        _hosterExpandedList.update { _ -> emptyList() }
        _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
        thumbnailFetchJob?.cancel()
        thumbnailFetchJob = null
        liveFrameRequestId++
        liveFrameFetchJob?.cancel()
        liveFrameFetchJob = null
        lastLiveFrameBucket = Long.MIN_VALUE
        liveFrameRenderedForBucket = Long.MIN_VALUE
        inFlightThumbnailTileIndex = null
        lastRenderedThumbnailKey = -1L
        thumbnailTileCache.evictAll()
        liveFrameCache.evictAll()
        thumbnailInfo.update { null }
        _thumbnailImage.update { null }
    }

    fun changeEpisode(previous: Boolean, autoPlay: Boolean = false) {
        if (previous && !hasPreviousEpisode.value) {
            eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_prev_episode)))
            return
        }

        if (!previous && !hasNextEpisode.value) {
            eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_next_episode)))
            return
        }

        eventChannel.trySend(
            Event.ChangeEpisode(
                episodeId = getAdjacentEpisodeId(previous = previous),
                autoPlay = autoPlay,
            ),
        )
    }

    fun handleLeftDoubleTap() {
        when (gesturePreferences.leftDoubleTapGesture().get()) {
            SingleActionGesture.Seek -> {
                leftSeek()
            }

            SingleActionGesture.PlayPause -> {
                pauseUnpause()
            }

            SingleActionGesture.Custom -> {
                mpv.command("keypress", CustomKeyCodes.DoubleTapLeft.keyCode)
            }

            SingleActionGesture.None -> {}

            SingleActionGesture.Switch -> changeEpisode(true)
        }
    }

    fun handleCenterDoubleTap() {
        when (gesturePreferences.centerDoubleTapGesture().get()) {
            SingleActionGesture.PlayPause -> {
                pauseUnpause()
            }

            SingleActionGesture.Custom -> {
                mpv.command("keypress", CustomKeyCodes.DoubleTapCenter.keyCode)
            }

            SingleActionGesture.Seek -> {}

            SingleActionGesture.None -> {}

            SingleActionGesture.Switch -> {}
        }
    }

    fun handleRightDoubleTap() {
        when (gesturePreferences.rightDoubleTapGesture().get()) {
            SingleActionGesture.Seek -> {
                rightSeek()
            }

            SingleActionGesture.PlayPause -> {
                pauseUnpause()
            }

            SingleActionGesture.Custom -> {
                mpv.command("keypress", CustomKeyCodes.DoubleTapRight.keyCode)
            }

            SingleActionGesture.None -> {}

            SingleActionGesture.Switch -> changeEpisode(false)
        }
    }

    fun closeMpvSafely() {
        if (mpvClosed.compareAndSet(false, true)) {
            runCatching { mpv.close() }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        thumbnailFetchJob?.cancel()
        thumbnailTileCache.evictAll()
        thumbnailInfo.update { null }
        _thumbnailImage.update { null }
        if (rustSessionId > 0L) {
            eu.kanade.tachiyomi.rust.RustCoreEngine.destroyPlayerSession(rustSessionId)
            rustSessionId = -1L
        }
        if (currentEpisode.value != null) {
            saveWatchingProgress(currentEpisode.value!!)
            episodeToDownload?.let {
                downloadManager.addDownloadsToStartOfQueue(listOf(it))
            }
        }
        trackChoiceWrites.close()
        closeMpvSafely()
    }

    fun updateCastProgress(position: Float) {
        _pos.update { position }
    }

    fun resumeFromCast() {
        val lastPosition = _pos.value

        logcat { "Reanudando el video local desde: $lastPosition segundos" }

        if (lastPosition > 0) {
            seekTo(lastPosition.toInt()) // Mueve el reproductor local a la última posición
        }
    }
    fun stopHttpServer() {
        val server = (currentSource.value as? AnimeHttpSource)?.server
            ?: return

        if (server.isRunning()) {
            server.stop()
        }
    }

    // ====== OLD ======

    val incognitoMode: Boolean by lazy { getIncognitoState.await(currentAnime.value?.source) }
    private val downloadAheadAmount = downloadPreferences.autoDownloadWhileWatching.get()

    internal val relativeTime = uiPreferences.relativeTime.get()
    internal val dateFormat = UiPreferences.dateFormat(uiPreferences.dateFormat.get())

    /**
     * The position in the current video. Used to restore from process kill.
     */
    private var episodePosition = savedState.get<Long>("episode_position")
        set(value) {
            savedState["episode_position"] = value
            field = value
        }

    /**
     * The current video's quality index. Used to restore from process kill.
     */
    private var qualityIndex = savedState.get<Pair<Int, Int>>("quality_index") ?: Pair(-1, -1)
        set(value) {
            savedState["quality_index"] = value
            field = value
        }

    /**
     * The episode id of the currently loaded episode. Used to restore from process kill.
     */
    private var episodeId = savedState.get<Long>("episode_id") ?: -1L
        set(value) {
            savedState["episode_id"] = value
            field = value
        }

    private var episodeToDownload: AnimeDownload? = null

    private fun filterEpisodeList(episodes: List<Episode>): List<Episode> {
        val anime = currentAnime.value ?: return episodes
        episodes.find { it.id == episodeId }
            ?: error("Requested episode of id $episodeId not found in episode list")

        val checkDownloads = anime.downloadedFilterRaw == Anime.EPISODE_SHOW_DOWNLOADED ||
            anime.downloadedFilterRaw == Anime.EPISODE_SHOW_NOT_DOWNLOADED
        val ids = LongArray(episodes.size) { episodes[it].id ?: -1L }
        val flags = IntArray(episodes.size) { idx ->
            val ep = episodes[idx]
            var mask = 0
            if (ep.seen) mask = mask or 1
            if (checkDownloads && downloadManager.isEpisodeDownloaded(ep.name, ep.scanlator, ep.url, anime.title, anime.source)) {
                mask = mask or 2
            }
            if (ep.bookmark) mask = mask or 4
            if (ep.fillermark) mask = mask or 8
            mask
        }
        val unseenMode = when (anime.unseenFilterRaw) {
            Anime.EPISODE_SHOW_SEEN -> 1
            Anime.EPISODE_SHOW_UNSEEN -> 2
            else -> 0
        }
        val downloadedMode = when (anime.downloadedFilterRaw) {
            Anime.EPISODE_SHOW_DOWNLOADED -> 1
            Anime.EPISODE_SHOW_NOT_DOWNLOADED -> 2
            else -> 0
        }
        val bookmarkedMode = when (anime.bookmarkedFilterRaw) {
            Anime.EPISODE_SHOW_BOOKMARKED -> 1
            Anime.EPISODE_SHOW_NOT_BOOKMARKED -> 2
            else -> 0
        }
        val fillermarkedMode = when (anime.fillermarkedFilterRaw) {
            Anime.EPISODE_SHOW_FILLERMARKED -> 1
            Anime.EPISODE_SHOW_NOT_FILLERMARKED -> 2
            else -> 0
        }
        val keptIndices = eu.kanade.tachiyomi.rust.RustCoreEngine.filterPlaylistIndices(
            episodeIds = ids,
            flagsBitmask = flags,
            selectedEpisodeId = episodeId,
            unseenMode = unseenMode,
            downloadedMode = downloadedMode,
            bookmarkedMode = bookmarkedMode,
            fillermarkedMode = fillermarkedMode,
        )
        return keptIndices.map { episodes[it] }
    }

    fun getCurrentEpisodeIndex(): Int {
        return currentPlaylist.value.indexOfFirst { currentEpisode.value?.id == it.id }
    }

    private fun getAdjacentEpisodeId(previous: Boolean): Long {
        val newIndex = if (previous) getCurrentEpisodeIndex() - 1 else getCurrentEpisodeIndex() + 1

        return when {
            previous && getCurrentEpisodeIndex() == 0 -> -1L
            !previous && currentPlaylist.value.lastIndex == getCurrentEpisodeIndex() -> -1L
            else -> currentPlaylist.value.getOrNull(newIndex)?.id ?: -1L
        }
    }

    fun updateHasNextEpisode(value: Boolean) {
        _hasNextEpisode.update { _ -> value }
    }

    fun updateHasPreviousEpisode(value: Boolean) {
        _hasPreviousEpisode.update { _ -> value }
    }

    fun showEpisodeListDialog() {
        if (currentAnime.value != null) {
            showDialog(Dialogs.EpisodeList)
        }
    }

    /**
     * Called when the activity is saved and not changing configurations. It updates the database
     * to persist the current progress of the active episode.
     */
    fun onSaveInstanceStateNonConfigurationChange() {
        if (isNetworkStreamSession) return
        val currentEpisode = currentEpisode.value ?: return
        viewModelScope.launchNonCancellable {
            saveEpisodeProgress(currentEpisode)
        }
    }

    // ====== Initialize anime, episode, hoster, and video list ======

    fun updateIsLoadingHosters(value: Boolean) {
        _isLoadingHosters.update { _ -> value }
    }

    /**
     * Whether this viewModel is initialized with the correct episode.
     */
    private fun needsInit(animeId: Long, episodeId: Long): Boolean {
        return currentAnime.value?.id != animeId || currentEpisode.value?.id != episodeId
    }

    data class InitResult(
        val hosterList: List<Hoster>?,
        val videoIndex: Pair<Int, Int>,
        val position: Long?,
    )

    private var currentHosterList: List<Hoster>? = null
    private var isNetworkStreamSession: Boolean = false

    class ExceptionWithStringResource(
        message: String,
        val stringResource: StringResource,
    ) : Exception(message)

    suspend fun init(
        animeId: Long,
        initialEpisodeId: Long,
        hostList: String,
        hostIndex: Int,
        vidIndex: Int,
    ): Pair<InitResult, Result<Boolean>> {
        val defaultResult = InitResult(currentHosterList, qualityIndex, null)
        isNetworkStreamSession = false
        if (!needsInit(animeId, initialEpisodeId)) return Pair(defaultResult, Result.success(true))
        return try {
            val anime = getAnime.await(animeId)
            if (anime != null) {
                _currentAnime.update { _ -> anime }
                animeTitle.update { _ -> anime.title }
                sourceManager.isInitialized.first { it }
                episodeId = initialEpisodeId
                if (rustSessionId > 0L) {
                    eu.kanade.tachiyomi.rust.RustCoreEngine.destroyPlayerSession(rustSessionId)
                }
                rustSessionId = eu.kanade.tachiyomi.rust.RustCoreEngine.createPlayerSession(initialEpisodeId)

                val buttons = getCustomButtons.getAll()
                setCustomButtons(buttons)

                checkTrackers(anime)

                updateEpisodeList(initEpisodeList(anime))

                val episode = currentPlaylist.value.first { it.id == episodeId }
                val source = sourceManager.getOrStub(anime.source)

                _currentEpisode.update { _ -> episode }
                _currentSource.update { _ -> source }

                updateEpisode(episode)

                _hasPreviousEpisode.update { _ -> getCurrentEpisodeIndex() != 0 }
                _hasNextEpisode.update { _ -> getCurrentEpisodeIndex() != currentPlaylist.value.size - 1 }

                // Write to mpv table
                val parentTitle = anime.parentId?.let { getAnime.await(it)?.title } ?: ""
                mpv.setPropertyString("user-data/current-anime/anime-title", anime.title)
                mpv.setPropertyString("user-data/current-anime/parent-title", parentTitle)
                mpv.setPropertyInt("user-data/current-anime/intro-length", getAnimeSkipIntroLength())
                mpv.setPropertyString(
                    "user-data/current-anime/category",
                    getAnimeCategories.await(anime.id).joinToString {
                        it.name
                    },
                )

                val currentEp = currentEpisode.value
                    ?: throw ExceptionWithStringResource("No episode loaded", AYMR.strings.no_episode_loaded)
                var resolvedHostIdx = hostIndex
                var resolvedVidIdx = vidIndex
                if (hostList.isNotBlank()) {
                    currentHosterList = hostList.toHosterList().ifEmpty {
                        currentHosterList = null
                        throw ExceptionWithStringResource(
                            "Hoster selected from empty list",
                            AYMR.strings.select_hoster_from_empty_list,
                        )
                    }
                    qualityIndex = Pair(hostIndex, vidIndex)
                } else {
                    val cached = EpisodeStreamCache.get(anime.id, episodeId, anime.source)
                    if (cached != null) {
                        currentHosterList = cached.hosterList
                        if (cached.thumbnailInfo != null) {
                            thumbnailInfo.update { cached.thumbnailInfo }
                        }
                        if (resolvedHostIdx == -1 && cached.hosterIndex >= 0 && cached.videoIndex >= 0) {
                            resolvedHostIdx = cached.hosterIndex
                            resolvedVidIdx = cached.videoIndex
                            qualityIndex = Pair(resolvedHostIdx, resolvedVidIdx)
                        }
                    } else {
                        EpisodeLoader.getHosters(currentEp.toDomainEpisode()!!, anime, source)
                            .takeIf { it.isNotEmpty() }
                            ?.also { loadedHosters ->
                                currentHosterList = loadedHosters
                                EpisodeStreamCache.put(anime.id, episodeId, anime.source, loadedHosters)
                            }
                            ?: run {
                                currentHosterList = null
                                throw ExceptionWithStringResource("Hoster list is empty", AYMR.strings.no_hosters)
                            }
                    }
                }

                val result = InitResult(
                    hosterList = currentHosterList,
                    videoIndex = if (resolvedHostIdx >= 0) Pair(resolvedHostIdx, resolvedVidIdx) else qualityIndex,
                    position = episodePosition,
                )
                Pair(result, Result.success(true))
            } else {
                // Unlikely but okay
                Pair(defaultResult, Result.success(false))
            }
        } catch (e: Throwable) {
            Pair(defaultResult, Result.failure(e))
        }
    }

    suspend fun prepareNetworkStream(request: NetworkStreamRequest) {
        cancelHosterVideoLinksJob()
        isNetworkStreamSession = true
        clearABLoop()
        isLoading.update { false }
        updateIsLoadingEpisode(false)
        updateIsLoadingHosters(false)

        val fallbackTitle = request.title.ifBlank { request.url }
        val anime = Anime.create().copy(
            id = NETWORK_STREAM_ANIME_ID,
            source = NetworkStreamSource.id,
            ogTitle = fallbackTitle,
        )
        val episode = EpisodeImpl().apply {
            id = NETWORK_STREAM_EPISODE_ID
            anime_id = NETWORK_STREAM_ANIME_ID
            url = request.url
            name = fallbackTitle
            episode_number = 1f
            date_upload = System.currentTimeMillis()
        }

        val video = request.toVideo()
        val hoster = Hoster(
            hosterUrl = request.url,
            hosterName = Hoster.NO_HOSTER_LIST,
            videoList = listOf(video),
        )

        currentHosterList = listOf(hoster)
        qualityIndex = Pair(0, 0)
        episodeId = -1L
        episodePosition = 0L

        animeTitle.update { fallbackTitle }
        mediaTitle.update { fallbackTitle }
        _currentAnime.update { anime }
        _currentEpisode.update { episode }
        _currentPlaylist.update { listOf(episode) }
        val isOnline = request.url.startsWith("http://", ignoreCase = true) || request.url.startsWith("https://", ignoreCase = true)
        _isEpisodeOnline.update { isOnline }
        updateHasNextEpisode(false)
        updateHasPreviousEpisode(false)

        _hosterList.update { currentHosterList ?: emptyList() }
        _hosterExpandedList.update { listOf(true) }
        _hosterState.update {
            listOf(
                HosterState.Ready(
                    name = hoster.hosterName,
                    videoList = listOf(video),
                    videoState = listOf(Video.State.READY),
                ),
            )
        }
        _selectedHosterVideoIndex.update { Pair(0, 0) }
        _currentVideo.update { video }

        eventChannel.trySend(Event.SetVideo(video))
    }

    /**
     * Initializes a local-file session without creating synthetic anime/episode records or
     * entering the network-stream session path. PlayerActivity handles the resulting SetVideo
     * event through the existing MPV instance and local URI resolver.
     */
    suspend fun prepareLocalVideo(uri: Uri, title: String) {
        cancelHosterVideoLinksJob()
        lastRecentLocalVideoUri = null
        loadedEpisodeId = null
        isNetworkStreamSession = false
        clearABLoop()

        currentHosterList = null
        qualityIndex = Pair(-1, -1)
        episodeId = -1L
        episodePosition = 0L

        isLoading.update { false }
        updateIsLoadingEpisode(false)
        updateIsLoadingHosters(false)

        animeTitle.update { "" }
        mediaTitle.update { title }
        _currentAnime.update { null }
        _currentEpisode.update { null }
        _currentPlaylist.update { emptyList() }
        _currentSource.update { null }
        _isEpisodeOnline.update { false }
        updateHasNextEpisode(false)
        updateHasPreviousEpisode(false)

        _hosterList.update { emptyList() }
        _hosterExpandedList.update { emptyList() }
        _hosterState.update { emptyList() }
        _selectedHosterVideoIndex.update { Pair(-1, -1) }

        val video = Video(
            videoUrl = uri.toString(),
            videoTitle = title,
            preferred = true,
            initialized = true,
        )
        _currentVideo.update { video }
        eventChannel.trySend(Event.SetVideo(video))
    }

    private fun updateEpisode(episode: Episode) {
        episodeCompletion.onEpisodeLoaded(episode.id)
        mediaTitle.update { _ -> episode.name }
        _isEpisodeOnline.update { _ -> isEpisodeOnline() == true }
        mpv.setPropertyDouble("user-data/current-anime/episode-number", episode.episode_number.toDouble())
    }

    private fun initEpisodeList(anime: Anime): List<Episode> {
        val episodes = runBlocking { getEpisodesByAnimeId.await(anime.id) }

        return episodes
            .sortedWith(getEpisodeSort(anime, sortDescending = false))
            .run {
                if (basePreferences.downloadedOnly.get()) {
                    filterDownloadedEpisodes(anime, downloadCache)
                } else {
                    this
                }
            }
            .map { it.toDbEpisode() }
    }

    private var hasTrackers: Boolean = false
    private val checkTrackers: (Anime) -> Unit = { anime ->
        val tracks = runBlocking { getTracks.await(anime.id) }
        hasTrackers = tracks.isNotEmpty()
    }

    private var getHosterVideoLinksJob: Job? = null

    fun cancelHosterVideoLinksJob() {
        getHosterVideoLinksJob?.cancel()
    }

    /**
     * Set the video list for hosters.
     */
    fun loadHosters(source: AnimeSource, hosterList: List<Hoster>, hosterIndex: Int, videoIndex: Int) {
        val hasFoundPreferredVideo = AtomicBoolean(false)
        // An explicit hoster choice (for example, a user selection) takes precedence.
        val rememberedVideo = if (
            hosterIndex == -1 &&
            !incognitoMode &&
            playerPreferences.rememberLastVideo().get()
        ) {
            val anime = currentAnime.value
            val episode = currentEpisode.value
            if (anime != null && episode != null) {
                LastPlayedVideoStore.shared(context).get(anime.source, episode.url)
            } else {
                null
            }
        } else {
            null
        }
        val rememberedHosterIndex = rememberedVideo?.let { remembered ->
            hosterList.indexOfFirst { it.hosterName.equals(remembered.hosterName, ignoreCase = true) && !it.lazy }
        } ?: -1

        _hosterList.update { _ -> hosterList }
        _hosterExpandedList.update { _ ->
            List(hosterList.size) { true }
        }

        getHosterVideoLinksJob?.cancel()
        getHosterVideoLinksJob = viewModelScope.launchIO {
            _hosterState.update { _ ->
                hosterList.map { hoster ->
                    if (hoster.lazy) {
                        HosterState.Idle(hoster.hosterName)
                    } else if (hoster.videoList == null) {
                        HosterState.Loading(hoster.hosterName)
                    } else {
                        val videoList = hoster.videoList!!
                        HosterState.Ready(
                            hoster.hosterName,
                            videoList,
                            videoList.map { v -> if (v.initialized) Video.State.READY else Video.State.QUEUE },
                        )
                    }
                }
            }

            try {
                // Give the remembered hoster first refusal. If it cannot load the remembered
                // video, continue into the existing concurrent extraction/fallback path below.
                var preloadedRememberedHoster: HosterState? = null
                if (rememberedHosterIndex >= 0) {
                    val rememberedHoster = hosterList[rememberedHosterIndex]
                    val rememberedState = EpisodeLoader.loadHosterVideos(source, rememberedHoster)
                    preloadedRememberedHoster = rememberedState
                    _hosterState.updateAt(rememberedHosterIndex, rememberedState)
                    if (rememberedState is HosterState.Ready && rememberedVideo != null) {
                        val rememberedIndex = rememberedState.videoList.indexOfFirst {
                            it.videoTitle.equals(rememberedVideo.videoTitle, ignoreCase = true)
                        }
                        if (rememberedIndex >= 0 && hasFoundPreferredVideo.compareAndSet(false, true)) {
                            val success = loadVideo(
                                source,
                                rememberedState.videoList[rememberedIndex],
                                rememberedHosterIndex,
                                rememberedIndex,
                            )
                            if (!success) hasFoundPreferredVideo.set(false)
                        }
                    }
                }

                coroutineScope {
                    hosterList.mapIndexed { hosterIdx, hoster ->
                        async {
                            val hosterState = if (
                                hosterIdx == rememberedHosterIndex && preloadedRememberedHoster != null
                            ) {
                                preloadedRememberedHoster!!
                            } else {
                                EpisodeLoader.loadHosterVideos(source, hoster)
                            }

                            _hosterState.updateAt(hosterIdx, hosterState)

                            if (hosterState is HosterState.Ready) {
                                if (hosterIdx == hosterIndex) {
                                    hosterState.videoList.getOrNull(videoIndex)?.let {
                                        hasFoundPreferredVideo.set(true)
                                        val success = loadVideo(source, it, hosterIndex, videoIndex)
                                        if (!success) {
                                            hasFoundPreferredVideo.set(false)
                                        }
                                    }
                                }

                                val prefIndex = hosterState.videoList.indexOfFirst { it.preferred }
                                if (prefIndex != -1 && hosterIndex == -1 && rememberedHosterIndex == -1) {
                                    if (hasFoundPreferredVideo.compareAndSet(false, true)) {
                                        if (selectedHosterVideoIndex.value == Pair(-1, -1)) {
                                            val success =
                                                loadVideo(
                                                    source,
                                                    hosterState.videoList[prefIndex],
                                                    hosterIdx,
                                                    prefIndex,
                                                )
                                            if (!success) {
                                                hasFoundPreferredVideo.set(false)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }.awaitAll()

                    if (hasFoundPreferredVideo.compareAndSet(false, true)) {
                        if (selectedHosterVideoIndex.value == Pair(-1, -1)) {
                            val (hosterIdx, videoIdx) = HosterLoader.selectBestVideo(hosterState.value)
                            if (hosterIdx == -1) {
                                updateIsLoadingEpisode(false)
                                updateIsLoadingHosters(false)
                                isLoading.update { false }
                                eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_available_videos)))
                                return@coroutineScope
                            }

                            val video = (hosterState.value[hosterIdx] as HosterState.Ready).videoList[videoIdx]

                            loadVideo(source, video, hosterIdx, videoIdx)
                        }
                    }
                }
            } catch (e: CancellationException) {
                _hosterState.update { _ ->
                    hosterList.map { HosterState.Idle(it.hosterName) }
                }

                throw e
            } catch (e: ExceptionWithStringResource) {
                updateIsLoadingEpisode(false)
                updateIsLoadingHosters(false)
                isLoading.update { false }
                eventChannel.trySend(Event.ShowToast(context.stringResource(e.stringResource)))
                logcat(LogPriority.ERROR, e) { "Failed to load hoster videos: ${e.message}" }
            } catch (e: Exception) {
                updateIsLoadingEpisode(false)
                updateIsLoadingHosters(false)
                isLoading.update { false }
                eventChannel.trySend(Event.ShowToast(e.message ?: "Failed to load video"))
                logcat(LogPriority.ERROR, e) { "Failed to load hoster videos: ${e.message}" }
            }
        }
    }

    fun setIsStopped(value: Boolean) {
        _isStopped.update { _ -> value }
    }

    fun setCurrentVideoError() {
        currentEpisode.value?.id?.let { EpisodeStreamCache.invalidate(it) }
        val (hosterIdx, videoIdx) = selectedHosterVideoIndex.value
        val currentHosterState = (hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready) ?: return
        val currentVideo = currentHosterState.videoList.getOrNull(videoIdx) ?: return

        _hosterState.updateAt(
            hosterIdx,
            currentHosterState.getChangedAt(videoIdx, currentVideo, Video.State.ERROR),
        )
    }

    fun loadBestVideo(): Boolean {
        val source = currentSource.value ?: return false
        val (hosterIdx, videoIdx) = HosterLoader.selectBestVideo(hosterState.value)
        if (hosterIdx == -1) return false
        val newVideo = (hosterState.value[hosterIdx] as HosterState.Ready).videoList[videoIdx]
        viewModelScope.launchIO {
            loadVideo(source, newVideo, hosterIdx, videoIdx)
        }
        return true
    }

    private suspend fun loadVideo(source: AnimeSource?, video: Video, hosterIndex: Int, videoIndex: Int): Boolean {
        val selectedHosterState = (_hosterState.value[hosterIndex] as? HosterState.Ready) ?: return false
        updateIsLoadingEpisode(true)

        val oldSelectedIndex = _selectedHosterVideoIndex.value
        _selectedHosterVideoIndex.update { _ -> Pair(hosterIndex, videoIndex) }

        _hosterState.updateAt(
            hosterIndex,
            selectedHosterState.getChangedAt(videoIndex, video, Video.State.LOAD_VIDEO),
        )

        // Pause until everything has loaded
        updatePausedState()
        pause()

        val resolvedVideo = if (selectedHosterState.videoState[videoIndex] != Video.State.READY) {
            HosterLoader.getResolvedVideo(source, video)
        } else {
            video
        }

        if (resolvedVideo == null || resolvedVideo.videoUrl.isEmpty()) {
            if (currentVideo.value == null) {
                _hosterState.updateAt(
                    hosterIndex,
                    selectedHosterState.getChangedAt(videoIndex, video, Video.State.ERROR),
                )

                val (newHosterIdx, newVideoIdx) = HosterLoader.selectBestVideo(hosterState.value)
                if (newHosterIdx == -1) {
                    if (_hosterState.value.any { it is HosterState.Loading }) {
                        _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
                        return false
                    } else {
                        updateIsLoadingEpisode(false)
                        updateIsLoadingHosters(false)
                        isLoading.update { false }
                        eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_available_videos)))
                        return false
                    }
                }

                val newVideo = (hosterState.value[newHosterIdx] as HosterState.Ready).videoList[newVideoIdx]

                return loadVideo(source, newVideo, newHosterIdx, newVideoIdx)
            } else {
                _selectedHosterVideoIndex.update { _ -> oldSelectedIndex }
                _hosterState.updateAt(
                    hosterIndex,
                    selectedHosterState.getChangedAt(videoIndex, video, Video.State.ERROR),
                )
                return false
            }
        }

        _hosterState.updateAt(
            hosterIndex,
            selectedHosterState.getChangedAt(videoIndex, resolvedVideo, Video.State.READY),
        )

        _currentVideo.update { _ -> resolvedVideo }

        qualityIndex = Pair(hosterIndex, videoIndex)
        val activeAnime = currentAnime.value
        val activeEpId = currentEpisode.value?.id
        if (activeAnime != null && activeEpId != null && activeEpId > 0L) {
            val updatedHosters = _hosterState.value.mapIndexed { hIdx, st ->
                val rawHoster = _hosterList.value.getOrNull(hIdx)
                if (st is HosterState.Ready && rawHoster != null) {
                    rawHoster.copy(videoList = st.videoList)
                } else {
                    rawHoster
                }
            }.filterNotNull()
            if (updatedHosters.isNotEmpty()) {
                EpisodeStreamCache.put(
                    animeId = activeAnime.id,
                    episodeId = activeEpId,
                    sourceId = activeAnime.source,
                    hosterList = updatedHosters,
                    hosterIndex = hosterIndex,
                    videoIndex = videoIndex,
                )
            } else {
                EpisodeStreamCache.updateSelection(activeEpId, hosterIndex, videoIndex)
            }
        }

        viewModelScope.launchIO {
            loadThumbnails(resolvedVideo, source)
        }

        eventChannel.trySend(Event.SetVideo(resolvedVideo))
        return true
    }

    fun updateVideo(video: Video) {
        _currentVideo.update { _ -> video }
    }

    fun onVideoClicked(hosterIndex: Int, videoIndex: Int) {
        val hosterState = _hosterState.value[hosterIndex] as? HosterState.Ready
        val video = hosterState?.videoList
            ?.getOrNull(videoIndex)
            ?: return // Shouldn't happen, but just in case™

        val videoState = hosterState.videoState
            .getOrNull(videoIndex)
            ?: return

        if (videoState == Video.State.ERROR) {
            return
        }

        viewModelScope.launchIO {
            val success = loadVideo(currentSource.value, video, hosterIndex, videoIndex)
            if (success) {
                if (sheetShown.value == Sheets.QualityTracks) {
                    dismissSheet()
                }
            } else {
                updateIsLoadingEpisode(false)
            }
        }
    }

    fun onHosterClicked(index: Int) {
        when (hosterState.value[index]) {
            is HosterState.Ready -> {
                _hosterExpandedList.updateAt(index, !_hosterExpandedList.value[index])
            }

            is HosterState.Idle -> {
                val hosterName = hosterList.value[index].hosterName
                _hosterState.updateAt(index, HosterState.Loading(hosterName))

                viewModelScope.launchIO {
                    val hosterState = EpisodeLoader.loadHosterVideos(
                        source = currentSource.value!!,
                        hoster = hosterList.value[index],
                        force = true,
                    )
                    _hosterState.updateAt(index, hosterState)
                }
            }

            is HosterState.Loading, is HosterState.Error -> {}
        }
    }

    suspend fun loadThumbnails(video: Video, source: AnimeSource?) {
        if (source is AnimeHttpSource) {
            try {
                val thumbInfo = source.getVideoThumbnails(video)
                if (thumbInfo != null) {
                    val sortedThumbInfo = ThumbnailInfo(
                        tileInfo = thumbInfo.tileInfo.sortedBy { it.timeMs },
                        imageTileUrls = thumbInfo.imageTileUrls,
                    )
                    thumbnailInfo.update { _ -> sortedThumbInfo }
                    if (episodeId > 0L) {
                        EpisodeStreamCache.updateThumbnails(episodeId, sortedThumbInfo)
                    }

                    // Preload first 2 tilemaps safely on IO
                    thumbInfo.imageTileUrls.take(2).forEachIndexed { index, tileUrl ->
                        val bitmap = source.getImageTile(tileUrl)
                        if (bitmap != null) {
                            thumbnailTileCache.put(index, bitmap)
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e) { "Failed to fetch thumbnails" }
            }
        }
    }

    private fun <T> MutableStateFlow<List<T>>.updateAt(index: Int, newValue: T) {
        this.update { values ->
            values.toMutableList().apply {
                this[index] = newValue
            }
        }
    }

    data class EpisodeLoadResult(
        val hosterList: List<Hoster>?,
        val episodeTitle: String,
        val source: AnimeSource,
    )

    suspend fun loadEpisode(episodeId: Long?): EpisodeLoadResult? {
        nextEpisodePreloadJob?.cancel()
        nextEpisodePreloadJob = null
        preloadedNextEpisodeId = -1L
        val anime = currentAnime.value ?: return null
        val source = sourceManager.getOrStub(anime.source)

        val chosenEpisode = currentPlaylist.value.firstOrNull { ep -> ep.id == episodeId } ?: return null

        clearABLoop()
        historyRecordedEpisodeId = null
        loadedEpisodeId = null
        _currentEpisode.update { _ -> chosenEpisode }
        updateEpisode(chosenEpisode)

        return withIOContext {
            try {
                val currentEpisode =
                    currentEpisode.value
                        ?: throw ExceptionWithStringResource("No episode loaded", AYMR.strings.no_episode_loaded)
                val targetEpId = currentEpisode.id!!
                val cached = EpisodeStreamCache.get(anime.id, targetEpId, anime.source)
                if (cached != null) {
                    currentHosterList = cached.hosterList
                    if (cached.thumbnailInfo != null) {
                        thumbnailInfo.update { _ -> cached.thumbnailInfo }
                    }
                } else {
                    currentHosterList = EpisodeLoader.getHosters(
                        currentEpisode.toDomainEpisode()!!,
                        anime,
                        source,
                    ).also { loadedHosters ->
                        EpisodeStreamCache.put(anime.id, targetEpId, anime.source, loadedHosters)
                    }
                }

                this@PlayerViewModel.episodeId = targetEpId
                if (rustSessionId > 0L) {
                    eu.kanade.tachiyomi.rust.RustCoreEngine.destroyPlayerSession(rustSessionId)
                }
                rustSessionId = eu.kanade.tachiyomi.rust.RustCoreEngine.createPlayerSession(this@PlayerViewModel.episodeId)
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { e.message ?: "Error getting links" }
            }

            EpisodeLoadResult(
                hosterList = currentHosterList,
                episodeTitle = anime.title + " - " + chosenEpisode.name,
                source = source,
            )
        }
    }

    /**
     * Called every time a second is reached in the player. Used to mark the flag of episode being
     * seen, update tracking services, enqueue downloaded episode deletion and download next episode.
     */
    private fun onSecondReached(position: Int, duration: Int) {
        if (isLoadingEpisode.value) return
        val currentEp = currentEpisode.value ?: return
        if (episodeId == -1L) return
        if (duration == 0) return

        val seconds = position * 1000L
        val totalSeconds = duration * 1000L
        // Save last second seen and mark as seen if needed
        currentEp.last_second_seen = seconds
        currentEp.total_seconds = totalSeconds

        episodePosition = seconds

        val currentChapters = chapters.value
        val tick = eu.kanade.tachiyomi.rust.RustCoreEngine.evaluatePlaybackTick(
            positionSec = position.toFloat(),
            durationSec = duration.toFloat(),
            chapterStarts = FloatArray(currentChapters.size) { currentChapters[it].start },
            chapterTypes = IntArray(currentChapters.size) { currentChapters[it].chapterType.toRustCode() },
            introSkipEnabled = introSkipEnabled,
            autoSkip = autoSkip,
            netflixStyle = netflixStyle,
            waitingSkipIntro = waitingSkipIntro,
            defaultWaitingTime = defaultWaitingTime,
            watchedProgressThreshold = playerPreferences.progressPreference().get(),
        )

        val shouldTrack = !incognitoMode || hasTrackers
        if (tick.shouldMarkWatched && shouldTrack && !isNetworkStreamSession && episodeCompletion.complete(currentEp.id)) {
            viewModelScope.launchNonCancellable {
                updateEpisodeProgressOnComplete(currentEp)
            }
        }

        saveWatchingProgress(currentEp)

        if (tick.shouldDownloadAhead) {
            downloadNextEpisodes()
        }
        if (position.toFloat() / duration >= 0.75f) {
            preloadNextEpisode()
        }
    }

    private var preloadedNextEpisodeId = -1L
    private var nextEpisodePreloadJob: Job? = null

    /**
     * Extract the next online episode's hoster list ahead of the transition. The existing
     * EpisodeStreamCache is the hand-off to loadEpisode(); no active-player state is changed.
     */
    private fun preloadNextEpisode() {
        if (!playerPreferences.preloadNextEpisode().get() || incognitoMode || isNetworkStreamSession) return

        val nextId = getAdjacentEpisodeId(previous = false).takeIf { it > 0L } ?: return
        if (nextId == preloadedNextEpisodeId) return

        val nextEpisode = currentPlaylist.value.firstOrNull { it.id == nextId }?.toDomainEpisode() ?: return
        val anime = currentAnime.value ?: return
        val source = currentSource.value ?: return
        if (source !is AnimeHttpSource || EpisodeLoader.isDownload(nextEpisode, anime)) return

        preloadedNextEpisodeId = nextId
        nextEpisodePreloadJob?.cancel()
        nextEpisodePreloadJob = viewModelScope.launch {
            try {
                val hosters = EpisodeLoader.getHosters(nextEpisode, anime, source)
                if (hosters.isNotEmpty()) {
                    EpisodeStreamCache.put(anime.id, nextId, anime.source, hosters)
                } else {
                    preloadedNextEpisodeId = -1L
                }
            } catch (e: Exception) {
                preloadedNextEpisodeId = -1L
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, e) { "Couldn't preload the next episode" }
            }
        }
    }

    private suspend fun updateEpisodeProgressOnComplete(currentEp: Episode) {
        if (isNetworkStreamSession) return
        currentEp.seen = true
        val decisions = eu.kanade.tachiyomi.rust.RustCoreEngine.evaluatePostCompleteDecisions(
            currentEpIdx = currentPlaylist.value.indexOf(currentEp),
            playlistLen = currentPlaylist.value.size,
            removeAfterSeenSlots = downloadPreferences.removeAfterReadSlots.get(),
            downloadAheadAmount = downloadAheadAmount,
            incognito = basePreferences.incognitoMode.get(),
            hasTrackers = hasTrackers,
            autoUpdateTrack = trackPreferences.autoUpdateTrack.get(),
            markDupEnabled = libraryPreferences.markDuplicateSeenEpisodeAsSeen.get()
                .contains(LibraryPreferences.MARK_DUPLICATE_EPISODE_SEEN_EXISTING),
            isNetworkStream = isNetworkStreamSession,
        )
        if (decisions.shouldUpdateTrack) {
            updateTrackEpisodeSeen(currentEp)
        }
        episodeToDownload = null
        if (decisions.deleteTargetIndex >= 0) {
            currentPlaylist.value.getOrNull(decisions.deleteTargetIndex)?.let(::enqueueDeleteSeenEpisodes)
        }
        if (!decisions.shouldMarkDuplicates) return

        val duplicateUnseenEpisodes = currentPlaylist.value
            .mapNotNull { episode ->
                if (
                    !episode.seen &&
                    episode.isRecognizedNumber &&
                    episode.episode_number == currentEp.episode_number
                ) {
                    EpisodeUpdate(id = episode.id!!, seen = true)
                } else {
                    null
                }
            }
        updateEpisode.awaitAll(duplicateUnseenEpisodes)
    }

    private fun downloadNextEpisodes() {
        if (isNetworkStreamSession || downloadAheadAmount == 0) return
        val anime = currentAnime.value ?: return

        // Only download ahead if current + next episode is already downloaded too to avoid jank
        if (getCurrentEpisodeIndex() == currentPlaylist.value.lastIndex) return
        val currentEpisode = currentEpisode.value ?: return

        val nextEpisode = currentPlaylist.value[getCurrentEpisodeIndex() + 1]
        val episodesAreDownloaded =
            EpisodeLoader.isDownload(currentEpisode.toDomainEpisode()!!, anime) &&
                EpisodeLoader.isDownload(nextEpisode.toDomainEpisode()!!, anime)

        viewModelScope.launchIO {
            if (!episodesAreDownloaded) {
                return@launchIO
            }
            val episodesToDownload = getNextEpisodes.await(anime.id, nextEpisode.id!!)
                .take(downloadAheadAmount)
            downloadManager.downloadEpisodes(anime, episodesToDownload)
        }
    }

    fun saveCurrentEpisodeWatchingProgress() {
        currentEpisode.value?.let { saveWatchingProgress(it) }
    }

    /**
     * Called when episode is changed in player or when activity is paused.
     */
    private fun saveWatchingProgress(episode: Episode) {
        viewModelScope.launchNonCancellable {
            saveEpisodeProgress(episode)
        }
    }

    /**
     * Saves this [episode] progress (last second seen and whether it's seen).
     * If incognito mode isn't on or has at least 1 tracker
     */
    private val episodeProgressSaver = EpisodeProgressSaver { updateEpisode.await(it) }

    private suspend fun saveEpisodeProgress(episode: Episode) {
        if (isNetworkStreamSession) return
        if (!incognitoMode || hasTrackers) {
            episodeProgressSaver.save(episode)
        }
    }

    /**
     * Saves this [episode] last seen history if incognito mode isn't on.
     */
    private suspend fun saveEpisodeHistory(episode: Episode) {
        if (isNetworkStreamSession) return
        if (!incognitoMode) {
            val episodeId = episode.id!!
            val seenAt = Date()
            upsertHistory.await(
                AnimeHistoryUpdate(episodeId, seenAt),
            )
        }
    }

    /**
     * Bookmarks the currently active episode.
     */
    fun bookmarkEpisode(episodeId: Long?, bookmarked: Boolean) {
        if (isNetworkStreamSession) return
        viewModelScope.launchNonCancellable {
            updateEpisode.await(
                EpisodeUpdate(
                    id = episodeId!!,
                    bookmark = bookmarked,
                ),
            )
        }
    }

    /**
     * Fillermarks the currently active episode.
     */
    fun fillermarkEpisode(episodeId: Long?, fillermarked: Boolean) {
        if (isNetworkStreamSession) return
        viewModelScope.launchNonCancellable {
            updateEpisode.await(
                EpisodeUpdate(
                    id = episodeId!!,
                    fillermark = fillermarked,
                ),
            )
        }
    }

    fun takeScreenshot(cachePath: String, showSubtitles: Boolean): InputStream? {
        val filename = cachePath + "/${System.currentTimeMillis()}_mpv_screenshot_tmp.png"
        val subtitleFlag = if (showSubtitles) "subtitles" else "video"

        mpv.command("screenshot-to-file", filename, subtitleFlag)
        val tempFile = File(filename).takeIf { it.exists() } ?: return null
        val newFile = File("$cachePath/mpv_screenshot.png")

        newFile.delete()
        tempFile.renameTo(newFile)
        return newFile.takeIf { it.exists() }?.inputStream()
    }

    /**
     * Saves the screenshot on the pictures directory and notifies the UI of the result.
     * There's also a notification to allow sharing the image somewhere else or deleting it.
     */
    fun saveImage(imageStream: () -> InputStream, timePos: Int?) {
        val anime = currentAnime.value ?: return

        val notifier = SaveImageNotifier(context)
        notifier.onClear()

        val seconds = timePos?.let { Utils.prettyTime(it) } ?: return
        val filename = generateFilename(anime, seconds) ?: return

        // Pictures directory.
        val relativePath = DiskUtil.buildValidFilename(anime.title)

        // Copy file in background.
        viewModelScope.launchNonCancellable {
            try {
                val uri = imageSaver.save(
                    image = Image.Page(
                        inputStream = imageStream,
                        name = filename,
                        location = Location.Pictures(relativePath),
                    ),
                )
                notifier.onComplete(uri)
                eventChannel.send(Event.SavedImage(SaveImageResult.Success(uri)))
            } catch (e: Throwable) {
                notifier.onError(e.message)
                eventChannel.send(Event.SavedImage(SaveImageResult.Error(e)))
            }
        }
    }

    /**
     * Shares the screenshot and notifies the UI with the path of the file to share.
     * The image must be first copied to the internal partition because there are many possible
     * formats it can come from, like a zipped chapter, in which case it's not possible to directly
     * get a path to the file and it has to be decompressed somewhere first. Only the last shared
     * image will be kept so it won't be taking lots of internal disk space.
     */
    fun shareImage(imageStream: () -> InputStream, timePos: Int?) {
        val anime = currentAnime.value ?: return

        val destDir = context.cacheImageDir

        val seconds = timePos?.let { Utils.prettyTime(it) } ?: return
        val filename = generateFilename(anime, seconds) ?: return

        try {
            viewModelScope.launchIO {
                destDir.deleteRecursively()
                val uri = imageSaver.save(
                    image = Image.Page(
                        inputStream = imageStream,
                        name = filename,
                        location = Location.Cache,
                    ),
                )
                eventChannel.send(Event.ShareImage(uri, seconds))
            }
        } catch (e: Throwable) {
            logcat(LogPriority.ERROR, e)
        }
    }

    /**
     * Sets the screenshot as art and notifies the UI of the result.
     */
    fun setAsArt(artType: ArtType, imageStream: () -> InputStream) {
        val anime = currentAnime.value ?: return
        val episode = currentEpisode.value ?: return

        viewModelScope.launchNonCancellable {
            val isEligible = when (artType) {
                ArtType.Cover, ArtType.Background -> anime.isLocal() || anime.favorite
                ArtType.Thumbnail -> anime.isLocal()
            }
            val result = if (!isEligible && artType != ArtType.Thumbnail) {
                SetAsArt.AddToLibraryFirst
            } else {
                try {
                    imageStream().use { stream ->
                        when (artType) {
                            ArtType.Cover -> anime.editCover(
                                localAnimeCoverManager,
                                stream,
                                updateAnime,
                                coverCache,
                            )

                            ArtType.Background -> anime.editBackground(
                                localAnimeBackgroundManager,
                                stream,
                                updateAnime,
                                backgroundCache,
                            )

                            ArtType.Thumbnail -> episode.editThumbnail(
                                anime,
                                localEpisodeThumbnailManager,
                                stream,
                            )
                        }
                    }
                    if (anime.isLocal() || anime.favorite) {
                        SetAsArt.Success
                    } else {
                        SetAsArt.AddToLibraryFirst
                    }
                } catch (_: Exception) {
                    SetAsArt.Error
                }
            }
            eventChannel.send(Event.SetArtResult(result, artType))
        }
    }

    /**
     * Results of the save image feature.
     */
    sealed class SaveImageResult {
        class Success(val uri: Uri) : SaveImageResult()
        class Error(val error: Throwable) : SaveImageResult()
    }

    private fun updateTrackEpisodeSeen(episode: Episode) {
        if (basePreferences.incognitoMode.get() || !hasTrackers) return
        if (!trackPreferences.autoUpdateTrack.get()) return

        val anime = currentAnime.value ?: return

        viewModelScope.launchNonCancellable {
            trackEpisode.await(context, anime.id, episode.episode_number.toDouble())
        }
    }

    /**
     * Enqueues this [episode] to be deleted when [deletePendingEpisodes] is called. The download
     * manager handles persisting it across process deaths.
     */
    private fun enqueueDeleteSeenEpisodes(episode: Episode) {
        if (!episode.seen) return
        val anime = currentAnime.value ?: return
        viewModelScope.launchNonCancellable {
            downloadManager.enqueueEpisodesToDelete(listOf(episode.toDomainEpisode()!!), anime)
        }
    }

    /**
     * Deletes all the pending episodes. This operation will run in a background thread and errors
     * are ignored.
     */
    fun deletePendingEpisodes() {
        viewModelScope.launchNonCancellable {
            downloadManager.deletePendingEpisodes()
        }
    }

    /**
     * Returns the skipIntroLength used by this anime or the default one.
     */
    fun getAnimeSkipIntroLength(): Int {
        val default = gesturePreferences.defaultIntroLength().get()
        val anime = currentAnime.value ?: return default.coerceAtLeast(0)
        return eu.kanade.tachiyomi.rust.RustCoreEngine.computeSkipIntroLength(
            defaultLen = default,
            animeLen = anime.skipIntroLength,
            disableSkip = anime.skipIntroDisable,
        )
    }

    /**
     * Updates the skipIntroLength for the open anime.
     */
    fun setAnimeSkipIntroLength(skipIntroLength: Long) {
        val anime = currentAnime.value ?: return
        if (!anime.favorite) return
        // Skip unnecessary database operation
        if (skipIntroLength == getAnimeSkipIntroLength().toLong()) return
        viewModelScope.launchIO {
            setAnimeViewerFlags.awaitSetSkipIntroLength(anime.id, skipIntroLength)
            _currentAnime.update { _ -> getAnime.await(anime.id) }
        }
    }

    /**
     * Generate a filename for the given [anime] and [timePos]
     */
    private fun generateFilename(
        anime: Anime,
        timePos: String,
    ): String? {
        val episode = currentEpisode.value ?: return null
        val filenameSuffix = " - $timePos"
        return DiskUtil.buildValidFilename(
            "${anime.title} - ${episode.name}".takeBytes(
                DiskUtil.MAX_FILE_NAME_BYTES - filenameSuffix.byteSize(),
            ),
        ) +
            filenameSuffix
    }

    /**
     * Returns the response of the AniSkipApi for this episode.
     * just works if tracking is enabled.
     */
    suspend fun aniSkipResponse(playerDuration: Int?): List<TimeStamp>? {
        val animeId = currentAnime.value?.id ?: return null
        val episodeNumber = currentEpisode.value?.episode_number?.toInt() ?: return null
        val tracks = getTracks.await(animeId)
        if (tracks.isEmpty()) {
            logcat { "AniSkip: No tracks found for anime $animeId" }
            return null
        }
        val duration = playerDuration ?: return null

        return tracks.firstNotNullOfOrNull { track ->
            val tracker = trackerManager.get(track.trackerId)
            val malId = when (tracker) {
                is MyAnimeList -> track.remoteId
                is Anilist -> AniSkipApi().getMalIdFromAL(track.remoteId)
                else -> null
            }
            malId?.let {
                AniSkipApi().getResult(it.toInt(), episodeNumber, duration.toLong())
            }
        }
    }

    val introSkipEnabled = playerPreferences.enableSkipIntro().get()
    private val autoSkip = playerPreferences.autoSkipIntro().get()
    private val netflixStyle = playerPreferences.enableNetflixStyleIntroSkip().get()

    private val defaultWaitingTime = playerPreferences.waitingTimeIntroSkip().get()
    var waitingSkipIntro = defaultWaitingTime

    fun setChapter(position: Float) {
        val currentChapters = chapters.value
        if (currentChapters.isEmpty()) return

        val tick = eu.kanade.tachiyomi.rust.RustCoreEngine.evaluatePlaybackTick(
            positionSec = position,
            durationSec = duration.value,
            chapterStarts = FloatArray(currentChapters.size) { currentChapters[it].start },
            chapterTypes = IntArray(currentChapters.size) { currentChapters[it].chapterType.toRustCode() },
            introSkipEnabled = introSkipEnabled,
            autoSkip = autoSkip,
            netflixStyle = netflixStyle,
            waitingSkipIntro = waitingSkipIntro,
            defaultWaitingTime = defaultWaitingTime,
            watchedProgressThreshold = playerPreferences.progressPreference().get(),
        )

        val chapter = currentChapters.getOrNull(tick.activeChapterIndex) ?: return
        if (currentChapter.value != chapter) {
            _currentChapter.update { _ -> chapter }
        }

        if (!introSkipEnabled) {
            return
        }

        waitingSkipIntro = tick.nextWaitingTime
        when (tick.skipUiMode) {
            0 -> _skipIntroText.update { _ -> null }
            1 -> updateSkipIntroButton(chapter.chapterType)
            2 -> {
                eventChannel.trySend(
                    Event.ShowToast(
                        "Skip Intro: ${context.stringResource(
                            AYMR.strings.player_aniskip_dontskip_toast,
                            chapter.name,
                            waitingSkipIntro + 1,
                        )}",
                    ),
                )
                _skipIntroText.update { _ -> context.stringResource(AYMR.strings.player_aniskip_dontskip) }
            }
            3 -> _skipIntroText.update { _ -> context.stringResource(AYMR.strings.player_aniskip_dontskip) }
            4 -> {
                val targetPos = if (tick.seekTargetSec >= 0) tick.seekTargetSec else pos.value.toInt()
                val text = if (netflixStyle) {
                    context.stringResource(AYMR.strings.player_aniskip_skip, chapter.name)
                } else {
                    context.stringResource(AYMR.strings.player_intro_skipped, chapter.name)
                }
                seekToWithText(seekValue = targetPos, text = text)
            }
        }
    }

    private fun updateSkipIntroButton(chapterType: ChapterType) {
        val skipButtonString = chapterType.getStringRes()

        _skipIntroText.update { _ ->
            skipButtonString?.let {
                context.stringResource(
                    AYMR.strings.player_skip_action,
                    context.stringResource(skipButtonString),
                )
            }
        }
    }

    fun onSkipIntro() {
        getCurrentChapter()?.let { (chapterIndex, chapter) ->
            // this stops the counter
            if (waitingSkipIntro > 0 && netflixStyle) {
                waitingSkipIntro = -1
                return
            }

            val nextChapterPos = chapters.value.getOrNull(chapterIndex + 1)?.start ?: pos.value

            seekToWithText(
                seekValue = nextChapterPos.toInt(),
                text = context.stringResource(AYMR.strings.player_aniskip_skip, chapter.name),
            )
        }
    }

    private fun getCurrentChapter(position: Float? = null): IndexedValue<IndexedSegment>? {
        return chapters.value.withIndex()
            .filter { it.value.start <= (position ?: pos.value) }
            .maxByOrNull { it.value.start }
    }

    fun setPrimaryCustomButtonTitle(button: CustomButton) {
        _primaryButtonTitle.update { _ -> button.name }
    }

    sealed class Event {
        data class SetArtResult(val result: SetAsArt, val artType: ArtType) : Event()
        data class SavedImage(val result: SaveImageResult) : Event()
        data class ShareImage(val uri: Uri, val seconds: String) : Event()
        data class ShowToast(val text: String) : Event()
        data class ChangeEpisode(val episodeId: Long, val autoPlay: Boolean) : Event()
        data class SetVideo(val video: Video) : Event()
        data class SetKeyboardVisibility(val visible: Boolean?) : Event()
    }
}

fun CustomButton.execute(mpv: MPV) {
    mpv.command("script-message", "call_button_$id")
}

fun CustomButton.executeLongPress(mpv: MPV) {
    mpv.command("script-message", "call_button_${id}_long")
}

fun Float.normalize(inMin: Float, inMax: Float, outMin: Float, outMax: Float): Float {
    return (this - inMin) * (outMax - outMin) / (inMax - inMin) + outMin
}

/**
 * MPV A-B loop state. [pointA] is the loop start in seconds, [pointB] the loop end;
 * looping is active only when both are set. Positions are null when not yet marked.
 */
data class ABLoopState(
    val pointA: Double? = null,
    val pointB: Double? = null,
)
