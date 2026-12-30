package eu.kanade.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.glassSurface
import tachiyomi.presentation.core.components.InWindowOverlay
import tachiyomi.presentation.core.components.LocalInWindowOverlayHost
import tachiyomi.presentation.core.components.material.AlertDialogContent
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.iosStandardSpec
import tachiyomi.presentation.core.design.iosTapSpec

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
        val iosConfig = LocalIosMode.current
        var appeared by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { appeared = true }
        val scale by animateFloatAsState(
            targetValue = if (!iosConfig.motionActive || appeared) 1f else 0.92f,
            animationSpec = if (iosConfig.motionActive) iosStandardSpec() else iosTapSpec(),
            label = "alert_dialog_scale",
        )
        val alpha by animateFloatAsState(
            targetValue = if (!iosConfig.motionActive || appeared) 1f else 0f,
            animationSpec = if (iosConfig.motionActive) iosTapSpec() else iosStandardSpec(),
            label = "alert_dialog_alpha",
        )
        Surface(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .glassSurface(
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
