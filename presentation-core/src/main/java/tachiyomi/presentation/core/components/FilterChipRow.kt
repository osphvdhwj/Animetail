package tachiyomi.presentation.core.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.design.DS
import tachiyomi.presentation.core.design.LocalAppearanceCompactChips

@Composable
fun FilterChipRow(
    options: List<String>,
    selected: String?,
    onSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val compact = LocalAppearanceCompactChips.current
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = DS.Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelected(if (option == selected) null else option) },
                shape = CircleShape,
                label = {
                    Text(
                        text = option,
                        modifier = Modifier.padding(vertical = if (compact) 0.dp else 2.dp),
                    )
                },
            )
        }
    }
}