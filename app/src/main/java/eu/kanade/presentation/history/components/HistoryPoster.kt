package eu.kanade.presentation.history.components

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.R
import mihon.app.di.appGraph
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.collectAsState
import androidx.compose.ui.platform.LocalContext

private val DefaultPosterShape = DS.radiusMedium

/** Cover lifted above the artwork it overlaps. */
@Composable
fun HistoryPoster(
    cover: Any,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
    shape: Shape = DefaultPosterShape,
    isAdult: Boolean = false,
) {
    val context = LocalContext.current
    val blurAdultCovers by remember { context.appGraph.uiPreferences.historyBlurAdultCovers }.collectAsState()
    val shouldBlur = isAdult && blurAdultCovers
    var revealed by remember { mutableStateOf(false) }
    val blurred = shouldBlur && !revealed

    Box(
        modifier = modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = cover,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            error = painterResource(R.drawable.cover_error_vector),
            modifier = Modifier
                .fillMaxSize()
                .blur(if (blurred) 12.dp else 0.dp),
        )
        if (blurred) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f))
                    .clickable { revealed = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
