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
import android.provider.OpenableColumns
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException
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
import tachiyomi.presentation.core.components.InWindowOverlayRoot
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
import eu.kanade.tachiyomi.rust.RustCoreEngine
import eu.kanade.tachiyomi.source.anime.isNsfw
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.more.LocalVideoPlaybackQueue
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
import eu.kanade.tachiyomi.ui.player.utils.isNearSquare
import eu.kanade.tachiyomi.ui.player.utils.toRequestedOrientation
import eu.kanade.tachiyomi.util.system.powerManager
import eu.kanade.tachiyomi.util.system.toShareIntent
import eu.kanade.tachiyomi.util.system.toast
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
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
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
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
    private var httpServer: HttpServer? = null
    private var setVideoJob: Job? = null
    private var previousUncaughtHandler: Thread.UncaughtExceptionHandler? = null
    private var lastLockedBackPressTime = 0L
    private var lastTapTime = 0L

    private val noisyReceiver = object : BroadcastReceiver() {
        var initialized = false
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                viewModel.pause()
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    private var localPlaybackQueue: List<Uri> = emptyList()
    val localPlaybackQueueVersion = MutableStateFlow(0)
    val localPlaybackQueuePosition = MutableStateFlow(-1)
    private var appendedLocalQueueFor: String? = null
    private var pendingLocalVideoUri: Uri? = null
    private var pendingLocalVideoTitle: String? = null

    private val videoPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val isGranted = permissions.values.any { it }
        val uri = pendingLocalVideoUri
        val title = pendingLocalVideoTitle ?: "Local Video"
        pendingLocalVideoUri = null
        pendingLocalVideoTitle = null

        if (isGranted) {
            if (uri != null) {
                handleLocalVideoIntent(uri, title)
            }
        } else {
            toast("Storage permission is required to play local videos")
            // Attempt playback anyway in case the URI was granted via intent flags
            if (uri != null) {
                handleLocalVideoIntent(uri, title)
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

        /**
         * Creates an explicit local-file playback intent. The existing onNewIntent URI branch
         * owns permission handling, queue restoration, and MPV loading.
         */
        fun newLocalFileIntent(context: Context, uri: Uri): Intent =
            newFileIntent(context, uri)

        fun newFileIntent(
            context: Context,
            videoUri: Uri,
            title: String? = null,
            queue: List<Uri> = listOf(videoUri),
        ): Intent {
            val orderedQueue = LocalVideoPlaybackQueue.build(
                videoUri.toString(),
                queue.map(Uri::toString),
            ).map(Uri::parse)
            return Intent(context, PlayerActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = videoUri
                putExtra("video_title", title ?: videoUri.lastPathSegment?.substringAfterLast('/') ?: "Local Video")
                putStringArrayListExtra("local_video_queue", ArrayList(orderedQueue.map(Uri::toString)))
                if (orderedQueue.isNotEmpty()) {
                    clipData = android.content.ClipData.newUri(context.contentResolver, "Local video playlist", orderedQueue.first())
                    orderedQueue.drop(1).forEach { clipData?.addItem(android.content.ClipData.Item(it)) }
                }
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        internal const val MPV_DIR = "mpv"
        private const val MPV_FONTS_DIR = "fonts"
    }

    @SuppressLint("MissingSuperCall")
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        val sharedUris = intent.getSharedVideoUris()
        val incomingUri = intent.data
            ?: intent.clipData?.getItemAt(0)?.uri
            ?: sharedUris.firstOrNull()
        if (incomingUri != null) {
            val title = intent.getStringExtra("video_title")
                ?: incomingUri.getFileName(this)
                ?: incomingUri.lastPathSegment?.substringAfterLast('/')
                ?: "Local Video"
            if (sharedUris.size > 1 && intent.getStringArrayListExtra("local_video_queue").isNullOrEmpty()) {
                intent.putStringArrayListExtra(
                    "local_video_queue",
                    ArrayList(sharedUris.map(Uri::toString)),
                )
            }
            setIntent(intent)

            if (!PlayerPermissionHelper.hasVideoPlaybackPermission(this, incomingUri)) {
                pendingLocalVideoUri = incomingUri
                pendingLocalVideoTitle = title
                videoPermissionLauncher.launch(PlayerPermissionHelper.getVideoPlaybackPermissions())
            } else {
                handleLocalVideoIntent(incomingUri, title)
            }
            return
        }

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
                viewModel.updateIsLoadingHosters(false)
                viewModel.updateIsLoadingEpisode(false)
                withUIContext {
                    setInitialEpisodeError(exception)
                }
                return@launchNonCancellable
            }

            viewModel.updateIsLoadingHosters(false)

            val source = viewModel.currentSource.value ?: run {
                viewModel.updateIsLoadingEpisode(false)
                withUIContext {
                    setInitialEpisodeError(IllegalStateException("Missing anime source"))
                }
                return@launchNonCancellable
            }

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

        previousUncaughtHandler = Thread.getDefaultUncaughtExceptionHandler()
        val prevHandler = previousUncaughtHandler
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            logcat(LogPriority.ERROR) { throwable.stackTraceToString() }
            prevHandler?.uncaughtException(thread, throwable)
        }
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    handlePlayerBackPressed(this)
                }
            },
        )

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

        // Always keep Android's status bar hidden in fullscreen playback so toggling HUD controls
        // never reveals a status bar strip that shifts or crowds the top control row.
        viewModel.controlsShown
            .onEach {
                if (!isInPictureInPictureMode) {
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

        viewModel.viewModelScope.launchIO {
                }
        // Cast -->
        castManager
        // <-- Cast

        binding.controls.setContent {
            TachiyomiTheme {
                InWindowOverlayRoot {
                    PlayerControls(
                        viewModel = viewModel,
                        castManager = castManager, // Pass the castManager instance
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
        }

        if (savedInstanceState == null) {
            onNewIntent(this.intent)
        }
    }

    override fun onDestroy() {
        viewModel.persistCurrentLocalVideoResumePosition()
        player.isExiting = true
        setVideoJob?.cancel()
        setVideoJob = null

        previousUncaughtHandler?.let {
            Thread.setDefaultUncaughtExceptionHandler(it)
            previousUncaughtHandler = null
        }

        pipReceiver?.let {
            runCatching { unregisterReceiver(it) }
            pipReceiver = null
        }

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
            runCatching { unregisterReceiver(noisyReceiver) }
            noisyReceiver.initialized = false
        }

        mpv.removeLogObserver(playerObserver)
        mpv.removeObserver(playerObserver)
        player.detachMPV()
        if (!isChangingConfigurations) {
            viewModel.stopHttpServer()
            viewModel.closeMpvSafely()
        }
        castManager.cleanup()

            super.onDestroy()
    }

    /**
     * Stops the video right away, but closes mpv only after the player's coroutines end. Cancelling
     * them doesn't interrupt one that is already running, like the AniSkip request of a video that
     * just loaded, and using a closed mpv exits the whole app.
     */
    private fun closeMpvOnceUnused() {
        val mpvUsers = listOfNotNull(
            stopCommand,
            lifecycleScope.coroutineContext.job,
            viewModel.viewModelScope.coroutineContext.job,
        )
        ProcessLifecycleOwner.get().lifecycleScope.launchIO {
            // Leaving picture-in-picture doesn't stop it in onPause
            runCatching { mpv.command("stop") }
            mpvUsers.joinAll()
            runCatching { mpv.close() }
        }
    }

    override fun onPause() {
        viewModel.persistCurrentLocalVideoResumePosition()
        // Mantener sesión Cast activa
        castManager.maintainCastSessionBackground()
        viewModel.saveCurrentEpisodeWatchingProgress()
        viewModel.clearGestureStates()

        
        if (isInPictureInPictureMode) {
            super.onPause()
            return
        }

        player.isExiting = isFinishing
        if (isFinishing) {
            viewModel.deletePendingEpisodes()
            viewModel.pause()
        } else {
            viewModel.pause()
        }

        super.onPause()
    }

    override fun onStop() {
        viewModel.persistCurrentLocalVideoResumePosition()
        window.attributes.screenBrightness.let {
            if (playerPreferences.rememberPlayerBrightness().get() && it != -1f) {
                playerPreferences.playerBrightnessValue().set(it)
            }
        }

        if (isInPictureInPictureMode && powerManager.isInteractive) {
            viewModel.deletePendingEpisodes()
            viewModel.pause()
        }

        super.onStop()
    }

    @SuppressLint("MissingSuperCall")
    override fun onUserLeaveHint() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            isPipSupportedAndEnabled &&
            mpv.getPropertyBoolean("pause") == false &&
            playerPreferences.pipOnExit().get()
        ) {
            runCatching { enterPictureInPictureMode(createPipParams()) }
        }
        super.onUserLeaveHint()
    }

    private fun handlePlayerBackPressed(callback: OnBackPressedCallback) {
        when {
            viewModel.dialogShown.value != Dialogs.None -> {
                viewModel.showDialog(Dialogs.None)
            }
            viewModel.panelShown.value != Panels.None -> {
                viewModel.showPanel(Panels.None)
            }
            viewModel.sheetShown.value != Sheets.None -> {
                viewModel.showSheet(Sheets.None)
            }
            viewModel.areControlsLocked.value -> {
                if (gesturePreferences.doubleBackUnlock().get()) {
                    val now = System.currentTimeMillis()
                    if (now - lastLockedBackPressTime <= 2000L) {
                        lastLockedBackPressTime = 0L
                        viewModel.unlockControls()
                        viewModel.showControls()
                        viewModel.playerUpdate.update { PlayerUpdates.ShowText("Unlocked") }
                    } else {
                        lastLockedBackPressTime = now
                        viewModel.showControls()
                        toast("Press back again to unlock")
                    }
                } else {
                    viewModel.showControls()
                }
            }
            isPipSupportedAndEnabled &&
                mpv.getPropertyBoolean("pause") == false &&
                playerPreferences.pipOnExit().get() -> {
                runCatching { enterPictureInPictureMode(createPipParams()) }
            }
            else -> {
                callback.isEnabled = false
                onBackPressedDispatcher.onBackPressed()
                callback.isEnabled = true
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { setPictureInPictureParams(createPipParams()) }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyImmersiveSystemBars()
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = if (playerPreferences.playerFullscreen().get()) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
        }

        if (playerPreferences.rememberPlayerBrightness().get()) {
            playerPreferences.playerBrightnessValue().get().let {
                if (it != -1f) viewModel.changeBrightnessTo(it)
            }
        }
        
        castManager.apply {
            registerSessionListener()
            if (castState.value == CastManager.CastState.CONNECTED) {
                updateCastState(CastManager.CastState.CONNECTED)
            }
            viewModel.isCasting.value = castState.value == CastManager.CastState.CONNECTED
        }
    }

    private fun executeMPVCommand(commands: Array<String>) {
        if (!player.isExiting) {
            mpv.command(*commands)
        }
    }

    private fun UniFile.writeText(text: String) {
        this.openOutputStream().use {
            it.write(text.toByteArray())
        }
    }

    private fun setupPlayerMPV(isRecreated: Boolean) {
        val mpvDir = UniFile.fromFile(applicationContext.filesDir)!!.createDirectory(MPV_DIR)!!

        val mpvConfFile = mpvDir.createFile("mpv.conf")!!
        advancedPlayerPreferences.mpvConf().get().let { mpvConfFile.writeText(it) }
        val mpvInputFile = mpvDir.createFile("input.conf")!!
        advancedPlayerPreferences.mpvInput().get().let { mpvInputFile.writeText(it) }

        copyAssets(mpvDir)

        val showBlackBars = if (subtitlePreferences.subtitleBlackBars().get()) "yes" else "no"
        mpv.setOptionString("sub-ass-force-margins", showBlackBars)
        mpv.setOptionString("sub-use-margins", showBlackBars)

        if (isRecreated) {
            player.attach(mpv)
        } else {
            player.init(mpv)
            viewModel.isMpvSetUp = true
        }

        mpv.addLogObserver(playerObserver)
        mpv.addObserver(playerObserver)
    }

    private fun copyAssets(mpvDir: UniFile) {
        val assetManager = assets
        val availableAssets = try {
            assetManager.list("")?.toSet() ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
        val files = arrayOf("subfont.ttf", "cacert.pem")
        for (filename in files) {
            if (filename !in availableAssets) continue
            var ins: InputStream? = null
            var out: OutputStream? = null
            try {
                ins = assetManager.open(filename, AssetManager.ACCESS_STREAMING)
                val outFile = mpvDir.createFile(filename)!!
                // Skip if the file already exists with the same size
                if (outFile.length() == ins.available().toLong()) {
                    continue
                }
                out = outFile.openOutputStream()
                ins.copyTo(out)
                logcat(LogPriority.INFO) { "Copied asset file: $filename" }
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "Failed to copy asset file: $filename" }
            } finally {
                ins?.close()
                out?.close()
            }
        }
    }

    private fun setupPlayerAudio() {
        with(audioPreferences) {
            audioChannels().get().let { mpv.setPropertyString(it.property, it.value) }

            val request = AudioFocusRequestCompat.Builder(AudioManagerCompat.AUDIOFOCUS_GAIN).also {
                it.setAudioAttributes(
                    AudioAttributesCompat.Builder().setUsage(AudioAttributesCompat.USAGE_MEDIA)
                        .setContentType(AudioAttributesCompat.CONTENT_TYPE_MUSIC).build(),
                )
                it.setOnAudioFocusChangeListener(audioFocusChangeListener)
            }.build()
            AudioManagerCompat.requestAudioFocus(audioManager, request).let {
                if (it == AudioManager.AUDIOFOCUS_REQUEST_FAILED) return@let
                audioFocusRequest = request
            }
        }
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener {
        when (it) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val oldRestore = restoreAudioFocus
                val wasPlayerPaused = mpv.getPropertyBoolean("pause") ?: false
                viewModel.pause()
                restoreAudioFocus = {
                    oldRestore()
                    if (!wasPlayerPaused) viewModel.unpause()
                }
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val oldRestore = restoreAudioFocus
                mpv.command("multiply", "volume", "0.5")
                restoreAudioFocus = {
                    oldRestore()
                    mpv.command("multiply", "volume", "2")
                }
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                restoreAudioFocus = {}
                viewModel.pause()
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                restoreAudioFocus()
                restoreAudioFocus = {}
            }

            AudioManager.AUDIOFOCUS_REQUEST_FAILED -> {
                logcat(LogPriority.DEBUG) { "didn't get audio focus" }
            }
        }
    }

    private fun applyImmersiveSystemBars() {
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.navigationBars())
        windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !isInPictureInPictureMode) {
            applyImmersiveSystemBars()
        }
    }

    override fun onResume() {
        castManager.apply {
            reconnect()
            registerSessionListener()
        }

        
        if (!player.isExiting) {
            super.onResume()
            return
        }

        player.isExiting = false
        viewModel.resumeStallWatchdog()
        super.onResume()

        viewModel.currentVolume.update {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).also { sysVol ->
                if (sysVol < viewModel.maxVolume && viewModel.currentMPVVolume.value > 100) {
                    viewModel.changeMPVVolumeTo(100)
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        // First, so the screen shape read below is the new one
        super.onConfigurationChanged(newConfig)
        // Folding, unfolding and rotating land here instead of recreating the activity. mpv follows its
        // surface size on its own (see AniyomiMPVView.surfaceChanged); only the orientation request
        // depends on the screen shape.
        if (isInPictureInPictureMode) {
            viewModel.hideControls()
        } else {
            setupPlayerOrientation()
        }
    }

    // Player messages replace each other: Android queues toasts, so a quick run of failing videos
    // would otherwise keep showing stale "failed" and "switching" messages long after the last one
    private var lastToast: Toast? = null

    fun showToast(message: String) {
        runOnUiThread {
            lastToast?.cancel()
            lastToast = toast(message)
        }
    }

    fun showSoftwareKeyboard() {
        val view = currentFocus ?: window.decorView
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
    }

    fun hideSoftwareKeyboard() {
        val view = currentFocus ?: window.decorView
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    // A bunch of observers

    internal fun onObserverEvent(property: String, value: Long) {
        if (player.isExiting) return
        when (property) {
            "time-pos" -> {
                // A jump mpv made by itself must not reach the chapter skipper either: in the
                // ending it would play the next episode.
                if (viewModel.updatePlayBackPos(value.toFloat())) viewModel.setChapter(value.toFloat())
            }

            "playlist-pos" -> {
                if (localPlaybackQueue.isNotEmpty()) {
                    localPlaybackQueuePosition.value = value.toInt().coerceIn(-1, localPlaybackQueue.lastIndex)
                }
            }

            "demuxer-cache-time" -> viewModel.updateReadAhead(value = value)

            "volume" -> viewModel.setMPVVolume(value.toInt())

            "volume-max" -> viewModel.volumeBoostCap = value.toInt() - 100

            // "chapter" -> viewModel.updateChapter(value)
            "duration" -> viewModel.duration.update { value.toFloat() }

            "user-data/current-anime/intro-length" -> viewModel.setAnimeSkipIntroLength(value)
        }
    }

    internal fun onObserverEvent(property: String) {
        if (player.isExiting) return
        when (property) {
            "chapter-list" -> {
                viewModel.loadChapters()
                viewModel.updateChapter(0)
            }

            "track-list" -> viewModel.loadTracks()
        }
    }

    internal fun onObserverEvent(property: String, value: Boolean) {
        if (player.isExiting) return
        when (property) {
            "pause" -> {
                if (value) {
                    viewModel.pause()
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else if (!value) {
                    viewModel.unpause()
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }

                runCatching {
                    setPictureInPictureParams(createPipParams())
                }
                            }

            "paused-for-cache" -> {
                viewModel.isLoading.update { value }
            }

            "seeking" -> {
                viewModel.isLoading.update { value }
            }

            "eof-reached" -> {
                endFile(value)
            }
        }
    }

    val trackId: (String) -> Int? = {
        when (it) {
            "auto" -> null
            "no" -> -1
            else -> it.toIntOrNull()
        }
    }

    internal fun onObserverEvent(property: String, value: String) {
        if (player.isExiting) return
        when (property.substringBeforeLast("/")) {
            "aid" -> trackId(value)?.let { viewModel.updateAudio(it) }

            "sid" -> trackId(value)?.let { viewModel.updateSubtitle(it, viewModel.selectedSubtitles.value.second) }

            "secondary-sid" -> trackId(value)?.let {
                viewModel.updateSubtitle(viewModel.selectedSubtitles.value.first, it)
            }

            "hwdec", "hwdec-current" -> viewModel.getDecoder()

            "user-data/aniyomi" -> viewModel.handleLuaInvocation(property, value)
        }
    }

    @SuppressLint("NewApi")
    internal fun onObserverEvent(property: String, value: Double) {
        if (player.isExiting) return
        when (property) {
            "speed" -> viewModel.onMpvSpeedChanged(value.toFloat())

            "video-params/aspect" -> if (isPipSupportedAndEnabled) {
                runCatching {
                    setPictureInPictureParams(createPipParams())
                }
            }
        }
    }

    @Suppress("unused")
    internal fun onObserverEvent(property: String, value: MPVNode) {
        // Handle MPVNode property changes if needed
    }

    internal fun onTrackLoadedFailure(url: String) {
        logcat(LogPriority.ERROR) { "Failed to load track: $url" }
    }

    internal fun event(eventId: Int, data: MPVNode, playbackId: Int) {
        if (player.isExiting) return
        when (eventId) {
            MPV.mpvEvent.MPV_EVENT_FILE_LOADED -> {
                viewModel.onVideoFileLoaded()
                viewModel.viewModelScope.launchIO { fileLoaded() }
            }

            MPV.mpvEvent.MPV_EVENT_SEEK -> viewModel.isLoading.update { true }

            MPV.mpvEvent.MPV_EVENT_PLAYBACK_RESTART -> {
                player.isExiting = false
                viewModel.onPlaybackStarted()
                if (localPlaybackQueue.isNotEmpty()) {
                    val queueIndex = localPlaybackQueuePosition.value
                        .coerceIn(0, localPlaybackQueue.lastIndex)
                    localPlaybackQueue.getOrNull(queueIndex)?.let {
                        viewModel.recordLocalVideoPlaybackStarted(it)
                    }
                }
            }

            MPV.mpvEvent.MPV_EVENT_END_FILE -> {
                val errorNode = data.asMap()?.get("file_error") ?: return
                var errorMessage = errorNode.asString() ?: "Error: File ended"

                val httpError = playerObserver.httpError
                if (!httpError.isNullOrEmpty()) {
                    errorMessage += ": $httpError"
                    playerObserver.httpError = null
                }

                logcat(LogPriority.ERROR) { errorMessage }
                // A rate-limited host isn't the cache's fault, and asking it again keeps the limit going.
                val cacheMayBeAtFault = !HosterLoader.isRateLimited(errorMessage)
                if (playbackId == viewModel.videoCachePlaybackId && playbackId == viewModel.playbackId &&
                    cacheMayBeAtFault
                ) {
                    viewModel.videoCachePlaybackId = -1
                    retryWithoutVideoCache()
                    return
                }
                viewModel.onPlaybackError(playbackId, errorMessage)
            }
        }
    }

    // The cache is only a speedup: a broken block or a host the proxy can't handle must never stop
    // a video that plays fine on its own.
    private fun retryWithoutVideoCache() {
        val video = viewModel.currentVideo.value ?: return
        // While the episode is still opening, setVideo picks the saved resume position itself.
        val position = if (viewModel.isLoadingEpisode.value) null else (viewModel.pos.value * 1000).toLong()
        logcat(LogPriority.WARN) { "Retrying ${video.videoTitle} without the video cache" }
        runOnUiThread { setVideo(video, position, useVideoCache = false) }
    }

    fun createPipParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val anime = viewModel.currentAnime.value
            val episode = viewModel.currentEpisode.value

            if (anime != null && episode != null) {
                builder.setTitle(anime.title).setSubtitle(episode.name)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val autoEnter = playerPreferences.pipOnExit().get()
            builder.setAutoEnterEnabled(mpv.getPropertyBoolean("pause") == false && autoEnter)
            builder.setSeamlessResizeEnabled(mpv.getPropertyBoolean("pause") == false && autoEnter)
        }
        builder.setActions(
            createPipActions(
                context = this,
                isPaused = mpv.getPropertyBoolean("pause") ?: true,
                replaceWithPrevious = playerPreferences.pipReplaceWithPrevious().get(),
                playlistCount = viewModel.currentPlaylist.value.size,
                playlistPosition = viewModel.getCurrentEpisodeIndex(),
            ),
        )
        builder.setSourceRectHint(pipRect)
        mpv.getPropertyInt("video-params/h")?.let { height ->
            val aspect = player.getVideoOutAspect() ?: return@let
            val width = (height * aspect).toInt()
            if (height > 0 && width > 0) {
                val ratio = width.toFloat() / height.toFloat()
                if (ratio in 0.4184f..2.39f) {
                    builder.setAspectRatio(Rational(width, height))
                }
            }
        }
        return builder.build()
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        if (!isInPictureInPictureMode) {
            pipReceiver?.let {
                runCatching { unregisterReceiver(it) }
                pipReceiver = null
            }
        } else {
            setPictureInPictureParams(createPipParams())
            viewModel.clearGestureStates()
            viewModel.hideControls()
            viewModel.sheetShown.update { Sheets.None }
            pipReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent == null || intent.action != PIP_INTENTS_FILTER) return
                    when (intent.getIntExtra(PIP_INTENT_ACTION, 0)) {
                        PIP_PAUSE -> viewModel.pause()
                        PIP_PLAY -> viewModel.unpause()
                        PIP_NEXT -> viewModel.changeEpisode(false)
                        PIP_PREVIOUS -> viewModel.changeEpisode(true)
                        PIP_SKIP -> viewModel.seekBy(10)
                    }
                    setPictureInPictureParams(createPipParams())
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(pipReceiver, IntentFilter(PIP_INTENTS_FILTER), RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(pipReceiver, IntentFilter(PIP_INTENTS_FILTER))
            }
        }

        windowLayoutObserver.update()
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    }

    private fun setupPlayerOrientation() {
        if (player.isExiting) return
        requestedOrientation = when (playerPreferences.defaultPlayerOrientationType().get()) {
            PlayerOrientation.Free -> ActivityInfo.SCREEN_ORIENTATION_SENSOR

            PlayerOrientation.Video -> if ((player.getVideoOutAspect() ?: 0.0) > 1.0) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            }

            PlayerOrientation.Portrait -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

            PlayerOrientation.ReversePortrait -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT

            PlayerOrientation.SensorPortrait -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT

            PlayerOrientation.Landscape -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

            PlayerOrientation.ReverseLandscape -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE

            PlayerOrientation.SensorLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        val orientation = orientationType.toRequestedOrientation(
            videoAspect = videoAspect,
            keepScreenOrientation = !orientationChosenInPlayer &&
                playerPreferences.keepOrientationOnNearSquareScreens().get() &&
                isNearSquareScreen(),
        )
        if (requestedOrientation != orientation) requestedOrientation = orientation
    }

    /** The whole screen's shape (not this window's, which a forced orientation may letterbox). */
    private fun isNearSquareScreen(): Boolean {
        val bounds = WindowMetricsCalculator.getOrCreate().computeMaximumWindowMetrics(this).bounds
        return isNearSquare(bounds.width(), bounds.height())
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                viewModel.changeVolumeBy(1)
                viewModel.displayVolumeSlider()
            }

            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                viewModel.changeVolumeBy(-1)
                viewModel.displayVolumeSlider()
            }

            KeyEvent.KEYCODE_DPAD_LEFT -> viewModel.handleLeftDoubleTap()

            KeyEvent.KEYCODE_DPAD_RIGHT -> viewModel.handleRightDoubleTap()

            KeyEvent.KEYCODE_SPACE -> viewModel.pauseUnpause()

            KeyEvent.KEYCODE_MEDIA_STOP -> finishAndRemoveTask()

            KeyEvent.KEYCODE_MEDIA_REWIND -> viewModel.handleLeftDoubleTap()

            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> viewModel.handleRightDoubleTap()

            // other keys should be bound by the user in input.conf ig
            else -> {
                event?.let { player.onKey(it) }
                super.onKeyDown(keyCode, event)
            }
        }
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (player.onKey(event!!)) return true
        return super.onKeyUp(keyCode, event)
    }

    private fun setupMediaSession() {
        val previousAction = gesturePreferences.mediaPreviousGesture().get()
        val playAction = gesturePreferences.mediaPlayPauseGesture().get()
        val nextAction = gesturePreferences.mediaNextGesture().get()

        mediaSession = MediaSession(this, "PlayerActivity").apply {
            setCallback(
                object : MediaSession.Callback() {
                    override fun onPlay() {
                        when (playAction) {
                            SingleActionGesture.None -> {}

                            SingleActionGesture.Seek -> {}

                            SingleActionGesture.PlayPause -> {
                                super.onPlay()
                                viewModel.unpause()
                                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            }

                            SingleActionGesture.Custom -> {
                                mpv.command("keypress", CustomKeyCodes.MediaPlay.keyCode)
                            }

                            SingleActionGesture.Switch -> {}
                        }
                    }

                    override fun onPause() {
                        // Connecting to a cast device pauses the player, which lands here. Neither the
                        // cast session listener nor the device's playback may be touched: removing the
                        // listener lost the "connected" event, and pausing the device stopped the TV.
                        when (playAction) {
                            SingleActionGesture.None -> {}

                            SingleActionGesture.Seek -> {}

                            SingleActionGesture.PlayPause -> {
                                super.onPause()
                                viewModel.pause()
                                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            }

                            SingleActionGesture.Custom -> {
                                mpv.command("keypress", CustomKeyCodes.MediaPlay.keyCode)
                            }

                            SingleActionGesture.Switch -> {}
                        }
                    }

                    override fun onSkipToPrevious() {
                        when (previousAction) {
                            SingleActionGesture.None -> {}

                            SingleActionGesture.Seek -> {
                                viewModel.leftSeek()
                            }

                            SingleActionGesture.PlayPause -> {
                                viewModel.pauseUnpause()
                            }

                            SingleActionGesture.Custom -> {
                                mpv.command("keypress", CustomKeyCodes.MediaPrevious.keyCode)
                            }

                            SingleActionGesture.Switch -> viewModel.changeEpisode(true)
                        }
                    }

                    override fun onSkipToNext() {
                        when (nextAction) {
                            SingleActionGesture.None -> {}

                            SingleActionGesture.Seek -> {
                                viewModel.rightSeek()
                            }

                            SingleActionGesture.PlayPause -> {
                                viewModel.pauseUnpause()
                            }

                            SingleActionGesture.Custom -> {
                                mpv.command("keypress", CustomKeyCodes.MediaNext.keyCode)
                            }

                            SingleActionGesture.Switch -> viewModel.changeEpisode(false)
                        }
                    }

                    override fun onStop() {
                        super.onStop()
                        isActive = false
                        viewModel.pause()
                        viewModel.saveCurrentEpisodeWatchingProgress()
                        finish()
                    }
                },
            )
            setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY or
                            PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_STOP or
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackState.ACTION_SKIP_TO_NEXT,
                    )
                    .build(),
            )
            isActive = true
        }

        val filter = IntentFilter().apply { addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY) }
        registerReceiver(noisyReceiver, filter)
        noisyReceiver.initialized = true
    }

    // ==== END MPVKT ====

    override fun onSaveInstanceState(outState: Bundle) {
        if (!isChangingConfigurations) {
            viewModel.onSaveInstanceStateNonConfigurationChange()
        }
        intent.getLongArrayExtra(DOWNLOAD_QUEUE)?.let { queue ->
            outState.putLongArray(DOWNLOAD_QUEUE, queue)
            outState.putLong("animeId", intent.getLongExtra("animeId", -1L))
            outState.putLong("episodeId", intent.getLongExtra("episodeId", -1L))
        }
        super.onSaveInstanceState(outState)
    }

    /**
     * Switches to the episode based on [episodeId],
     * @param episodeId id of the episode to switch the player to
     * @param autoPlay whether the episode is switching due to auto play
     */
    internal fun changeEpisode(episodeId: Long?, autoPlay: Boolean = false) {
        viewModel.sheetShown.update { _ -> Sheets.None }
        viewModel.panelShown.update { _ -> Panels.None }
        viewModel.pause()
        viewModel.isLoading.update { _ -> true }
        viewModel.resetState()

        lifecycleScope.launch {
            viewModel.updateIsLoadingEpisode(true)
            viewModel.updateIsLoadingHosters(true)
            viewModel.cancelHosterVideoLinksJob()

            val pipEpisodeToasts = playerPreferences.pipEpisodeToasts().get()
            val switchMethod = viewModel.loadEpisode(episodeId)

            viewModel.updateIsLoadingHosters(false)

            when (switchMethod) {
                null -> {
                    if (viewModel.currentAnime.value != null && !autoPlay) {
                        launchUI { toast(AYMR.strings.no_next_episode) }
                    }
                    viewModel.isLoading.update { _ -> false }
                }

                else -> {
                    if (switchMethod.hosterList != null) {
                        when {
                            switchMethod.hosterList.isEmpty() -> setInitialEpisodeError(
                                PlayerViewModel.ExceptionWithStringResource(
                                    "Hoster list is empty",
                                    AYMR.strings.no_hosters,
                                ),
                            )

                            else -> {
                                viewModel.loadHosters(
                                    source = switchMethod.source,
                                    hosterList = switchMethod.hosterList,
                                    hosterIndex = -1,
                                    videoIndex = -1,
                                )
                            }
                        }
                    } else {
                        logcat(LogPriority.ERROR) { "Error getting links" }
                        viewModel.updateIsLoadingEpisode(false)
                        launchUI { toast(AYMR.strings.no_hosters) }
                    }

                    viewModel.updateEpisodeNavigation()
                    if (intent.hasExtra(DOWNLOAD_QUEUE) && episodeId != null) {
                        intent.putExtra("episodeId", episodeId)
                    }
                    if (isInPictureInPictureMode && pipEpisodeToasts) {
                        launchUI { toast(switchMethod.episodeTitle) }
                    }
                }
            }
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun setVideo(video: Video?, position: Long? = null, useVideoCache: Boolean = true) {
        if (player.isExiting) return
        if (video == null) return
        val playbackId = viewModel.onVideoHandedToPlayer()
        // Taking the server for the next video releases this one's, without restarting a shared one
        if (!video.usesHttpServer()) SourceServerLeases.release(viewModel)

        setHttpOptions(video)
        player.resetTrackSelection()
        // mpv's initial audio pick follows the show's language; TrackSelect confirms it once tracks load
        viewModel.audioTarget?.languages?.takeIf { it.isNotEmpty() }?.let { languages ->
            mpv.setPropertyString("alang", LanguageTags.toMpvAlang(languages))
        }

        if (viewModel.isLoadingEpisode.value) {
            viewModel.currentEpisode.value?.let { episode ->
                val preservePos = playerPreferences.preserveWatchingPosition().get()
                val resumePosition = position
                    ?: if (episode.seen && !preservePos) {
                        0L
                    } else {
                        episode.last_second_seen
                    }
                mpv.command("set", "start", "${resumePosition / 1000F}")
                viewModel.onVideoStartSet(resumePosition / 1000F)
            }
        } else {
            val resumePosition = if (playerPreferences.localVideoResumePlaybackEnabled().get()) viewModel.getLocalVideoResumePosition(video.videoUrl) else 0L
            if (resumePosition > 0L) {
                mpv.command("set", "start", resumePosition.toString())
            }
        }

        val videoOptions = (video.mpvArgs + extensionServerOptions(video)).joinToString(",") { (option, value) ->
            "$option=\"$value\""
        }

        setVideoJob?.cancel()
        if (torrentPreferences.torrServerEnable().get() &&
            (
                video.videoUrl.startsWith(torrentServerApi.hostUrl) ||
                    video.videoUrl.startsWith("magnet") ||
                    video.videoUrl.endsWith("torrent")
                )
        ) {
            setVideoJob = lifecycleScope.launchIO {
                TorrentServerService.start()
                torrentLinkHandler(video.videoUrl, video.videoTitle, videoOptions)
            }
        } else {
            setVideoJob = lifecycleScope.launchIO {
                val httpSource = viewModel.currentSource.value as? AnimeHttpSource
                var videoUrl: String = video.videoUrl
                if (video.usesHttpServer() && httpSource != null) {
                    val port = try {
                        val server = httpSource.createHttpServer()
                        httpServer = server
                        server?.start()
                        server?.listeningPort ?: 0
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        logcat(LogPriority.ERROR, e) { "Failed to start http server" }
                        launchUI {
                            toast(AYMR.strings.http_server_start_failure)
                        }
                        return@launchIO
                    }

                    val newVideo = video.copyHttpServer(port ?: 0)
                    videoUrl = newVideo.videoUrl
                    viewModel.updateVideo(newVideo)
                }
                // The extension's server is cached too: its HLS is slow to produce, so cached and prefetched
                // segments are what keep it from stalling
                if (useVideoCache && videoUrl.startsWith("http")) {
                    val cacheKey = viewModel.videoCacheKey(video)
                    VideoCacheProxy.shared(applicationContext)?.proxyUrl(videoUrl, cacheKey)?.let {
                        videoUrl = it
                        viewModel.videoCachePlaybackId = viewModel.playbackId
                        cacheKey?.let(viewModel::preferEvictingOtherVideos)
                    }
                }

                ensureActive()
                val resolvedUrl = parseVideoUrl(videoUrl)
                if (resolvedUrl == null) {
                    logcat(LogPriority.ERROR) { "Cannot play video: failed to resolve URL for $videoUrl" }
                    withUIContext {
                        toast("Cannot play video: unable to open file")
                    }
                    return@launchIO
                }

                if (player.isExiting || isFinishing || isDestroyed) {
                    closeDetachedFdIfNeeded(resolvedUrl)
                    return@launchIO
                }

                mpv.command(
                    "loadfile",
                    resolvedUrl,
                    "replace",
                    "0",
                    videoOptions,
                )

                // Append only the remaining local playlist entries after the first item has loaded.
                if (!viewModel.isLoadingEpisode.value &&
                    localPlaybackQueue.firstOrNull()?.toString() == video.videoUrl &&
                    localPlaybackQueue.size > 1 &&
                    appendedLocalQueueFor != video.videoUrl
                ) {
                    appendedLocalQueueFor = video.videoUrl
                    localPlaybackQueue.drop(1).forEach { queuedUri ->
                        ensureActive()
                        val queuedUrl = parseVideoUrl(queuedUri.toString())
                        if (queuedUrl != null) {
                            runCatching { mpv.command("loadfile", queuedUrl, "append") }
                                .onFailure { error ->
                                    logcat(LogPriority.WARN, error) { "Failed to append local playlist item: $queuedUri" }
                                }
                        }
                    }
                }
            }
        }
            }

    // An extension's own server fetches (and often decrypts) every part before answering, so its
    // first bytes can take longer than the player's usual 10 seconds.
    private fun extensionServerOptions(video: Video): List<Pair<String, String>> =
        if (video.usesHttpServer()) listOf("network-timeout" to "30") else emptyList()

    /**
     * Called from the presenter if the initial load couldn't load the videos of the episode. In
     * this case the activity is closed and a toast is shown to the user.
     */
    private fun setInitialEpisodeError(error: Throwable) {
        if (error is PlayerViewModel.ExceptionWithStringResource) {
            toast(error.stringResource)
        } else {
            toast(error.message)
        }
        logcat(LogPriority.ERROR, error)
        finish()
    }

    private fun handleNetworkStreamIntent(request: NetworkStreamRequest) {
        viewModel.saveCurrentEpisodeWatchingProgress()
        lifecycleScope.launchNonCancellable {
            viewModel.prepareNetworkStream(request)
        }
    }

    /**
     * Extracts a media URI from share intents (ACTION_SEND / ACTION_SEND_MULTIPLE) sent by
     * other apps such as Telegram or file managers, where the media is in EXTRA_STREAM
     * instead of the intent data.
     */
    private fun Intent.getSharedVideoUris(): List<Uri> = when (action) {
        Intent.ACTION_SEND -> {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                getParcelableExtra(Intent.EXTRA_STREAM)
            }
            listOfNotNull(uri)
        }

        Intent.ACTION_SEND_MULTIPLE -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            } else {
                @Suppress("DEPRECATION")
                getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            }
        }

        else -> emptyList()
    }.distinct()

    private fun Intent.getSharedVideoUri(): Uri? = getSharedVideoUris().firstOrNull()

    /** Returns the current local queue snapshot for the player controls. */
    fun getLocalPlaybackQueue(): List<Uri> = localPlaybackQueue.toList()

    /** Reads lightweight display metadata for a local queue row without opening the media. */
    fun getLocalPlaybackQueueMetadata(uri: Uri): String {
        var displayName: String? = null
        var size: Long? = null
        if (uri.scheme == "content") {
            runCatching {
                contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                            displayName = cursor.getString(nameIndex)
                        }
                        if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                            size = cursor.getLong(sizeIndex).takeIf { it >= 0L }
                        }
                    }
                }
            }
        } else if (uri.scheme == "file") {
            runCatching {
                val file = File(uri.path.orEmpty())
                displayName = file.name
                size = file.takeIf { it.isFile }?.length()
            }
        }
        val mimeType = runCatching { contentResolver.getType(uri) }.getOrNull()
        val typeLabel = mimeType
            ?.substringAfter('/')
            ?.takeIf { it.isNotBlank() }
            ?.uppercase()
        val sizeLabel = size?.let { bytes ->
            when {
                bytes >= 1_073_741_824L -> String.format("%.1f GB", bytes / 1_073_741_824.0)
                bytes >= 1_048_576L -> String.format("%.1f MB", bytes / 1_048_576.0)
                bytes >= 1_024L -> String.format("%.0f KB", bytes / 1_024.0)
                else -> "$bytes B"
            }
        }
        return listOfNotNull(typeLabel, sizeLabel).joinToString(" • ")
    }

    /** Reorders the MPV playlist and mirrors the same order through the Rust queue core. */
    fun moveLocalPlaybackQueueItem(from: Int, to: Int): List<Uri> {
        if (from !in localPlaybackQueue.indices || to !in localPlaybackQueue.indices || from == to) {
            return localPlaybackQueue.toList()
        }
        mpv.command("playlist-move", from.toString(), to.toString())
        localPlaybackQueue = RustCoreEngine.moveLocalMediaQueueItem(
            localPlaybackQueue.map(Uri::toString),
            from,
            to,
        ).map(Uri::parse)
        localPlaybackQueueVersion.value++
        persistLocalPlaybackQueue()
        return localPlaybackQueue.toList()
    }

    /** Removes an entry from both MPV and the Rust-owned local queue ordering. */
    fun removeLocalPlaybackQueueItem(index: Int): List<Uri> {
        if (index !in localPlaybackQueue.indices) return localPlaybackQueue.toList()
        mpv.command("playlist-remove", index.toString())
        localPlaybackQueue = RustCoreEngine.removeLocalMediaQueueItem(
            localPlaybackQueue.map(Uri::toString),
            index,
        ).map(Uri::parse)
        localPlaybackQueueVersion.value++
        persistLocalPlaybackQueue()
        return localPlaybackQueue.toList()
    }

    private fun persistLocalPlaybackQueue() {
        playerPreferences.localVideoPlaybackQueue().set(
            Json.encodeToString(localPlaybackQueue.map(Uri::toString)),
        )
    }

    private fun canRestoreLocalQueueUri(uri: Uri): Boolean = runCatching {
        when (uri.scheme?.lowercase()) {
            "file" -> File(uri.path.orEmpty()).canRead()
            "content" -> contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
            else -> false
        }
    }.getOrDefault(false)

    private fun persistIncomingUriGrants(uris: List<Uri>) {
        if (intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION == 0) return
        uris.filter { it.scheme == "content" }.forEach { grantedUri ->
            runCatching {
                contentResolver.takePersistableUriPermission(
                    grantedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
    }

    private fun handleLocalVideoIntent(uri: Uri, title: String) {
        val incomingQueue = intent.getStringArrayListExtra("local_video_queue")
            ?.mapNotNull { value -> runCatching { Uri.parse(value) }.getOrNull() }
            .orEmpty()
        persistIncomingUriGrants(
            (incomingQueue + uri + (0 until (intent.clipData?.itemCount ?: 0)).mapNotNull { index ->
                intent.clipData?.getItemAt(index)?.uri
            }).distinct(),
        )
        val savedQueue = if (incomingQueue.size <= 1) {
            runCatching {
                Json.decodeFromString<List<String>>(playerPreferences.localVideoPlaybackQueue().get())
                    .map(Uri::parse)
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val queueToRestore = savedQueue.takeIf { saved ->
            saved.firstOrNull() == uri && saved.all(::canRestoreLocalQueueUri)
        }?.map(Uri::toString) ?: incomingQueue.map(Uri::toString)
        localPlaybackQueue = RustCoreEngine.orderLocalMediaPlaylistUris(
            LocalVideoPlaybackQueue.build(uri.toString(), queueToRestore),
        ).map(Uri::parse)
            .ifEmpty { listOf(uri) }
        if (localPlaybackQueue.firstOrNull() != uri) {
            localPlaybackQueue = listOf(uri) + localPlaybackQueue.filterNot { it == uri }
        }
        appendedLocalQueueFor = null
        localPlaybackQueuePosition.value = 0
        localPlaybackQueueVersion.value++
        persistLocalPlaybackQueue()
        viewModel.saveCurrentEpisodeWatchingProgress()
        lifecycleScope.launchNonCancellable {
            viewModel.prepareLocalVideo(uri, title)
        }
    }

    private suspend fun torrentLinkHandler(videoUrl: String, title: String, videoOptions: String) {
        var index = 0

        // Wait for torrent server to be ready
        if (!TorrentServerService.wait(this@PlayerActivity, 20)) {
            withUIContext<Unit> { toast(MR.strings.unknown_error) }
            return
        }

        if (torrentServerApi.getPort() == 0) {
            val preferredPort = torrentPreferences.torrServerPort().get().toIntOrNull() ?: 8090
            torrentServerApi.setPort(preferredPort)
        }
        // check if link is from localSource
        if (videoUrl.startsWith("content://")) {
            val torrent = applicationContext.contentResolver.openInputStream(videoUrl.toUri())?.use { stream ->
                torrentServerApi.uploadTorrent(stream, title, false)
            } ?: return
            val torrentUrl = torrentServerUtils.getTorrentPlayLink(torrent, 0)

            mpv.command(
                "loadfile",
                torrentUrl,
                "replace",
                "0",
                videoOptions,
            )
            return
        }

        // check if link is from magnet, in that check if index is present
        if (videoUrl.startsWith("magnet")) {
            if (videoUrl.contains("index=")) {
                index = try {
                    videoUrl.substringAfter("index=").substringBefore("&").toInt()
                } catch (_: NumberFormatException) {
                    0
                }
            }
        }

        val currentTorrent = torrentServerApi.addTorrent(videoUrl, title, "", "", false)
        val videoTorrentUrl = torrentServerUtils.getTorrentPlayLink(
            currentTorrent,
            TorrentFileIndex.OriginalOrder(index),
            title,
        )

        mpv.command(
            "loadfile",
            videoTorrentUrl,
            "replace",
            "0",
            videoOptions,
        )
    }

    fun parseVideoUrl(videoUrl: String?): String? {
        return videoUrl?.toUri()?.resolveUri(this)
            ?: videoUrl
    }

    private fun setHttpOptions(video: Video) {
        val resolvedHeaders = video.headers
            ?: if (viewModel.isEpisodeOnline() == true) {
                viewModel.currentSource.value as? AnimeHttpSource
            } else {
                null
            }?.headers
            ?: return

        val headers = resolvedHeaders
            .toMultimap()
            .mapValues { it.value.firstOrNull() ?: "" }
            .toMutableMap()

        val httpHeaderString = headers.entries.joinToString(",") { entry ->
            entry.key + ": " + entry.value.replace(",", "\\,")
        }

        mpv.setOptionString("http-header-fields", httpHeaderString)
    }

    /**
     * Called from the presenter when a screenshot is ready to be shared. It shows Android's
     * default sharing tool.
     */
    private fun onShareImageResult(uri: Uri, seconds: String) {
        val anime = viewModel.currentAnime.value ?: return
        val episode = viewModel.currentEpisode.value ?: return

        val intent = uri.toShareIntent(
            context = applicationContext,
            message = stringResource(AYMR.strings.share_screenshot_info, anime.title, episode.name, seconds),
        )
        startActivity(Intent.createChooser(intent, stringResource(MR.strings.action_share)))
    }

    /**
     * Called from the presenter when a screenshot is saved or fails. It shows a message
     * or logs the event depending on the [result].
     */
    private fun onSaveImageResult(result: PlayerViewModel.SaveImageResult) {
        when (result) {
            is PlayerViewModel.SaveImageResult.Success -> {
                toast(MR.strings.picture_saved)
            }

            is PlayerViewModel.SaveImageResult.Error -> {
                logcat(LogPriority.ERROR, result.error)
            }
        }
    }

    /**
     * Called from the presenter when a screenshot is set as art or fails.
     * It shows a different message depending on the [result].
     */
    private fun onSetAsArtResult(result: SetAsArt, artType: ArtType) {
        toast(
            when (result) {
                SetAsArt.Success ->
                    when (artType) {
                        ArtType.Cover -> MR.strings.cover_updated
                        ArtType.Background -> AYMR.strings.background_updated
                        ArtType.Thumbnail -> AYMR.strings.thumbnail_updated
                    }

                SetAsArt.AddToLibraryFirst -> MR.strings.notification_first_add_to_library

                SetAsArt.Error -> MR.strings.notification_cover_update_failed
            },
        )
    }

    // TODO: exception java.util.ConcurrentModificationException:
    //  UPDATE: MAY HAVE BEEN FIXED
    // at java.lang.Object java.util.ArrayList$Itr.next() (ArrayList.java:860)
    // at void eu.kanade.tachiyomi.ui.player.PlayerActivity.fileLoaded() (PlayerActivity.kt:1874)
    // at void eu.kanade.tachiyomi.ui.player.PlayerActivity.event(int) (PlayerActivity.kt:1566)
    // at void is.xyz.mpv.MPV.event(int, MPVNode) (MPV.java)
    private suspend fun fileLoaded() {
        if (player.isExiting) return
        viewModel.onFileLoaded()
        setMpvOptions()
        setMpvMediaTitle()
        if (!isInPictureInPictureMode) {
            runOnUiThread { setupPlayerOrientation() }
        }
        setupChapters()
        // A downloaded file has none of the source's timestamps; use the ones saved at download
        setupDownloadSegments(EpisodeSegment.Source.Source)
        setupTracks()

        // aniSkip stuff
        if (
            viewModel.introSkipEnabled &&
            playerPreferences.aniSkipEnabled().get() &&
            !(playerPreferences.disableAniSkipOnChapters().get() && viewModel.chapters.value.isNotEmpty())
        ) {
            viewModel.aniSkipResponse(mpv.getPropertyInt("duration"))?.let {
                viewModel.updateChapters(
                    ChapterUtils.mergeChapters(
                        currentChapters = viewModel.chapters.value,
                        stamps = it,
                        duration = mpv.getPropertyInt("duration"),
                    ),
                )
                viewModel.setChapter(viewModel.pos.value)
            }
        }
        setupDownloadSegments(EpisodeSegment.Source.Detected)
    }

    /**
     * Adds the openings/endings stored for a downloaded file (saved from the source at download
     * time, or found by opening/ending detection) that the video has none of yet.
     */
    private suspend fun setupDownloadSegments(source: EpisodeSegment.Source) {
        if (player.isExiting) return
        val video = viewModel.currentVideo.value ?: return
        val episodeId = viewModel.currentEpisode.value?.id ?: return
        val existingTypes = video.timestamps.map { it.type }.toSet() + viewModel.chapters.value.map { it.chapterType }
        val stamps = downloadSegmentStamps.forVideo(episodeId, video, existingTypes, source)
            .map { it.copy(name = it.type.getStringRes()?.let(::stringResource) ?: "") }
            .takeIf { it.isNotEmpty() }
            ?: return
        // The player may have closed or moved on to another video while the segments were read
        if (
            player.isExiting ||
            viewModel.currentEpisode.value?.id != episodeId ||
            viewModel.currentVideo.value != video
        ) {
            return
        }
        viewModel.updateChapters(
            ChapterUtils.mergeChapters(
                currentChapters = viewModel.chapters.value,
                stamps = stamps,
                duration = mpv.getPropertyInt("duration"),
            ),
        )
        viewModel.setChapter(viewModel.pos.value)
    }

    private fun setMpvOptions() {
        if (player.isExiting) return
        val video = viewModel.currentVideo.value ?: return

        // Only check for `MPV_ARGS_TAG` on downloaded videos
        if (listOf("file", "content", "data").none { video.videoUrl.startsWith(it) }) {
            return
        }

        try {
            val metadata = Json.decodeFromString<Map<String, String>>(
                mpv.getPropertyString("metadata") ?: return,
            )

            val opts = metadata[Video.MPV_ARGS_TAG]
                ?.split(";")
                ?.map { it.split("=", limit = 2) }
                ?: return

            opts.forEach { (option, value) ->
                mpv.setPropertyString(option, value)
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to read video metadata" }
        }
    }

    private fun setupTracks() {
        if (player.isExiting) return
        viewModel.isLoadingTracks.update { _ -> true }

        val audioTracks = viewModel.currentVideo.value?.audioTracks?.takeIf { it.isNotEmpty() }
        val subtitleTracks = viewModel.currentVideo.value?.subtitleTracks?.takeIf { it.isNotEmpty() }

        // If no external audio or subtitle tracks are present, loadTracks() won't be
        // called and we need to call onFinishLoadingTracks() manually
        if (audioTracks == null && subtitleTracks == null) {
            viewModel.onFinishLoadingTracks()
            return
        }

        // Each track is downloaded before the next one and the video waits paused meanwhile, which
        // takes a while when a source offers dozens of subtitles: that time isn't a stall.
        viewModel.suspendStallWatchdog()
        try {
            audioTracks?.forEach { audio ->
                executeMPVCommand(arrayOf("audio-add", proxiedTrackUrl(audio.url), "auto", audio.lang))
            }
            subtitleTracks?.forEach { sub ->
                executeMPVCommand(arrayOf("sub-add", sub.url, "auto", sub.lang))
            }
        } finally {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) viewModel.resumeStallWatchdog()
        }

        viewModel.isLoadingTracks.update { _ -> false }
    }

    // An HLS audio track needs the same playlist fixes as the video (disguised segment names), so it
    // goes through the proxy whenever the video did.
    private fun proxiedTrackUrl(url: String): String {
        if (viewModel.videoCachePlaybackId != viewModel.playbackId || !url.startsWith("http")) return url
        return VideoCacheProxy.shared(applicationContext)?.proxyUrl(url) ?: url
    }

    private fun setupChapters() {
        if (player.isExiting) return

        val timestamps = viewModel.currentVideo.value?.timestamps?.takeIf { it.isNotEmpty() }
            ?.map { timestamp ->
                if (timestamp.name.isEmpty() && timestamp.type != ChapterType.Other) {
                    timestamp.copy(
                        name = timestamp.type.getStringRes()?.let(::stringResource) ?: "",
                    )
                } else {
                    timestamp
                }
            }
            ?: return

        viewModel.updateChapters(
            ChapterUtils.mergeChapters(
                currentChapters = viewModel.chapters.value,
                stamps = timestamps,
                duration = mpv.getPropertyInt("duration"),
            ),
        )
        viewModel.setChapter(viewModel.pos.value)
    }

    private fun setMpvMediaTitle() {
        if (player.isExiting) return
        val anime = viewModel.currentAnime.value ?: return
        val episode = viewModel.currentEpisode.value ?: return

        // Write to mpv table
        mpv.setPropertyString("user-data/current-anime/episode-title", episode.name)

        val epNumber = episode.episode_number.let { number ->
            if (ceil(number) == floor(number)) number.toInt() else number
        }.toString().padStart(2, '0')

        val title = stringResource(
            AYMR.strings.mpv_media_title,
            anime.title,
            epNumber,
            episode.name,
        )

        mpv.setPropertyString("force-media-title", title)
    }

    private fun endFile(eofReached: Boolean) {
        if (!eofReached) return

        // A completed local file should restart from the beginning when opened again.
        viewModel.currentVideo.value?.videoUrl
            ?.takeIf { it.startsWith("content://", ignoreCase = true) || it.startsWith("file://", ignoreCase = true) }
            ?.let(viewModel::clearLocalVideoResumePosition)

        // Local files use MPV's own playlist. Do not let the anime episode autoplay
        // preference redirect playback when the final local file reaches EOF.
        if (localPlaybackQueue.isNotEmpty()) {
            viewModel.setIsStopped(true)
            return
        }

        if (playerPreferences.autoplayEnabled().get()) {
            viewModel.changeEpisode(previous = false, autoPlay = true)
        }
    }

        override fun dispatchTouchEvent(event: android.view.MotionEvent?): Boolean {
        if (event == null) return super.dispatchTouchEvent(event)

        if (isInPictureInPictureMode) {
            if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                val now = System.currentTimeMillis()
                if (now - lastTapTime < 300) {
                    mpv.command("cycle", "pause")
                    lastTapTime = 0L
                    return true
                }
                lastTapTime = now
            }
            return super.dispatchTouchEvent(event)
        }
        return super.dispatchTouchEvent(event)
    }
}

