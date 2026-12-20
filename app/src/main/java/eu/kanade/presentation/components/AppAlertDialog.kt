package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.glassSurface
import tachiyomi.presentation.core.components.InWindowOverlay
import tachiyomi.presentation.core.components.LocalInWindowOverlayHost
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
    val dialogContent: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.glassSurface(
                shape = DS.radiusBento,
                containerColor = DS.Surface.raised(),
                shadowElevation = DS.elevationMedium,
            ),
            shape = DS.radiusBento,
            color = Color.Transparent,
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
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                },
            )
        }
    }
    if (LocalInWindowOverlayHost.current != null) {
        InWindowOverlay(
            visible = true,
            onDismissRequest = onDismissRequest,
            consumeBack = properties.dismissOnBackPress,
            dismissOnScrimClick = properties.dismissOnClickOutside,
        ) {
            Box(
                modifier = Modifier.fillMaxSize().imePadding().navigationBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = modifier) { dialogContent() }
            }
        }
    } else {
        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            properties = properties,
        ) {
            dialogContent()
        }
    }
}
