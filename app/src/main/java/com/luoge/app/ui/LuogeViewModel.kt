package com.luoge.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luoge.app.LuogeApplication
import com.luoge.app.data.local.CategoryEntity
import com.luoge.app.data.local.DailyTaskEntity
import com.luoge.app.data.local.ShortcutItemEntity
import com.luoge.app.data.local.TaskEntity
import com.luoge.app.model.Quadrant
import com.luoge.app.model.TaskDestination
import com.luoge.app.model.UndoKind
import java.time.LocalDate
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingPlacement(
    val content: String,
    val shortcutId: Long? = null,
    val saveAsShortcutInCategoryId: Long? = null,
)

data class FeedbackState(
    val token: Long,
    val message: String,
    val undoKind: UndoKind? = null,
    val task: TaskEntity? = null,
    val dailyTask: DailyTaskEntity? = null,
    val tasks: List<TaskEntity> = emptyList(),
)

private data class TextSaveRequest(
    val taskId: Long,
    val content: String,
    val daily: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LuogeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as LuogeApplication).repository

    val activeTasks: StateFlow<List<TaskEntity>> = repository.activeTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val archivedTasks: StateFlow<List<TaskEntity>> = repository.archivedTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val categories: StateFlow<List<CategoryEntity>> = repository.categories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val allShortcuts: StateFlow<List<ShortcutItemEntity>> = repository.allShortcuts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _todayKey = MutableStateFlow(LocalDate.now().toString())
    val todayKey: StateFlow<String> = _todayKey.asStateFlow()

    private val _selectedDayKey = MutableStateFlow(_todayKey.value)
    val selectedDayKey: StateFlow<String> = _selectedDayKey.asStateFlow()

    val dailyTasks: StateFlow<List<DailyTaskEntity>> = _selectedDayKey
        .flatMapLatest { repository.dailyTasks(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _selectedCategoryId = MutableStateFlow(repository.selectedCategoryId)
    val selectedCategoryId: StateFlow<Long> = _selectedCategoryId.asStateFlow()

    private val _pendingPlacement = MutableStateFlow<PendingPlacement?>(null)
    val pendingPlacement: StateFlow<PendingPlacement?> = _pendingPlacement.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackState?>(null)
    val feedback: StateFlow<FeedbackState?> = _feedback.asStateFlow()

    private val textSaveRequests = Channel<TextSaveRequest>(Channel.UNLIMITED)
    private var feedbackCounter = 0L

    init {
        viewModelScope.launch {
            repository.initialize()
            val savedCategory = repository.selectedCategoryId
            val availableCategories = repository.categories.first()
            val selected = availableCategories.firstOrNull { it.id == savedCategory }?.id
                ?: availableCategories.firstOrNull()?.id
                ?: 0L
            chooseCategory(selected)
        }

        viewModelScope.launch {
            categories.filter { it.isNotEmpty() }.collect { availableCategories ->
                if (availableCategories.none { it.id == _selectedCategoryId.value }) {
                    chooseCategory(availableCategories.first().id)
                }
            }
        }

        viewModelScope.launch {
            for (request in textSaveRequests) {
                if (request.daily) {
                    repository.updateDailyTaskText(request.taskId, request.content)
                } else {
                    repository.updateTaskText(request.taskId, request.content)
                }
            }
        }

        viewModelScope.launch {
            while (true) {
                delay(30_000)
                val newToday = LocalDate.now().toString()
                val previousToday = _todayKey.value
                if (newToday != previousToday) {
                    if (_selectedDayKey.value == previousToday) {
                        _selectedDayKey.value = newToday
                    }
                    _todayKey.value = newToday
                }
            }
        }
    }

    fun task(taskId: Long) = repository.task(taskId)

    fun dailyTask(taskId: Long) = repository.dailyTask(taskId)

    fun chooseCategory(categoryId: Long) {
        _selectedCategoryId.value = categoryId
        repository.selectedCategoryId = categoryId
    }

    fun selectDay(rawDayKey: String) {
        val normalized = runCatching { LocalDate.parse(rawDayKey).toString() }.getOrNull() ?: return
        _selectedDayKey.value = normalized
    }

    fun shiftSelectedDay(days: Long) {
        _selectedDayKey.value = LocalDate.parse(_selectedDayKey.value)
            .plusDays(days)
            .toString()
    }

    fun selectToday() {
        _selectedDayKey.value = _todayKey.value
    }

    fun addShortcutToDestination(item: ShortcutItemEntity, destination: TaskDestination) {
        viewModelScope.launch {
            addToDestination(
                content = item.name,
                destination = destination,
                shortcutId = item.id,
                saveAsShortcutInCategoryId = null,
            )
        }
    }

    fun addFreeTextToDestination(
        content: String,
        destination: TaskDestination,
        saveAsShortcutInCategoryId: Long?,
    ) {
        viewModelScope.launch {
            addToDestination(
                content = content,
                destination = destination,
                shortcutId = null,
                saveAsShortcutInCategoryId = saveAsShortcutInCategoryId,
            )
        }
    }

    fun setPendingPlacement(
        content: String,
        shortcut: ShortcutItemEntity? = null,
        saveAsShortcutInCategoryId: Long? = null,
    ) {
        if (content.isBlank()) return
        _pendingPlacement.value = PendingPlacement(
            content = content.trim(),
            shortcutId = shortcut?.id,
            saveAsShortcutInCategoryId = saveAsShortcutInCategoryId,
        )
    }

    fun cancelPendingPlacement() {
        _pendingPlacement.value = null
    }

    fun placePending(destination: TaskDestination) {
        val pending = _pendingPlacement.value ?: return
        _pendingPlacement.value = null
        viewModelScope.launch {
            addToDestination(
                content = pending.content,
                destination = destination,
                shortcutId = pending.shortcutId,
                saveAsShortcutInCategoryId = pending.saveAsShortcutInCategoryId,
            )
        }
    }

    fun copyTaskToToday(content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.addDailyTask(
                rawContent = content,
                dayKey = _selectedDayKey.value,
            )
        }
    }

    fun updateTaskText(taskId: Long, content: String) {
        textSaveRequests.trySend(TextSaveRequest(taskId, content, daily = false))
    }

    fun updateDailyTaskText(taskId: Long, content: String) {
        textSaveRequests.trySend(TextSaveRequest(taskId, content, daily = true))
    }

    fun moveTask(taskId: Long, quadrant: Quadrant) {
        viewModelScope.launch {
            repository.moveTask(taskId, quadrant.id)
        }
    }

    fun moveTaskFromEditor(taskId: Long, quadrant: Quadrant) {
        moveTask(taskId, quadrant)
    }

    fun archiveTask(taskId: Long) {
        viewModelScope.launch {
            val archived = repository.archiveTask(taskId) ?: return@launch
            emitFeedback(
                message = "已归档「${archived.content.displayName()}」",
                undoKind = UndoKind.QuadrantArchive,
                task = archived,
            )
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteTask(taskId) ?: return@launch
            emitFeedback(
                message = "已删除「${deleted.content.displayName()}」",
                undoKind = UndoKind.QuadrantDelete,
                task = deleted,
            )
        }
    }

    fun toggleDailyArchive(taskId: Long) {
        viewModelScope.launch {
            val task = repository.dailyTask(taskId).first() ?: return@launch
            if (task.archivedAt == null) {
                val archived = repository.archiveDailyTask(taskId) ?: return@launch
                emitFeedback(
                    message = "已归档「${archived.content.displayName()}」",
                    undoKind = UndoKind.DailyArchive,
                    dailyTask = archived,
                )
            } else {
                val restored = repository.restoreDailyTask(taskId) ?: return@launch
                emitFeedback("已恢复「${restored.content.displayName()}」")
            }
        }
    }

    fun deleteDailyTask(taskId: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteDailyTask(taskId) ?: return@launch
            emitFeedback(
                message = "已删除「${deleted.content.displayName()}」",
                undoKind = UndoKind.DailyDelete,
                dailyTask = deleted,
            )
        }
    }

    fun restoreArchived(taskId: Long) {
        viewModelScope.launch {
            val restored = repository.restoreTask(taskId) ?: return@launch
            emitFeedback("已恢复到「${Quadrant.fromId(restored.quadrant).label}」")
        }
    }

    fun clearAllArchived() {
        viewModelScope.launch {
            val deleted = repository.deleteAllArchivedTasks()
            if (deleted.isEmpty()) return@launch
            emitFeedback(
                message = "已清空 ${deleted.size} 条归档",
                undoKind = UndoKind.ArchivedBinDelete,
                tasks = deleted,
            )
        }
    }

    fun clearSelectedArchived(taskIds: Set<Long>) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            val deleted = repository.deleteArchivedTasks(taskIds)
            if (deleted.isEmpty()) return@launch
            emitFeedback(
                message = "已清空 ${deleted.size} 条归档",
                undoKind = UndoKind.ArchivedBinDelete,
                tasks = deleted,
            )
        }
    }

    fun restoreSelectedArchived(taskIds: Set<Long>) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            val restored = repository.restoreArchivedTasks(taskIds)
            if (restored.isEmpty()) return@launch
            emitFeedback("已恢复 ${restored.size} 条归档")
        }
    }

    fun undoFeedback(token: Long) {
        val feedback = _feedback.value?.takeIf { it.token == token } ?: return
        _feedback.value = null
        viewModelScope.launch {
            when (feedback.undoKind) {
                UndoKind.QuadrantArchive -> feedback.task?.let {
                    repository.restoreTask(it.id)
                }
                UndoKind.QuadrantDelete -> feedback.task?.let {
                    repository.reinsertTask(it)
                }
                UndoKind.DailyArchive -> feedback.dailyTask?.let {
                    repository.restoreDailyTask(it.id)
                }
                UndoKind.DailyDelete -> feedback.dailyTask?.let {
                    repository.reinsertDailyTask(it)
                }
                UndoKind.ArchivedBinDelete -> repository.reinsertTasks(feedback.tasks)
                null -> Unit
            }
        }
    }

    fun clearFeedback(token: Long) {
        if (_feedback.value?.token == token) {
            _feedback.value = null
        }
    }

    fun addCategory(name: String) {
        viewModelScope.launch {
            if (!repository.addCategory(name)) {
                emitFeedback("分类名不能为空，也不能与现有分类重复")
            }
        }
    }

    fun renameCategory(categoryId: Long, name: String) {
        viewModelScope.launch {
            if (!repository.renameCategory(categoryId, name)) {
                emitFeedback("分类名不能为空，也不能与现有分类重复")
            }
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
        }
    }

    fun addShortcut(categoryId: Long, name: String) {
        viewModelScope.launch {
            if (!repository.addShortcut(categoryId, name)) {
                emitFeedback("项目名不能为空，也不能在这个分类里重复")
            }
        }
    }

    fun renameShortcut(shortcutId: Long, name: String) {
        viewModelScope.launch {
            if (!repository.renameShortcut(shortcutId, name)) {
                emitFeedback("项目名不能为空，也不能在这个分类里重复")
            }
        }
    }

    fun deleteShortcut(shortcutId: Long) {
        viewModelScope.launch {
            repository.deleteShortcut(shortcutId)
        }
    }

    private suspend fun addToDestination(
        content: String,
        destination: TaskDestination,
        shortcutId: Long?,
        saveAsShortcutInCategoryId: Long?,
    ) {
        when (destination) {
            is TaskDestination.Quadrant -> repository.addTask(
                rawContent = content,
                quadrant = destination.quadrant.id,
                shortcutId = shortcutId,
                saveAsShortcutInCategoryId = saveAsShortcutInCategoryId,
            )
            TaskDestination.Today -> repository.addDailyTask(
                rawContent = content,
                dayKey = _selectedDayKey.value,
                shortcutId = shortcutId,
                saveAsShortcutInCategoryId = saveAsShortcutInCategoryId,
            )
        }
    }

    private fun emitFeedback(
        message: String,
        undoKind: UndoKind? = null,
        task: TaskEntity? = null,
        dailyTask: DailyTaskEntity? = null,
        tasks: List<TaskEntity> = emptyList(),
    ) {
        feedbackCounter += 1
        _feedback.value = FeedbackState(
            token = feedbackCounter,
            message = message,
            undoKind = undoKind,
            task = task,
            dailyTask = dailyTask,
            tasks = tasks,
        )
    }
}

fun String.displayName(): String = if (isBlank()) "未命名事项" else this
