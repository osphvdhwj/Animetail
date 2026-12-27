package tachiyomi.presentation.widget.entries.anime

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.LifecycleCoroutineScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.security.SecurityPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.updates.anime.interactor.GetAnimeUpdates

@Inject
class AnimeWidgetManager(
    private val getUpdates: GetAnimeUpdates,
    private val securityPreferences: SecurityPreferences,
) {

    context(context: Context)
    fun init(scope: LifecycleCoroutineScope) {
        combine(
            getUpdates.subscribe(
                seen = false,
                after = BaseAnimeUpdatesGridGlanceWidget.DateLimit.toEpochMilliseconds(),
            ),
            securityPreferences.useAuthenticator.changes(),
            transform = { a, b -> a to b },
        )
            .distinctUntilChanged { old, new ->
                old.second == new.second &&
                    old.first.map { it.episodeId }.toSet() == new.first.map { it.episodeId }.toSet()
            }
            .onEach {
                withContext(Dispatchers.Main) {
                    updateGlanceWidget(context, "Anime updates") {
                        AnimeUpdatesGridGlanceWidget().updateAll(context)
                    }
                    updateGlanceWidget(context, "Anime updates cover") {
                        AnimeUpdatesGridCoverScreenGlanceWidget().updateAll(context)
                    }
                }
            }
            .flowOn(Dispatchers.IO)
            .launchIn(scope)
    }
}


private suspend fun updateGlanceWidget(
    context: Context,
    name: String,
    update: suspend () -> Unit,
) {
    try {
        update()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        context.logcat(LogPriority.ERROR, e) { "Failed to update $name widget" }
    }
}
