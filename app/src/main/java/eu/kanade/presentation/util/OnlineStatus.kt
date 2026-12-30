package eu.kanade.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.util.system.networkStateFlow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    var isOnline by remember { mutableStateOf(context.isOnline()) }
    LaunchedEffect(context) {
        context.networkStateFlow().collectLatest { state ->
            isOnline = state.isOnline
        }
    }
    return isOnline
}