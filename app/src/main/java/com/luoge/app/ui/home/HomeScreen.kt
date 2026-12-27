package com.luoge.app.ui.home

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
import com.luoge.app.data.local.TaskEntity
import com.luoge.app.model.Quadrant
import com.luoge.app.ui.LuogeViewModel
import com.luoge.app.ui.PendingPlacement
import com.luoge.app.ui.theme.Surface2
import com.luoge.app.ui.theme.TextPrimary
import com.luoge.app.ui.theme.TextSecondary
import kotlin.math.roundToInt

private enum class DragKind {
    Task,
    Shortcut,
}

private data class DragSession(
    val kind: DragKind,
    val text: String,
    val taskId: Long? = null,
    val shortcut: ShortcutItemEntity? = null,
    val start: Offset,
    val delta: Offset = Offset.Zero,
) {
    val current: Offset get() = start + delta
}

@Composable
fun HomeScreen(
    viewModel: LuogeViewModel,
    onOpenTask: (Long) -> Unit,
    onOpenArchive: () -> Unit,
    onOpenShortcuts: () -> Unit,
) {
    val tasks by viewModel.activeTasks.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allShortcuts by viewModel.allShortcuts.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val pendingPlacement by viewModel.pendingPlacement.collectAsStateWithLifecycle()
    val archivedCount by viewModel.archivedTasks.collectAsStateWithLifecycle()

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
    var lockedQuadrantId by rememberSaveable { mutableStateOf<Int?>(null) }
    var revealedTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var dragSession by remember { mutableStateOf<DragSession?>(null) }
    val quadrantBounds = remember { mutableStateMapOf<Int, Rect>() }
    val density = LocalDensity.current

    fun targetQuadrant(session: DragSession?): Quadrant? {
        val point = session?.current ?: return null
        val id = quadrantBounds.entries.firstOrNull { it.value.contains(point) }?.key ?: return null
        return Quadrant.fromId(id)
    }

    fun finishDrag() {
        val session = dragSession ?: return
        val target = targetQuadrant(session)
        dragSession = null
        if (target == null) return
        when (session.kind) {
            DragKind.Task -> session.taskId?.let { viewModel.moveTask(it, target) }
            DragKind.Shortcut -> session.shortcut?.let { viewModel.addShortcutToQuadrant(it, target) }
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
                    archivedCount = archivedCount.size,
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
                                lockedQuadrantId = null
                                poolExpanded = true
                            },
                            onClose = {
                                poolExpanded = false
                                lockedQuadrantId = null
                            },
                            onCancelPending = viewModel::cancelPendingPlacement,
                        )

                        QuadrantMatrix(
                            groupedTasks = groupedTasks,
                            revealedTaskId = revealedTaskId,
                            placementMode = pendingPlacement != null,
                            dragTarget = targetQuadrant(dragSession),
                            quadrantBounds = quadrantBounds,
                            onReveal = { revealedTaskId = it },
                            onAddToQuadrant = { quadrant ->
                                revealedTaskId = null
                                lockedQuadrantId = quadrant.id
                                poolExpanded = true
                            },
                            onPlacePending = { quadrant ->
                                viewModel.placePending(quadrant)
                            },
                            onEditTask = onOpenTask,
                            onArchiveTask = viewModel::archiveTask,
                            onDeleteTask = viewModel::deleteTask,
                            onTaskDragStart = { task, rootPosition ->
                                revealedTaskId = null
                                dragSession = DragSession(
                                    kind = DragKind.Task,
                                    text = task.content.ifBlank { "未命名事项" },
                                    taskId = task.id,
                                    start = rootPosition,
                                )
                            },
                            onTaskDrag = { amount ->
                                dragSession = dragSession?.let { it.copy(delta = it.delta + amount) }
                            },
                            onTaskDragEnd = ::finishDrag,
                            onTaskDragCancel = { dragSession = null },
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
                                    lockedQuadrantId = null
                                },
                        )
                        QuickPoolPanel(
                            modifier = Modifier
                                .align(androidx.compose.ui.Alignment.TopCenter)
                                .padding(top = 46.dp)
                                .fillMaxWidth()
                                .fillMaxHeight(0.57f)
                                .alpha(if (dragSession?.kind == DragKind.Shortcut) 0.13f else 1f),
                            categories = categories,
                            selectedCategoryId = selectedCategoryId,
                            shortcuts = shortcuts,
                            lockedQuadrant = lockedQuadrantId?.let(Quadrant::fromId),
                            onSelectCategory = {
                                revealedTaskId = null
                                viewModel.chooseCategory(it)
                            },
                            onOpenManager = {
                                poolExpanded = false
                                lockedQuadrantId = null
                                onOpenShortcuts()
                            },
                            onShortcutClick = { item ->
                                revealedTaskId = null
                                val locked = lockedQuadrantId?.let(Quadrant::fromId)
                                if (locked != null) {
                                    viewModel.addShortcutToQuadrant(item, locked)
                                } else {
                                    viewModel.setPendingPlacement(item.name, shortcut = item)
                                    poolExpanded = false
                                }
                            },
                            onShortcutDragStart = { item, rootPosition ->
                                revealedTaskId = null
                                dragSession = DragSession(
                                    kind = DragKind.Shortcut,
                                    text = item.name,
                                    shortcut = item,
                                    start = rootPosition,
                                )
                            },
                            onShortcutDrag = { amount ->
                                dragSession = dragSession?.let { it.copy(delta = it.delta + amount) }
                            },
                            onShortcutDragEnd = ::finishDrag,
                            onShortcutDragCancel = { dragSession = null },
                            onAddFreeText = { text, saveToCategory ->
                                revealedTaskId = null
                                val categoryId = selectedCategoryId.takeIf {
                                    saveToCategory && it != 0L
                                }
                                val locked = lockedQuadrantId?.let(Quadrant::fromId)
                                if (locked != null) {
                                    viewModel.addFreeTextToQuadrant(text, locked, categoryId)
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
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Color.White.copy(alpha = 0.22f),
                ),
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
