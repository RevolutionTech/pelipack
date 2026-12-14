package com.revolutiontech.pelipack.core.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.model.TripDates
import java.time.LocalDate
import java.util.TimeZone
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rGB")
class QuantitiesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val defaultZone = TimeZone.getDefault()

    @After
    fun restoreZone() = TimeZone.setDefault(defaultZone)

    @Test
    fun `picker millis round-trip to the same date in any time zone`() {
        listOf("Pacific/Kiritimati", "America/Los_Angeles", "UTC", "Pacific/Pago_Pago").forEach { zone ->
            TimeZone.setDefault(TimeZone.getTimeZone(zone))
            val date = LocalDate.of(2027, 6, 11)
            assertThat(utcMillisToLocalDate(date.toUtcMillis())).isEqualTo(date)
            // The picker reports the start of the day in UTC; any time that day is the same date.
            assertThat(utcMillisToLocalDate(date.toUtcMillis() + 23 * 3_600_000L)).isEqualTo(date)
        }
    }

    @Test
    fun `dates before 1970 convert too`() {
        val date = LocalDate.of(1969, 12, 31)
        assertThat(utcMillisToLocalDate(date.toUtcMillis())).isEqualTo(date)
    }

    @Test
    fun `trip dates show the range in any time zone`() {
        listOf("Pacific/Kiritimati", "America/Los_Angeles").forEach { zone ->
            TimeZone.setDefault(TimeZone.getTimeZone(zone))
            val range = formatTripDates(context, TripDates(LocalDate.of(2027, 6, 12), LocalDate.of(2027, 6, 14)))
            assertThat(range).contains("12")
            assertThat(range).contains("14")
            assertThat(range).contains("Jun")
            assertThat(range).doesNotContain("15")
            assertThat(range).doesNotContain("11")
        }
    }

    @Test
    fun `a same-day trip shows one date`() {
        val range = formatTripDates(context, TripDates(LocalDate.of(2027, 6, 12), LocalDate.of(2027, 6, 12)))
        assertThat(range).contains("12")
        assertThat(range).doesNotContain("13")
        assertThat(range).doesNotContain("–")
    }
}
