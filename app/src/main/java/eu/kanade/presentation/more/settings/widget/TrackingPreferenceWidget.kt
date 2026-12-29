package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyClickable
import eu.kanade.presentation.more.settings.LocalPreferenceHighlighted
import eu.kanade.presentation.track.components.TrackLogoIcon
import eu.kanade.tachiyomi.data.track.Tracker
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun TrackingPreferenceWidget(
    modifier: Modifier = Modifier,
    tracker: Tracker,
    isLoggedIn: Boolean,
    onClick: (() -> Unit)? = null,
) {
    val highlighted = LocalPreferenceHighlighted.current
    Box(modifier = Modifier.highlightBackground(highlighted)) {
        Row(
            modifier = modifier
                .bouncyClickable(
                    enabled = onClick != null,
                    pressedScale = 0.985f,
                    shape = RectangleShape,
                    onClick = { onClick?.invoke() },
                )
                .fillMaxWidth()
                .padding(horizontal = PrefsHorizontalPadding, vertical = DS.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackLogoIcon(tracker)
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = tracker.name,
                    modifier = Modifier.padding(horizontal = DS.Spacing.lg),
                    maxLines = 1,
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = DS.TypeScale.settingsTitle,
                    fontWeight = FontWeight.Medium,
                )
                val displayName = tracker.getDisplayUsername()
                if (isLoggedIn && displayName.isNotBlank()) {
                    Text(
                        text = displayName,
                        modifier = Modifier.padding(horizontal = DS.Spacing.lg),
                        maxLines = 1,
                        style = MaterialTheme.typography.bodyMedium,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isLoggedIn) {
                Icon(
                    imageVector = Icons.Rounded.Done,
                    modifier = Modifier
                        .padding(DS.Spacing.xs)
                        .size(DS.Spacing.xxxl),
                    tint = Color(0xFF4CAF50),
                    contentDescription = stringResource(MR.strings.login_success),
                )
            }
        }
    }
}
