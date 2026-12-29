package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import tachiyomi.presentation.core.components.material.AlertDialogContent
import androidx.compose.material3.AlertDialog as ComposeAlertDialog
import androidx.compose.material3.BasicAlertDialog as ComposeBasicAlertDialog
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog as ComposeDialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.appearanceSurface
import tachiyomi.presentation.core.components.consumeUnconsumedPointerEvents
import tachiyomi.presentation.core.components.InWindowOverlay
import tachiyomi.presentation.core.components.LocalInWindowOverlayHost

@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    if (LocalInWindowOverlayHost.current == null) {
        ComposeDialog(onDismissRequest, properties, content)
    } else {
        InWindowOverlay(
            visible = true,
            onDismissRequest = onDismissRequest,
            consumeBack = properties.dismissOnBackPress,
            dismissOnScrimClick = properties.dismissOnClickOutside,
        ) {
            Box(
                modifier = Modifier.fillMaxSize().imePadding().then(if (properties.usePlatformDefaultWidth) Modifier.navigationBarsPadding() else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (properties.usePlatformDefaultWidth) {
                    Box(modifier = Modifier.widthIn(max = DS.Size.dialogMaxWidth).consumeUnconsumedPointerEvents()) { content() }
                } else {
                    Box(modifier = Modifier.fillMaxSize().consumeUnconsumedPointerEvents()) { content() }
                }
            }
        }
    }
}

@Composable
fun BasicAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    if (LocalInWindowOverlayHost.current == null) {
        ComposeBasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            properties = properties,
            content = content,
        )
    } else {
        InWindowOverlay(
            visible = true,
            onDismissRequest = onDismissRequest,
            consumeBack = properties.dismissOnBackPress,
            dismissOnScrimClick = properties.dismissOnClickOutside,
        ) {
            Box(
                modifier = Modifier.fillMaxSize().imePadding().then(if (properties.usePlatformDefaultWidth) Modifier.navigationBarsPadding() else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (properties.usePlatformDefaultWidth) {
                    Box(modifier = modifier.widthIn(max = DS.Size.dialogMaxWidth).consumeUnconsumedPointerEvents()) { content() }
                } else {
                    Box(modifier = modifier.fillMaxSize().consumeUnconsumedPointerEvents()) { content() }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = DS.radiusBento,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconContentColor: Color = MaterialTheme.colorScheme.secondary,
    titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
    textContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties(),
) {
    if (LocalInWindowOverlayHost.current == null) {
        ComposeAlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier,
            dismissButton = dismissButton,
            icon = icon,
            title = title,
            text = text,
            shape = shape,
            containerColor = containerColor,
            iconContentColor = iconContentColor,
            titleContentColor = titleContentColor,
            textContentColor = textContentColor,
            tonalElevation = tonalElevation,
            properties = properties,
        )
    } else {
        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            properties = properties,
        ) {
            Surface(
                modifier = modifier
                    .widthIn(min = 280.dp, max = DS.Size.dialogMaxWidth)
                    .appearanceSurface(
                        shape = shape,
                        containerColor = containerColor,
                        accentTint = MaterialTheme.colorScheme.primary,
                        borderColor = DS.Surface.outline(),
                        borderWidth = DS.strokeNone,
                        shadowElevation = DS.elevationMedium,
                    ),
                shape = shape,
                color = Color.Transparent,
                contentColor = titleContentColor,
                tonalElevation = tonalElevation,
            ) {
                AlertDialogContent(
                    icon = icon?.let { slot ->
                        @Composable {
                            CompositionLocalProvider(
                                androidx.compose.material3.LocalContentColor provides iconContentColor,
                            ) {
                                slot()
                            }
                        }
                    },
                    title = title?.let { slot ->
                        @Composable {
                            CompositionLocalProvider(
                                androidx.compose.material3.LocalContentColor provides titleContentColor,
                            ) {
                                slot()
                            }
                        }
                    },
                    text = text?.let { slot ->
                        @Composable {
                            CompositionLocalProvider(
                                androidx.compose.material3.LocalContentColor provides textContentColor,
                            ) {
                                slot()
                            }
                        }
                    } ?: {},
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
    }
}
