package com.revolutiontech.pelipack.core.database

import android.content.ContentValues
import android.content.res.Resources
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.revolutiontech.pelipack.core.database.model.ItemTypeCode
import com.revolutiontech.pelipack.core.database.model.QuantityKind
import java.time.Clock

/**
 * Seeds the example templates (product spec T-9). It runs from onCreate, so it happens exactly
 * once: when the database file is first created.
 */
internal class SeedTemplatesCallback(private val resources: Resources, private val clock: Clock) :
    RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val now = clock.millis()
        SEED_TEMPLATES.forEachIndexed { position, seed ->
            val templateId =
                db.insert(
                    "template",
                    SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply {
                        put("name", resources.getString(seed.name))
                        put("position", position)
                        put("created_at", now)
                        put("updated_at", now)
                    },
                )
            val perDayMax = seed.perDayMax?.let(resources::getIntArray)
            val todos = seed.todos?.let(resources::getStringArray).orEmpty()
            todos.forEachIndexed { itemPosition, text ->
                db.insert(
                    "template_item",
                    SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply {
                        put("template_id", templateId)
                        put("text", text)
                        put("position", itemPosition)
                        put("type", ItemTypeCode.TODO)
                    },
                )
            }
            resources.getStringArray(seed.items).forEachIndexed { index, text ->
                db.insert(
                    "template_item",
                    SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply {
                        put("template_id", templateId)
                        put("text", text)
                        put("position", todos.size + index)
                        perDayMax?.getOrNull(index)?.takeIf { it > 0 }?.let { max ->
                            put("quantity_kind", QuantityKind.PER_DAY)
                            put("quantity_value", max)
                        }
                    },
                )
            }
        }
    }

    /**
     * A seeded template; [perDayMax] gives each item's per-day maximum, 0 for no quantity (Q-13), and
     * [todos] its to-dos (D-15).
     */
    private data class SeedTemplate(val name: Int, val items: Int, val perDayMax: Int? = null, val todos: Int? = null)

    private companion object {
        val SEED_TEMPLATES =
            listOf(
                SeedTemplate(
                    R.string.seed_template_essentials,
                    R.array.seed_template_essentials_items,
                    R.array.seed_template_essentials_per_day_max,
                ),
                SeedTemplate(R.string.seed_template_work, R.array.seed_template_work_items),
                SeedTemplate(
                    R.string.seed_template_international,
                    R.array.seed_template_international_items,
                    todos = R.array.seed_template_international_todos,
                ),
            )
    }
}
