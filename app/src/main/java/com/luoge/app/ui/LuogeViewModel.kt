package com.luoge.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luoge.app.LuogeApplication
import com.luoge.app.data.local.CategoryEntity
import com.luoge.app.data.local.ShortcutItemEntity
import com.luoge.app.data.local.TaskEntity
import com.luoge.app.model.Quadrant
import com.luoge.app.model.UndoKind
import kotlinx.coroutines.channels.Channel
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
)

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

    private val _selectedCategoryId = MutableStateFlow(repository.selectedCategoryId)
    val selectedCategoryId: StateFlow<Long> = _selectedCategoryId.asStateFlow()

    private val _pendingPlacement = MutableStateFlow<PendingPlacement?>(null)
    val pendingPlacement: StateFlow<PendingPlacement?> = _pendingPlacement.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackState?>(null)
    val feedback: StateFlow<FeedbackState?> = _feedback.asStateFlow()

    private val textSaveRequests = Channel<Pair<Long, String>>(Channel.UNLIMITED)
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
            for ((taskId, content) in textSaveRequests) {
                repository.updateTaskText(taskId, content)
            }
        }
    }

    fun task(taskId: Long) = repository.task(taskId)

    fun chooseCategory(categoryId: Long) {
        _selectedCategoryId.value = categoryId
        repository.selectedCategoryId = categoryId
    }

    fun addShortcutToQuadrant(item: ShortcutItemEntity, quadrant: Quadrant) {
        viewModelScope.launch {
            repository.addTask(
                rawContent = item.name,
                quadrant = quadrant.id,
                shortcutId = item.id,
            )
        }
    }

    fun addFreeTextToQuadrant(
        content: String,
        quadrant: Quadrant,
        saveAsShortcutInCategoryId: Long?,
    ) {
        viewModelScope.launch {
            repository.addTask(
                rawContent = content,
                quadrant = quadrant.id,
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

    fun placePending(quadrant: Quadrant) {
        val pending = _pendingPlacement.value ?: return
        _pendingPlacement.value = null
        viewModelScope.launch {
            repository.addTask(
                rawContent = pending.content,
                quadrant = quadrant.id,
                shortcutId = pending.shortcutId,
                saveAsShortcutInCategoryId = pending.saveAsShortcutInCategoryId,
            )
        }
    }

    fun updateTaskText(taskId: Long, content: String) {
        textSaveRequests.trySend(taskId to content)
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
                undoKind = UndoKind.Archive,
                task = archived,
            )
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteTask(taskId) ?: return@launch
            emitFeedback(
                message = "已删除「${deleted.content.displayName()}」",
                undoKind = UndoKind.Delete,
                task = deleted,
            )
        }
    }

    fun restoreArchived(taskId: Long) {
        viewModelScope.launch {
            val restored = repository.restoreTask(taskId) ?: return@launch
            emitFeedback("已恢复到「${Quadrant.fromId(restored.quadrant).label}」")
        }
    }

    fun undoFeedback(token: Long) {
        val feedback = _feedback.value?.takeIf { it.token == token } ?: return
        _feedback.value = null
        val task = feedback.task ?: return
        viewModelScope.launch {
            when (feedback.undoKind) {
                UndoKind.Archive -> repository.restoreTask(task.id)
                UndoKind.Delete -> repository.reinsertTask(task)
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

    private fun emitFeedback(
        message: String,
        undoKind: UndoKind? = null,
        task: TaskEntity? = null,
    ) {
        feedbackCounter += 1
        _feedback.value = FeedbackState(
            token = feedbackCounter,
            message = message,
            undoKind = undoKind,
            task = task,
        )
    }
}

fun String.displayName(): String = if (isBlank()) "未命名事项" else this
