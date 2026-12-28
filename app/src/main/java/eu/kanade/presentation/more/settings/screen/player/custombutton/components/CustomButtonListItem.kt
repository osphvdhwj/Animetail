package eu.kanade.presentation.more.settings.screen.player.custombutton.components

import eu.kanade.presentation.design.DS

import eu.kanade.presentation.design.bouncyClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import sh.calvin.reorderable.ReorderableCollectionItemScope
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ReorderableCollectionItemScope.CustomButtonListItem(
    customButton: CustomButton,
    isFavorite: Boolean,
    onTogglePrimary: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onEdit),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = DS.Spacing.sm)
                .padding(
                    start = DS.Spacing.sm,
                    end = DS.Spacing.lg,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.DragHandle,
                contentDescription = null,
                modifier = Modifier
                    .padding(DS.Spacing.lg)
                    .draggableHandle(),
            )

            Text(
                text = customButton.name,
                modifier = Modifier.weight(1f),
            )

            val starColor = Color(0xFFFDD835)
            val starImage = if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarOutline
            AppIconButton(onClick = onTogglePrimary) {
                Icon(
                    imageVector = starImage,
                    tint = starColor,
                    contentDescription = null,
                )
            }
            AppIconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(MR.strings.action_edit),
                )
            }
            AppIconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(MR.strings.action_delete),
                )
            }
        }

        Text(
            text = customButton.content,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(
                    bottom = DS.Spacing.lg,
                    start = DS.Spacing.lg,
                    end = DS.Spacing.lg,
                ),
        )
        HorizontalDivider()
    }
}
