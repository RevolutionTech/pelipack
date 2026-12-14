package com.revolutiontech.pelipack.core.model

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Test

class QuantityTest {
    @Test
    fun `QD1 Friday to Sunday is 2 days`() {
        assertThat(TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13)).days).isEqualTo(2)
    }

    @Test
    fun `QD1 a same-day trip counts as 1 day, like no dates`() {
        val day = LocalDate.of(2027, 6, 11)
        assertThat(TripDates(day, day).days).isEqualTo(1)
        assertThat((null as TripDates?).dayCount).isEqualTo(1)
    }

    @Test
    fun `days are counted across month, year and DST boundaries`() {
        assertThat(TripDates(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2)).days).isEqualTo(3)
        assertThat(TripDates(LocalDate.of(2027, 2, 27), LocalDate.of(2027, 3, 1)).days).isEqualTo(2)
        // Clocks change in Europe on 28 March 2027; dates have no time, so nothing shifts.
        assertThat(TripDates(LocalDate.of(2027, 3, 27), LocalDate.of(2027, 3, 29)).days).isEqualTo(2)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a trip cannot end before it starts`() {
        TripDates(LocalDate.of(2027, 6, 13), LocalDate.of(2027, 6, 11))
    }

    @Test
    fun `Q7 fixed quantities ignore the trip length`() {
        assertThat(QuantityRule.Fixed(2).resolve(days = 1)).isEqualTo(2)
        assertThat(QuantityRule.Fixed(2).resolve(days = 30)).isEqualTo(2)
    }

    @Test
    fun `Q7 per-day quantities are one per day up to the maximum`() {
        val socks = QuantityRule.PerDay(max = 7)
        assertThat(socks.resolve(days = 1)).isEqualTo(1)
        assertThat(socks.resolve(days = 2)).isEqualTo(2)
        assertThat(socks.resolve(days = 7)).isEqualTo(7)
        assertThat(socks.resolve(days = 10)).isEqualTo(7)
    }

    @Test
    fun `withValue keeps the rule's kind and stays within limits`() {
        assertThat(QuantityRule.PerDay(7).withValue(3)).isEqualTo(QuantityRule.PerDay(3))
        assertThat(QuantityRule.Fixed(1).withValue(0)).isEqualTo(QuantityRule.Fixed(1))
        assertThat(QuantityRule.Fixed(1).withValue(500)).isEqualTo(QuantityRule.Fixed(99))
    }
}
