package eu.kanade.tachiyomi.ui.main

import android.animation.ValueAnimator
import android.app.Activity
import android.app.Application
import android.net.Uri
import android.app.SearchManager
import android.app.assist.AssistContent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.Movie
import eu.kanade.presentation.components.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import dev.chrisbanes.haze.hazeSource
import tachiyomi.presentation.core.design.LocalHazeState
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.core.animation.doOnEnd
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import animetail.feature.mpvfiles.MpvConfig
import dev.zacsweers.metro.Inject
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.domain.source.manga.interactor.GetMangaIncognitoState
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.AppStateBanners
import eu.kanade.presentation.components.DownloadedOnlyBannerBackgroundColor
import eu.kanade.presentation.components.IncognitoModeBannerBackgroundColor
import eu.kanade.presentation.components.IndexingBannerBackgroundColor
import eu.kanade.presentation.components.libraryprogress.LibraryProgressBannerBackgroundColor
import eu.kanade.presentation.more.AppMigratingScreen
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreDeepLinkEvent
import eu.kanade.presentation.more.settings.screen.openSettings
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.core.common.Constants
import eu.kanade.tachiyomi.data.cache.ChapterCache
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadCache
import eu.kanade.tachiyomi.data.library.LibraryJobCanceller
import eu.kanade.tachiyomi.data.library.LibraryJobProgress
import eu.kanade.tachiyomi.data.notification.NotificationReceiver
import eu.kanade.tachiyomi.data.player.service.HttpServerService
import eu.kanade.tachiyomi.data.updater.AppUpdateChecker
import eu.kanade.tachiyomi.data.updater.RELEASE_URL
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.deeplink.DeepLinkScreenType
import eu.kanade.tachiyomi.ui.home.TabEvent
import eu.kanade.tachiyomi.ui.player.ExternalIntents
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.player.cast.CastProgressSync
import eu.kanade.tachiyomi.ui.player.cast.components.CastBubble
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.isNavigationBarNeedsScrim
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.system.requiresTabletUi
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.system.updaterEnabled
import eu.kanade.tachiyomi.util.view.setComposeContent
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import mihon.core.metro.metroGraph
import mihon.core.migration.Migrator
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.AnimeTrackInfoDialogRoute
import mihon.core.navigation.AssistContentManager
import mihon.core.navigation.BrowseAnimeSourceRoute
import mihon.core.navigation.BrowseMangaSourceRoute
import mihon.core.navigation.DeepLinkAnimeRoute
import mihon.core.navigation.DeepLinkMangaRoute
import mihon.core.navigation.EpisodeOptionsDialogRoute
import mihon.core.navigation.ExtensionStoresRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.HomeRoute
import mihon.core.navigation.LocalAssistContentManager
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.MangaTrackInfoDialogRoute
import mihon.core.navigation.Navigator
import mihon.core.navigation.NavigatorDisplay
import mihon.core.navigation.NewUpdateRoute
import mihon.core.navigation.OnboardingRoute
import mihon.core.navigation.RestoreBackupRoute
import mihon.core.navigation.StorageRoute
import mihon.core.navigation.SupportUsRoute
import mihon.core.navigation.appEntries
import mihon.core.navigation.rememberNavigator
import mihon.core.navigation.rememberOverlaySheetSceneStrategy
import mihon.core.navigation.rememberTwoPaneSettingsSceneStrategy
import mihon.data.cache.ChapterCache
import mihon.domain.database.repository.DatabaseRepository
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.OpenInNew
import mihon.icons.materialsymbols.rounded.VolunteerActivism
import mihon.presentation.core.util.isTabletUi
import soup.compose.material.motion.animation.materialSharedAxisX
import soup.compose.material.motion.animation.rememberSlideDistance
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.util.collectAsState
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlin.time.times

class MainActivity : BaseActivity() {

    private val graph: AppGraph by lazy { metroGraph() }

    private var tabletUiLayout = false

    override fun attachBaseContext(newBase: Context) {
        tabletUiLayout = newBase.resources.configuration.requiresTabletUi(newBase.appGraph.uiPreferences)
        super.attachBaseContext(newBase)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The tablet layout is fixed in the base context when the activity attaches, so a rotation
        // that flips it would leave the wrong one. Recreating only then keeps a plain rotation (like
        // coming back from the landscape player) from rebuilding the whole screen.
        if (newConfig.requiresTabletUi(appGraph.uiPreferences) != tabletUiLayout) {
            recreate()
        }
    }

    @Inject lateinit var libraryPreferences: LibraryPreferences

    @Inject lateinit var libraryJobProgress: LibraryJobProgress

    @Inject lateinit var preferences: BasePreferences

    @Inject lateinit var animeDownloadCache: AnimeDownloadCache

    @Inject lateinit var downloadCache: MangaDownloadCache

    @Inject lateinit var chapterCache: ChapterCache

    @Inject lateinit var databaseRepository: DatabaseRepository

    private val isAppMigrating = MutableStateFlow(Migrator.isRunning)
    private val didMigration = MutableStateFlow(false)

    @Inject lateinit var getAnimeIncognitoState: GetAnimeIncognitoState

    @Inject lateinit var getMangaIncognitoState: GetMangaIncognitoState

    @Inject lateinit var animeExtensionManager: AnimeExtensionManager

    @Inject lateinit var mangaExtensionManager: MangaExtensionManager

    // To be checked by splash screen. If true then splash screen will be removed.
    var ready = false

    private var navigator: Navigator? = null
    private var pendingVideoUri by mutableStateOf<Uri?>(null)

    // AM -->
    @Inject lateinit var mpvConfig: MpvConfig
    // <-- AM

    override fun onCreate(savedInstanceState: Bundle?) {
        registerSecureActivity(this)
        val isLaunch = savedInstanceState == null

        // Install the system splash before dependency injection or other app initialization.
        // This lets Android cover the full launch path instead of showing a blank window first.
        val splashScreen = if (isLaunch) installSplashScreen() else null

        super.onCreate(savedInstanceState)
        graph.inject(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        lifecycleScope.launch {
            didMigration.value = Migrator.awaitAndRelease()
            isAppMigrating.value = false
        }
        // Uncaught on purpose: a failed database migration otherwise leaves the migrating screen up for good,
        // while the crash screen tells what went wrong and lets the logs be shared
        lifecycleScope.launch { databaseRepository.awaitOpen() }

        // Do not let the launcher create a new activity http://stackoverflow.com/questions/16283079
        if (!isTaskRoot) {
            finish()
            return
        }

        setComposeContent {
            androidx.compose.runtime.SideEffect {
                if (!ready) ready = true
            }
            val context = LocalContext.current

            var incognito by remember { mutableStateOf(false) }
            var incognitoAnime by remember { mutableStateOf(false) }
            val downloadOnly by preferences.downloadedOnly.collectAsState()
            val indexing by downloadCache.isInitializing.collectAsState()
            val indexingAnime by animeDownloadCache.isInitializing.collectAsState()
            val showProgressBanner by libraryPreferences.showProgressBanner.collectAsState()
            val progressBannerStyle by libraryPreferences.progressBannerStyle.collectAsState()
            val progressBannerExpanded by libraryPreferences.progressBannerExpanded.collectAsState()
            val libraryJobs by libraryJobProgress.state.collectAsState()
            val progressBannerVisible = showProgressBanner && !libraryJobs.isIdle

            val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
            val statusBarBackgroundColor = when {
                progressBannerVisible -> LibraryProgressBannerBackgroundColor
                indexing || indexingAnime -> IndexingBannerBackgroundColor
                downloadOnly -> DownloadedOnlyBannerBackgroundColor
                incognito || incognitoAnime -> IncognitoModeBannerBackgroundColor
                else -> MaterialTheme.colorScheme.surface
            }
            LaunchedEffect(isLightSurface, statusBarBackgroundColor) {
                // Draw edge-to-edge and set system bars color to transparent
                val lightStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                val darkStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(
                    statusBarStyle = if (statusBarBackgroundColor.luminance() > 0.5f) lightStyle else darkStyle,
                    navigationBarStyle = if (isLightSurface) lightStyle else darkStyle,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }

            val navigator = rememberNavigator(HomeRoute)
            val twoPaneStrategy = rememberTwoPaneSettingsSceneStrategy<NavKey>()
            val overlaySheetSceneStrategy = rememberOverlaySheetSceneStrategy<NavKey>()
            val resultEventBus = rememberResultEventBus()
            val resultEventBusNavEntryDecorator = rememberResultEventBusNavEntryDecorator<NavKey>(
                resultEventBus = resultEventBus,
            )

            CompositionLocalProvider(
                LocalNavigator provides navigator,
                LocalAssistContentManager provides assistContentManager,
            ) {
                LaunchedEffect(navigator) {
                    this@MainActivity.navigator = navigator

                    if (isLaunch) {
                        // Set start screen
                        handleIntentAction(intent, navigator, resultEventBus)

                        // Reset Incognito Mode on relaunch
                        preferences.incognitoMode.set(false)
                    }
                }

                val currentRoute = navigator.current
                LaunchedEffect(currentRoute) {
                    (currentRoute as? BrowseMangaSourceRoute)?.sourceId
                        .let(getMangaIncognitoState::subscribe)
                        .collectLatest { incognito = it }
                }

                LaunchedEffect(currentRoute) {
                    (currentRoute as? BrowseAnimeSourceRoute)?.sourceId
                        .let(getAnimeIncognitoState::subscribe)
                        .collectLatest { incognitoAnime = it }
                }

                val scaffoldInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)
                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    topBar = {
                        AppStateBanners(
                            downloadedOnlyMode = downloadOnly,
                            incognitoMode = incognito || incognitoAnime,
                            indexing = indexing || indexingAnime,
                            libraryJobs = libraryJobs.takeIf { showProgressBanner },
                            progressBannerStyle = progressBannerStyle,
                            progressBannerExpanded = progressBannerExpanded,
                            onProgressBannerExpandedChange = libraryPreferences.progressBannerExpanded::set,
                            onCancelLibraryJobs = {
                                lifecycleScope.launchIO { LibraryJobCanceller.cancelUpdatesAndSync(applicationContext) }
                            },
                            modifier = Modifier.windowInsetsPadding(scaffoldInsets),
                        )
                    },
                    contentWindowInsets = scaffoldInsets,
                ) { contentPadding ->
                    // Consume insets already used by app state banners
                    Box {
                        val slideDistance = rememberSlideDistance()
                        NavigatorDisplay(
                            navigator = navigator,
                            sceneStrategies = listOf(twoPaneStrategy, overlaySheetSceneStrategy),
                            transitionSpec = { materialSharedAxisX(forward = true, slideDistance = slideDistance) },
                            popTransitionSpec = { materialSharedAxisX(forward = false, slideDistance = slideDistance) },
                            predictivePopTransitionSpec = {
                                materialSharedAxisX(forward = false, slideDistance = slideDistance)
                            },
                            entryDecorators = listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberViewModelStoreNavEntryDecorator(),
                                resultEventBusNavEntryDecorator,
                            ),
                            entryProvider = entryProvider {
                                appEntries()
                            },
                            modifier = Modifier
                                .padding(contentPadding)
                                .consumeWindowInsets(contentPadding)
                                .then(
                                    LocalHazeState.current?.let { hazeState ->
                                        Modifier.hazeSource(state = hazeState)
                                    } ?: Modifier,
                                ),
                        )
                        // Draw navigation bar scrim when needed on non-Home screens
                        if (navigator.lastItem !is HomeScreen && remember { isNavigationBarNeedsScrim() }) {
                            Spacer(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                                    .alpha(0.8f)
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                        }
                        CastBubble(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 8.dp),
                        )
                    }
                }

                // Pop source-related routes when incognito mode is turned off
                LaunchedEffect(Unit) {
                    preferences.incognitoMode.changes()
                        .drop(1)
                        .filter { !it }
                        .onEach {
                            val route = navigator.current
                            if ((
                                    route is BrowseMangaSourceRoute ||
                                        (route is MangaRoute && route.fromSource)
                                    ) ||
                                (
                                    route is BrowseAnimeSourceRoute ||
                                        (route is AnimeRoute && route.fromSource)
                                    )
                            ) {
                                navigator.popToRoot()
                            }
                        }
                        .launchIn(this)

                }

                HandleOnNewIntent(
                    context = context,
                    navigator = navigator,
                    resultEventBus = resultEventBus,
                )

                if (isLaunch) {
                    CheckForUpdates()
                }
                ShowOnboarding()
                ShowDonationCampaign()
            }

            var showChangelog by remember {
                mutableStateOf(
                    eu.kanade.tachiyomi.rust.RustCoreEngine.shouldShowChangelog(didMigration, BuildConfig.DEBUG),
                )
            }
            if (showChangelog) {
                AlertDialog(
                    onDismissRequest = { showChangelog = false },
                    title = {
                        Text(
                            text = stringResource(MR.strings.updated_version, BuildConfig.VERSION_NAME),
                        )
                    },
                    dismissButton = {
                        TextButton(onClick = { openInBrowser(RELEASE_URL) }) {
                            Text(text = stringResource(MR.strings.whats_new))
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showChangelog = false }) {
                            Text(text = stringResource(MR.strings.action_ok))
                        }
                    },
                )
            }

            val videoUriToImport = pendingVideoUri
            if (videoUriToImport != null) {
                val filename = remember(videoUriToImport) { getFileName(context, videoUriToImport) }
                AlertDialog(
                    onDismissRequest = { pendingVideoUri = null },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Movie,
                            contentDescription = null,
                        )
                    },
                    title = { Text(text = "Video File") },
                    text = {
                        Column {
                            Text(text = filename, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Would you like to play this video now in Animetail Player?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingVideoUri = null }) {
                            Text(text = "Cancel")
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            val intent = eu.kanade.tachiyomi.ui.player.PlayerActivity.newFileIntent(context, videoUriToImport, filename)
                            context.startActivity(intent)
                            pendingVideoUri = null
                        }) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Play Video")
                        }
                    },
                )
            }
        }

        val startTime = System.currentTimeMillis()
        splashScreen?.setKeepOnScreenCondition {
            val elapsed = System.currentTimeMillis() - startTime
            eu.kanade.tachiyomi.rust.RustCoreEngine.evaluateSplashKeepOnScreen(elapsed, ready)
        }
        setSplashScreenExitAnimation(splashScreen)

        if (isLaunch && libraryPreferences.autoClearItemCache.get()) {
            lifecycleScope.launchIO {
                chapterCache.clear()
            }
        }

        externalPlayerResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result: ActivityResult ->
            if (result.resultCode == Activity.RESULT_OK) {
                val animeId = savedInstanceState?.getLong(SAVED_STATE_ANIME_KEY)
                val episodeId = savedInstanceState?.getLong(SAVED_STATE_EPISODE_KEY)

                lifecycleScope.launch {
                    if (animeId != null && episodeId != null) {
                        ExternalIntents.externalIntents.initAnime(animeId, episodeId)
                    }

                    ExternalIntents.externalIntents.onActivityResult(this@MainActivity, result.data)
                }
            }
        }
    }

    override fun reportFullyDrawn() {
        try {
            super.reportFullyDrawn()
        } catch (e: SecurityException) {
            // Some Samsung Android 9 to 11 builds deny the platform's fully drawn broadcast
            // and the report only feeds startup metrics, so it shouldn't crash the app
            logcat(LogPriority.WARN, e)
        }
    }

    override fun onProvideAssistContent(outContent: AssistContent) {
        super.onProvideAssistContent(outContent)
        val navigator = navigator ?: return
        val route = navigator.routes.lastOrNull {
            it !is MangaTrackInfoDialogRoute &&
                it !is AnimeTrackInfoDialogRoute &&
                it !is EpisodeOptionsDialogRoute
        } ?: return
        assistContentManager.urlFor(route, navigator.routes)?.let { outContent.webUri = it.toUri() }
    }

    @Composable
    private fun HandleOnNewIntent(
        context: Context,
        navigator: Navigator,
        resultEventBus: ResultEventBus,
    ) {
        LaunchedEffect(Unit) {
            callbackFlow {
                val componentActivity = context as ComponentActivity
                val consumer = Consumer<Intent> { trySend(it) }
                componentActivity.addOnNewIntentListener(consumer)
                awaitClose { componentActivity.removeOnNewIntentListener(consumer) }
            }
                .collectLatest { handleIntentAction(it, navigator, resultEventBus) }
        }
    }

    @Composable
    private fun CheckForUpdates() {
        val context = LocalContext.current
        val navigator = LocalNavigator.current

        // App updates
        LaunchedEffect(Unit) {
            if (updaterEnabled) {
                try {
                    val result = context.appGraph.updateChecker.checkForUpdate()
                    if (
                        result is GetApplicationRelease.Result.NewUpdate &&
                        navigator.routes.none { it is NewUpdateRoute }
                    ) {
                        val updateRoute = NewUpdateRoute(
                            versionName = result.release.version,
                            changelogInfo = result.release.info,
                            releaseLink = result.release.releaseLink,
                            downloadLink = result.release.downloadLink,
                        )
                        navigator.push(updateRoute)
                    }
                } catch (e: Exception) {
                    logcat(LogPriority.ERROR, e)
                }
            }
        }

        // Extensions updates
        LaunchedEffect(Unit) {
            animeExtensionManager.checkForUpdates()
            mangaExtensionManager.checkForUpdates()
        }
    }

    @Composable
    private fun ShowOnboarding() {
        val navigator = LocalNavigator.current

        LaunchedEffect(Unit) {
            if (!preferences.shownOnboardingFlow.get() && OnboardingRoute !in navigator.routes) {
                navigator.push(OnboardingRoute)
            }
        }
    }

    @Composable
    private fun ShowDonationCampaign() {
        // Support Us / Donation Campaign completely removed
    }

    /**
     * Sets custom splash screen exit animation on devices prior to Android 12.
     *
     * When custom animation is used, status and navigation bar color will be set to transparent and will be restored
     * after the animation is finished.
     */
    @Suppress("Deprecation")
    private fun setSplashScreenExitAnimation(splashScreen: SplashScreen?) {
        val root = findViewById<View>(android.R.id.content)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && splashScreen != null) {
            window.statusBarColor = Color.TRANSPARENT
            window.navigationBarColor = Color.TRANSPARENT

            splashScreen.setOnExitAnimationListener { splashProvider ->
                // For some reason the SplashScreen applies (incorrect) Y translation to the iconView
                splashProvider.iconView.translationY = 0F

                val activityAnim = ValueAnimator.ofFloat(1F, 0F).apply {
                    interpolator = LinearOutSlowInInterpolator()
                    duration = SPLASH_EXIT_ANIM_DURATION
                    addUpdateListener { va ->
                        val value = va.animatedValue as Float
                        root.translationY = value * 16.dpToPx
                    }
                }

                val splashAnim = ValueAnimator.ofFloat(1F, 0F).apply {
                    interpolator = FastOutSlowInInterpolator()
                    duration = SPLASH_EXIT_ANIM_DURATION
                    addUpdateListener { va ->
                        val value = va.animatedValue as Float
                        splashProvider.view.alpha = value
                    }
                    doOnEnd {
                        splashProvider.remove()
                    }
                }

                activityAnim.start()
                splashAnim.start()
            }
        }
    }

    private fun handleIntentAction(intent: Intent, navigator: Navigator): Boolean {
        val shortcutKind = when (intent.action) {
            Constants.SHORTCUT_ANIMELIB -> 1
            Constants.SHORTCUT_DISCOVER -> 2
            Constants.SHORTCUT_LIBRARY -> 3
            Constants.SHORTCUT_MANGA -> 4
            Constants.SHORTCUT_ANIME -> 5
            Constants.SHORTCUT_UPDATES -> 6
            Constants.SHORTCUT_HISTORY -> 7
            Constants.SHORTCUT_SOURCES -> 8
            Constants.SHORTCUT_ANIMEEXTENSIONS -> 9
            Constants.SHORTCUT_EXTENSIONS -> 10
            Constants.SHORTCUT_DOWNLOADS -> 11
            Constants.SHORTCUT_ANIME_DOWNLOADS -> 12
            else -> 0
        }
        val act = intent.action.orEmpty()
        val isCustomSearch = act == INTENT_SEARCH || act == INTENT_ANIMESEARCH
        val query = if (isCustomSearch) {
            intent.getStringExtra(INTENT_SEARCH_QUERY).orEmpty()
        } else {
            (intent.getStringExtra(SearchManager.QUERY) ?: intent.getStringExtra(Intent.EXTRA_TEXT)).orEmpty()
        }
        val filter = intent.getStringExtra(INTENT_SEARCH_FILTER).orEmpty()
        val searchType = intent.getStringExtra(INTENT_SEARCH_TYPE).orEmpty()
        val hasVideoExt = eu.kanade.tachiyomi.ui.player.PlayerPermissionHelper.isVideoFile(intent.data?.path)

        val res = eu.kanade.tachiyomi.rust.RustCoreEngine.resolveMainIntent(
            action = act,
            mimeType = intent.type.orEmpty(),
            dataScheme = intent.data?.scheme.orEmpty(),
            dataHost = intent.data?.host.orEmpty(),
            dataUri = intent.data?.toString().orEmpty(),
            hasVideoExt = hasVideoExt,
            shortcutKind = shortcutKind,
            hasMangaExtra = intent.extras?.containsKey(Constants.MANGA_EXTRA) == true,
            hasAnimeExtra = intent.extras?.containsKey(Constants.ANIME_EXTRA) == true,
            searchQuery = query,
            searchFilter = filter,
            searchType = searchType,
        )

        if (res.opCode == 1) {
            val videoUri = if (intent.action == Intent.ACTION_SEND) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            } else {
                intent.data
            }
            if (videoUri != null) {
                val playerIntent = eu.kanade.tachiyomi.ui.player.PlayerActivity.newFileIntent(this, videoUri)
                startActivity(playerIntent)
                ready = true
                return true
            }
        }

        val notificationId = intent.getIntExtra("notificationId", -1)
        if (notificationId > -1) {
            NotificationReceiver.dismissNotification(
                applicationContext,
                notificationId,
                intent.getIntExtra("groupId", 0),
            )
        }

        val tabToOpen = when (res.opCode) {
            0 -> return false
            2 -> {
                if (res.args.firstOrNull() == "1") {
                    val idToOpen = intent.extras?.getLong(Constants.ANIME_EXTRA) ?: return false
                    navigator.popUntilRoot()
                    HomeScreen.Tab.AnimeLib(idToOpen)
                } else {
                    HomeScreen.Tab.AnimeLib()
                }
            }
            3 -> HomeScreen.Tab.Discover
            4 -> {
                if (res.args.firstOrNull() == "1") {
                    val idToOpen = intent.extras?.getLong(Constants.MANGA_EXTRA) ?: return false
                    navigator.popUntilRoot()
                    HomeScreen.Tab.Library(idToOpen)
                } else {
                    HomeScreen.Tab.Library()
                }
            }
            5 -> HomeScreen.Tab.Updates
            6 -> HomeScreen.Tab.History
            7 -> HomeScreen.Tab.Browse(
                res.args.getOrNull(0) == "1",
                res.args.getOrNull(1) == "1",
            )
            8 -> {
                navigator.popUntilRoot()
                HomeScreen.Tab.More(toDownloads = true)
            }
            9 -> {
                val stype = res.args.getOrNull(0) ?: "ANIME"
                val q = res.args.getOrNull(1) ?: ""
                if (q.isNotEmpty()) {
                    navigator.popUntilRoot()
                    when (DeepLinkScreenType.valueOf(stype)) {
                        DeepLinkScreenType.MANGA -> {
                            navigator.push(GlobalMangaSearchScreen(q))
                            navigator.push(DeepLinkMangaScreen(q))
                        }
                        DeepLinkScreenType.ANIME -> {
                            navigator.push(GlobalAnimeSearchScreen(q))
                            navigator.push(DeepLinkAnimeScreen(q))
                        }
                    }
                }
                null
            }
            10 -> {
                val q = res.args.getOrNull(0) ?: ""
                val f = res.args.getOrNull(1)?.ifEmpty { null }
                if (q.isNotEmpty()) {
                    navigator.popUntilRoot()
                    navigator.push(GlobalMangaSearchScreen(q, f))
                }
                null
            }
            11 -> {
                val q = res.args.getOrNull(0) ?: ""
                val f = res.args.getOrNull(1)?.ifEmpty { null }
                if (q.isNotEmpty()) {
                    navigator.popUntilRoot()
                    navigator.push(GlobalAnimeSearchScreen(q, f))
                }
                null
            }
            12 -> {
                val uriStr = res.args.getOrNull(0).orEmpty()
                if (uriStr.isNotEmpty()) {
                    navigator.popUntilRoot()
                    navigator.push(RestoreBackupScreen(uriStr))
                }
                null
            }
            13 -> {
                intent.data?.getQueryParameter("url")?.let { repoUrl ->
                    navigator.popUntilRoot()
                    navigator.push(ExtensionStoresScreen(isManga = true, url = repoUrl))
                }
                null
            }
            14 -> {
                intent.data?.getQueryParameter("url")?.let { repoUrl ->
                    navigator.popUntilRoot()
                    navigator.push(ExtensionStoresScreen(isManga = false, url = repoUrl))
                }
                null
            }
            else -> null
        }

        if (tabToOpen != null) {
            resultEventBus.sendResult<TabEvent>(tabToOpen)
        }

        ready = true
        return true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        ExternalIntents.externalIntents(this).animeId?.let {
            outState.putLong(SAVED_STATE_ANIME_KEY, it)
        }
        ExternalIntents.externalIntents(this).episodeId?.let {
            outState.putLong(SAVED_STATE_EPISODE_KEY, it)
        }
    }

    // AM -->
    override fun onResume() {
        super.onResume()
        mpvConfig.copyFiles()
    }


    // <-- AM

    companion object {
        const val INTENT_SEARCH = "eu.kanade.tachiyomi.SEARCH"
        const val INTENT_ANIMESEARCH = "eu.kanade.tachiyomi.ANIMESEARCH"
        const val INTENT_SEARCH_QUERY = "query"
        const val INTENT_SEARCH_FILTER = "filter"
        const val INTENT_SEARCH_TYPE = "type"

        const val SAVED_STATE_ANIME_KEY = "saved_state_anime_key"
        const val SAVED_STATE_EPISODE_KEY = "saved_state_episode_key"

        private var externalPlayerResult: ActivityResultLauncher<Intent>? = null

        suspend fun startPlayerActivity(
            context: Context,
            animeId: Long,
            episodeId: Long,
            extPlayer: Boolean,
            sourceId: Long? = null,
            video: Video? = null,
            hosterIndex: Int = -1,
            videoIndex: Int = -1,
            hosterList: List<Hoster>? = null,
        ) {
            if (extPlayer) {
                // Resolving the link can take seconds; the dialogs that call this close right away
                // and would cancel the launch with them.
                withContext(NonCancellable) {
                    startExternalPlayer(context, animeId, episodeId, sourceId, video)
                }
            } else {
                context.startActivity(
                    PlayerActivity.newIntent(
                        context,
                        animeId,
                        episodeId,
                        hosterList,
                        hosterIndex,
                        videoIndex,
                    ),
                )
            }
        }

        private suspend fun startExternalPlayer(
            context: Context,
            animeId: Long,
            episodeId: Long,
            sourceId: Long?,
            video: Video?,
        ) {
            withUIContext { context.toast(TLMR.strings.opening_external_player) }
            var extVideo = video
            if (extVideo != null && extVideo.usesHttpServer()) {
                val sourceId = sourceId ?: (context.appGraph.getAnime.await(animeId)?.source ?: -1L)
                val (success, port) = startHttpServerService(context, sourceId)
                if (!success) {
                    withUIContext { context.toast(AYMR.strings.http_server_start_failure) }
                    return
                }
                extVideo = extVideo.copyHttpServer(port)
            }
            val intent = try {
                ExternalIntents.newIntent(context, animeId, episodeId, extVideo)
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e)
                withUIContext { context.toast(e.message) }
                null
            } ?: return
            externalPlayerResult?.launch(intent) ?: return
        }

        suspend fun startHttpServerService(
            context: Context,
            sourceId: Long,
            timeout: Duration = 5.seconds,
        ): Pair<Boolean, Int> {
            val sourceManager = context.appGraph.animeSourceManager
            val source = sourceManager.get(sourceId) as? AnimeHttpSource
            if (source?.createHttpServer() == null) {
                return Pair(false, 0)
            }

            HttpServerService.resetIsRunning()
            context.startService(
                Intent(context, HttpServerService::class.java)
                    .putExtra(HttpServerService.EXTRA_SOURCE_ID, sourceId),
            )

            val ready = withTimeoutOrNull(timeout) {
                HttpServerService.isRunning.first { it }
            }

            return Pair(ready == true, HttpServerService.port)
        }
    }

    private fun getFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment ?: "Unknown file"
    }

    private fun injectToAnimetail(context: Context, uri: Uri, filename: String) {
        val name = filename.substringBeforeLast(".")
        val path = uri.path ?: uri.toString()
        val localDir = "/storage/emulated/0/Animetail/local/anime/$name"
        
        try {
            Runtime.getRuntime().exec(arrayOf("su", "-c", "find /storage/emulated/0/Animetail/local/anime/ -type l -mtime +1 -delete && find /storage/emulated/0/Animetail/local/anime/ -type d -empty -delete")).waitFor()
        } catch (_: Exception) {}

        try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "mkdir -p \"$localDir\" && ln -sf \"$path\" \"$localDir/$filename\""))
            val exitCode = process.waitFor()
            if (exitCode == 0) {
                context.toast("Added to Library!")
            } else {
                copyFileNatively(context, uri, localDir, filename)
            }
        } catch (e: Exception) {
            copyFileNatively(context, uri, localDir, filename)
        }
    }

    private fun copyFileNatively(context: Context, uri: Uri, destDir: String, filename: String) {
        lifecycleScope.launchIO {
            try {
                val dir = java.io.File(destDir)
                if (!dir.exists()) dir.mkdirs()
                val destFile = java.io.File(dir, filename)
                
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    java.io.FileOutputStream(destFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                withUIContext {
                    context.toast("Added to Library (Copied)!")
                }
            } catch (e: Exception) {
                withUIContext {
                    context.toast("Failed to add: ${e.message}")
                }
            }
        }
    }
}

// Splash screen
private const val SPLASH_EXIT_ANIM_DURATION = 400L // ms

private val MIGRATING_SCREEN_MIN_DURATION = 1.seconds
