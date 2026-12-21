package eu.kanade.tachiyomi.ui.stats.manga

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.more.stats.MangaStatsScreenContent
import eu.kanade.presentation.more.stats.StatsScreenState
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun mangaStatsTab(): TabContent {
    val navigator = LocalNavigator.current

    val viewModel = metroViewModel<MangaStatsViewModel>()
    val state by viewModel.state.collectAsState()

    return TabContent(
        titleRes = AYMR.strings.label_manga,
        content = { contentPadding, _ ->
            when (val currentState = state) {
                is StatsScreenState.Loading -> {
                    LoadingScreen(Modifier.padding(contentPadding))
                }
                is StatsScreenState.SuccessManga -> {
                    MangaStatsScreenContent(
                        state = currentState,
                        paddingValues = contentPadding,
                    )
                }
                else -> {}
            }
        },
        navigateUp = navigator::pop,
    )
}
