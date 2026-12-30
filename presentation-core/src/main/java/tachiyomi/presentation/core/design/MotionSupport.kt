package tachiyomi.presentation.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReduceMotion(): Boolean = LocalReduceMotion.current

@Composable
fun ReduceMotionProvider(
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion, content = content)
}

fun Modifier.motionAwareBouncyPress(enabled: Boolean = true): Modifier = composed {
    if (LocalReduceMotion.current) this else this.bouncyPress(enabled = enabled)
}