package eu.kanade.tachiyomi.ui.category.manga

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.util.fastMap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.category.MangaCategoryScreen
import eu.kanade.presentation.category.components.CategoryCreateDialog
import eu.kanade.presentation.category.components.CategoryDeleteDialog
import eu.kanade.presentation.category.components.CategoryRenameDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun Screen.mangaCategoryTab(): TabContent {
    val navigator = LocalNavigator.currentOrThrow
    val screenModel = rememberScreenModel { MangaCategoryScreenModel() }

    val state by screenModel.state.collectAsStateWithLifecycle()

    return TabContent(
        titleRes = AYMR.strings.label_manga,
        searchEnabled = false,
        actions = persistentListOf(
            AppBar.Action(
                title = stringResource(TLMR.strings.action_sort_alphabetically),
                icon = Icons.Outlined.SortByAlpha,
                onClick = screenModel::sortAlphabetically,
            ),
        ),
        content = { contentPadding, _ ->
            if (state is MangaCategoryScreenState.Loading) {
                LoadingScreen()
            } else {
                val successState = state as MangaCategoryScreenState.Success

                MangaCategoryScreen(
                    state = successState,
                    onClickCreate = { screenModel.showDialog(MangaCategoryDialog.Create) },
                    onClickRename = { screenModel.showDialog(MangaCategoryDialog.Rename(it)) },
                    onClickHide = screenModel::hideCategory,
                    onClickDelete = { screenModel.showDialog(MangaCategoryDialog.Delete(it)) },
                    onChangeOrder = screenModel::changeOrder,
                    onPreloadDefaults = screenModel::preloadDefaultSeparation,
                    onAddPreset = screenModel::createCategory,
                    contentPadding = contentPadding,
                )

                when (val dialog = successState.dialog) {
                    null -> {}

                    MangaCategoryDialog.Create -> {
                        CategoryCreateDialog(
                            onDismissRequest = screenModel::dismissDialog,
                            onCreate = screenModel::createCategory,
                            categories = successState.categories.fastMap { it.name }.toImmutableList(),
                            target = tachiyomi.domain.category.model.CategoryMediaTarget.MANGA,
                            onPreloadBatch = screenModel::createCategoriesBatch,
                        )
                    }

                    is MangaCategoryDialog.Rename -> {
                        CategoryRenameDialog(
                            onDismissRequest = screenModel::dismissDialog,
                            onRename = { screenModel.renameCategory(dialog.category, it) },
                            categories = successState.categories.fastMap { it.name }.toImmutableList(),
                            category = dialog.category.name,
                        )
                    }

                    is MangaCategoryDialog.Delete -> {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        CategoryDeleteDialog(
                            onDismissRequest = screenModel::dismissDialog,
                            onDelete = {
                                screenModel.deleteCategory(dialog.category.id)
                                eu.kanade.presentation.util.DataLossToast.show(
                                    context,
                                    "Deleted category \"${dialog.category.name}\"",
                                )
                            },
                            category = dialog.category.name,
                        )
                    }
                }
            }
        },
        navigateUp = navigator::pop,
    )
}
