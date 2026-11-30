package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.glassSurface
import tachiyomi.presentation.core.components.material.AlertDialogContent

/**
 * Shared frosted glass dialog matching [DS] radii, high-legibility overlay surface,
 * and specular hairline border.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        properties = properties,
    ) {
        Surface(
            shape = DS.radiusBento,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.glassSurface(
                shape = DS.radiusBento,
                containerColor = DS.Glass.containerColorOverlay(),
                borderColor = DS.Glass.borderColor(0.42f),
                borderWidth = DS.strokeHairline,
                shadowElevation = DS.elevationHigh,
            ),
        ) {
            AlertDialogContent(
                icon = icon,
                title = title,
                text = text ?: {},
                buttons = {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                },
            )
        }
    }
}
