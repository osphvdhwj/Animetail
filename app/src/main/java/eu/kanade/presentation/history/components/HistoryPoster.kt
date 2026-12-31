package eu.kanade.presentation.history.components

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.R

private val DefaultPosterShape = DS.radiusMedium

/** Cover lifted above the artwork it overlaps. */
@Composable
fun HistoryPoster(
    cover: Any,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
    shape: Shape = DefaultPosterShape,
) {
    AsyncImage(
        model = cover,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        error = {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.cover_error_vector),
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        modifier = modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    )
}
