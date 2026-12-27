package com.luoge.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        """
        SELECT * FROM tasks
        WHERE archivedAt IS NULL
        ORDER BY quadrant ASC, sortOrder ASC, createdAt DESC, id DESC
        """,
    )
    fun observeActive(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE archivedAt IS NOT NULL
        ORDER BY archivedAt DESC, id DESC
        """,
    )
    fun observeArchived(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskEntity?

    @Query(
        """
        SELECT MIN(sortOrder) FROM tasks
        WHERE quadrant = :quadrant AND archivedAt IS NULL
        """,
    )
    suspend fun minimumSortOrder(quadrant: Int): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Query(
        """
        UPDATE tasks
        SET content = :content, updatedAt = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updateContent(id: Long, content: String, updatedAt: Long)

    @Query(
        """
        UPDATE tasks
        SET quadrant = :quadrant, sortOrder = :sortOrder, updatedAt = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updateQuadrant(
        id: Long,
        quadrant: Int,
        sortOrder: Long,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE tasks
        SET archivedAt = :archivedAt, updatedAt = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updateArchivedAt(id: Long, archivedAt: Long?, updatedAt: Long)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM tasks WHERE archivedAt IS NOT NULL ORDER BY archivedAt DESC, id DESC")
    suspend fun getArchived(): List<TaskEntity>
}

@Dao
interface DailyTaskDao {
    @Query(
        """
        SELECT * FROM daily_tasks
        WHERE dayKey = :dayKey
        ORDER BY sortOrder ASC, createdAt DESC, id DESC
        """,
    )
    fun observeForDay(dayKey: String): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<DailyTaskEntity?>

    @Query("SELECT * FROM daily_tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DailyTaskEntity?

    @Query("SELECT MIN(sortOrder) FROM daily_tasks WHERE dayKey = :dayKey")
    suspend fun minimumSortOrder(dayKey: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: DailyTaskEntity): Long

    @Query(
        """
        UPDATE daily_tasks
        SET content = :content, updatedAt = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updateContent(id: Long, content: String, updatedAt: Long)

    @Query(
        """
        UPDATE daily_tasks
        SET archivedAt = :archivedAt, updatedAt = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updateArchivedAt(id: Long, archivedAt: Long?, updatedAt: Long)

    @Query("DELETE FROM daily_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): CategoryEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM categories")
    suspend fun maximumSortOrder(): Int

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Query(
        """
        UPDATE categories
        SET name = :name
        WHERE id = :id
        """,
    )
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ShortcutDao {
    @Query(
        """
        SELECT * FROM shortcut_items
        WHERE categoryId = :categoryId
        ORDER BY
            useCount DESC,
            CASE WHEN lastUsedAt IS NULL THEN 1 ELSE 0 END ASC,
            lastUsedAt DESC,
            createdAt ASC,
            id ASC
        """,
    )
    fun observeForCategory(categoryId: Long): Flow<List<ShortcutItemEntity>>

    @Query(
        """
        SELECT * FROM shortcut_items
        ORDER BY
            categoryId ASC,
            useCount DESC,
            CASE WHEN lastUsedAt IS NULL THEN 1 ELSE 0 END ASC,
            lastUsedAt DESC,
            createdAt ASC,
            id ASC
        """,
    )
    fun observeAll(): Flow<List<ShortcutItemEntity>>

    @Query("SELECT * FROM shortcut_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ShortcutItemEntity?

    @Query(
        """
        SELECT * FROM shortcut_items
        WHERE categoryId = :categoryId AND name = :name
        LIMIT 1
        """,
    )
    suspend fun findInCategory(categoryId: Long, name: String): ShortcutItemEntity?

    @Insert
    suspend fun insert(item: ShortcutItemEntity): Long

    @Query(
        """
        UPDATE shortcut_items
        SET useCount = useCount + 1, lastUsedAt = :usedAt
        WHERE id = :id
        """,
    )
    suspend fun markUsed(id: Long, usedAt: Long)

    @Query(
        """
        UPDATE shortcut_items
        SET name = :name
        WHERE id = :id
        """,
    )
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM shortcut_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}
