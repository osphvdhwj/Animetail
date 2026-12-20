package eu.kanade.tachiyomi.ui.discover

import androidx.compose.runtime.Composable
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.TabOptions
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FactCheck
import eu.kanade.presentation.util.Tab as VoyagerTab

/** Tracker is a self-contained application destination inside Animetail. */
data object TrackingTab : VoyagerTab {
    private fun readResolve(): Any = TrackingTab
    val onNavReselectEvent = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val onNavDoubleTapEvent = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    fun onReselectEvent() { onNavReselectEvent.tryEmit(Unit) }
    fun onDoubleTapNav() { onNavDoubleTapEvent.tryEmit(Unit) }
    override val options: TabOptions
        @Composable
        get() = TabOptions(index = 2u, title = "Tracker", icon = rememberVectorPainter(Icons.Outlined.FactCheck))
    override suspend fun onReselect(navigator: Navigator) { onNavReselectEvent.emit(Unit) }
    @Composable
    override fun isEnabled(): Boolean = true
    @Composable
    override fun Content() {
        val navigator = cafe.adriel.voyager.navigator.LocalNavigator.currentOrThrow
        val model = rememberScreenModel { TrackingScreenModel() }
        TrackerProductShell(model, navigator)
    }
}
