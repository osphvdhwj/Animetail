package eu.kanade.presentation.category.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun CategoryFloatingActionButton(
    @Suppress("UNUSED_PARAMETER") lazyListState: LazyListState,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") onPreloadDefaults: (() -> Unit)? = null,
) {
    FloatingActionButton(
        onClick = onCreate,
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = stringResource(MR.strings.action_add),
        )
    }
}
