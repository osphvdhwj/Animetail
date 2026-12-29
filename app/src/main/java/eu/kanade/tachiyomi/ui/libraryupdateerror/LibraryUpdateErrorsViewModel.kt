package eu.kanade.tachiyomi.ui.libraryupdateerror

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.tachiyomi.data.library.LibraryUpdateError
import eu.kanade.tachiyomi.data.library.LibraryUpdateErrorLog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class LibraryUpdateErrorsViewModel(
    private val errorLog: LibraryUpdateErrorLog,
    getLibraryAnime: GetLibraryAnime,
    getLibraryManga: GetLibraryManga,
) : ViewModel() {

    /** Null until the library is known, so entries removed from it are not shown. */
    val groups: StateFlow<List<LibraryUpdateErrorGroup>?> =
        combine(
            errorLog.errors,
            getLibraryAnime.subscribe(),
            getLibraryManga.subscribe(),
        ) { errors, animeRows, mangaRows ->
            val animeIds = animeRows.mapTo(HashSet()) { it.id }
            val mangaIds = mangaRows.mapTo(HashSet()) { it.id }
            val listedErrors = errors.filter { error ->
                when (error.type) {
                    LibraryUpdateError.EntryType.ANIME -> {
                        error.entryId in animeIds || error.parentId in animeIds
                    }

                    LibraryUpdateError.EntryType.MANGA -> error.entryId in mangaIds
                }
            }
            groupUpdateErrors(listedErrors)
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun clear() = errorLog.clear()
}
