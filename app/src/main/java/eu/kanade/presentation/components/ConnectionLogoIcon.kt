// AM (CONNECTIONS) -->
package eu.kanade.presentation.components

import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.appearanceSurface

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.connections.ConnectionsService
import tachiyomi.presentation.core.util.clickableNoIndication

@Composable
@Suppress("ModifierMissing")
fun ConnectionsLogoIcon(
    service: ConnectionsService,
    onClick: (() -> Unit)? = null,
) {
    val modifier = if (onClick != null) {
        Modifier.clickableNoIndication(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            
            .size(DS.Spacing.touchTarget)
            .appearanceSurface(
                shape = MaterialTheme.shapes.medium,
                containerColor = Color(service.getLogoColor()),
                accentTint = MaterialTheme.colorScheme.primary,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                borderWidth = 0.dp,
                shadowElevation = DS.elevationNone,
            )
            .padding(DS.Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(service.getLogo()),
            contentDescription = stringResource(service.nameRes()),
        )
    }
}
// <-- AM (CONNECTIONS)
