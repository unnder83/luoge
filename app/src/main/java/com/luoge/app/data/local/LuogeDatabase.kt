package com.luoge.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        DailyTaskEntity::class,
        CategoryEntity::class,
        ShortcutItemEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class LuogeDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    abstract fun dailyTaskDao(): DailyTaskDao

    abstract fun categoryDao(): CategoryDao

    abstract fun shortcutDao(): ShortcutDao

    companion object {
        fun create(context: Context): LuogeDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                LuogeDatabase::class.java,
                "luoge.db",
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(MIGRATION_1_2)
                .build()

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `content` TEXT NOT NULL,
                        `dayKey` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `archivedAt` INTEGER
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_daily_tasks_dayKey` ON `daily_tasks` (`dayKey`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_daily_tasks_archivedAt` ON `daily_tasks` (`archivedAt`)",
                )
            }
        }
    }
}
