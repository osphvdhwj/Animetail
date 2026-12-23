package eu.kanade.tachiyomi.ui.discover

import androidx.compose.runtime.Composable
import dev.zacsweers.metrox.viewmodel.metroViewModel
import mihon.core.navigation.LocalNavigator

@Composable
fun TrackingTab() {
    val navigator = LocalNavigator.current
    val model = metroViewModel<TrackingScreenModel>()
    TrackerProductShell(model, navigator)
}
