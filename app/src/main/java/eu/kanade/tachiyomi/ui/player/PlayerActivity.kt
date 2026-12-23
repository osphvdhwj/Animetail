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
 * Code is a mix between PlayerActivity from mpvKt and the former
 * PlayerActivity from Aniyomi.
 */
package eu.kanade.tachiyomi.ui.player

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Configuration
import android.graphics.Rect
import android.media.AudioManager
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.media.AudioAttributesCompat
import androidx.media.AudioFocusRequestCompat
import androidx.media.AudioManagerCompat
import androidx.window.layout.WindowMetricsCalculator
import aniyomi.core.common.torrent.TorrentFileIndex
import aniyomi.core.common.torrent.TorrentPreferences
import aniyomi.core.common.torrent.TorrentServerApi
import aniyomi.core.common.torrent.TorrentServerUtils
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.Inject
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SerializableHoster.Companion.serialize
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.notification.NotificationReceiver
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.data.player.service.SourceServerLeases
import eu.kanade.tachiyomi.data.torrent.service.TorrentServerService
import eu.kanade.tachiyomi.databinding.PlayerLayoutBinding
import eu.kanade.tachiyomi.network.NetworkPreferences
import eu.kanade.tachiyomi.source.anime.isNsfw
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.controls.PlayerControls
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import eu.kanade.tachiyomi.ui.player.settings.AdvancedPlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils.Companion.getStringRes
import eu.kanade.tachiyomi.ui.player.utils.DownloadSegmentStamps
import eu.kanade.tachiyomi.ui.player.utils.LanguageTags
import eu.kanade.tachiyomi.ui.player.utils.VerticalVideoMemory
import eu.kanade.tachiyomi.ui.player.utils.isNearSquare
import eu.kanade.tachiyomi.ui.player.utils.isVerticalVideo
import eu.kanade.tachiyomi.ui.player.utils.shouldStartInPortrait
import eu.kanade.tachiyomi.ui.player.utils.toRequestedOrientation
import eu.kanade.tachiyomi.util.system.powerManager
import eu.kanade.tachiyomi.util.system.toShareIntent
import eu.kanade.tachiyomi.util.system.toast
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import mihon.core.metro.metroGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.core.common.util.lang.launchUI
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import tachiyomi.domain.storage.service.StorageManager
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.time.Duration.Companion.seconds

class PlayerActivity : BaseActivity() {
    private val graph: AppGraph by lazy { metroGraph() }
    private val viewModel by viewModels<PlayerViewModel> { graph.viewModelFactory }
    private val binding by lazy { PlayerLayoutBinding.inflate(layoutInflater) }
    private val playerObserver by lazy { PlayerObserver(this, viewModel) }
    val player by lazy { binding.player }

    private val windowLayoutObserver by lazy { PlayerWindowLayoutObserver(this, binding.root, binding.player) }

    /** Set once the user picks a rotation in the player; it then applies even on near-square screens. */
    private var orientationChosenInPlayer = false

    /** False while the orientation is only a guess from earlier videos, until the real size arrives. */
    private var orientationFollowsVideoSize = false

    private val mpv by lazy { viewModel.mpv }
    private var stopCommand: Job? = null
    val windowInsetsController by lazy { WindowCompat.getInsetsController(window, window.decorView) }
    val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    private var mediaSession: MediaSession? = null
    private val gesturePreferences: GesturePreferences by lazy { viewModel.gesturePreferences }
    private val playerPreferences: PlayerPreferences by lazy { viewModel.playerPreferences }

    @Inject private lateinit var audioPreferences: AudioPreferences

    @Inject private lateinit var advancedPlayerPreferences: AdvancedPlayerPreferences

    @Inject private lateinit var downloadSegmentStamps: DownloadSegmentStamps

    @Inject private lateinit var networkPreferences: NetworkPreferences

    @Inject private lateinit var subtitlePreferences: SubtitlePreferences

    @Inject private lateinit var preferenceStore: PreferenceStore
    val castManager: CastManager by lazy { CastManager(this, preferenceStore) }

    @Inject private lateinit var storageManager: StorageManager

    @Inject private lateinit var torrentServerApi: TorrentServerApi

    @Inject private lateinit var torrentServerUtils: TorrentServerUtils

    @Inject private lateinit var torrentPreferences: TorrentPreferences

    private var audioFocusRequest: AudioFocusRequestCompat? = null
    private var restoreAudioFocus: () -> Unit = {}

    private var pipRect: Rect? = null
    val isPipSupportedAndEnabled by lazy {
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            playerPreferences.enablePip().get()
    }

    private var pipReceiver: BroadcastReceiver? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        var initialized = false
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                viewModel.pause()
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    companion object {
        fun newIntent(
            context: Context,
            animeId: Long?,
            episodeId: Long?,
            hostList: List<Hoster>? = null,
            hostIndex: Int? = null,
            vidIndex: Int? = null,
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra("animeId", animeId)
                putExtra("episodeId", episodeId)
                hostIndex?.let { putExtra("hostIndex", it) }
                vidIndex?.let { putExtra("vidIndex", it) }
                hostList?.let { putExtra("hostList", it.serialize()) }
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }

        fun newStreamIntent(
            context: Context,
            request: NetworkStreamRequest,
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra(NetworkStreamRequest.EXTRA_KEY, Json.encodeToString(request))
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }

        internal fun newDownloadQueueIntent(context: Context, queue: List<Pair<Long, Long>>): Intent {
            val (animeId, episodeId) = queue.first()
            return newIntent(context, animeId, episodeId)
                .putExtra(DOWNLOAD_QUEUE, queue.flatMap { (title, item) -> listOf(title, item) }.toLongArray())
        }

        private const val DOWNLOAD_QUEUE = "download_queue"
        internal const val MPV_DIR = "mpv"
        private const val MPV_FONTS_DIR = "fonts"
    }

    @SuppressLint("MissingSuperCall")
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        val networkStreamPayload = intent.getStringExtra(NetworkStreamRequest.EXTRA_KEY)
        if (networkStreamPayload != null) {
            val request = runCatching {
                Json.decodeFromString<NetworkStreamRequest>(networkStreamPayload)
            }.getOrElse { error ->
                logcat(LogPriority.ERROR, error) { "Failed to parse network stream payload" }
                toast(MR.strings.internal_error)
                null
            }

            intent.removeExtra(NetworkStreamRequest.EXTRA_KEY)
            setIntent(intent)

            if (request != null) {
                handleNetworkStreamIntent(request)
            }
            return
        }

        val animeId = intent.extras?.getLong("animeId") ?: -1
        val episodeId = intent.extras?.getLong("episodeId") ?: -1
        val hostList = intent.extras?.getString("hostList") ?: ""
        val hostIndex = intent.extras?.getInt("hostIndex") ?: -1
        val vidIndex = intent.extras?.getInt("vidIndex") ?: -1
        if (animeId == -1L || episodeId == -1L) {
            finish()
            return
        }
        NotificationReceiver.dismissNotification(
            this,
            animeId.hashCode(),
            Notifications.ID_NEW_EPISODES,
        )

        viewModel.saveCurrentEpisodeWatchingProgress()

        lifecycleScope.launchNonCancellable {
            viewModel.updateIsLoadingEpisode(true)
            viewModel.updateIsLoadingHosters(true)

            val queue = intent.getLongArrayExtra(DOWNLOAD_QUEUE)
                ?.asList()?.chunked(2)?.mapNotNull { pair -> if (pair.size == 2) pair[0] to pair[1] else null }
                .orEmpty()
            val initResult = viewModel.init(animeId, episodeId, hostList, hostIndex, vidIndex, queue)
            if (!initResult.second.getOrDefault(false)) {
                val exception = initResult.second.exceptionOrNull() ?: IllegalStateException(
                    "Unknown error",
                )
                withUIContext {
                    setInitialEpisodeError(exception)
                }
                // The activity is finishing and nothing was loaded to play.
                return@launchNonCancellable
            }

            val source = viewModel.currentSource.value
            if (source == null) {
                logcat(LogPriority.ERROR) { "Player initialized without a source" }
                withUIContext {
                    setInitialEpisodeError(
                        PlayerViewModel.ExceptionWithStringResource(
                            "No source loaded",
                            AYMR.strings.no_episode_loaded,
                        ),
                    )
                }
                return@launchNonCancellable
            }

            viewModel.updateIsLoadingHosters(false)

            lifecycleScope.launch {
                viewModel.loadHosters(
                    source = source,
                    hosterList = initResult.first.hosterList ?: emptyList(),
                    hosterIndex = initResult.first.videoIndex.first,
                    videoIndex = initResult.first.videoIndex.second,
                )
            }
        }

        setIntent(intent)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        graph.inject(this)
        enableEdgeToEdge()
        registerSecureActivity(this)
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        // A configuration change recreates the activity but keeps the view model, and with it the mpv
        // instance and the episode it has loaded
        val isRecreated = viewModel.isMpvSetUp

        setupPlayerMPV(isRecreated)
        setupPlayerAudio()
        setupMediaSession()
        setupPlayerOrientation()
        windowLayoutObserver.start()

        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            runOnUiThread {
                toast(throwable.message)
            }
            logcat(LogPriority.ERROR, throwable)
            finish()
        }

        viewModel.eventFlow
            .onEach { event ->
                when (event) {
                    is PlayerViewModel.Event.SavedImage -> {
                        onSaveImageResult(event.result)
                    }

                    is PlayerViewModel.Event.ShareImage -> {
                        onShareImageResult(event.uri, event.seconds)
                    }

                    is PlayerViewModel.Event.SetArtResult -> {
                        onSetAsArtResult(event.result, event.artType)
                    }

                    is PlayerViewModel.Event.ShowToast -> {
                        showToast(event.text)
                    }

                    is PlayerViewModel.Event.ChangeEpisode -> {
                        changeEpisode(event.episodeId, event.autoPlay)
                    }

                    is PlayerViewModel.Event.ChangeDownloadTitle -> {
                        if (viewModel.isLoadingEpisode.value) return@onEach
                        viewModel.pause()
                        viewModel.isLoading.update { true }
                        viewModel.resetState()
                        viewModel.cancelHosterVideoLinksJob()
                        onNewIntent(
                            newIntent(this@PlayerActivity, event.animeId, event.episodeId)
                                .putExtra(DOWNLOAD_QUEUE, intent.getLongArrayExtra(DOWNLOAD_QUEUE)),
                        )
                    }

                    is PlayerViewModel.Event.SetVideo -> {
                        setVideo(event.video, event.position)
                    }

                    is PlayerViewModel.Event.StopPlayback -> {
                        if (event.playbackId == viewModel.playbackId) mpv.command("stop")
                    }

                    is PlayerViewModel.Event.SetKeyboardVisibility -> {
                        when (event.visible) {
                            true -> showSoftwareKeyboard()

                            false -> hideSoftwareKeyboard()

                            null -> {
                                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                if (imm?.isActive == true) {
                                    hideSoftwareKeyboard()
                                } else {
                                    showSoftwareKeyboard()
                                }
                            }
                        }
                    }
                }
            }
            .launchIn(lifecycleScope)

        val showStatusBar = playerPreferences.showSystemStatusBar().get()
        viewModel.controlsShown
            .onEach { shown ->
                if (shown && showStatusBar) {
                    windowInsetsController.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
                }
            }
            .launchIn(lifecycleScope)

        viewModel.currentBrightness
            .onEach { brightness ->
                window.attributes = window.attributes.apply {
                    screenBrightness = brightness.coerceIn(0f, 1f)
                }
            }
            .launchIn(lifecycleScope)

        viewModel.orientationOverride
            .filterNotNull()
            .onEach {
                orientationChosenInPlayer = true
                setupPlayerOrientation()
            }
            .launchIn(lifecycleScope)

        playerPreferences.autoPortraitVerticalVideos().changes()
            .drop(1)
            .onEach { setupPlayerOrientation() }
            .launchIn(lifecycleScope)

        // The source is only known once the anime loads, which refines the guess made in onCreate
        viewModel.currentAnime
            .filterNotNull()
            .onEach { setupPlayerOrientation() }
            .launchIn(lifecycleScope)

        // Cast -->
        castManager
        // <-- Cast

        binding.controls.setContent {
            TachiyomiTheme {
                PlayerControls(
                    viewModel = viewModel,
                    castManager = castManager, // Pass the castManager instance
                    windowLayout = windowLayoutObserver.layout,
                    onBackPress = {
                        if (isPipSupportedAndEnabled && mpv.getPropertyBoolean("pause") == false &&
                            playerPreferences.pipOnExit().get()
                        ) {
                            enterPictureInPictureMode(createPipParams())
                        } else {
                            finish()
                        }
                    },
                    modifier = Modifier.onGloballyPositioned {
                        pipRect = run {
                            val boundsInWindow = it.boundsInWindow()
                            Rect(
                                boundsInWindow.left.toInt(),
                                boundsInWindow.top.toInt(),
                                boundsInWindow.right.toInt(),
                                boundsInWindow.bottom.toInt(),
                            )
                        }
                    },
                )
            }
        }

        if (!isRecreated) {
            val savedQueue = savedInstanceState?.getLongArray(DOWNLOAD_QUEUE)
            val playbackIntent = if (savedQueue != null) {
                newIntent(this, savedInstanceState.getLong("animeId"), savedInstanceState.getLong("episodeId"))
                    .putExtra(DOWNLOAD_QUEUE, savedQueue)
            } else {
                intent
            }
            onNewIntent(playbackIntent)
        }
    }

    override fun onDestroy() {
        player.isExiting = true

        // The view model holds the server, so a video kept playing across recreation keeps it
        if (!isChangingConfigurations) SourceServerLeases.release(viewModel)

        audioFocusRequest?.let {
            AudioManagerCompat.abandonAudioFocusRequest(audioManager, it)
        }
        audioFocusRequest = null

        mediaSession?.let {
            it.isActive = false
            it.release()
        }

        if (noisyReceiver.initialized) {
            unregisterReceiver(noisyReceiver)
            noisyReceiver.initialized = false
        }

        mpv.removeLogObserver(playerObserver)
        mpv.removeObserver(playerObserver)
        // On a configuration change the view model, and its mpv, are kept for the recreated activity
        if (!isChangingConfigurations) {
            closeMpvOnceUnused()
        }
        castManager.cleanup()
}
}
