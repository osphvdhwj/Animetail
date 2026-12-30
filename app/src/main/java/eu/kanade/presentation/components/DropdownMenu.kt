package eu.kanade.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowRight
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.DropdownMenuItem as ComposeDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import eu.kanade.presentation.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.iosStandardSpec
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.material3.DropdownMenu as ComposeDropdownMenu
import tachiyomi.presentation.core.components.consumeUnconsumedPointerEvents
import tachiyomi.presentation.core.components.InWindowOverlay
import tachiyomi.presentation.core.components.LocalInWindowOverlayHost

private val MenuWidth = 196.dp
private val MenuMaxHeight = 360.dp

@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(8.dp, (-56).dp),
    scrollState: ScrollState = rememberScrollState(),
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val menuShape = MaterialTheme.shapes.extraSmall
    val host = LocalInWindowOverlayHost.current
    if (host == null) {
        ComposeDropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier
                .sizeIn(minWidth = MenuWidth, maxWidth = MenuWidth)
                .appearanceSurface(
                    shape = menuShape,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    borderWidth = 0.dp,
                    shadowElevation = 3.dp,
                    category = AppearanceSurfaceCategory.CONTROL,
                )
                .heightIn(max = MenuMaxHeight),
            offset = offset,
            scrollState = scrollState,
            properties = properties,
            shape = menuShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
            shadowElevation = 3.dp,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                content()
            }
        }
    } else {
        var anchorBounds by remember { mutableStateOf<Rect?>(null) }
        var menuSize by remember { mutableStateOf(IntSize.Zero) }
        val density = LocalDensity.current
        val configuration = LocalConfiguration.current
        val screenWidth = with(density) { configuration.screenWidthDp.dp.roundToPx() }
        val screenHeight = with(density) { configuration.screenHeightDp.dp.roundToPx() }
        Box(
            modifier = Modifier.onGloballyPositioned { coordinates ->
                anchorBounds = coordinates.parentLayoutCoordinates?.boundsInWindow() ?: coordinates.boundsInWindow()
            },
        )
        if (expanded && anchorBounds != null) {
            val bounds = anchorBounds!!
            val dx = with(density) { offset.x.roundToPx() }
            val dy = with(density) { offset.y.roundToPx() }
            val layoutDirection = LocalLayoutDirection.current
            val preferredX = if (layoutDirection == LayoutDirection.Ltr) {
                bounds.left.roundToInt() + dx
            } else {
                bounds.right.roundToInt() - menuSize.width - dx
            }
            val menuX = preferredX.coerceIn(0, (screenWidth - menuSize.width).coerceAtLeast(0))
            val belowY = bounds.bottom.roundToInt() + dy
            val preferredY = if (belowY + menuSize.height <= screenHeight) {
                belowY
            } else {
                bounds.top.roundToInt() - menuSize.height + dy
            }
            val menuY = preferredY.coerceIn(0, (screenHeight - menuSize.height).coerceAtLeast(0))
            val iosConfig = LocalIosMode.current
            val menuScale = remember { Animatable(if (iosConfig.motionActive) 0.88f else 1f) }
            val menuSpec = iosStandardSpec<Float>()
            LaunchedEffect(iosConfig.motionActive) {
                if (iosConfig.motionActive) {
                    menuScale.animateTo(1f, menuSpec)
                }
            }
            // iOS Mode: the menu scales out from the anchor edge, not from its center.
            val originX = if (bounds.left + bounds.width / 2f < menuX + menuSize.width / 2f) 0f else 1f
            val originY = if (bounds.bottom > menuY) 1f else 0f
            InWindowOverlay(
                visible = true,
                onDismissRequest = onDismissRequest,
                dimAmount = 0f,
                consumeBack = true,
                dismissOnScrimClick = true,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = modifier
                            .sizeIn(minWidth = MenuWidth, maxWidth = MenuWidth)
                            .offset { IntOffset(menuX, menuY) }
                            .graphicsLayer {
                                if (iosConfig.motionActive) {
                                    transformOrigin = TransformOrigin(originX, originY)
                                    scaleX = menuScale.value
                                    scaleY = menuScale.value
                                }
                            }
                            .onSizeChanged { menuSize = it }
                            .appearanceSurface(
                                shape = menuShape,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                borderWidth = 0.dp,
                                shadowElevation = 3.dp,
                                category = AppearanceSurfaceCategory.CONTROL,
                            )
                            .consumeUnconsumedPointerEvents()
                            .heightIn(max = MenuMaxHeight)
                            .verticalScroll(scrollState),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                content()
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun AppDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    ComposeDropdownMenuItem(
        modifier = modifier,
        text = text,
        onClick = onClick,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
    )
}

@Composable
fun RadioMenuItem(
    text: @Composable () -> Unit,
    isChecked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AppDropdownMenuItem(
        modifier = modifier,
        text = text,
        onClick = onClick,
        trailingIcon = {
            if (isChecked) {
                Icon(
                    imageVector = Icons.Outlined.RadioButtonChecked,
                    contentDescription = stringResource(MR.strings.selected),
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = stringResource(MR.strings.not_selected),
                )
            }
        },
    )
}

@Composable
fun NestedMenuItem(
    text: @Composable () -> Unit,
    children: @Composable ColumnScope.(() -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var nestedExpanded by remember { mutableStateOf(false) }
    val closeMenu = { nestedExpanded = false }

    Box {
        AppDropdownMenuItem(
            modifier = modifier,
            text = text,
            onClick = { nestedExpanded = true },
            trailingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowRight,
                    contentDescription = null,
                )
            },
        )

        DropdownMenu(
            expanded = nestedExpanded,
            onDismissRequest = closeMenu,
            modifier = modifier,
        ) {
            Column {
                children(closeMenu)
            }
        }
    }
}
