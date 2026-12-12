// AM (CONNECTIONS) -->
package eu.kanade.presentation.more.settings.widget

import eu.kanade.presentation.design.bouncyClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.ConnectionsLogoIcon
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.more.settings.LocalPreferenceHighlighted
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.connections.ConnectionsService

@Composable
@Suppress("ModifierNotUsedAtRoot", "MagicNumber")
fun ConnectionsPreferenceWidget(
    service: ConnectionsService,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val highlighted = LocalPreferenceHighlighted.current
    Box(modifier = Modifier.highlightBackground(highlighted)) {
        Row(
            modifier = modifier
                .bouncyClickable(
                    enabled = onClick != null,
                    shape = DS.radiusSmall,
                    onClick = { onClick?.invoke() },
                )
                .fillMaxWidth()
                .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConnectionsLogoIcon(service)
            Text(
                text = stringResource(service.nameRes()),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DS.Spacing.md),
                maxLines = 1,
                style = MaterialTheme.typography.titleLarge,
                fontSize = TitleFontSize,
            )
            if (checked) {
                Icon(
                    imageVector = Icons.Outlined.Done,
                    modifier = Modifier
                        .padding(DS.Spacing.xs)
                        .size(DS.Size.iconLarge),
                    tint = Color(0xFF4CAF50),
                    contentDescription = stringResource(R.string.login_success),
                )
            }
        }
    }
}
// <-- AM (CONNECTIONS)
