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
}
