package com.packinglist.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SeedTemplatesCallbackTest {
    private lateinit var database: PackingListDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC)
        database = Room
            .inMemoryDatabaseBuilder(context, PackingListDatabase::class.java)
            .addCallback(SeedTemplatesCallback(context.resources, clock))
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `T9 first launch seeds Essentials, Work and International in order`() = runTest {
        val templates = database.templateDao().getAll().sortedBy { it.template.position }

        assertThat(templates.map { it.template.name })
            .containsExactly("Essentials", "Work", "International")
            .inOrder()
        assertThat(templates.map { it.template.position }).containsExactly(0, 1, 2).inOrder()
        templates.forEach { template ->
            assertThat(template.items).isNotEmpty()
            assertThat(template.items.map { it.position }.sorted()).isEqualTo(template.items.indices.toList())
        }
        val essentials = templates.first().items.sortedBy { it.position }.map { it.text }
        assertThat(essentials.take(2)).containsExactly("Phone", "Phone charger").inOrder()
    }

    @Test
    fun `Q13 Change of clothes is seeded as 1 per day up to 7, other items have no quantity`() = runTest {
        val essentials = database.templateDao().getAll().minBy { it.template.position }.items

        val clothes = essentials.single { it.text == "Change of clothes" }
        assertThat(clothes.quantityKind).isEqualTo("PER_DAY")
        assertThat(clothes.quantityValue).isEqualTo(7)
        assertThat(essentials.filter { it.quantityKind != null }).containsExactly(clothes)
    }
}
