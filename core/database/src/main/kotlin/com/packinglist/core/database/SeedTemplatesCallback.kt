package com.packinglist.core.database

import android.content.ContentValues
import android.content.res.Resources
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.Clock

/**
 * Seeds the example templates (product spec T-9). It runs from onCreate, so it happens exactly
 * once: when the database file is first created.
 */
internal class SeedTemplatesCallback(private val resources: Resources, private val clock: Clock) :
    RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val now = clock.millis()
        SEED_TEMPLATES.forEachIndexed { position, (nameRes, itemsRes) ->
            val templateId =
                db.insert(
                    "template",
                    SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply {
                        put("name", resources.getString(nameRes))
                        put("position", position)
                        put("created_at", now)
                        put("updated_at", now)
                    },
                )
            resources.getStringArray(itemsRes).forEachIndexed { itemPosition, text ->
                db.insert(
                    "template_item",
                    SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply {
                        put("template_id", templateId)
                        put("text", text)
                        put("position", itemPosition)
                    },
                )
            }
        }
    }

    private companion object {
        val SEED_TEMPLATES =
            listOf(
                R.string.seed_template_essentials to R.array.seed_template_essentials_items,
                R.string.seed_template_work to R.array.seed_template_work_items,
                R.string.seed_template_international to R.array.seed_template_international_items,
            )
    }
}
