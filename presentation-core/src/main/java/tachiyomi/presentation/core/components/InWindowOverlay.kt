package tachiyomi.presentation.core.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusGroup
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.hazeSource
import tachiyomi.presentation.core.design.LocalHazeState

@Stable
class InWindowOverlayEntry internal constructor(
    val key: Any,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
    dimAmount: Float,
    consumeBack: Boolean,
    dismissOnScrimClick: Boolean,
    paneTitle: String?,
) {
    var onDismissRequest by mutableStateOf(onDismissRequest)
    var content by mutableStateOf(content)
    var dimAmount by mutableStateOf(dimAmount)
    var consumeBack by mutableStateOf(consumeBack)
    var dismissOnScrimClick by mutableStateOf(dismissOnScrimClick)
    var paneTitle by mutableStateOf(paneTitle)
    val focusRequester = FocusRequester()
}

@Stable
class InWindowOverlayHostState {
    internal val entries = mutableStateListOf<InWindowOverlayEntry>()
    internal val baseFocusRequester = FocusRequester()

    internal fun saveFocusBefore(entry: InWindowOverlayEntry) {
        val previous = entries.lastOrNull { it !== entry }?.focusRequester ?: baseFocusRequester
        previous.saveFocusedChild()
    }

    internal fun restoreFocusAfter(entry: InWindowOverlayEntry) {
        val previous = entries.lastOrNull { it !== entry }?.focusRequester
        if (previous != null) {
            if (!previous.restoreFocusedChild()) previous.requestFocus()
        } else {
            baseFocusRequester.restoreFocusedChild()
        }
    }

    internal fun add(entry: InWindowOverlayEntry) {
        entries.removeAll { it.key == entry.key }
        entries.add(entry)
    }

    internal fun remove(entry: InWindowOverlayEntry) {
        entries.removeAll { it.key == entry.key }
    }
}

val LocalInWindowOverlayHost = compositionLocalOf<InWindowOverlayHostState?> { null }

@Composable
fun rememberInWindowOverlayHostState(): InWindowOverlayHostState = remember { InWindowOverlayHostState() }

@Composable
fun InWindowOverlayRoot(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val hostState = rememberInWindowOverlayHostState()
    val hazeState = LocalHazeState.current
    CompositionLocalProvider(LocalInWindowOverlayHost provides hostState) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(hostState.baseFocusRequester)
                    .focusGroup()
                    .then(hazeState?.let { Modifier.hazeSource(state = it) } ?: Modifier),
            ) {
                content()
            }
            InWindowOverlayHost(
                state = hostState,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun InWindowOverlayHost(
    state: InWindowOverlayHostState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        state.entries.forEachIndexed { index, entry ->
            key(entry.key) {
                InWindowOverlayEntryContent(
                    state = state,
                    entry = entry,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(index.toFloat()),
                )
            }
        }
    }
}

@Composable
private fun InWindowOverlayEntryContent(
    state: InWindowOverlayHostState,
    entry: InWindowOverlayEntry,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state, entry) {
        state.saveFocusBefore(entry)
        entry.focusRequester.requestFocus()
    }
    DisposableEffect(state, entry) {
        onDispose { state.restoreFocusAfter(entry) }
    }
    BackHandler(enabled = entry.consumeBack) {
        entry.onDismissRequest()
    }
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = entry.dimAmount.coerceIn(0f, 1f)))
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = {
                        if (entry.dismissOnScrimClick) entry.onDismissRequest()
                    },
                ),
        )
        val title = entry.paneTitle
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(entry.focusRequester)
                .focusGroup(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (title != null) Modifier.semantics { paneTitle = title } else Modifier)
                    .focusable(),
                contentAlignment = Alignment.Center,
            ) {
                entry.content()
            }
        }
    }
}

@Composable
fun InWindowOverlay(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dimAmount: Float = 0.32f,
    consumeBack: Boolean = true,
    dismissOnScrimClick: Boolean = true,
    paneTitle: String? = null,
    content: @Composable () -> Unit,
) {
    val host = LocalInWindowOverlayHost.current ?: return
    val entryKey = remember { Any() }
    val entry = remember(host, entryKey) {
        InWindowOverlayEntry(
            key = entryKey,
            onDismissRequest = onDismissRequest,
            content = content,
            dimAmount = dimAmount,
            consumeBack = consumeBack,
            dismissOnScrimClick = dismissOnScrimClick,
            paneTitle = paneTitle,
        )
    }
    val latestOnDismissRequest = rememberUpdatedState(onDismissRequest)
    val latestContent = rememberUpdatedState(content)
    val latestModifier = rememberUpdatedState(modifier)
    val currentOnDismissRequest = remember(entry) { { latestOnDismissRequest.value() } }
    val currentContent: @Composable () -> Unit = remember(entry) {
        { Box(modifier = latestModifier.value) { latestContent.value() } }
    }
    SideEffect {
        entry.onDismissRequest = currentOnDismissRequest
        entry.content = currentContent
        entry.dimAmount = dimAmount
        entry.consumeBack = consumeBack
        entry.dismissOnScrimClick = dismissOnScrimClick
        entry.paneTitle = paneTitle
    }
    DisposableEffect(host, entry, visible) {
        if (visible) host.add(entry)
        onDispose { host.remove(entry) }
    }
}


fun Modifier.consumeUnconsumedPointerEvents(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Final).changes.forEach { change ->
                if (!change.isConsumed) change.consume()
            }
        }
    }
}
