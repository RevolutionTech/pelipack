package com.revolutiontech.pelipack.core.ui

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

/** "×3" (product spec Q-2). */
@Composable
fun quantityLabel(quantity: Int): String = stringResource(R.string.core_ui_quantity, quantity)

/** "×2", or "1 per day, max 7" (product spec Q-3). */
@Composable
fun quantityRuleLabel(rule: QuantityRule): String = when (rule) {
    is QuantityRule.Fixed -> quantityLabel(rule.count)
    is QuantityRule.PerDay -> stringResource(R.string.core_ui_quantity_per_day, rule.max)
}

/** What TalkBack reads for a quantity: "quantity 3", "1 per day, maximum 7" (product spec Q-12). */
@Composable
fun quantityRuleDescription(rule: QuantityRule): String = when (rule) {
    is QuantityRule.Fixed -> stringResource(R.string.core_ui_quantity_description, rule.count)
    is QuantityRule.PerDay -> stringResource(R.string.core_ui_quantity_per_day_description, rule.max)
}

/** "12–14 Jun · 2 days" (product spec Q-6). */
@Composable
fun tripDatesLabel(dates: TripDates): String = stringResource(
    R.string.core_ui_trip_dates_with_days,
    formatTripDates(LocalContext.current, dates),
    pluralStringResource(R.plurals.core_ui_day_count, dates.days, dates.days),
)

/** The date range alone, localized: "12–14 Jun", "30 Jun – 2 Jul". */
fun formatTripDates(context: Context, dates: TripDates): String = DateUtils.formatDateRange(
    context,
    dates.start.toUtcMillis(),
    // The end is exclusive at midnight, so point inside the last day.
    dates.end.toUtcMillis() + 1,
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_UTC,
)

/**
 * Date pickers work in UTC milliseconds. Converting with the device time zone would shift dates
 * by a day in some zones, so both directions use UTC.
 */
fun LocalDate.toUtcMillis(): Long = toEpochDay() * MILLIS_PER_DAY

fun utcMillisToLocalDate(millis: Long): LocalDate = LocalDate.ofEpochDay(Math.floorDiv(millis, MILLIS_PER_DAY))
