package com.luoge.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        CategoryEntity::class,
        ShortcutItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class LuogeDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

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
                .build()
    }
}
