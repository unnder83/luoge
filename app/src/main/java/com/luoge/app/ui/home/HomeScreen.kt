package com.luoge.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luoge.app.data.local.ShortcutItemEntity
import com.luoge.app.model.Quadrant
import com.luoge.app.model.TaskDestination
import com.luoge.app.ui.LuogeViewModel
import com.luoge.app.ui.PendingPlacement
import com.luoge.app.ui.theme.Surface2
import com.luoge.app.ui.theme.TextPrimary
import kotlin.math.roundToInt

private enum class DragKind {
    Task,
    Shortcut,
}

private sealed interface DropTarget {
    data class Zone(val quadrant: Quadrant) : DropTarget

    data object Today : DropTarget
}

private data class DragSession(
    val kind: DragKind,
    val text: String,
    val sourceContent: String? = null,
    val taskId: Long? = null,
    val shortcut: ShortcutItemEntity? = null,
    val start: Offset,
    val delta: Offset = Offset.Zero,
) {
    val current: Offset get() = start + delta
}

private const val TODAY_TARGET_CODE = 4

private fun Int.toDestination(): TaskDestination =
    if (this == TODAY_TARGET_CODE) {
        TaskDestination.Today
    } else {
        TaskDestination.Quadrant(Quadrant.fromId(this))
    }

@Composable
fun HomeScreen(
    viewModel: LuogeViewModel,
    onOpenTask: (Long) -> Unit,
    onOpenDailyTask: (Long) -> Unit,
    onOpenArchive: () -> Unit,
    onOpenShortcuts: () -> Unit,
) {
    val tasks by viewModel.activeTasks.collectAsStateWithLifecycle()
    val archivedTasks by viewModel.archivedTasks.collectAsStateWithLifecycle()
    val dailyTasks by viewModel.dailyTasks.collectAsStateWithLifecycle()
    val actualTodayKey by viewModel.todayKey.collectAsStateWithLifecycle()
    val selectedDayKey by viewModel.selectedDayKey.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allShortcuts by viewModel.allShortcuts.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val pendingPlacement by viewModel.pendingPlacement.collectAsStateWithLifecycle()

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val shortcuts = remember(allShortcuts, selectedCategoryId) {
        allShortcuts.filter { it.categoryId == selectedCategoryId }
    }
    val groupedTasks = remember(tasks) {
        Quadrant.entries.associateWith { quadrant ->
            tasks.filter { it.quadrant == quadrant.id }
        }
    }

    var poolExpanded by rememberSaveable { mutableStateOf(false) }
    var lockedTargetCode by rememberSaveable { mutableStateOf<Int?>(null) }
    var revealedTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var revealedDailyTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var shortcutDeleteMode by rememberSaveable { mutableStateOf(false) }
    var dragSession by remember { mutableStateOf<DragSession?>(null) }
    val quadrantBounds = remember { mutableStateMapOf<Int, Rect>() }
    val todayBounds = remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current

    val lockedDestination = lockedTargetCode?.toDestination()

    fun dropTarget(session: DragSession?): DropTarget? {
        val point = session?.current ?: return null
        if (todayBounds.value.contains(point)) return DropTarget.Today
        val quadrantId = quadrantBounds.entries
            .firstOrNull { it.value.contains(point) }
            ?.key
            ?: return null
        return DropTarget.Zone(Quadrant.fromId(quadrantId))
    }

    fun clearDrag() {
        dragSession = null
    }

    fun finishDrag() {
        val session = dragSession ?: return
        val target = dropTarget(session)
        dragSession = null
        if (target == null) return

        when (target) {
            DropTarget.Today -> when (session.kind) {
                DragKind.Task -> session.sourceContent?.let(viewModel::copyTaskToToday)
                DragKind.Shortcut -> session.shortcut?.let {
                    viewModel.addShortcutToDestination(it, TaskDestination.Today)
                }
            }
            is DropTarget.Zone -> when (session.kind) {
                DragKind.Task -> session.taskId?.let {
                    viewModel.moveTask(it, target.quadrant)
                }
                DragKind.Shortcut -> session.shortcut?.let {
                    viewModel.addShortcutToDestination(
                        it,
                        TaskDestination.Quadrant(target.quadrant),
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HomeTopBar(
                    archivedCount = archivedTasks.size,
                    onOpenArchive = onOpenArchive,
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        QuickPoolDock(
                            expanded = poolExpanded,
                            pending = pendingPlacement,
                            selectedCategoryName = selectedCategory?.name ?: "快捷池",
                            onOpen = {
                                revealedTaskId = null
                                revealedDailyTaskId = null
                                shortcutDeleteMode = false
                                lockedTargetCode = null
                                poolExpanded = true
                            },
                            onClose = {
                                poolExpanded = false
                                shortcutDeleteMode = false
                                lockedTargetCode = null
                            },
                            onCancelPending = viewModel::cancelPendingPlacement,
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            QuadrantMatrix(
                                groupedTasks = groupedTasks,
                                revealedTaskId = revealedTaskId,
                                placementMode = pendingPlacement != null,
                                dragTarget = (dropTarget(dragSession) as? DropTarget.Zone)?.quadrant,
                                quadrantBounds = quadrantBounds,
                                onReveal = {
                                    revealedTaskId = it
                                    if (it != null) revealedDailyTaskId = null
                                },
                                onAddToQuadrant = { quadrant ->
                                    revealedTaskId = null
                                    revealedDailyTaskId = null
                                    lockedTargetCode = quadrant.id
                                    poolExpanded = true
                                },
                                onPlacePending = { quadrant ->
                                    viewModel.placePending(TaskDestination.Quadrant(quadrant))
                                },
                                onEditTask = onOpenTask,
                                onArchiveTask = viewModel::archiveTask,
                                onDeleteTask = viewModel::deleteTask,
                                onTaskDragStart = { task, rootPosition ->
                                    revealedTaskId = null
                                    revealedDailyTaskId = null
                                    dragSession = DragSession(
                                        kind = DragKind.Task,
                                        text = task.content.ifBlank { "未命名事项" },
                                        sourceContent = task.content,
                                        taskId = task.id,
                                        start = rootPosition,
                                    )
                                },
                                onTaskDrag = { amount ->
                                    dragSession = dragSession?.let {
                                        it.copy(delta = it.delta + amount)
                                    }
                                },
                                onTaskDragEnd = ::finishDrag,
                                onTaskDragCancel = ::clearDrag,
                            )
                        }

                        TodayPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .padding(bottom = 4.dp),
                            selectedDayKey = selectedDayKey,
                            actualTodayKey = actualTodayKey,
                            tasks = dailyTasks,
                            revealedTaskId = revealedDailyTaskId,
                            placementMode = pendingPlacement != null,
                            isDropTarget = dropTarget(dragSession) == DropTarget.Today,
                            onBounds = { todayBounds.value = it },
                            onReveal = {
                                revealedDailyTaskId = it
                                if (it != null) revealedTaskId = null
                            },
                            onPreviousDay = { viewModel.shiftSelectedDay(-1) },
                            onNextDay = { viewModel.shiftSelectedDay(1) },
                            onReturnToday = viewModel::selectToday,
                            onSelectDay = viewModel::selectDay,
                            onAdd = {
                                revealedTaskId = null
                                revealedDailyTaskId = null
                                lockedTargetCode = TODAY_TARGET_CODE
                                poolExpanded = true
                            },
                            onPlacePending = {
                                viewModel.placePending(TaskDestination.Today)
                            },
                            onEditTask = onOpenDailyTask,
                            onArchiveTask = viewModel::toggleDailyArchive,
                            onDeleteTask = viewModel::deleteDailyTask,
                        )
                    }

                    if (poolExpanded) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 46.dp)
                                .background(Color.Black.copy(alpha = 0.48f))
                                .clickable(enabled = dragSession == null) {
                                    poolExpanded = false
                                    shortcutDeleteMode = false
                                    lockedTargetCode = null
                                },
                        )
                        QuickPoolPanel(
                            modifier = Modifier
                                .align(androidx.compose.ui.Alignment.TopCenter)
                                .padding(top = 46.dp)
                                .fillMaxWidth()
                                .fillMaxHeight(0.55f)
                                .alpha(if (dragSession?.kind == DragKind.Shortcut) 0.13f else 1f),
                            categories = categories,
                            selectedCategoryId = selectedCategoryId,
                            shortcuts = shortcuts,
                            lockedDestination = lockedDestination,
                            deleteMode = shortcutDeleteMode,
                            onSelectCategory = {
                                revealedTaskId = null
                                revealedDailyTaskId = null
                                viewModel.chooseCategory(it)
                            },
                            onOpenManager = {
                                poolExpanded = false
                                shortcutDeleteMode = false
                                lockedTargetCode = null
                                onOpenShortcuts()
                            },
                            onToggleDeleteMode = {
                                shortcutDeleteMode = !shortcutDeleteMode
                                revealedTaskId = null
                                revealedDailyTaskId = null
                            },
                            onDeleteShortcut = viewModel::deleteShortcut,
                            onShortcutClick = { item ->
                                revealedTaskId = null
                                revealedDailyTaskId = null
                                val destination = lockedDestination
                                if (destination != null) {
                                    viewModel.addShortcutToDestination(item, destination)
                                } else {
                                    viewModel.setPendingPlacement(item.name, shortcut = item)
                                    poolExpanded = false
                                }
                            },
                            onShortcutDragStart = { item, rootPosition ->
                                revealedTaskId = null
                                revealedDailyTaskId = null
                                dragSession = DragSession(
                                    kind = DragKind.Shortcut,
                                    text = item.name,
                                    shortcut = item,
                                    start = rootPosition,
                                )
                            },
                            onShortcutDrag = { amount ->
                                dragSession = dragSession?.let {
                                    it.copy(delta = it.delta + amount)
                                }
                            },
                            onShortcutDragEnd = ::finishDrag,
                            onShortcutDragCancel = ::clearDrag,
                            onAddFreeText = { text, saveToCategory ->
                                revealedTaskId = null
                                revealedDailyTaskId = null
                                val categoryId = selectedCategoryId.takeIf {
                                    saveToCategory && it != 0L
                                }
                                val destination = lockedDestination
                                if (destination != null) {
                                    viewModel.addFreeTextToDestination(
                                        content = text,
                                        destination = destination,
                                        saveAsShortcutInCategoryId = categoryId,
                                    )
                                } else {
                                    viewModel.setPendingPlacement(
                                        content = text,
                                        saveAsShortcutInCategoryId = categoryId,
                                    )
                                    poolExpanded = false
                                }
                            },
                        )
                    }
                }
            }
        }

        dragSession?.let { session ->
            val x = session.current.x - with(density) { 48.dp.toPx() }
            val y = session.current.y - with(density) { 24.dp.toPx() }
            Surface(
                modifier = Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .zIndex(20f),
                color = Surface2,
                shape = RoundedCornerShape(11.dp),
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            ) {
                Text(
                    text = session.text,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }
}
