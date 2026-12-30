package eu.kanade.tachiyomi.ui.category

import cafe.adriel.voyager.core.model.ScreenModel
import eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryScreenModel
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryScreenModel

/**
 * Shared category screen model. Owns the anime and manga category models so the switcher and the
 * two tabs use the same state instead of separate instances.
 */
class CategoryScreenModel(
    val anime: AnimeCategoryScreenModel = AnimeCategoryScreenModel(),
    val manga: MangaCategoryScreenModel = MangaCategoryScreenModel(),
) : ScreenModel {

    override fun onDispose() {
        anime.onDispose()
        manga.onDispose()
    }
}
