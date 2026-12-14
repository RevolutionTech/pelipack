package com.packinglist.core.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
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
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), PackingListDatabase::class.java)

    @Test
    fun `1 to 2 keeps every list, item and template and adds empty quantities and dates`() = runTest {
        createVersion1Database()

        helper.runMigrationsAndValidate(DB, 2, true).close()

        val database = Room
            .databaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PackingListDatabase::class.java, DB)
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
