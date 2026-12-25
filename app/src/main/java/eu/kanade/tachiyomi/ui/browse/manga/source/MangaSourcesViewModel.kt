package eu.kanade.tachiyomi.ui.browse.manga.source

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.source.manga.interactor.GetEnabledMangaSources
import eu.kanade.domain.source.manga.interactor.ToggleExcludeFromMangaDataSaver
import eu.kanade.domain.source.manga.interactor.ToggleMangaSource
import eu.kanade.domain.source.manga.interactor.ToggleMangaSourcePin
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.source.service.SourcePreferences.DataSaver
import eu.kanade.presentation.browse.manga.MangaSourceUiModel
import eu.kanade.tachiyomi.util.system.LAST_USED_KEY
import eu.kanade.tachiyomi.util.system.PINNED_KEY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.source.manga.model.Pin
import tachiyomi.domain.source.manga.model.Source
import java.util.TreeMap
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MangaSourcesViewModel(
    private val preferences: BasePreferences,
    private val sourcePreferences: SourcePreferences,
    private val getEnabledSources: GetEnabledMangaSources,
    private val toggleSource: ToggleMangaSource,
    private val toggleSourcePin: ToggleMangaSourcePin,
    // SY -->
    private val toggleExcludeFromMangaDataSaver: ToggleExcludeFromMangaDataSaver,
    // SY <--
) : ViewModel() {

    private val _events = Channel<Event>(Int.MAX_VALUE)
    val events = _events.receiveAsFlow()

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val enabledSources = getEnabledSources.subscribe()
        .catch {
            logcat(LogPriority.ERROR, it)
            _events.send(Event.FailedFetchingSources)
            emit(emptyList())
        }
        

    val state: StateFlow<State> = combine(
        enabledSources,
        dialog,
        sourcePreferences.dataSaver.changes(),
        sourcePreferences.browseSourceSort.changes(),
        sourcePreferences.browseSourceCollapsedSections.changes(),
    ) { sources, dialog, dataSaver, sort, collapsedSections ->
        State(
            dialog = dialog,
            isLoading = false,
            items = toSourceUiModels(sources, sort),
            collapsedSections = collapsedSections,
            sort = sort,
            dataSaverEnabled = dataSaver != DataSaver.NONE,
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    private fun toSourceUiModels(sources: List<Source>, sort: SourcePreferences.BrowseSourceSort): List<MangaSourceUiModel> {
        val map = TreeMap<String, MutableList<Source>> { d1, d2 ->
            when {
                d1 == LAST_USED_KEY && d2 != LAST_USED_KEY -> -1
                d2 == LAST_USED_KEY && d1 != LAST_USED_KEY -> 1
                d1 == PINNED_KEY && d2 != PINNED_KEY -> -1
                d2 == PINNED_KEY && d1 != PINNED_KEY -> 1
                d1 == "" && d2 != "" -> 1
                d2 == "" && d1 != "" -> -1
                else -> d1.compareTo(d2)
            }
        }
        val byLang = sources.groupByTo(map) {
            when {
                it.isUsedLast -> LAST_USED_KEY
                Pin.Actual in it.pin -> PINNED_KEY
                else -> it.lang
            }
        }

        return buildList {
            var hasDownloads = false
            for ((language, sourcesForLanguage) in byLang) {
                add(MangaSourceUiModel.Header(language))
                val sortedSources = when (sort) {
                    SourcePreferences.BrowseSourceSort.NAME -> sourcesForLanguage.sortedBy { it.name.lowercase() }
                    SourcePreferences.BrowseSourceSort.LANGUAGE -> sourcesForLanguage.sortedWith(compareBy({ it.lang }, { it.name.lowercase() }))
                    SourcePreferences.BrowseSourceSort.PINNED_FIRST -> sourcesForLanguage.sortedWith(compareByDescending<Source> { Pin.Actual in it.pin }.thenBy { it.name.lowercase() })
                }
                sortedSources.forEach { add(MangaSourceUiModel.Item(it)) }
                if (language == "other") {
                    add(MangaSourceUiModel.Downloads)
                    hasDownloads = true
                }
            }
            if (!hasDownloads) {
                add(MangaSourceUiModel.Header("other"))
                add(MangaSourceUiModel.Downloads)
            }
        }
    }

    fun setSort(sort: SourcePreferences.BrowseSourceSort) {
        sourcePreferences.browseSourceSort.set(sort)
    }

    fun toggleCollapsedSection(key: String) {
        val collapsed = sourcePreferences.browseSourceCollapsedSections.get()
        sourcePreferences.browseSourceCollapsedSections.set(if (key in collapsed) collapsed - key else collapsed + key)
    }

    fun toggleSource(source: Source) {
        toggleSource.await(source)
    }

    fun togglePin(source: Source) {
        toggleSourcePin.await(source)
    }

    // SY -->
    fun toggleExcludeFromMangaDataSaver(source: Source) {
        toggleExcludeFromMangaDataSaver.await(source)
    }
    // SY <--

    fun showSourceDialog(source: Source) {
        dialog.update { Dialog(source) }
    }

    fun closeDialog() {
        dialog.update { null }
    }

    sealed interface Event {
        data object FailedFetchingSources : Event
    }

    data class Dialog(val source: Source)

    @Immutable
    data class State(
        val dialog: Dialog? = null,
        val isLoading: Boolean = true,
        val items: List<MangaSourceUiModel> = listOf(),
        val collapsedSections: Set<String> = emptySet(),
        val sort: SourcePreferences.BrowseSourceSort = SourcePreferences.BrowseSourceSort.NAME,
        // SY -->
        val dataSaverEnabled: Boolean = false,
        // SY <--
    ) {
        val isEmpty = items.none { it is MangaSourceUiModel.Item }
    }
}
