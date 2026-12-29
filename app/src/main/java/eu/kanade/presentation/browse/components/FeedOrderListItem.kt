package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.Row
import tachiyomi.presentation.core.design.appearanceSurface
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowDropUp
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Splitscreen
import tachiyomi.presentation.core.components.material.ElevatedCard
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import tachiyomi.i18n.MR
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun FeedOrderListItem(
    title: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier.appearanceSurface(
            shape = DS.radiusCard,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            accentTint = MaterialTheme.colorScheme.primary,
            borderColor = DS.Surface.outline(),
            borderWidth = DS.strokeHairline,
            shadowElevation = DS.elevationNone,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = DS.Spacing.md,
                    top = DS.Spacing.md,
                    end = DS.Spacing.md,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Splitscreen,
                contentDescription = null,
            )
            Text(
                text = title,
                modifier = Modifier
                    .padding(start = DS.Spacing.md),
            )
        }
        Row {
            AppIconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
            ) {
                Icon(imageVector = Icons.Outlined.ArrowDropUp, contentDescription = null)
            }
            AppIconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
            ) {
                Icon(imageVector = Icons.Outlined.ArrowDropDown, contentDescription = null)
            }
            Spacer(modifier = Modifier.weight(1f))
            AppIconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Outlined.Delete, contentDescription = stringResource(MR.strings.action_delete))
            }
        }
    }
}

@Preview
@Composable
private fun FeedOrderListItemPreview() {
    FeedOrderListItem(
        title = "Feed 1",
        canMoveUp = true,
        canMoveDown = true,
        onMoveUp = {},
        onMoveDown = {},
        onDelete = {},
    )
}
