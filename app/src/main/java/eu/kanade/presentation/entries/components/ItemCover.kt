package eu.kanade.presentation.entries.components

import androidx.compose.foundation.clickable
import eu.kanade.presentation.design.bouncyPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.util.rememberResourceBitmapPainter
import eu.kanade.tachiyomi.R

enum class ItemCover(val ratio: Float) {
    Square(1f / 1f),
    Book(2f / 3f),
    Thumb(16f / 9f),
    ;

    @Composable
    operator fun invoke(
        data: Any?,
        modifier: Modifier = Modifier,
        contentDescription: String = "",
        shape: Shape = DS.radiusSmall,
        onClick: (() -> Unit)? = null,
        onImageSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    ) {
        val interactionSource = if (onClick != null) remember { MutableInteractionSource() } else null
        AsyncImage(
            model = data,
            onSuccess = { onImageSuccess?.invoke(it) },
            placeholder = ColorPainter(CoverPlaceholderColor),
            error = rememberResourceBitmapPainter(id = R.drawable.cover_error),
            contentDescription = contentDescription,
            modifier = modifier
                .then(
                    if (onClick != null && interactionSource != null) {
                        Modifier
                            .aspectRatio(ratio)
                            .clip(shape)
                            .bouncyPress(interactionSource = interactionSource)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true),
                                role = Role.Button,
                                onClick = onClick,
                            )
                    } else {
                        Modifier
                            .aspectRatio(ratio)
                            .clip(shape)
                    },
                ),
            contentScale = ContentScale.Crop,
        )
    }
}

private val CoverPlaceholderColor = DS.SemanticColor.coverPlaceholder
