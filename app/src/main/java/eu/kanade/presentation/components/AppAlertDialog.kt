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
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.glassSurface
import tachiyomi.presentation.core.components.material.AlertDialogContent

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
            modifier = Modifier.glassSurface(shape = DS.radiusBento, containerColor = DS.Surface.raised(), shadowElevation = DS.elevationMedium),
            shape = DS.radiusBento,
            color = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = DS.Spacing.none,
        ) {
            AlertDialogContent(
                icon = icon,
                title = title,
                text = text ?: {},
                buttons = {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm, androidx.compose.ui.Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                },
            )
        }
    }
}
