package com.revolutiontech.pelipack.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.revolutiontech.pelipack.core.database.dao.PackingListDao
import com.revolutiontech.pelipack.core.database.dao.TemplateDao
import com.revolutiontech.pelipack.core.database.model.ListItemEntity
import com.revolutiontech.pelipack.core.database.model.PackingListEntity
import com.revolutiontech.pelipack.core.database.model.TemplateEntity
import com.revolutiontech.pelipack.core.database.model.TemplateItemEntity

/**
 * The app's single source of truth.
 *
 * Every schema change needs a version bump and an AutoMigration or tested Migration.
 * Destructive migration is forbidden (see AGENTS.md).
 */
@Database(
    entities = [
        PackingListEntity::class,
        ListItemEntity::class,
        TemplateEntity::class,
        TemplateItemEntity::class,
    ],
    version = 3,
    exportSchema = true,
    autoMigrations = [
        // 2: item quantities and trip dates. Only nullable columns are added.
        AutoMigration(from = 1, to = 2),
        // 3: item types (to-dos). A NOT NULL column with a default; existing items become packing items.
        AutoMigration(from = 2, to = 3),
    ],
)
abstract class PelipackDatabase : RoomDatabase() {
    abstract fun packingListDao(): PackingListDao

    abstract fun templateDao(): TemplateDao

    companion object {
        const val NAME = "pelipack.db"
    }
}
