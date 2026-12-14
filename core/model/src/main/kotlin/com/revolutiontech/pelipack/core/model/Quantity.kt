package com.revolutiontech.pelipack.core.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Allowed quantities (product spec Q-2, Q-3). */
object QuantityLimits {
    const val MIN = 1
    const val MAX = 99

    val range: IntRange get() = MIN..MAX

    fun clamp(value: Int): Int = value.coerceIn(MIN, MAX)
}

/** How a template item's quantity is worked out for a trip (product spec Q-3, Q-7). */
sealed interface QuantityRule {
    /** Always [count]. */
    data class Fixed(val count: Int) : QuantityRule

    /** One per day of the trip, up to [max]. */
    data class PerDay(val max: Int) : QuantityRule

    /** The quantity for a trip of [days] days. */
    fun resolve(days: Int): Int = when (this) {
        is Fixed -> count
        is PerDay -> minOf(days.coerceAtLeast(1), max)
    }

    /** The number shown and edited in the stepper: the count, or the per-day maximum. */
    val value: Int get() = when (this) {
        is Fixed -> count
        is PerDay -> max
    }

    fun withValue(value: Int): QuantityRule = when (this) {
        is Fixed -> Fixed(QuantityLimits.clamp(value))
        is PerDay -> PerDay(QuantityLimits.clamp(value))
    }

    companion object {
        /** Default maximum when an item is switched to "per day" (product spec QD-3). */
        const val DEFAULT_PER_DAY_MAX = 7
    }
}

/**
 * The dates of a trip. Days are counted between the dates without counting both ends, so Fri to
 * Sun is 2 days; a same-day trip counts as 1 day, like a list without dates (product spec QD-1).
 */
data class TripDates(val start: LocalDate, val end: LocalDate) {
    init {
        require(!end.isBefore(start)) { "Trip ends before it starts: $start – $end" }
    }

    val days: Int get() = ChronoUnit.DAYS.between(start, end).toInt().coerceAtLeast(1)

    companion object {
        /** Days used when a list has no dates (product spec Q-7). */
        const val DEFAULT_DAYS = 1
    }
}

/** The day count for [dates], or [TripDates.DEFAULT_DAYS] without dates. */
val TripDates?.dayCount: Int get() = this?.days ?: TripDates.DEFAULT_DAYS
