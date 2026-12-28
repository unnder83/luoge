package com.luoge.app.data

import androidx.room.withTransaction
import com.luoge.app.data.local.CategoryEntity
import com.luoge.app.data.local.DailyTaskEntity
import com.luoge.app.data.local.LuogeDatabase
import com.luoge.app.data.local.ShortcutItemEntity
import com.luoge.app.data.local.TaskEntity
import kotlinx.coroutines.flow.Flow

class LuogeRepository(
    private val database: LuogeDatabase,
    private val preferences: AppPreferences,
) {
    private val taskDao = database.taskDao()
    private val dailyTaskDao = database.dailyTaskDao()
    private val categoryDao = database.categoryDao()
    private val shortcutDao = database.shortcutDao()

    val activeTasks: Flow<List<TaskEntity>> = taskDao.observeActive()
    val archivedTasks: Flow<List<TaskEntity>> = taskDao.observeArchived()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val allShortcuts: Flow<List<ShortcutItemEntity>> = shortcutDao.observeAll()

    var selectedCategoryId: Long
        get() = preferences.selectedCategoryId
        set(value) {
            preferences.selectedCategoryId = value
        }

    fun task(taskId: Long): Flow<TaskEntity?> = taskDao.observeById(taskId)

    fun dailyTasks(dayKey: String): Flow<List<DailyTaskEntity>> =
        dailyTaskDao.observeForDay(dayKey)

    fun dailyTask(taskId: Long): Flow<DailyTaskEntity?> = dailyTaskDao.observeById(taskId)

    fun shortcuts(categoryId: Long): Flow<List<ShortcutItemEntity>> =
        shortcutDao.observeForCategory(categoryId)

    suspend fun initialize() {
        if (preferences.seeded) return

        database.withTransaction {
            val now = System.currentTimeMillis()
            seededCategories.forEachIndexed { categoryIndex, (categoryName, items) ->
                val categoryId = categoryDao.insert(
                    CategoryEntity(
                        name = categoryName,
                        sortOrder = categoryIndex,
                        createdAt = now + categoryIndex,
                    ),
                )
                items.forEachIndexed { itemIndex, itemName ->
                    shortcutDao.insert(
                        ShortcutItemEntity(
                            categoryId = categoryId,
                            name = itemName,
                            createdAt = now + categoryIndex * 100L + itemIndex,
                        ),
                    )
                }
            }
        }
        preferences.seeded = true
    }

    suspend fun addTask(
        rawContent: String,
        quadrant: Int,
        shortcutId: Long? = null,
        saveAsShortcutInCategoryId: Long? = null,
    ): Long? {
        val content = rawContent.trim()
        if (content.isEmpty()) return null

        return database.withTransaction {
            val now = System.currentTimeMillis()
            val sortOrder = (taskDao.minimumSortOrder(quadrant) ?: 0L) - 1L
            val id = taskDao.insert(
                TaskEntity(
                    content = content,
                    quadrant = quadrant,
                    sortOrder = sortOrder,
                    createdAt = now,
                    updatedAt = now,
                ),
            )

            recordShortcutUse(
                content = content,
                now = now,
                shortcutId = shortcutId,
                saveAsShortcutInCategoryId = saveAsShortcutInCategoryId,
            )
            id
        }
    }

    suspend fun addDailyTask(
        rawContent: String,
        dayKey: String,
        shortcutId: Long? = null,
        saveAsShortcutInCategoryId: Long? = null,
    ): Long? {
        val content = rawContent.trim()
        if (content.isEmpty()) return null

        return database.withTransaction {
            val now = System.currentTimeMillis()
            val sortOrder = (dailyTaskDao.minimumSortOrder(dayKey) ?: 0L) - 1L
            val id = dailyTaskDao.insert(
                DailyTaskEntity(
                    content = content,
                    dayKey = dayKey,
                    sortOrder = sortOrder,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            recordShortcutUse(
                content = content,
                now = now,
                shortcutId = shortcutId,
                saveAsShortcutInCategoryId = saveAsShortcutInCategoryId,
            )
            id
        }
    }

    suspend fun updateTaskText(taskId: Long, content: String) {
        taskDao.updateContent(taskId, content, System.currentTimeMillis())
    }

    suspend fun updateDailyTaskText(taskId: Long, content: String) {
        dailyTaskDao.updateContent(taskId, content, System.currentTimeMillis())
    }

    suspend fun moveTask(taskId: Long, targetQuadrant: Int) {
        database.withTransaction {
            val task = taskDao.getById(taskId) ?: return@withTransaction
            if (task.archivedAt != null || task.quadrant == targetQuadrant) return@withTransaction
            val sortOrder = (taskDao.minimumSortOrder(targetQuadrant) ?: 0L) - 1L
            taskDao.updateQuadrant(
                id = taskId,
                quadrant = targetQuadrant,
                sortOrder = sortOrder,
                updatedAt = System.currentTimeMillis(),
            )
        }
    }

    suspend fun archiveTask(taskId: Long): TaskEntity? {
        return database.withTransaction {
            val task = taskDao.getById(taskId) ?: return@withTransaction null
            if (task.archivedAt != null) return@withTransaction task
            val now = System.currentTimeMillis()
            taskDao.updateArchivedAt(taskId, now, now)
            task.copy(archivedAt = now, updatedAt = now)
        }
    }

    suspend fun restoreTask(taskId: Long): TaskEntity? {
        return database.withTransaction {
            val task = taskDao.getById(taskId) ?: return@withTransaction null
            if (task.archivedAt == null) return@withTransaction task
            val now = System.currentTimeMillis()
            taskDao.updateArchivedAt(taskId, null, now)
            task.copy(archivedAt = null, updatedAt = now)
        }
    }

    suspend fun deleteTask(taskId: Long): TaskEntity? {
        return database.withTransaction {
            val task = taskDao.getById(taskId) ?: return@withTransaction null
            taskDao.deleteById(taskId)
            task
        }
    }

    suspend fun reinsertTask(task: TaskEntity) {
        taskDao.insert(task)
    }

    suspend fun archiveDailyTask(taskId: Long): DailyTaskEntity? {
        return database.withTransaction {
            val task = dailyTaskDao.getById(taskId) ?: return@withTransaction null
            if (task.archivedAt != null) return@withTransaction task
            val now = System.currentTimeMillis()
            dailyTaskDao.updateArchivedAt(taskId, now, now)
            task.copy(archivedAt = now, updatedAt = now)
        }
    }

    suspend fun restoreDailyTask(taskId: Long): DailyTaskEntity? {
        return database.withTransaction {
            val task = dailyTaskDao.getById(taskId) ?: return@withTransaction null
            if (task.archivedAt == null) return@withTransaction task
            val now = System.currentTimeMillis()
            dailyTaskDao.updateArchivedAt(taskId, null, now)
            task.copy(archivedAt = null, updatedAt = now)
        }
    }

    suspend fun deleteDailyTask(taskId: Long): DailyTaskEntity? {
        return database.withTransaction {
            val task = dailyTaskDao.getById(taskId) ?: return@withTransaction null
            dailyTaskDao.deleteById(taskId)
            task
        }
    }

    suspend fun reinsertDailyTask(task: DailyTaskEntity) {
        dailyTaskDao.insert(task)
    }

    suspend fun deleteAllArchivedTasks(): List<TaskEntity> {
        return database.withTransaction {
            val archived = taskDao.getArchived()
            archived.forEach { taskDao.deleteById(it.id) }
            archived
        }
    }

    suspend fun deleteArchivedTasks(taskIds: Set<Long>): List<TaskEntity> {
        if (taskIds.isEmpty()) return emptyList()
        return database.withTransaction {
            val deleted = taskIds.mapNotNull { taskDao.getById(it) }
                .filter { it.archivedAt != null }
            deleted.forEach { taskDao.deleteById(it.id) }
            deleted
        }
    }

    suspend fun restoreArchivedTasks(taskIds: Set<Long>): List<TaskEntity> {
        if (taskIds.isEmpty()) return emptyList()
        return database.withTransaction {
            val now = System.currentTimeMillis()
            val restored = taskIds.mapNotNull { taskDao.getById(it) }
                .filter { it.archivedAt != null }
            restored.forEach { taskDao.updateArchivedAt(it.id, null, now) }
            restored.map { it.copy(archivedAt = null, updatedAt = now) }
        }
    }

    suspend fun reinsertTasks(tasks: List<TaskEntity>) {
        if (tasks.isEmpty()) return
        database.withTransaction {
            tasks.forEach { taskDao.insert(it) }
        }
    }

    suspend fun addCategory(rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        return database.withTransaction {
            if (categoryDao.findByName(name) != null) return@withTransaction false
            categoryDao.insert(
                CategoryEntity(
                    name = name,
                    sortOrder = categoryDao.maximumSortOrder() + 1,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun renameCategory(categoryId: Long, rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        return database.withTransaction {
            val sameName = categoryDao.findByName(name)
            if (sameName != null && sameName.id != categoryId) return@withTransaction false
            categoryDao.rename(categoryId, name)
            true
        }
    }

    suspend fun deleteCategory(categoryId: Long) {
        categoryDao.deleteById(categoryId)
        if (selectedCategoryId == categoryId) selectedCategoryId = 0L
    }

    suspend fun addShortcut(categoryId: Long, rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        return database.withTransaction {
            if (shortcutDao.findInCategory(categoryId, name) != null) return@withTransaction false
            shortcutDao.insert(
                ShortcutItemEntity(
                    categoryId = categoryId,
                    name = name,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun renameShortcut(shortcutId: Long, rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        return database.withTransaction {
            val shortcut = shortcutDao.getById(shortcutId) ?: return@withTransaction false
            val sameName = shortcutDao.findInCategory(shortcut.categoryId, name)
            if (sameName != null && sameName.id != shortcutId) return@withTransaction false
            shortcutDao.rename(shortcutId, name)
            true
        }
    }

    suspend fun deleteShortcut(shortcutId: Long) {
        shortcutDao.deleteById(shortcutId)
    }

    private suspend fun recordShortcutUse(
        content: String,
        now: Long,
        shortcutId: Long?,
        saveAsShortcutInCategoryId: Long?,
    ) {
        if (shortcutId != null) {
            shortcutDao.markUsed(shortcutId, now)
        }

        if (saveAsShortcutInCategoryId != null && shortcutId == null) {
            val existing = shortcutDao.findInCategory(saveAsShortcutInCategoryId, content)
            if (existing == null) {
                shortcutDao.insert(
                    ShortcutItemEntity(
                        categoryId = saveAsShortcutInCategoryId,
                        name = content,
                        createdAt = now,
                    ),
                )
            } else {
                shortcutDao.markUsed(existing.id, now)
            }
        }
    }

    private companion object {
        val seededCategories = listOf(
            "买菜" to listOf("鸡蛋", "牛奶", "青菜", "葱姜蒜", "水果", "肉", "米面", "豆腐"),
            "出门" to listOf("钥匙", "充电宝", "身份证", "准考证", "伞", "耳机", "关门窗水电"),
            "日用" to listOf("拿快递", "卫生纸", "垃圾袋", "洗衣液", "洗发水", "牙膏"),
            "家务" to listOf("倒垃圾", "洗衣服", "扫地拖地", "交水电费", "浇花", "换床单"),
            "工作学习" to listOf("回消息", "交材料", "写总结", "复习", "备份文件"),
        )
    }
}
