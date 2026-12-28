package eu.kanade.tachiyomi.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.SegmentedPillOption
import eu.kanade.presentation.components.SegmentedPillSwitcher
import eu.kanade.presentation.home.HomeFeedScreen
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.ui.discover.TrackingTab
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.activity.compose.BackHandler
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import androidx.compose.runtime.collectAsState
import tachiyomi.presentation.core.util.collectAsState

data object HomeTab : Tab {
    private fun readResolve(): Any = HomeTab

object HomeTab {
    val openSettingsSheetEvent = Channel<Unit>()
    val activeSubTab = MutableStateFlow(0) // 0: For You (Feed), 1: Tracker

@Composable
fun HomeTab() {
    val screenModel = metroViewModel<HomeFeedScreenModel>()
    ResultEffect<Unit>(resultKey = TopLevelRoute.Home.reselectEventKey) {
        HomeTab.openSettingsSheetEvent.trySend(Unit)
    }

    override val options: TabOptions
        @Composable
        get() {
            return TabOptions(
                index = 0u,
                title = stringResource(MR.strings.label_home),
                icon = rememberVectorPainter(Icons.Outlined.Home),
            )
        }

    @Composable
    override fun isEnabled(): Boolean {
        val context = LocalContext.current
        val uiPreferences = remember { context.appGraph.uiPreferences }
        val showHomeTab by uiPreferences.showHomeTab.collectAsState()
        return showHomeTab
    }

    override suspend fun onReselect(navigator: Navigator) {
        if (activeSubTab.value == 1) {
            eu.kanade.tachiyomi.ui.discover.TrackingTab.onReselectEvent()
        } else if (activeSubTab.value != 0) {
            activeSubTab.value = 0
        } else {
            requestOpenSettingsSheet()
        }
    }

    @Composable
    override fun Content() {
        val subTab by activeSubTab.collectAsState()

        BackHandler(enabled = subTab != 0) {
            activeSubTab.value = 0
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (subTab) {
                0 -> {
                    val screenModel = metroViewModel<HomeFeedScreenModel>()
                    HomeFeedScreen(screenModel = screenModel)
                }
                1 -> {
                    TrackingTab.Content()
                }
            }
        }
    }
}

@Composable
fun HomeTabSwitcher(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabNavigator = LocalTabNavigator.current
    val options = remember {
        listOf(
            SegmentedPillOption(label = "For You", icon = Icons.Outlined.Home),
            SegmentedPillOption(label = "Tracker", icon = Icons.Outlined.Explore),
        )
    }

    SegmentedPillSwitcher(
        selectedIndex = selectedTab.coerceIn(0, 1),
        options = options,
        onSelect = { index ->
            if (index == 0) {
                onSelectTab(0)
                HomeTab.activeSubTab.value = 0
                if (tabNavigator != null && tabNavigator.current != HomeTab) {
                    tabNavigator.current = HomeTab
                }
            } else {
                if (selectedTab == 1) {
                    eu.kanade.tachiyomi.ui.discover.TrackingTab.onReselectEvent()
                } else {
                    onSelectTab(1)
                    HomeTab.activeSubTab.value = 1
                }
            }
        },
        modifier = modifier,
    )
}
