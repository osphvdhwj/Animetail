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
import animetail.feature.mpvfiles.MpvConfig
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.entries.anime.interactor.GetAnimeAudioLanguage
import eu.kanade.domain.entries.anime.interactor.SetAnimeAudioLanguage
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
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.PriorityChoice
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.VideoDownloadState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.getChangedAt
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.loader.EpisodeStreamCache
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.player.loader.HosterStateWriter
import eu.kanade.tachiyomi.ui.player.loader.LastPlayedVideo
import eu.kanade.tachiyomi.ui.player.loader.LastPlayedVideoStore
import eu.kanade.tachiyomi.ui.player.loader.NextEpisodePreloader
import eu.kanade.tachiyomi.ui.player.loader.PendingHosters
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
import eu.kanade.tachiyomi.ui.player.utils.TrackSelect
import eu.kanade.tachiyomi.ui.player.utils.applyVideoAspect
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.Preference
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
import tachiyomi.i18n.tail.TLMR
import tachiyomi.source.local.entries.anime.isLocal
import tachiyomi.source.local.image.anime.LocalAnimeBackgroundManager
import tachiyomi.source.local.image.anime.LocalAnimeCoverManager
import tachiyomi.source.local.image.anime.LocalEpisodeThumbnailManager
import java.io.File
import java.io.InputStream
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.time.Duration.Companion.seconds
private const val NETWORK_STREAM_ANIME_ID = Long.MIN_VALUE + 101
private const val NETWORK_STREAM_EPISODE_ID = Long.MIN_VALUE + 102

// Hosters extracted at once: the one about to play plus one backup for a quick fallback.
private const val EXTRACTION_PERMITS = 2

// Video index of a remembered video, resolved by title once its hoster is loaded.
private const val REMEMBERED_VIDEO = -2

// Leaves several minutes of a regular episode to get the next one ready.
private const val PRELOAD_NEXT_EPISODE_PROGRESS = 0.75

// A video with no playback progress for this long counts as failed.
private const val STALL_TIMEOUT_SECONDS = 30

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
    private val getAnimeAudioLanguage: GetAnimeAudioLanguage,
    private val setAnimeAudioLanguage: SetAnimeAudioLanguage,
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
    private val json: Json,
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
        val mpvDir = context.filesDir.resolve(PlayerActivity.MPV_DIR)
        val fontsDir = mpvDir.resolve(MpvConfig.MPV_FONTS_DIR)
        MpvConfig.setupFontsConf(context.applicationContext)
        it.setOptionString("config", "yes")
        it.setOptionString("config-dir", mpvDir.toString())
        it.setOptionString("sub-fonts-dir", fontsDir.toString())
        it.setOptionString("osd-fonts-dir", fontsDir.toString())
        it.setOptionString("gpu-shader-cache-dir", cachePath)
        it.setOptionString("icc-cache-dir", cachePath)
        it.setOptionString("keep-open", "yes")
    }

    private val eventChannel = Channel<Event>(capacity = 64)
    val eventFlow = eventChannel.receiveAsFlow()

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

    /** The current anime's audio language; null until it is resolved, or for network streams. */
    @Volatile
    var audioTarget: AudioLanguageTarget? = null
        private set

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
    private val hosterStateWriter = HosterStateWriter(hosterList, _hosterState)
    private val _hosterExpandedList = MutableStateFlow<List<Boolean>>(emptyList())
    val hosterExpandedList = _hosterExpandedList.asStateFlow()
    private val _selectedHosterVideoIndex = MutableStateFlow(Pair(-1, -1))
    val selectedHosterVideoIndex = _selectedHosterVideoIndex.asStateFlow()
    private val _currentVideo = MutableStateFlow<Video?>(null)
    val currentVideo = _currentVideo.asStateFlow()

    val videoDownload = combine(currentEpisode, downloadManager.queueState) { episode, queue ->
        queue.find { it.episode.id == episode?.id }
    }
        .flatMapLatest { download ->
            if (download == null) return@flatMapLatest flowOf(null)
            combine(download.statusFlow, download.progressFlow) { status, progress ->
                VideoDownloadState(download.video?.videoTitle, status, progress)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
    val isSpeedSliderShown = MutableStateFlow(false)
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
                context,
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
            if (!populateTracks()) return@launch

            if (!isLoadingTracks.value) {
                onFinishLoadingTracks()
            }
        }
    }

    private fun populateTracks(): Boolean {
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
            return false
        }
        _subtitleTracks.update { subTracks }
        _audioTracks.update { audioTracks }
        return true
    }

    /**
     * When all subtitle/audio tracks are loaded, select the preferred one based on preferences,
     * or select the first one in the list if trackSelect fails.
     */
    fun onFinishLoadingTracks() {
        if (!populateTracks()) return

        val remembered = rememberedTracks()
        if (remembered.subtitle?.off == true && subtitleTracks.value.isNotEmpty()) {
            mpv.setPropertyBoolean("sid", false)
            mpv.setPropertyBoolean("secondary-sid", false)
            updateSubtitle(-1, -1)
        } else {
            val subtitles = if (playerPreferences.rememberTrackChoices().get()) {
                PartialSubtitles.completeFirst(subtitleTracks.value)
            } else {
                subtitleTracks.value
            }
            val preferredSubtitle = remembered.subtitle?.findIn(subtitles)
                ?: trackSelect.getPreferredTrackIndex(subtitles)
            (preferredSubtitle ?: subtitles.firstOrNull())?.let {
                if (mpv.getPropertyInt("sid") != it.id) {
                    mpv.setPropertyInt("sid", it.id)
                } else {
                    updateSubtitle(it.id, selectedSubtitles.value.second)
                }
                mpv.setPropertyBoolean("secondary-sid", false)
            }
        }

        // The audio set for this anime or its show, if any, comes first through audioTarget
        val rememberedAudio = remembered.audio
            ?.takeIf { audioTarget?.setForAnime != true }
            ?.findIn(audioTracks.value.filter { it.id != -1 })
        val preferredAudio = rememberedAudio ?: trackSelect.getPreferredTrackIndex(
            audioTracks.value,
            subtitle = false,
            audioLanguages = audioTarget?.languages,
        )
        (preferredAudio ?: audioTracks.value.getOrNull(1))?.let {
            if (mpv.getPropertyInt("aid") != it.id) {
                mpv.setPropertyInt("aid", it.id)
            } else {
                updateAudio(it.id)
            }
            followAudioWithSubtitles(it.id)
        }

        isLoadingTracks.update { _ -> true }
        updateIsLoadingEpisode(false)
        setPausedState()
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

    /** Called when the user picks an audio track; remembers its language for this anime. */
    fun selectAudio(id: Int) {
        mpv.setPropertyInt("aid", id)
        followAudioWithSubtitles(id)
        val track = audioTracks.value.firstOrNull { it.id == id }?.takeIf { it.id != -1 } ?: return
        rememberTracks { it.copy(audio = RememberedTrack.of(track)) }
        val target = audioTarget ?: return
        val setting = LanguageTags.normalize(track.language)?.let(target::settingForLanguage)
            ?: target.settingForLabel(track.name)
            ?: return
        saveAudioLanguage(setting)
    }

    /** Switches to the subtitles made for audio track [audioId], see [SubtitlesForAudio]. */
    private fun followAudioWithSubtitles(audioId: Int) {
        val audio = audioTracks.value.firstOrNull { it.id == audioId && it.id != -1 } ?: return
        val currentSid = mpv.getPropertyInt("sid") ?: return
        val subtitle = SubtitlesForAudio.subtitleFor(subtitleTracks.value, currentSid, audio) ?: return
        logcat { "Subtitles follow audio '${audio.name}': '${subtitle.name}'" }
        mpv.setPropertyInt("sid", subtitle.id)
    }

    private fun saveAudioLanguage(setting: String) {
        val anime = currentAnime.value?.takeIf { it.id >= 0 } ?: return
        viewModelScope.launchIO {
            val current = getAnime.await(anime.id) ?: return@launchIO
            if (current.audioLanguage == setting) return@launchIO
            setAnimeAudioLanguage.await(anime.id, setting)
            audioTarget = getAnimeAudioLanguage.await(current.copy(audioLanguage = setting))
        }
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
        rememberTracks { it.copy(subtitle = subtitle?.let(RememberedTrack::of) ?: RememberedTrack.OFF) }
    }

    /** The tracks last picked in the current source, unless remembering them is turned off. */
    private fun rememberedTracks(): RememberedTracks {
        val sourceId = currentSource.value?.id
        if (sourceId == null || !playerPreferences.rememberTrackChoices().get()) return RememberedTracks()
        return RememberedTracksStore.shared(context).get(sourceId)
    }

    private fun rememberTracks(change: (RememberedTracks) -> RememberedTracks) {
        val sourceId = currentSource.value?.id ?: return
        if (!playerPreferences.rememberTrackChoices().get()) return
        // One writer in pick order, and not cancelled when the player closes right after a pick
        trackChoiceWrites.trySend { RememberedTracksStore.shared(context).update(sourceId, change) }
    }

    fun updateSubtitle(sid: Int, secondarySid: Int) {
        _selectedSubtitles.update { Pair(sid, secondarySid) }
    }

    private var lastLocalResumeWriteAt = 0L
    private var lastLocalResumeUri: String? = null
    private var lastLocalResumePosition = Long.MIN_VALUE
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

    fun getLocalVideoResumePosition(uri: String): Long =
        LocalVideoResumePolicy.read(playerPreferences.localVideoResumePositions().get(), Uri.encode(uri))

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

    private fun saveLocalVideoResumePosition(uri: String, positionSeconds: Long) {
        playerPreferences.localVideoResumePositions().set(
            LocalVideoResumePolicy.upsert(playerPreferences.localVideoResumePositions().get(), Uri.encode(uri), positionSeconds).joinToString("\n"),
        )
    }

    private fun persistLocalVideoResumePosition(uri: String, positionSeconds: Long, now: Long = System.currentTimeMillis()) {
        if (uri == lastLocalResumeUri && positionSeconds == lastLocalResumePosition) return
        saveLocalVideoResumePosition(uri, positionSeconds)
        lastLocalResumeUri = uri
        lastLocalResumeWriteAt = now
        lastLocalResumePosition = positionSeconds
    }

    /**
     * Persists the current local video's position immediately for pause/stop/exit events.
     */
    fun persistCurrentLocalVideoResumePosition() {
        val uri = currentVideo.value?.videoUrl ?: return
        if (!uri.startsWith("content://", ignoreCase = true) && !uri.startsWith("file://", ignoreCase = true)) return
        val position = runCatching { mpv.getPropertyDouble("time-pos")?.toFloat() }.getOrNull() ?: _pos.value
        val safePosition = LocalVideoResumePolicy.safePosition(position, duration.value)
        persistLocalVideoResumePosition(uri, safePosition)
    }

    fun updatePlayBackPos(pos: Float) {
        val safePosition = LocalVideoResumePolicy.safePosition(pos, duration.value)
        onSecondReached(safePosition.toInt(), duration.value.toInt())
        val now = System.currentTimeMillis()
        if (now - lastEmittedAt >= 150L || abs(safePosition - lastEmittedPos) > 2f) {
            lastEmittedAt = now
            lastEmittedPos = safePosition.toFloat()
            _pos.value = safePosition.toFloat()
        }
        val uri = currentVideo.value?.videoUrl ?: return
        if (!uri.startsWith("content://", ignoreCase = true) && !uri.startsWith("file://", ignoreCase = true)) return
        val changedByAtLeastFiveSeconds =
            lastLocalResumePosition == Long.MIN_VALUE || abs(safePosition - lastLocalResumePosition) >= 5L
        val isNewUri = uri != lastLocalResumeUri
        val minimumIntervalElapsed = now - lastLocalResumeWriteAt >= 30_000L
        if (isNewUri || (changedByAtLeastFiveSeconds && minimumIntervalElapsed)) {
            persistLocalVideoResumePosition(uri, safePosition, now)
        }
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
        // The user is about to pick a video, so every hoster is worth extracting now.
        if (sheet == Sheets.QualityTracks) loadAllPendingHosters()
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

    fun displaySpeedSlider() {
        isSpeedSliderShown.update { true }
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

    /** Aspect ratio of the surface mpv renders into, which is smaller than the screen in tabletop mode. */
    private fun videoSurfaceAspect(): Double {
        val width = mpv.getPropertyInt("osd-width") ?: 0
        val height = mpv.getPropertyInt("osd-height") ?: 0
        if (width > 0 && height > 0) return width / height.toDouble()
        val dm = context.resources.displayMetrics
        return dm.widthPixels / dm.heightPixels.toDouble()
    }

    // The rotate button only lasts for this player session, so the setting keeps the user's choice.
    private val _orientationOverride = MutableStateFlow<PlayerOrientation?>(null)
    val orientationOverride = _orientationOverride.asStateFlow()

    fun cycleScreenRotations() {
        val current = _orientationOverride.value ?: playerPreferences.defaultPlayerOrientationType().get()
        val next = when (current) {
            PlayerOrientation.Landscape,
            PlayerOrientation.ReverseLandscape,
            PlayerOrientation.SensorLandscape,
            -> PlayerOrientation.SensorPortrait

            else -> PlayerOrientation.SensorLandscape
        }
        _orientationOverride.value = next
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
        pendingHosters.clear()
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

        val queueIndex = downloadQueue.indexOfFirst { it.second == currentEpisode.value?.id }
        val target = if (queueIndex >= 0) downloadQueue.getOrNull(queueIndex + if (previous) -1 else 1) else null
        eventChannel.trySend(
            if (target != null && target.first != currentAnime.value?.id) {
                Event.ChangeDownloadTitle(target.first, target.second)
            } else {
                Event.ChangeEpisode(target?.second ?: getAdjacentEpisodeId(previous), autoPlay)
            },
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
            clearVideoCacheIfSeen(currentEpisode.value!!)
            episodeToDownload?.let {
                downloadManager.addDownloadsToStartOfQueue(listOf(it))
            }
        }
        closeMpvSafely()
    }

    // Waits until the player leaves the episode, its cache is still being read while it plays.
    private fun clearVideoCacheIfSeen(episode: Episode) {
        val sourceId = currentAnime.value?.source ?: return
        if (!episode.seen) return
        // Not viewModelScope, it's already cancelled when called from onCleared.
        ProcessLifecycleOwner.get().lifecycleScope.launchIO {
            VideoCacheProxy.clearFinishedEpisodes(context, sourceId, listOf(episode.url))
        }
    }

    /**
     * Shows the cast device's position and, while it plays this same episode, saves its progress
     * like local playback does. A queue may have moved the device on to another episode.
     */
    fun updateCastProgress(position: Float, castEpisodeId: Long? = null) {
        _pos.update { position }
        if (castEpisodeId != null && castEpisodeId == currentEpisode.value?.id) {
            onSecondReached(position.toInt(), duration.value.toInt())
        }
    }

    fun resumeFromCast() {
        val lastPosition = _pos.value

        logcat { "Reanudando el video local desde: $lastPosition segundos" }

        if (lastPosition > 0) {
            seekTo(lastPosition.toInt()) // Mueve el reproductor local a la última posición
        }
    }

    // ====== OLD ======

    val incognitoMode: Boolean by lazy { runBlocking { getIncognitoState.await(currentAnime.value?.source) } }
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

    private var downloadQueue = emptyList<Pair<Long, Long>>()

    private fun filterEpisodeList(episodes: List<Episode>): List<Episode> {
        if (downloadQueue.isNotEmpty()) {
            val byId = episodes.associateBy { it.id }
            return downloadQueue.mapNotNull { (_, id) -> byId[id] }
        }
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

    fun updateEpisodeNavigation() {
        val queueIndex = downloadQueue.indexOfFirst { it.second == currentEpisode.value?.id }
        val (index, lastIndex) = if (queueIndex >= 0) {
            queueIndex to downloadQueue.lastIndex
        } else {
            getCurrentEpisodeIndex() to currentPlaylist.value.lastIndex
        }
        updateHasPreviousEpisode(index > 0)
        updateHasNextEpisode(index < lastIndex)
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
        downloads: List<Pair<Long, Long>> = emptyList(),
    ): Pair<InitResult, Result<Boolean>> {
        val defaultResult = InitResult(currentHosterList, qualityIndex, null)
        isNetworkStreamSession = false
        if (!needsInit(animeId, initialEpisodeId) && downloadQueue == downloads) {
            return Pair(defaultResult, Result.success(true))
        }
        downloadQueue = downloads
        if (downloadQueue.isNotEmpty()) qualityIndex = Pair(-1, -1)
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
                audioTarget = resolveAudioTarget(anime)

                updateEpisode(episode)

                updateEpisodeNavigation()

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
            logcat(LogPriority.ERROR, e) { "Failed to initialize the player" }
            Pair(defaultResult, Result.failure(e))
        }
    }

    private suspend fun resolveAudioTarget(anime: Anime): AudioLanguageTarget? {
        return try {
            getAnimeAudioLanguage.await(anime)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Could not resolve the audio language of ${anime.title}" }
            null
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
        if (downloadQueue.isNotEmpty()) return episodes.map { it.toDbEpisode() }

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
     * Extracts the hosters' videos and starts playback as soon as possible.
     *
     * Hosters are extracted in priority order, [EXTRACTION_PERMITS] at a time, and playback starts
     * with the first one that has a playable video once all hosters before it have settled. When
     * autoplaying, no more hosters are extracted once that many are loading or have a playable
     * video; the rest stay pending until a fallback needs them or the qualities sheet is opened.
     * [hosterIndex] and [videoIndex] select a specific video (e.g. picked in the episode options
     * dialog), or are `-1` to let the order decide. With [autoPlay] off the list is only loaded,
     * leaving the current playback untouched.
     */
    fun loadHosters(
        source: AnimeSource,
        hosterList: List<Hoster>,
        hosterIndex: Int,
        videoIndex: Int,
        autoPlay: Boolean = true,
    ) {
        // The previous list's indices must not be loaded into this one; the job fills them again.
        pendingHosters.clear()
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
                coroutineScope {
                    List(EXTRACTION_PERMITS) {
                        async {
                            for (hosterIdx in hosterQueue) {
                                if (autoPlay && hasEnoughCandidates()) continue
                                loadPendingHoster(source, hosterList, hosterIdx)
                                // Before taking the next hoster, so it sees whether playback started.
                                if (autoPlay) startPlaybackIfReady(source, requestedVideo)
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
                hosterStateWriter.replace(hosterList, hosterList.map { HosterState.Idle(it.hosterName) })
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

    private val videoSelectionMutex = Mutex()

    // Hosters not extracted yet, waiting for their turn or left for later; see [loadHosters].
    private val pendingHosters = PendingHosters()

    // Loading hosters count too: they are likely to end up playable.
    private fun hasEnoughCandidates(): Boolean {
        val candidates = _hosterState.value.count { state ->
            state is HosterState.Loading ||
                (
                    state is HosterState.Ready &&
                        state.videoState.any { it == Video.State.QUEUE || it == Video.State.READY }
                    )
        }
        return candidates >= EXTRACTION_PERMITS
    }

    /**
     * Extracts the first pending hoster in priority order.
     *
     * @return false if there was no pending hoster left.
     */
    private suspend fun loadNextPendingHoster(source: AnimeSource): Boolean {
        val hosters = hosterList.value
        val hosterIdx = pendingHosters.firstFor(hosters) ?: return false
        loadPendingHoster(source, hosters, hosterIdx)
        return true
    }

    // [hosters] is the list [source] belongs to, captured when the extraction was launched: the
    // claim is refused if the episode changed since, instead of reading the new list.
    private suspend fun loadPendingHoster(source: AnimeSource, hosters: List<Hoster>, hosterIdx: Int) {
        // Claiming makes this the only extraction of the hoster.
        if (!pendingHosters.claim(hosters, hosterIdx)) return
        val hoster = hosters.getOrNull(hosterIdx) ?: return
        if (!hosterStateWriter.updateAt(hosters, hosterIdx, HosterState.Loading(hoster.hosterName))) return
        val hosterState = EpisodeLoader.loadHosterVideos(context, source, hoster)
        if (!hosterStateWriter.updateAt(hosters, hosterIdx, hosterState)) return
        restoreSelection(hosterIdx)
    }

    // A list reloaded under a playing video loses its indices; the video is marked again once
    // its hoster is loaded, so the sheet keeps showing what is playing.
    private var selectionToRestore: LastPlayedVideo? = null

    private fun restoreSelection(hosterIdx: Int) {
        val target = selectionToRestore ?: return
        val hoster = _hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready ?: return
        if (hoster.name != target.hosterName) return
        val videoIdx = hoster.videoList.indexOfFirst { it.videoTitle == target.videoTitle }
        if (videoIdx == -1) return
        selectionToRestore = null
        _selectedHosterVideoIndex.compareAndSet(Pair(-1, -1), Pair(hosterIdx, videoIdx))
    }

    private fun selectedVideo(): LastPlayedVideo? {
        val (hosterIdx, videoIdx) = _selectedHosterVideoIndex.value
        val hoster = _hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready ?: return null
        val video = hoster.videoList.getOrNull(videoIdx) ?: return null
        return LastPlayedVideo(hoster.name, video.videoTitle)
    }

    private fun loadAllPendingHosters() {
        val source = currentSource.value ?: return
        val hosters = hosterList.value
        pendingHosters.indicesFor(hosters).forEach { hosterIdx ->
            viewModelScope.launchIO { loadPendingHoster(source, hosters, hosterIdx) }
        }
    }

    // Hosters whose videos came from the cache. Their links may have expired, so on a playback
    // error they get one fresh extraction before moving on to the next hoster.
    private val cachedHosterIndices = ConcurrentHashMap.newKeySet<Int>()

    // The video is matched by title once its hoster is loaded, since indices change between loads.
    // A hoster disabled since then is left to the usual order.
    private fun lastPlayedVideo(source: AnimeSource, hosterList: List<Hoster>): Pair<Int, Int>? {
        // Incognito mode neither saves nor uses the remembered videos.
        if (incognitoMode || !playerPreferences.rememberLastVideo().get()) return null
        val episodeUrl = currentEpisode.value?.url ?: return null
        val lastPlayed = LastPlayedVideoStore.shared(context).get(source.id, episodeUrl) ?: return null
        val hosterIdx = hosterList.indexOfFirst { it.hosterName == lastPlayed.hosterName && !it.lazy }
        if (hosterIdx == -1) return null
        rememberedVideoTitle = lastPlayed.videoTitle
        return hosterIdx to REMEMBERED_VIDEO
    }

    private var rememberedVideoTitle: String? = null

    private fun resolveRememberedVideo(requested: Pair<Int, Int>): Pair<Int, Int> {
        if (requested.second != REMEMBERED_VIDEO) return requested
        val hoster = _hosterState.value.getOrNull(requested.first) as? HosterState.Ready ?: return requested
        return requested.first to hoster.videoList.indexOfFirst { it.videoTitle == rememberedVideoTitle }
    }

    private suspend fun startPlaybackIfReady(source: AnimeSource, requestedVideo: Pair<Int, Int>?) {
        videoSelectionMutex.withLock {
            if (_selectedHosterVideoIndex.value.first != -1) return
            if (requestedVideo != null && isHosterUnsettled(requestedVideo.first)) return

            val next = requestedVideo?.let(::resolveRememberedVideo)?.takeIf { isPlayable(it) }
                ?: HosterLoader.selectNextInOrder(_hosterState.value)
                ?: return
            playInOrder(source, next)
        }
    }

    // The video picked by the user is waited for; only once its hoster fails does the order decide.
    // An idle hoster counts as unsettled since loadHosters always queues the requested one.
    private fun isHosterUnsettled(hosterIdx: Int): Boolean {
        val state = _hosterState.value.getOrNull(hosterIdx)
        return state is HosterState.Loading || state is HosterState.Idle
    }

    private fun isPlayable(index: Pair<Int, Int>): Boolean {
        val hoster = _hosterState.value.getOrNull(index.first) as? HosterState.Ready ?: return false
        return hoster.videoState.getOrNull(index.second) == Video.State.QUEUE
    }

    /**
     * Plays the video at [start], falling back to the next one in hoster order every time a video
     * can't be resolved, and extracting pending hosters when nothing else is left. Stops early
     * when the next candidate depends on a hoster still loading; that hoster resumes the search
     * once it finishes.
     */
    private suspend fun returnToVideoBeforeManualPick(source: AnimeSource): Boolean {
        val (hosterIdx, videoIdx) = videoBeforeManualPick ?: return false
        videoBeforeManualPick = null
        val state = _hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready ?: return false
        if (state.videoState.getOrNull(videoIdx) != Video.State.READY) return false
        return loadVideo(source, hosterIdx, videoIdx)
    }

    private suspend fun playInOrder(source: AnimeSource, start: Pair<Int, Int>) {
        var next: Pair<Int, Int>? = start
        while (next != null) {
            if (next.first == -1) {
                if (!loadNextPendingHoster(source)) return onNoAvailableVideos()
            } else if (loadVideo(source, next.first, next.second)) {
                return
            }
            next = HosterLoader.selectNextInOrder(_hosterState.value)
        }
    }

    private fun onNoAvailableVideos() {
        updateIsLoadingEpisode(false)
        eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_available_videos)))
    }

    /**
     * Resolves and plays a video, marking it in the hoster state.
     *
     * @return false if the video couldn't be resolved, in which case it's marked as failed and
     * the previous selection is restored.
     */
    // Where the next video starts when it replaces the same episode's video mid playback
    private var startPositionOverride: Long? = null

    private suspend fun loadVideo(source: AnimeSource?, hosterIndex: Int, videoIndex: Int): Boolean {
        val hosterState = _hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready ?: return false
        val video = hosterState.videoList.getOrNull(videoIndex) ?: return false
        val isResolved = hosterState.videoState[videoIndex] == Video.State.READY
        updateIsLoadingEpisode(true)

        val oldSelectedIndex = _selectedHosterVideoIndex.value
        _selectedHosterVideoIndex.update { _ -> Pair(hosterIndex, videoIndex) }
        updateVideoState(hosterIndex, videoIndex, video, Video.State.LOAD_VIDEO)

        // Pause until everything has loaded
        updatePausedState()
        pause()

        val resolvedVideo = if (isResolved) video else HosterLoader.getResolvedVideo(source, video)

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

        updateVideoState(hosterIndex, videoIndex, resolvedVideo, Video.State.READY)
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

        thumbnailJob?.cancel()
        thumbnailJob = viewModelScope.launchIO {
            // Seek previews often come from the video's host, which may rate limit the video itself
            // if both are asked for while it opens.
            isLoadingEpisode.first { !it }
            if (currentVideo.value === resolvedVideo) loadThumbnails(resolvedVideo, source)
        }

        eventChannel.trySend(Event.SetVideo(resolvedVideo, startPositionOverride))
        startPositionOverride = null
        return true
    }

    fun updateVideo(video: Video) {
        _currentVideo.update { _ -> video }
    }

    /** Key under which the video cache stores [video], stable when its URL changes. */
    fun videoCacheKey(video: Video): String? {
        val source = currentSource.value as? AnimeHttpSource ?: return null
        val episodeUrl = currentEpisode.value?.url ?: return null
        val hoster = _hosterState.value.getOrNull(_selectedHosterVideoIndex.value.first) ?: return null
        return VideoCacheProxy.cacheKey(source.id, episodeUrl, hoster.name, video.videoTitle)
    }

    /**
     * When the video cache gets full while [playingKey] plays, it frees the episode's other servers
     * first and then the other episodes of the playlist, keeping the next one that may be preloaded.
     */
    fun preferEvictingOtherVideos(playingKey: String) {
        val source = currentSource.value as? AnimeHttpSource ?: return
        val episodeUrl = currentEpisode.value?.url ?: return
        val nextEpisodeId = getAdjacentEpisodeId(previous = false)
        val otherEpisodeUrls = currentPlaylist.value
            .filter { it.url != episodeUrl && it.id != nextEpisodeId }
            .map { it.url }
        VideoCacheProxy.preferEvictingOtherVideos(context, source.id, episodeUrl, playingKey, otherEpisodeUrls)
    }

    /** Called once mpv opened the current video, which is then remembered for the episode. */
    fun onFileLoaded() {
        videoBeforeManualPick = null
        if (incognitoMode || !playerPreferences.rememberLastVideo().get()) return
        val source = currentSource.value as? AnimeHttpSource ?: return
        val episodeUrl = currentEpisode.value?.url ?: return
        val video = selectedVideo() ?: return
        LastPlayedVideoStore.shared(context).put(source.id, episodeUrl, video)
    }

    // Reads the latest state inside the update: hosters finish loading concurrently, so a snapshot
    // taken earlier would overwrite their results.
    private fun updateVideoState(hosterIndex: Int, videoIndex: Int, video: Video, state: Video.State) {
        _hosterState.update { states ->
            val hoster = states.getOrNull(hosterIndex) as? HosterState.Ready ?: return@update states
            states.toMutableList().apply {
                this[hosterIndex] = hoster.getChangedAt(videoIndex, video, state)
            }
        }
    }

    private var thumbnailJob: Job? = null

    // The video that was playing when the user picked another one, to go back to if the pick fails
    @Volatile
    private var videoBeforeManualPick: Pair<Int, Int>? = null

    /**
     * Identifies the video currently handed to mpv. A broken HLS playlist makes mpv retry every
     * segment as a separate file, so a single failure arrives as a burst of errors that may still
     * be delivered after the next video was loaded.
     */
    @Volatile
    var playbackId = 0
        private set
    private var failedPlaybackId = -1

    /**
     * Called by the activity right before it hands a video to mpv, so errors reported for the
     * previous file can be told apart from the new one.
     *
     * @return the [playbackId] of the new video.
     */
    fun onVideoHandedToPlayer(): Int = synchronized(stallDetector) {
        stallWatchdogJob?.cancel()
        // Before mpv gets the file, so its first playback restart is never missed
        stallDetector.start()
        earlyEndDetector.start()
        ++playbackId
    }

    // Guarded by stallDetector: videos are handed to mpv from the main and IO threads.
    private var stallWatchdogJob: Job? = null
    private val stallDetector = PlaybackStallDetector(STALL_TIMEOUT_SECONDS)
    private val earlyEndDetector = PlaybackEarlyEndDetector()

    /**
     * Watches the video handed to mpv as [playbackId]. A dead stream doesn't always end with an
     * error: mpv can keep waiting for data while the player sits at the start. A video that shows
     * no playback progress for [STALL_TIMEOUT_SECONDS] is stopped and handled like a playback
     * error.
     */
    fun startStallWatchdog(playbackId: Int) {
        if (!playerPreferences.switchOnFailure().get()) return
        synchronized(stallDetector) {
            // A newer video was handed to mpv in the meantime
            if (playbackId != this.playbackId) return
            stallWatchdogJob?.cancel()
            stallWatchdogJob = viewModelScope.launch {
                while (stallDetector.isActive) {
                    delay(1.seconds)
                    // The player pauses itself while a video loads; only a pause after that is the user's
                    val pausedByUser = (paused.value && !isLoadingEpisode.value) || isCasting.value
                    if (stallDetector.tick(pausedByUser)) {
                        eventChannel.trySend(Event.StopPlayback(playbackId))
                        onPlaybackError(
                            playbackId,
                            context.stringResource(TLMR.strings.player_video_stalled, STALL_TIMEOUT_SECONDS),
                        )
                    }
                }
            }
        }
    }

    private fun stopStallWatchdog() {
        synchronized(stallDetector) {
            stallWatchdogJob?.cancel()
            stallDetector.stop()
        }
    }

    /** The player went to the background (not picture-in-picture), where mpv is paused. */
    fun suspendStallWatchdog() {
        stallDetector.suspend()
    }

    fun resumeStallWatchdog() {
        stallDetector.resume()
    }

    /** mpv is still opening the current video and received part of it, such as an HLS playlist. */
    fun onLoadingProgress() {
        stallDetector.onLoadingProgress()
    }

    /** mpv is ready to play the video handed to it as [playbackId] from [position], after loading it or a seek. */
    fun onPlaybackRestart(playbackId: Int, position: Float, duration: Float) {
        if (playbackId != this.playbackId) return
        stallDetector.onPlaybackRestart(position)
        earlyEndDetector.onPlaybackRestart(position, duration)
    }

    /** The video just handed to mpv starts playing from [seconds]. */
    fun onVideoStartSet(seconds: Float) {
        earlyEndDetector.onStartPosition(seconds)
    }

    /**
     * mpv reached the end of the video handed to it as [playbackId]. An end that came long before
     * the video's duration is a broken stream: it's handled as a playback error instead of
     * finishing the episode.
     *
     * @return whether the end was handled as an error.
     */
    fun onEndOfFile(playbackId: Int): Boolean {
        if (playbackId != this.playbackId || !playerPreferences.treatEarlyEndAsError().get()) return false
        if (!earlyEndDetector.endedEarly(duration.value)) return false
        // mpv pauses at the end of a file (keep-open), and the next video it loads would stay paused.
        if (playerPreferences.switchOnFailure().get()) unpause()
        onPlaybackError(playbackId, context.stringResource(TLMR.strings.player_video_ended_early))
        return true
    }

    /**
     * Called when mpv fails to open or play a video. Only the first error of the current video is
     * handled: it's marked as failed, its cached links are dropped and, if enabled, playback
     * continues with the next video in order.
     */
    fun onPlaybackError(playbackId: Int, message: String) {
        if (playbackId != this.playbackId || playbackId == failedPlaybackId) return
        failedPlaybackId = playbackId
        stopStallWatchdog()
        eventChannel.trySend(Event.ShowToast(message))

        val (hosterIdx, videoIdx) = _selectedHosterVideoIndex.value
        val source = currentSource.value ?: return
        val failedVideo = (_hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready)
            ?.videoList?.getOrNull(videoIdx)

        // Nothing is selected when the list was reloaded under a video that was already playing.
        if (failedVideo != null) {
            updateVideoState(hosterIdx, videoIdx, failedVideo, Video.State.ERROR)
            hosterList.value.getOrNull(hosterIdx)?.let { EpisodeLoader.invalidateCache(context, it, source) }
        }
        if (failedVideo != null && HosterLoader.failsWholeHoster(message)) {
            (_hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready)?.let { state ->
                _hosterState.updateAt(hosterIdx, HosterLoader.withUntriedFailed(state))
            }
        }

        if (!playerPreferences.switchOnFailure().get()) {
            updateIsLoadingEpisode(false)
            setIsStopped(true)
            return
        }

        viewModelScope.launchIO {
            videoSelectionMutex.withLock {
                _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
                val freshLinksMayHelp = !HosterLoader.isRateLimited(message)
                if (failedVideo != null && cachedHosterIndices.remove(hosterIdx) && freshLinksMayHelp) {
                    if (retryWithFreshLinks(source, hosterIdx, failedVideo)) return@launchIO
                }
                if (returnToVideoBeforeManualPick(source)) return@launchIO
                val next = HosterLoader.selectNextInOrder(_hosterState.value) ?: return@launchIO
                if (next.first != -1) {
                    val nextName = _hosterState.value[next.first].name
                    eventChannel.trySend(
                        Event.ShowToast(context.stringResource(AYMR.strings.player_hoster_switching, nextName)),
                    )
                }
                playInOrder(source, next)
            }
        }
    }

    private suspend fun retryWithFreshLinks(source: AnimeSource, hosterIdx: Int, failedVideo: Video): Boolean {
        val cachedHoster = hosterList.value.getOrNull(hosterIdx) ?: return false
        val hoster = if (cachedHoster.videoList != null) {
            refetchedHoster(source, cachedHoster) ?: return false
        } else {
            cachedHoster
        }
        _hosterList.update { list -> list.toMutableList().also { it[hosterIdx] = hoster } }
        val refreshed = EpisodeLoader.loadHosterVideos(context, source, hoster, force = true, useCache = false)
        _hosterState.updateAt(hosterIdx, refreshed)

        val videoIdx = (refreshed as? HosterState.Ready)
            ?.videoList?.indexOfFirst { it.videoTitle == failedVideo.videoTitle }
            ?: -1
        return videoIdx != -1 && loadVideo(source, hosterIdx, videoIdx)
    }

    // Videos sent with the hosters only get new links by fetching the episode's hosters again.
    private suspend fun refetchedHoster(source: AnimeSource, hoster: Hoster): Hoster? {
        val episode = currentEpisode.value?.toDomainEpisode() ?: return null
        val anime = currentAnime.value ?: return null
        return EpisodeLoader.getHosters(context, episode, anime, source, useCache = false)
            .firstOrNull { it.hosterName == hoster.hosterName }
    }

    /**
     * Fetches the hosters of the current episode again, bypassing the cache.
     */
    fun reloadHostersWithoutCache() {
        reloadHosters(useCache = false)
    }

    /**
     * Saves the hoster order and the disabled hosters picked in the qualities sheet and applies
     * them to the current episode. Hosters of other episodes and sources keep their saved order.
     *
     * @param hosterNames every hoster name of the episode, highest priority first.
     */
    fun updateHosterPriority(choice: PriorityChoice) {
        saveMergedPriority(
            playerPreferences.hosterPriority(),
            playerPreferences.disabledHosters(),
            choice.hosters,
            choice.disabledHosters,
        )
        if (choice.options.isNotEmpty()) {
            saveMergedPriority(
                playerPreferences.videoOptionPriority(),
                playerPreferences.disabledVideoOptions(),
                choice.options,
                choice.disabledOptions,
            )
        }
        reloadHosters(useCache = true)
    }

    // Names of other episodes and sources keep their saved place
    private fun saveMergedPriority(
        priority: Preference<String>,
        disabled: Preference<String>,
        episodeNames: List<String>,
        episodeDisabled: Set<String>,
    ) {
        val savedOrder = HosterPriority.parseNames(priority.get())
        val savedDisabled = HosterPriority.parseNames(disabled.get())
        priority.set(HosterPriority.mergeOrder(savedOrder, episodeNames).joinToString(", "))
        disabled.set(HosterPriority.mergeDisabled(savedDisabled, episodeNames, episodeDisabled).joinToString(", "))
    }

    // A video that is playing fine keeps playing; otherwise the first working video of the new
    // list is started.
    private fun reloadHosters(useCache: Boolean) {
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        val anime = currentAnime.value ?: return
        val source = currentSource.value ?: return
        val keepPlayback = currentVideo.value != null && !isLoadingEpisode.value
        selectionToRestore = if (keepPlayback) selectedVideo() else null

        if (!useCache) EpisodeLoader.invalidateCache(context, episode, source)
        cancelHosterVideoLinksJob()
        updateIsLoadingHosters(true)

        viewModelScope.launchIO {
            val hosters = try {
                EpisodeLoader.getHosters(context, episode, anime, source, useCache = useCache)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e) { "Error reloading hosters" }
                emptyList()
            }
            updateIsLoadingHosters(false)

            if (hosters.isEmpty()) {
                eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_hosters)))
                return@launchIO
            }

            currentHosterList = hosters
            // Indices of the old list don't apply to the new one.
            _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
            loadHosters(source, hosters, hosterIndex = -1, videoIndex = -1, autoPlay = !keepPlayback)
        }
    }

    fun onVideoClicked(hosterIndex: Int, videoIndex: Int) {
        val hosterState = _hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready ?: return
        if (videoIndex !in hosterState.videoList.indices) return

        val playing = _selectedHosterVideoIndex.value
        videoBeforeManualPick = playing.takeIf {
            it.first != -1 && it != hosterIndex to videoIndex && !isLoadingEpisode.value
        }

        // Failed videos stay clickable so they can be retried.
        viewModelScope.launchIO {
            val success = loadVideo(currentSource.value, hosterIndex, videoIndex)
            if (success) {
                if (sheetShown.value == Sheets.QualityTracks) {
                    dismissSheet()
                }
            } else {
                updateIsLoadingEpisode(false)
            }
        }
    }

    /**
     * Queues the current episode for download using the chosen video instead of letting the
     * downloader pick one.
     */
    fun onVideoDownloadClicked(hosterIndex: Int, videoIndex: Int) {
        val anime = currentAnime.value ?: return
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        val video = (_hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready)
            ?.videoList?.getOrNull(videoIndex)
            ?: return

        // The downloader keeps a single download per episode and ignores the episode while it's
        // queued, so a failed download has to leave the queue before another video can be tried.
        val queuedDownload = downloadManager.getQueuedDownloadOrNull(episode.id)
        when {
            queuedDownload?.status == AnimeDownload.State.ERROR -> {
                downloadManager.cancelQueuedDownloads(listOf(queuedDownload))
            }

            queuedDownload != null -> {
                eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.player_download_in_progress)))
                return
            }

            downloadManager.isEpisodeDownloaded(
                episode.name,
                episode.scanlator,
                episode.url,
                anime.title,
                anime.source,
            ) -> {
                eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.player_download_already_done)))
                return
            }
        }

        viewModelScope.launchIO {
            val resolvedVideo = HosterLoader.getResolvedVideo(currentSource.value, video)
            if (resolvedVideo == null || resolvedVideo.videoUrl.isEmpty()) {
                eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_available_videos)))
                return@launchIO
            }
            downloadManager.downloadEpisodes(anime, listOf(episode), video = resolvedVideo)
            switchToDownloadWhenDone(episode.id)
        }
    }

    private var finishedDownloadJob: Job? = null

    /**
     * Once the download of the current episode finishes, the hoster list is reloaded so the sheet
     * shows the downloaded file, and playback moves to it if [PlayerPreferences.playFinishedDownload].
     */
    private fun switchToDownloadWhenDone(episodeId: Long) {
        finishedDownloadJob?.cancel()
        finishedDownloadJob = viewModelScope.launchIO {
            val download = downloadManager.queueState
                .mapNotNull { queue -> queue.find { it.episode.id == episodeId } }
                .first()
            val finalState = download.statusFlow.first {
                it == AnimeDownload.State.DOWNLOADED || it == AnimeDownload.State.ERROR ||
                    it == AnimeDownload.State.NOT_DOWNLOADED
            }
            if (finalState != AnimeDownload.State.DOWNLOADED || currentEpisode.value?.id != episodeId) return@launchIO

            if (playerPreferences.playFinishedDownload().get() && currentVideo.value != null) {
                playDownloadedVideo()
            } else {
                reloadHosters(useCache = true)
            }
        }
    }

    private suspend fun playDownloadedVideo() {
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        val anime = currentAnime.value ?: return
        val source = currentSource.value ?: return
        val hosters = EpisodeLoader.getHosters(context, episode, anime, source)
        if (hosters.isEmpty()) return

        cancelHosterVideoLinksJob()
        startPositionOverride = (pos.value * 1000).toLong()
        currentHosterList = hosters
        _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
        loadHosters(source, hosters, hosterIndex = -1, videoIndex = -1)
    }

    fun cancelEpisodeDownload() {
        val episodeId = currentEpisode.value?.id ?: return
        val download = downloadManager.getQueuedDownloadOrNull(episodeId) ?: return
        downloadManager.cancelQueuedDownloads(listOf(download))
    }

    fun onHosterClicked(index: Int) {
        val state = hosterState.value[index]
        when {
            state.canReload -> {
                // Captured together: the episode can change before the extraction starts.
                val source = currentSource.value ?: return
                val hosters = hosterList.value
                val hoster = hosters.getOrNull(index) ?: return
                pendingHosters.remove(index)
                if (!hosterStateWriter.updateAt(hosters, index, HosterState.Loading(hoster.hosterName))) return

                viewModelScope.launchIO {
                    if (!hosterStateWriter.isCurrent(hosters)) return@launchIO
                    val hosterState = EpisodeLoader.loadHosterVideos(
                        context = context,
                        source = source,
                        hoster = hoster,
                        force = true,
                    )
                    hosterStateWriter.updateAt(hosters, index, hosterState)
                }
            }

            state is HosterState.Ready -> {
                _hosterExpandedList.updateAt(index, !_hosterExpandedList.value[index])
            }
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

    private suspend fun episodeHosters(episode: Episode, anime: Anime, source: AnimeSource): List<Hoster> {
        val item = episode.toDomainEpisode()!!
        return if (downloadQueue.isNotEmpty()) {
            withIOContext { EpisodeLoader.getHostersOnDownloaded(context, item, anime, source) }
        } else {
            EpisodeLoader.getHosters(context, item, anime, source)
        }
    }

    suspend fun loadEpisode(episodeId: Long?): EpisodeLoadResult? {
        videoBeforeManualPick = null
        // Segments listed for the episode being left aren't needed anymore.
        VideoCacheProxy.stopPrefetching()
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
                if (e is CancellationException) throw e
                // Keeping the previous list would play the last episode's hosters under this one.
                currentHosterList = null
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
        if (seconds.toDouble() / totalSeconds > PRELOAD_NEXT_EPISODE_PROGRESS) {
            preloadNextEpisode()
        }
    }

    private var preloadedEpisodeId = -1L

    private fun preloadNextEpisode() {
        if (!playerPreferences.preloadNextEpisode().get()) return
        val nextId = getAdjacentEpisodeId(previous = false).takeIf { it != -1L } ?: return
        if (nextId == preloadedEpisodeId) return
        preloadedEpisodeId = nextId

        val nextEpisode = currentPlaylist.value.firstOrNull { it.id == nextId }?.toDomainEpisode() ?: return
        val anime = currentAnime.value ?: return
        val source = currentSource.value ?: return
        viewModelScope.launchIO {
            try {
                NextEpisodePreloader.preload(context, nextEpisode, anime, source)
            } catch (e: Exception) {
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
            EpisodeLoader.isDownload(context, currentEpisode.toDomainEpisode()!!, anime) &&
                EpisodeLoader.isDownload(context, nextEpisode.toDomainEpisode()!!, anime)

        viewModelScope.launchIO {
            if (!episodesAreDownloaded) {
                return@launchIO
            }
            val episodesToDownload = getNextEpisodes.await(anime.id, nextEpisode.id!!)
                .take(downloadAheadAmount)
            downloadManager.downloadEpisodesByPriority(anime, episodesToDownload, autoStart = true, automatic = false)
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
    private suspend fun saveEpisodeProgress(episode: Episode) {
        if (isNetworkStreamSession) return
        if (!incognitoMode || hasTrackers) {
            episodeProgressSaver.save(episode)
        }
    }

    private val episodeCompletion = EpisodeCompletionTracker()
    private val episodeProgressSaver = EpisodeProgressSaver { updateEpisode.await(it) }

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
                is Anilist -> AniSkipApi(json).getMalIdFromAL(track.remoteId)
                else -> null
            }
            malId?.let {
                AniSkipApi().getResult(it.toInt(), episodeNumber, duration.toLong())
            }
        }
    }

    /** Whether openings or endings are handled at all; AniSkip is only queried when they are. */
    val introSkipEnabled: Boolean
        get() = playerPreferences.openingSkipMode().get() != ChapterSkipMode.Off ||
            playerPreferences.endingSkipMode().get() != ChapterSkipMode.Off

    private val chapterSkipPlanner = ChapterSkipPlanner()

    private fun plannerChapters() = chapters.value.map {
        ChapterSkipPlanner.Chapter(start = it.start, type = it.chapterType, name = it.name)
    }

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

            is ChapterSkipPlanner.Action.PlayNext -> playNextEpisodeAfterEnding()
        }
    }

    /**
     * The rest of the episode is the ending: handle it as reaching the end of the video (marks the
     * episode seen with the usual progress threshold) and start the next one, as autoplay does.
     */
    private fun playNextEpisodeAfterEnding() {
        // Don't leave "Skip Ending" up while the next episode loads
        _skipIntroText.update { _ -> null }
        val totalSeconds = duration.value.toInt()
        if (totalSeconds > 0) onSecondReached(totalSeconds, totalSeconds)
        changeEpisode(previous = false, autoPlay = true)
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
        data class ChangeDownloadTitle(val animeId: Long, val episodeId: Long) : Event()
        data class SetVideo(val video: Video, val position: Long? = null) : Event()

        /** Stops the video handed to mpv as [playbackId], unless another one replaced it already. */
        data class StopPlayback(val playbackId: Int) : Event()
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
