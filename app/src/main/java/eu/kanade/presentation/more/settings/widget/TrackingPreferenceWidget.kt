package eu.kanade.presentation.more.settings.widget

import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.presentation.more.settings.LocalPreferenceHighlighted
import eu.kanade.presentation.track.components.TrackLogoIcon
import eu.kanade.tachiyomi.data.track.EnhancedTracker
import eu.kanade.tachiyomi.data.track.Tracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Done
import mihon.icons.materialsymbols.rounded.Refresh
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun TrackingPreferenceWidget(
    modifier: Modifier = Modifier,
    tracker: Tracker,
    isLoggedIn: Boolean,
    isRefreshing: Boolean,
    onClick: (() -> Unit)? = null,
) {
    val highlighted = LocalPreferenceHighlighted.current
    val scope = rememberCoroutineScope { Dispatchers.IO }
    Box(modifier = Modifier.highlightBackground(highlighted)) {
        Row(
            modifier = modifier
                .bouncyClickable(
                    enabled = onClick != null,
                    shape = DS.radiusSmall,
                    onClick = { onClick?.invoke() },
                )
                .fillMaxWidth()
                .padding(horizontal = PrefsHorizontalPadding, vertical = DS.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackLogoIcon(tracker)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DS.Spacing.lg),
            ) {
                Text(
                    text = tracker.name,
                    maxLines = 1,
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = DS.TypeScale.titleLarge,
                    fontWeight = FontWeight.Medium,
                )
                val displayName = tracker.getDisplayUsername()
                if (isLoggedIn && displayName.isNotBlank()) {
                    Text(
                        text = displayName,
                        maxLines = 1,
                        style = MaterialTheme.typography.bodyMedium,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isLoggedIn) {
                if (tracker !is EnhancedTracker) {
                    IconButton(
                        enabled = !isRefreshing,
                        onClick = {
                            scope.launch { tracker.refreshUser() }
                        },
                    ) {
                        if (!isRefreshing) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Refresh,
                                modifier = Modifier
                                    .padding(DS.Spacing.xs)
                                    .size(DS.Size.iconLarge),
                                contentDescription = stringResource(MR.strings.refresh_tracker_profile),
                            )
                        } else {
                            CircularProgressIndicator(
                                modifier = Modifier.size(DS.Size.iconMedium),
                                strokeWidth = DS.Size.progressStroke,
                            )
                        }
                    }
                }
                Icon(
                    imageVector = MaterialSymbols.Rounded.Done,
                    modifier = Modifier
                        .padding(DS.Spacing.xs)
                        .size(DS.Size.iconLarge),
                    tint = Color(0xFF4CAF50),
                    contentDescription = stringResource(MR.strings.login_success),
                )
            }
        }
    }
}
