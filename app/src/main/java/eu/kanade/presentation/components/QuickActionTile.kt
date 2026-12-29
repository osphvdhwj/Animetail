package eu.kanade.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyClickable
import tachiyomi.presentation.core.design.appearanceSurface

/**
 * Shared quick action tile using standard Material 3 surface styling.
 */
@Composable
fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        shape = DS.radiusBento,
        color = Color.Transparent,
        tonalElevation = DS.elevationNone,
        modifier = modifier
            .appearanceSurface(
                shape = DS.radiusBento,
                containerColor = DS.Surface.raised(),
                accentTint = accentColor,
                borderColor = DS.Surface.outline(),
                borderWidth = DS.strokeHairline,
                shadowElevation = DS.elevationSubtle,
            )
            .bouncyClickable(
                pressedScale = 0.97f,
                shape = DS.radiusBento,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(DS.strokeHairline, accentColor.copy(alpha = 0.28f)),
                    modifier = Modifier.size(DS.Size.controlStandard),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(DS.Size.iconMedium),
                        )
                    }
                }
                if (badgeCount > 0) {
                    Surface(
                        shape = DS.radiusPill,
                        color = accentColor,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.badgeHorizontal),
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
