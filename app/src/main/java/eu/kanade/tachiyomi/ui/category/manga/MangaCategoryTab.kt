package eu.kanade.tachiyomi.ui.category.manga

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import mihon.core.navigation.LocalNavigator
import eu.kanade.tachiyomi.ui.library.confirmSecretCategoryExposure
import tachiyomi.core.common.i18n.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.util.fastMap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.category.MangaCategoryScreen
import eu.kanade.presentation.category.CategorySettingsContent
import eu.kanade.presentation.category.components.CategoryCreateDialog
import eu.kanade.presentation.category.components.CategoryDeleteDialog
import eu.kanade.presentation.category.components.CategoryRenameDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun mangaCategoryTab(): TabContent {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val screenModel = metroViewModel<MangaCategoryScreenModel>()

    val state by screenModel.state.collectAsStateWithLifecycle()
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBulkDelete by remember { mutableStateOf(false) }
    val inSelection = selectedIds.isNotEmpty()
    BackHandler(enabled = inSelection) { selectedIds = emptySet() }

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
                    settingsContent = { CategorySettingsContent(isAnime = false, categories = successState.categories) },
                    onClickCreate = { screenModel.showDialog(MangaCategoryDialog.Create) },
                    onClickRename = { screenModel.showDialog(MangaCategoryDialog.Rename(it)) },
                    onClickHide = screenModel::hideCategory,
                    onClickSecret = { category ->
                        scope.launch {
                            val title = context.stringResource(TLMR.strings.action_make_category_not_secret)
                            if (confirmSecretCategoryExposure(context, category, title)) {
                                screenModel.toggleSecretCategory(category)
                            }
                        }
                    },
                    onClickDelete = { screenModel.showDialog(MangaCategoryDialog.Delete(it)) },
                    onChangeOrder = screenModel::changeOrder,
                    onPreloadDefaults = screenModel::preloadDefaultSeparation,
                    onAddPreset = screenModel::createCategory,
                    contentPadding = contentPadding,
                    selectedIds = selectedIds,
                    onToggleSelection = { category -> selectedIds = if (category.id in selectedIds) selectedIds - category.id else selectedIds + category.id },
                    onLongPressSelection = { category -> selectedIds = setOf(category.id) },
                    onClearSelection = { selectedIds = emptySet() },
                    onSelectAll = { val available = successState.categories.drop(1).filter { it.id != 0L }.map { it.id }.toSet(); selectedIds = if (selectedIds == available) emptySet() else available },
                    onBulkDelete = { showBulkDelete = true },
                )

                if (showBulkDelete) {
                    val deletableIds = selectedIds.filter { id -> id != 0L && successState.categories.firstOrNull()?.id != id }
                    AlertDialog(
                        onDismissRequest = { showBulkDelete = false },
                        title = { Text("Delete ${deletableIds.size} categories?") },
                        confirmButton = { TextButton(onClick = { deletableIds.forEach(screenModel::deleteCategory); selectedIds = emptySet(); showBulkDelete = false }) { Text(stringResource(MR.strings.action_delete)) } },
                        dismissButton = { TextButton(onClick = { showBulkDelete = false }) { Text(stringResource(MR.strings.action_cancel)) } },
                    )
                }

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
