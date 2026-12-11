package eu.kanade.presentation.category.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import eu.kanade.presentation.design.bouncyPress
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun CategoryFloatingActionButton(
    @Suppress("UNUSED_PARAMETER") lazyListState: LazyListState,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") onPreloadDefaults: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    FloatingActionButton(
        onClick = onCreate,
        interactionSource = interactionSource,
        modifier = modifier.bouncyPress(interactionSource = interactionSource),
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = stringResource(MR.strings.action_add),
        )
    }
}
