package com.packinglist.core.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.packinglist.core.model.ListSummary

/**
 * A list card for the Lists and Archive screens: name, "n of m packed" with a progress bar, a
 * "Packed" mark when complete, the trip dates if any (Q-9), "k to-dos left" (TD-11), and a preview
 * of up to three unchecked items with their quantities (product spec L-2 – L-4). Progress and the
 * preview count packing items only.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListSummaryCard(
    summary: ListSummary,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors =
        if (selected) {
            CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.outlinedCardColors()
        }
    OutlinedCard(
        colors = colors,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { this.selected = selected },
    ) {
        Column(
            modifier =
                Modifier
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = stringResource(R.string.core_ui_select),
                    ).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = summary.name.ifBlank { stringResource(R.string.core_ui_untitled_list) },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (summary.isPacked) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.core_ui_packed),
                        // Coral accent (product spec B-4): the warm highlight from the logo.
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            summary.tripDates?.let { dates ->
                Text(
                    text = tripDatesLabel(dates),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (summary.totalCount > 0) {
                Text(
                    text =
                        pluralStringResource(
                            R.plurals.core_ui_packed_progress,
                            summary.totalCount,
                            summary.checkedCount,
                            summary.totalCount,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { summary.checkedCount.toFloat() / summary.totalCount },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (summary.openTodoCount == 0) {
                Text(
                    text = stringResource(R.string.core_ui_no_items),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (summary.openTodoCount > 0) {
                Text(
                    text =
                        pluralStringResource(
                            R.plurals.core_ui_todos_left,
                            summary.openTodoCount,
                            summary.openTodoCount,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            summary.previewItems.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckBoxOutlineBlank,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    item.quantity?.let { quantity ->
                        Text(
                            text = quantityLabel(quantity),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
