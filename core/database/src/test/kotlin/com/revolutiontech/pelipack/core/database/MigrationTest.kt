package com.revolutiontech.pelipack.core.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.database.model.ItemTypeCode
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Every schema version must migrate without losing data (technical spec §4.2). Destructive
 * migration is forbidden, so these tests are what keeps users' lists safe across updates.
 */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), PelipackDatabase::class.java)

    @Test
    fun `1 to 2 keeps every list, item and template and adds empty quantities and dates`() = runTest {
        createVersion1Database()

        helper.runMigrationsAndValidate(DB, 2, true).close()

        val database = Room
            .databaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PelipackDatabase::class.java, DB)
            .allowMainThreadQueries()
            .build()
        try {
            val trip = checkNotNull(database.packingListDao().getList(1))
            assertThat(trip.list.name).isEqualTo("Trip")
            assertThat(trip.list.createdAt).isEqualTo(10)
            assertThat(trip.list.updatedAt).isEqualTo(20)
            assertThat(trip.list.checkedExpanded).isFalse()
            assertThat(trip.list.tripStart).isNull()
            assertThat(trip.list.tripEnd).isNull()
            assertThat(trip.items.sortedBy { it.position }.map { Triple(it.text, it.isChecked, it.quantity) })
                .containsExactly(Triple("Hat", false, null), Triple("Socks", true, null))
                .inOrder()

            val old = checkNotNull(database.packingListDao().getList(2))
            assertThat(old.list.archivedAt).isEqualTo(3)
            assertThat(old.items.single().text).isEqualTo("Map")

            val beach = database.templateDao().getAll().single()
            assertThat(beach.template.name).isEqualTo("Beach")
            val towel = beach.items.single()
            assertThat(towel.text).isEqualTo("Towel")
            assertThat(towel.quantityKind).isNull()
            assertThat(towel.quantityValue).isNull()
        } finally {
            database.close()
        }
    }

    @Test
    fun `2 to 3 keeps quantities and dates and makes every item a packing item`() = runTest {
        helper.createDatabase(DB, 2).use { db ->
            db.insertRow(
                "packing_list",
                "id" to 1,
                "name" to "Trip",
                "created_at" to 10,
                "updated_at" to 20,
                "checked_expanded" to 1,
                "trip_start" to 19_000,
                "trip_end" to 19_002,
            )
            db.insertRow(
                "list_item",
                "id" to 1,
                "list_id" to 1,
                "text" to "Socks",
                "is_checked" to 0,
                "position" to 0,
                "quantity" to 3,
            )
            db.insertRow(
                "template",
                "id" to 1,
                "name" to "Beach",
                "position" to 0,
                "created_at" to 5,
                "updated_at" to 6,
            )
            db.insertRow(
                "template_item",
                "id" to 1,
                "template_id" to 1,
                "text" to "Towel",
                "position" to 0,
                "quantity_kind" to "PER_DAY",
                "quantity_value" to 4,
            )
        }

        helper.runMigrationsAndValidate(DB, 3, true).close()

        withDatabase { database ->
            val trip = checkNotNull(database.packingListDao().getList(1))
            assertThat(trip.list.tripStart).isEqualTo(19_000)
            assertThat(trip.list.tripEnd).isEqualTo(19_002)
            val socks = trip.items.single()
            assertThat(socks.quantity).isEqualTo(3)
            assertThat(socks.type).isEqualTo(ItemTypeCode.PACK)
            val towel = database.templateDao().getAll().single().items.single()
            assertThat(towel.quantityKind).isEqualTo("PER_DAY")
            assertThat(towel.quantityValue).isEqualTo(4)
            assertThat(towel.type).isEqualTo(ItemTypeCode.PACK)
        }
    }

    @Test
    fun `1 to 3 keeps every item as an unquantified packing item`() = runTest {
        createVersion1Database()

        helper.runMigrationsAndValidate(DB, 3, true).close()

        withDatabase { database ->
            val items = checkNotNull(database.packingListDao().getList(1)).items.sortedBy { it.position }
            assertThat(items.map { Triple(it.text, it.type, it.quantity) })
                .containsExactly(Triple("Hat", ItemTypeCode.PACK, null), Triple("Socks", ItemTypeCode.PACK, null))
                .inOrder()
            assertThat(database.templateDao().getAll().single().items.single().type).isEqualTo(ItemTypeCode.PACK)
        }
    }

    private inline fun withDatabase(block: (PelipackDatabase) -> Unit) {
        val database = Room
            .databaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PelipackDatabase::class.java, DB)
            .allowMainThreadQueries()
            .build()
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    /** Lists (one archived), checked and unchecked items and a template, as version 1 stored them. */
    private fun createVersion1Database() {
        helper.createDatabase(DB, 1).use { db ->
            db.insertRow(
                "packing_list",
                "id" to 1,
                "name" to "Trip",
                "created_at" to 10,
                "updated_at" to 20,
                "checked_expanded" to 0,
            )
            db.insertRow(
                "packing_list",
                "id" to 2,
                "name" to "Old",
                "created_at" to 1,
                "updated_at" to 2,
                "archived_at" to 3,
                "checked_expanded" to 1,
            )
            db.insertRow("list_item", "id" to 1, "list_id" to 1, "text" to "Socks", "is_checked" to 1, "position" to 1)
            db.insertRow("list_item", "id" to 2, "list_id" to 1, "text" to "Hat", "is_checked" to 0, "position" to 0)
            db.insertRow("list_item", "id" to 3, "list_id" to 2, "text" to "Map", "is_checked" to 0, "position" to 0)
            db.insertRow(
                "template",
                "id" to 1,
                "name" to "Beach",
                "position" to 0,
                "created_at" to 5,
                "updated_at" to 6,
            )
            db.insertRow("template_item", "id" to 1, "template_id" to 1, "text" to "Towel", "position" to 0)
        }
    }

    private fun androidx.sqlite.db.SupportSQLiteDatabase.insertRow(table: String, vararg values: Pair<String, Any>) {
        val content = ContentValues()
        values.forEach { (key, value) ->
            when (value) {
                is Int -> content.put(key, value)
                is String -> content.put(key, value)
                else -> error("Unsupported value $value")
            }
        }
        insert(table, SQLiteDatabase.CONFLICT_ABORT, content)
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
