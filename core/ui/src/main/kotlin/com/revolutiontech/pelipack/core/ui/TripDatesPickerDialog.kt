package com.revolutiontech.pelipack.core.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.revolutiontech.pelipack.core.model.TripDates

/**
 * Picks trip dates (product spec Q-6, Q-9a). Choosing only a start date makes a same-day trip.
 * [onConfirm] gets null when the user clears the dates.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDatesPickerDialog(initial: TripDates?, onConfirm: (TripDates?) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initial?.start?.toUtcMillis(),
        initialSelectedEndDateMillis = initial?.end?.toUtcMillis(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedStartDateMillis != null,
                onClick = {
                    val start = state.selectedStartDateMillis?.let(::utcMillisToLocalDate)
                    val end = state.selectedEndDateMillis?.let(::utcMillisToLocalDate) ?: start
                    if (start != null && end != null) onConfirm(TripDates(start, maxOf(start, end)))
                },
            ) { Text(stringResource(R.string.core_ui_ok)) }
        },
        dismissButton = {
            if (initial != null) {
                TextButton(onClick = { onConfirm(null) }) { Text(stringResource(R.string.core_ui_clear_dates)) }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.core_ui_cancel)) }
        },
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    text = stringResource(R.string.core_ui_trip_dates),
                    modifier = Modifier.padding(start = 64.dp, end = 12.dp, top = 16.dp),
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
        )
    }
}
