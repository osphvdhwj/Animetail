package tachiyomi.presentation.core.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.design.DS
import tachiyomi.presentation.core.design.glassBento
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun LazyItemScope.SectionCard(
    titleRes: StringResource? = null,
    horizontalPadding: Dp = MaterialTheme.padding.medium,
    content: @Composable ColumnScope.() -> Unit,
) {
    SectionCard(
        title = titleRes?.let { stringResource(it) },
        horizontalPadding = horizontalPadding,
        content = content,
    )
}

@Composable
fun LazyItemScope.SectionCard(
    title: String?,
    horizontalPadding: Dp = MaterialTheme.padding.medium,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!title.isNullOrBlank()) {
        Text(
            modifier = Modifier.padding(
                horizontal = horizontalPadding + MaterialTheme.padding.medium,
            ),
            text = title,
            style = MaterialTheme.typography.titleSmall,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = horizontalPadding,
                vertical = MaterialTheme.padding.small,
            )
            .glassBento(
                shape = DS.radiusBento,
                containerColor = DS.Glass.containerColorHigh(0.86f),
                borderColor = DS.Glass.borderColor(0.32f),
                elevation = DS.elevationLow,
            )
            .padding(MaterialTheme.padding.medium),
    ) {
        content()
    }
}
