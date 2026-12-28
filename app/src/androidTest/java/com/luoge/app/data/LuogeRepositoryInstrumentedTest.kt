package com.luoge.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.luoge.app.data.local.LuogeDatabase
import com.luoge.app.model.Quadrant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LuogeRepositoryInstrumentedTest {
    private lateinit var database: LuogeDatabase
    private lateinit var preferences: AppPreferences
    private lateinit var repository: LuogeRepository

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        preferences = AppPreferences(context)
        preferences.seeded = false
        preferences.selectedCategoryId = 0L
        database = Room.inMemoryDatabaseBuilder(context, LuogeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LuogeRepository(database, preferences)
        repository.initialize()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun initializeSeedsFiveCategoriesAndOrdersUsedShortcutsFirst() = runTest {
        val categories = repository.categories.first()
        assertEquals(
            listOf("买菜", "出门", "日用", "家务", "工作学习"),
            categories.map { it.name },
        )

        val groceries = categories.first()
        val initial = repository.shortcuts(groceries.id).first()
        assertEquals("鸡蛋", initial.first().name)
        assertEquals(0, initial.first().useCount)

        val milk = initial.first { it.name == "牛奶" }
        repository.addTask(
            rawContent = milk.name,
            quadrant = Quadrant.ImportantNotUrgent.id,
            shortcutId = milk.id,
        )

        val reordered = repository.shortcuts(groceries.id).first()
        assertEquals("牛奶", reordered.first().name)
        assertEquals(1, reordered.first().useCount)
        assertNotNull(reordered.first().lastUsedAt)

        val reorderedAcrossAllCategories = repository.allShortcuts.first()
            .filter { it.categoryId == groceries.id }
        assertEquals("牛奶", reorderedAcrossAllCategories.first().name)
    }

    @Test
    fun addEditArchiveRestoreAndUndoDeleteKeepTaskIdentity() = runTest {
        val categories = repository.categories.first()
        val groceries = categories.first()
        val egg = repository.shortcuts(groceries.id).first().first { it.name == "鸡蛋" }

        val taskId = repository.addTask(
            rawContent = egg.name,
            quadrant = Quadrant.ImportantUrgent.id,
            shortcutId = egg.id,
        )!!

        repository.updateTaskText(taskId, "鸡蛋和牛奶")
        repository.moveTask(taskId, Quadrant.UrgentNotImportant.id)
        var task = repository.activeTasks.first().single()
        assertEquals(taskId, task.id)
        assertEquals("鸡蛋和牛奶", task.content)
        assertEquals(Quadrant.UrgentNotImportant.id, task.quadrant)

        repository.archiveTask(taskId)
        assertTrue(repository.activeTasks.first().isEmpty())
        assertEquals(taskId, repository.archivedTasks.first().single().id)

        repository.restoreTask(taskId)
        val restored = repository.activeTasks.first().single()
        assertEquals(taskId, restored.id)
        assertEquals(Quadrant.UrgentNotImportant.id, restored.quadrant)

        val deletedSnapshot = repository.deleteTask(taskId)
        assertNotNull(deletedSnapshot)
        assertTrue(repository.activeTasks.first().isEmpty())

        repository.reinsertTask(deletedSnapshot!!)
        val undone = repository.activeTasks.first().single()
        assertEquals(taskId, undone.id)
        assertEquals("鸡蛋和牛奶", undone.content)
        assertNull(undone.archivedAt)
    }

    @Test
    fun customShortcutLifecycleAndCategoryCascadeStayLocal() = runTest {
        assertTrue(repository.addCategory("周末"))
        assertTrue(!repository.addCategory("周末"))

        val weekend = repository.categories.first().first { it.name == "周末" }
        assertTrue(repository.addShortcut(weekend.id, "洗车"))
        assertTrue(!repository.addShortcut(weekend.id, "洗车"))
        assertTrue(repository.renameShortcut(repository.shortcuts(weekend.id).first().single().id, "洗车打蜡"))
        assertEquals("洗车打蜡", repository.shortcuts(weekend.id).first().single().name)

        repository.deleteCategory(weekend.id)
        assertTrue(repository.categories.first().none { it.id == weekend.id })
        assertTrue(repository.allShortcuts.first().none { it.categoryId == weekend.id })
    }

    @Test
    fun freeTextCanBeSavedIntoCurrentCategory() = runTest {
        val groceries = repository.categories.first().first()
        val taskId = repository.addTask(
            rawContent = "电池",
            quadrant = Quadrant.Neither.id,
            saveAsShortcutInCategoryId = groceries.id,
        )!!

        assertEquals("电池", repository.activeTasks.first().single { it.id == taskId }.content)
        val battery = repository.shortcuts(groceries.id).first().first { it.name == "电池" }
        assertEquals(0, battery.useCount)

        repository.addTask(
            rawContent = "电池",
            quadrant = Quadrant.ImportantNotUrgent.id,
            saveAsShortcutInCategoryId = groceries.id,
        )
        assertEquals(
            1,
            repository.shortcuts(groceries.id).first().single { it.name == "电池" }.useCount,
        )
    }

    @Test
    fun dailyTasksAreIndependentByDayAndArchiveStaysInPlace() = runTest {
        val groceries = repository.categories.first().first()
        val egg = repository.shortcuts(groceries.id).first().first { it.name == "鸡蛋" }
        val today = "2026-12-27"
        val tomorrow = "2026-12-28"

        val archivedId = repository.addDailyTask(
            rawContent = egg.name,
            dayKey = today,
            shortcutId = egg.id,
        )!!
        repository.addDailyTask("带钥匙", today)
        repository.addDailyTask("明天的任务", tomorrow)
        repository.addTask("象限任务", Quadrant.ImportantUrgent.id)

        repository.archiveDailyTask(archivedId)
        val todayTasks = repository.dailyTasks(today).first()
        val archived = todayTasks.single { it.id == archivedId }
        assertNotNull(archived.archivedAt)
        assertEquals(setOf("鸡蛋", "带钥匙"), todayTasks.map { it.content }.toSet())
        assertEquals(listOf("明天的任务"), repository.dailyTasks(tomorrow).first().map { it.content })
        assertTrue(repository.activeTasks.first().none { it.content == "鸡蛋" })

        repository.restoreDailyTask(archivedId)
        assertNull(repository.dailyTasks(today).first().single { it.id == archivedId }.archivedAt)

        val deleted = repository.deleteDailyTask(archivedId)!!
        repository.reinsertDailyTask(deleted)
        assertEquals(archivedId, repository.dailyTasks(today).first().first { it.content == "鸡蛋" }.id)
    }

    @Test
    fun archivedBinSupportsOneClickClearSelectionClearAndUndo() = runTest {
        val firstId = repository.addTask("一", Quadrant.ImportantUrgent.id)!!
        val secondId = repository.addTask("二", Quadrant.ImportantNotUrgent.id)!!
        val thirdId = repository.addTask("三", Quadrant.Neither.id)!!
        repository.archiveTask(firstId)
        repository.archiveTask(secondId)
        repository.archiveTask(thirdId)

        val restoredSelected = repository.restoreArchivedTasks(setOf(firstId, thirdId))
        assertEquals(setOf(firstId, thirdId), restoredSelected.map { it.id }.toSet())
        assertEquals(setOf(firstId, thirdId), repository.activeTasks.first().map { it.id }.toSet())
        assertEquals(listOf(secondId), repository.archivedTasks.first().map { it.id })

        repository.archiveTask(firstId)
        repository.archiveTask(thirdId)

        val selectedDeleted = repository.deleteArchivedTasks(setOf(firstId, thirdId))
        assertEquals(setOf(firstId, thirdId), selectedDeleted.map { it.id }.toSet())
        assertEquals(listOf(secondId), repository.archivedTasks.first().map { it.id })

        val allDeleted = repository.deleteAllArchivedTasks()
        assertEquals(listOf(secondId), allDeleted.map { it.id })
        assertTrue(repository.archivedTasks.first().isEmpty())

        repository.reinsertTasks(selectedDeleted + allDeleted)
        assertEquals(
            setOf(firstId, secondId, thirdId),
            repository.archivedTasks.first().map { it.id }.toSet(),
        )
    }
}
