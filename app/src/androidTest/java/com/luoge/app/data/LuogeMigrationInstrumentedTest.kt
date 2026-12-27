package com.luoge.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.luoge.app.data.local.LuogeDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LuogeMigrationInstrumentedTest {
    @Test
    fun migrateFromV1PreservesQuadrantsAndCreatesIndependentDailyTable() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "migration-v1-v2-test.db"
        context.deleteDatabase(databaseName)
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()

        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tasks` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `content` TEXT NOT NULL,
                    `quadrant` INTEGER NOT NULL,
                    `sortOrder` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `archivedAt` INTEGER
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_quadrant` ON `tasks` (`quadrant`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_archivedAt` ON `tasks` (`archivedAt`)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `categories` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `sortOrder` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `shortcut_items` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `categoryId` INTEGER NOT NULL,
                    `name` TEXT NOT NULL,
                    `useCount` INTEGER NOT NULL,
                    `lastUsedAt` INTEGER,
                    `createdAt` INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_shortcut_items_categoryId` ON `shortcut_items` (`categoryId`)",
            )
            db.execSQL(
                """
                CREATE UNIQUE INDEX IF NOT EXISTS `index_shortcut_items_categoryId_name`
                ON `shortcut_items` (`categoryId`, `name`)
                """.trimIndent(),
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '9090f7dbe7e3ee2d6633c33f4edec9a9')",
            )
            db.execSQL(
                """
                INSERT INTO tasks(content, quadrant, sortOrder, createdAt, updatedAt)
                VALUES('旧版任务', 2, -1, 1000, 1000)
                """.trimIndent(),
            )
            db.version = 1
        }

        val migrated = Room.databaseBuilder(context, LuogeDatabase::class.java, databaseName)
            .addMigrations(LuogeDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals("旧版任务", migrated.taskDao().getById(1)?.content)
            val dailyId = migrated.dailyTaskDao().insert(
                com.luoge.app.data.local.DailyTaskEntity(
                    content = "今日任务",
                    dayKey = "2026-12-27",
                    sortOrder = -1,
                    createdAt = 2000,
                    updatedAt = 2000,
                ),
            )
            assertEquals(
                dailyId,
                migrated.dailyTaskDao().observeForDay("2026-12-27").first().single().id,
            )
            assertTrue(migrated.taskDao().observeActive().first().none { it.content == "今日任务" })
            migrated.openHelper.writableDatabase.query("PRAGMA user_version").use { cursor ->
                cursor.moveToFirst()
                assertEquals(2, cursor.getInt(0))
            }
        } finally {
            migrated.close()
            context.deleteDatabase(databaseName)
        }
    }
}
