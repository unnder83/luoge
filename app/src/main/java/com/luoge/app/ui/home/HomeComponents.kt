package com.luoge.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.luoge.app.data.local.CategoryEntity
import com.luoge.app.data.local.DailyTaskEntity
import com.luoge.app.data.local.ShortcutItemEntity
import com.luoge.app.data.local.TaskEntity
import com.luoge.app.model.Quadrant
import com.luoge.app.model.TaskDestination
import com.luoge.app.ui.PendingPlacement
import com.luoge.app.ui.components.color
import com.luoge.app.ui.displayName
import com.luoge.app.ui.theme.Background
import com.luoge.app.ui.theme.Border
import com.luoge.app.ui.theme.BorderStrong
import com.luoge.app.ui.theme.Danger
import com.luoge.app.ui.theme.Success
import com.luoge.app.ui.theme.Surface
import com.luoge.app.ui.theme.Surface2
import com.luoge.app.ui.theme.Surface3
import com.luoge.app.ui.theme.TextPrimary
import com.luoge.app.ui.theme.TextSecondary
import com.luoge.app.ui.theme.TextTertiary
import com.luoge.app.ui.theme.TodayAccent
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun HomeTopBar(
    archivedCount: Int,
    onOpenArchive: () -> Unit,
) {
    val dateText = remember {
        LocalDateTime.now().format(
            DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA),
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .padding(start = 15.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "落格",
                color = TextPrimary,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "想到就落格 · $dateText",
                color = TextSecondary,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            )
        }
        Box(
            modifier = Modifier
                .heightIn(min = 42.dp)
                .clip(RoundedCornerShape(11.dp))
                .clickable(role = Role.Button, onClick = onOpenArchive)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "▣",
                    color = TextSecondary,
                    fontSize = 12.sp,
                )
                Text(
                    text = "归档",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (archivedCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Surface3)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = archivedCount.toString(),
                            color = TextPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickPoolDock(
    expanded: Boolean,
    pending: PendingPlacement?,
    selectedCategoryName: String,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onCancelPending: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    if (pending != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 3.dp)
                .height(42.dp),
            color = Color(0xFF20293A),
            shape = shape,
            border = BorderStroke(1.dp, TextPrimary.copy(alpha = 0.2f)),
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(TextPrimary),
                )
                Text(
                    text = pending.content,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .weight(1f),
                )
                Text(
                    text = "点象限或待办区放入",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onCancelPending),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("×", color = TextSecondary, fontSize = 20.sp)
                }
            }
        }
        return
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 9.dp, vertical = 3.dp)
            .height(40.dp)
            .pointerInput(expanded) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (total > 22f && !expanded) onOpen()
                        if (total < -22f && expanded) onClose()
                        total = 0f
                    },
                    onDragCancel = { total = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        total += dragAmount
                    },
                )
            }
            .clip(shape)
            .clickable(role = Role.Button) {
                if (expanded) onClose() else onOpen()
            },
        color = Surface2,
        shape = shape,
        border = BorderStroke(1.dp, Border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(end = 8.dp),
            ) {
                repeat(2) {
                    Box(
                        Modifier
                            .size(width = 13.dp, height = 1.5.dp)
                            .background(TextTertiary, RoundedCornerShape(2.dp)),
                    )
                }
            }
            Text(
                text = "快捷池",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "· $selectedCategoryName",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (expanded) "收起 ⌃" else "下拉 ⌄",
                color = TextTertiary,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
internal fun QuickPoolPanel(
    modifier: Modifier,
    categories: List<CategoryEntity>,
    selectedCategoryId: Long,
    shortcuts: List<ShortcutItemEntity>,
    lockedDestination: TaskDestination?,
    deleteMode: Boolean,
    onSelectCategory: (Long) -> Unit,
    onOpenManager: () -> Unit,
    onToggleDeleteMode: () -> Unit,
    onDeleteShortcut: (Long) -> Unit,
    onShortcutClick: (ShortcutItemEntity) -> Unit,
    onShortcutDragStart: (ShortcutItemEntity, Offset) -> Unit,
    onShortcutDrag: (Offset) -> Unit,
    onShortcutDragEnd: () -> Unit,
    onShortcutDragCancel: () -> Unit,
    onAddFreeText: (String, Boolean) -> Unit,
) {
    Surface(
        modifier = modifier.zIndex(5f),
        color = Surface,
        shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
        border = BorderStroke(1.dp, BorderStrong),
        shadowElevation = 12.dp,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(start = 14.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (lockedDestination != null) {
                    val targetColor = when (lockedDestination) {
                        is TaskDestination.Quadrant -> lockedDestination.quadrant.color()
                        TaskDestination.Today -> TodayAccent
                    }
                    val targetLabel = when (lockedDestination) {
                        is TaskDestination.Quadrant -> lockedDestination.quadrant.label
                        TaskDestination.Today -> "待办区"
                    }
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(targetColor),
                    )
                    Text(
                        text = "添加到：$targetLabel",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(start = 7.dp)
                            .weight(1f),
                    )
                } else {
                    Text(
                        text = "快捷池",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (deleteMode) {
                            "点词条上的 × 直接移除"
                        } else {
                            "点选或长按拖拽"
                        },
                        color = if (deleteMode) Danger else TextTertiary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(end = 5.dp)
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (deleteMode) Danger.copy(alpha = 0.2f) else Surface2)
                        .clickable(role = Role.Button, onClick = onToggleDeleteMode),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = if (deleteMode) "退出移除模式" else "移除快捷项目",
                        tint = Danger,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Surface2)
                        .clickable(role = Role.Button, onClick = onOpenManager),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "＋",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (categories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "快捷池还是空的，点右上角 ＋ 新建分类",
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }
            } else {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(39.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(categories, key = { it.id }) { category ->
                        val selected = category.id == selectedCategoryId
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) TextPrimary else Surface2)
                                .clickable { onSelectCategory(category.id) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = category.name,
                                color = if (selected) Background else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }

                if (shortcuts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "这个分类还没有项目，可以从下方输入，或在 ＋ 里新增",
                            color = TextTertiary,
                            fontSize = 11.sp,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 70.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        items(shortcuts, key = { it.id }) { item ->
                            ShortcutChip(
                                item = item,
                                deleteMode = deleteMode,
                                onClick = { onShortcutClick(item) },
                                onDelete = { onDeleteShortcut(item.id) },
                                onDragStart = { onShortcutDragStart(item, it) },
                                onDrag = onShortcutDrag,
                                onDragEnd = onShortcutDragEnd,
                                onDragCancel = onShortcutDragCancel,
                            )
                        }
                    }
                }
            }

            var input by rememberSaveable(selectedCategoryId) { mutableStateOf("") }
            var saveToCategory by rememberSaveable { mutableStateOf(true) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Surface)
                    .padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text("临时事项，如：给电动车充电", color = TextTertiary, fontSize = 13.sp)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = TextPrimary,
                            fontSize = 14.sp,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val value = input.trim()
                                if (value.isNotEmpty()) {
                                    onAddFreeText(value, saveToCategory)
                                    input = ""
                                }
                            },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = TextPrimary,
                            focusedBorderColor = BorderStrong,
                            unfocusedBorderColor = Border,
                            focusedContainerColor = Background,
                            unfocusedContainerColor = Background,
                        ),
                    )
                    Button(
                        onClick = {
                            val value = input.trim()
                            if (value.isNotEmpty()) {
                                onAddFreeText(value, saveToCategory)
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank(),
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextPrimary,
                            contentColor = Background,
                            disabledContainerColor = Surface3,
                            disabledContentColor = TextTertiary,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Text("添加", fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(31.dp)
                        .padding(start = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = saveToCategory,
                        onCheckedChange = { saveToCategory = it },
                        modifier = Modifier.size(31.dp),
                        colors = CheckboxDefaults.colors(
                            checkedColor = TextPrimary,
                            checkmarkColor = Background,
                            uncheckedColor = TextTertiary,
                        ),
                    )
                    Text(
                        text = "同时存入「${categories.firstOrNull { it.id == selectedCategoryId }?.name ?: "当前分类"}」",
                        color = TextSecondary,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "按使用次数排序",
                        color = TextTertiary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(end = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutChip(
    item: ShortcutItemEntity,
    deleteMode: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .onGloballyPositioned { coordinates = it }
            .then(
                if (deleteMode) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(item.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { local ->
                                    val root = coordinates?.localToRoot(local) ?: Offset.Zero
                                    onDragStart(root)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    onDrag(amount)
                                },
                                onDragEnd = onDragEnd,
                                onDragCancel = onDragCancel,
                            )
                        }
                        .clickable(onClick = onClick)
                },
            ),
        color = if (deleteMode) Danger.copy(alpha = 0.08f) else Surface2,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(
            1.dp,
            if (deleteMode) Danger.copy(alpha = 0.24f) else Border,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.name,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (deleteMode) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDelete),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "×",
                        color = Danger,
                        fontSize = 16.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else if (item.useCount > 0) {
                Text(
                    text = item.useCount.toString(),
                    color = TextTertiary,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}

@Composable
internal fun QuadrantMatrix(
    groupedTasks: Map<Quadrant, List<TaskEntity>>,
    revealedTaskId: Long?,
    placementMode: Boolean,
    dragTarget: Quadrant?,
    quadrantBounds: MutableMap<Int, Rect>,
    onReveal: (Long?) -> Unit,
    onAddToQuadrant: (Quadrant) -> Unit,
    onPlacePending: (Quadrant) -> Unit,
    onEditTask: (Long) -> Unit,
    onArchiveTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onTaskDragStart: (TaskEntity, Offset) -> Unit,
    onTaskDrag: (Offset) -> Unit,
    onTaskDragEnd: () -> Unit,
    onTaskDragCancel: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Quadrant.entries.take(2).forEach { quadrant ->
                QuadrantCard(
                    quadrant = quadrant,
                    tasks = groupedTasks[quadrant].orEmpty(),
                    modifier = Modifier.weight(1f),
                    revealedTaskId = revealedTaskId,
                    placementMode = placementMode,
                    isDropTarget = dragTarget == quadrant,
                    onBounds = { quadrantBounds[quadrant.id] = it },
                    onReveal = onReveal,
                    onAdd = { onAddToQuadrant(quadrant) },
                    onPlace = { onPlacePending(quadrant) },
                    onEditTask = onEditTask,
                    onArchiveTask = onArchiveTask,
                    onDeleteTask = onDeleteTask,
                    onTaskDragStart = onTaskDragStart,
                    onTaskDrag = onTaskDrag,
                    onTaskDragEnd = onTaskDragEnd,
                    onTaskDragCancel = onTaskDragCancel,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Quadrant.entries.drop(2).forEach { quadrant ->
                QuadrantCard(
                    quadrant = quadrant,
                    tasks = groupedTasks[quadrant].orEmpty(),
                    modifier = Modifier.weight(1f),
                    revealedTaskId = revealedTaskId,
                    placementMode = placementMode,
                    isDropTarget = dragTarget == quadrant,
                    onBounds = { quadrantBounds[quadrant.id] = it },
                    onReveal = onReveal,
                    onAdd = { onAddToQuadrant(quadrant) },
                    onPlace = { onPlacePending(quadrant) },
                    onEditTask = onEditTask,
                    onArchiveTask = onArchiveTask,
                    onDeleteTask = onDeleteTask,
                    onTaskDragStart = onTaskDragStart,
                    onTaskDrag = onTaskDrag,
                    onTaskDragEnd = onTaskDragEnd,
                    onTaskDragCancel = onTaskDragCancel,
                )
            }
        }
    }
}

@Composable
private fun QuadrantCard(
    quadrant: Quadrant,
    tasks: List<TaskEntity>,
    modifier: Modifier,
    revealedTaskId: Long?,
    placementMode: Boolean,
    isDropTarget: Boolean,
    onBounds: (Rect) -> Unit,
    onReveal: (Long?) -> Unit,
    onAdd: () -> Unit,
    onPlace: () -> Unit,
    onEditTask: (Long) -> Unit,
    onArchiveTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onTaskDragStart: (TaskEntity, Offset) -> Unit,
    onTaskDrag: (Offset) -> Unit,
    onTaskDragEnd: () -> Unit,
    onTaskDragCancel: () -> Unit,
) {
    val tint = quadrant.color()
    val emphasized = isDropTarget || placementMode
    val cardColor = if (emphasized) {
        Color(
            red = (Surface.red * 0.94f + tint.red * 0.06f),
            green = (Surface.green * 0.94f + tint.green * 0.06f),
            blue = (Surface.blue * 0.94f + tint.blue * 0.06f),
            alpha = 1f,
        )
    } else {
        Surface
    }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .onGloballyPositioned { coordinates ->
                onBounds(coordinates.boundsInRoot())
            }
            .graphicsLayer {
                if (isDropTarget) {
                    scaleX = 1.012f
                    scaleY = 1.012f
                }
            },
        color = cardColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isDropTarget) 1.5.dp else 1.dp,
            color = when {
                isDropTarget -> tint.copy(alpha = 0.9f)
                placementMode -> tint.copy(alpha = 0.5f)
                else -> tint.copy(alpha = 0.2f)
            },
        ),
        shadowElevation = if (isDropTarget) 8.dp else 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(35.dp)
                        .padding(start = 8.dp, end = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isDropTarget) 9.dp else 6.dp)
                            .clip(CircleShape)
                            .background(tint),
                    )
                    Text(
                        text = quadrant.label,
                        color = TextPrimary,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 5.dp),
                    )
                    if (tasks.isNotEmpty()) {
                        Text(
                            text = tasks.size.toString(),
                            color = TextTertiary,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(role = Role.Button, onClick = onAdd),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "＋",
                            color = TextSecondary,
                            fontSize = 18.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                if (tasks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 5.dp, end = 5.dp, bottom = 7.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onAdd),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "点此添加",
                            color = TextTertiary,
                            fontSize = 10.5.sp,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(start = 5.dp, end = 5.dp, bottom = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(tasks, key = { it.id }) { task ->
                            SwipeableTaskCard(
                                itemId = task.id,
                                content = task.content,
                                archived = false,
                                compact = false,
                                revealed = revealedTaskId == task.id,
                                onRevealChange = { open ->
                                    onReveal(if (open) task.id else null)
                                },
                                onEdit = { onEditTask(task.id) },
                                onArchive = { onArchiveTask(task.id) },
                                onDelete = { onDeleteTask(task.id) },
                                onDragStart = { onTaskDragStart(task, it) },
                                onDrag = onTaskDrag,
                                onDragEnd = onTaskDragEnd,
                                onDragCancel = onTaskDragCancel,
                            )
                        }
                        item(key = "blank-${quadrant.id}") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(role = Role.Button, onClick = onAdd),
                            )
                        }
                    }
                }
            }

            if (isDropTarget) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(tint.copy(alpha = 0.24f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "松手移入",
                        color = TextPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (placementMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(3f)
                        .clickable(onClick = onPlace),
                )
            }
        }
    }
}

@Composable
internal fun SwipeableTaskCard(
    itemId: Long,
    content: String,
    archived: Boolean,
    compact: Boolean,
    draggable: Boolean = true,
    revealed: Boolean,
    onRevealChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    var progress by remember(itemId) { mutableFloatStateOf(if (revealed) 1f else 0f) }
    var dragging by remember { mutableStateOf(false) }
    var traySwipe by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(revealed) {
        progress = if (revealed) 1f else 0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1).toFloat() },
    ) {
        Row(
            modifier = Modifier
                .matchParentSize()
                .background(Surface2, RoundedCornerShape(10.dp))
                .border(1.dp, Border, RoundedCornerShape(10.dp))
                .pointerInput(revealed) {
                    detectHorizontalDragGestures(
                        onDragStart = { traySwipe = 0f },
                        onHorizontalDrag = { change, amount ->
                            if (revealed) {
                                change.consume()
                                traySwipe += amount
                            }
                        },
                        onDragEnd = {
                            if (revealed && traySwipe > 28f) onRevealChange(false)
                            traySwipe = 0f
                        },
                        onDragCancel = { traySwipe = 0f },
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable {
                        onRevealChange(false)
                        onEdit()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("编辑", color = TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable {
                        onRevealChange(false)
                        onArchive()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (archived) "恢复" else "归档",
                    color = Success,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable {
                        onRevealChange(false)
                        onDelete()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("删除", color = Danger, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 40.dp else 46.dp)
                .onGloballyPositioned { coordinates = it }
                .graphicsLayer {
                    translationX = -progress * widthPx
                    alpha = if (dragging) 0.28f else 1f
                }
                .pointerInput(itemId) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            if (dragging) return@detectHorizontalDragGestures
                            change.consume()
                            progress = (progress - dragAmount / widthPx).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            if (dragging) return@detectHorizontalDragGestures
                            val shouldOpen = progress >= 0.24f
                            progress = if (shouldOpen) 1f else 0f
                            onRevealChange(shouldOpen)
                        },
                        onDragCancel = {
                            if (!dragging) progress = if (revealed) 1f else 0f
                        },
                    )
                }
                .then(
                    if (draggable) {
                        Modifier.pointerInput(itemId) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { local ->
                                    dragging = true
                                    onRevealChange(false)
                                    val root = coordinates?.localToRoot(local) ?: Offset.Zero
                                    onDragStart(root)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    onDrag(amount)
                                },
                                onDragEnd = {
                                    dragging = false
                                    onDragEnd()
                                },
                                onDragCancel = {
                                    dragging = false
                                    onDragCancel()
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
            color = if (archived) Color(0xFF181E28) else Surface2,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = if (compact) 40.dp else 46.dp)
                        .clickable(role = Role.Button) {
                            onRevealChange(false)
                            onArchive()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (archived) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Success.copy(alpha = 0.16f))
                                .border(1.5.dp, Success, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "✓",
                                color = Success,
                                fontSize = 9.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .border(1.5.dp, TextTertiary, CircleShape),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = if (compact) 40.dp else 46.dp)
                        .clickable(role = Role.Button) {
                            onRevealChange(false)
                            onEdit()
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = content.displayName(),
                        color = when {
                            archived -> TextTertiary
                            content.isBlank() -> TextTertiary
                            else -> TextPrimary
                        },
                        fontSize = 12.5.sp,
                        lineHeight = 16.5.sp,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (archived) TextDecoration.LineThrough else null,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = if (compact) 40.dp else 46.dp)
                        .clickable(role = Role.Button) {
                            onRevealChange(false)
                            onDelete()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "×",
                        color = TextTertiary.copy(alpha = 0.75f),
                        fontSize = 18.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}
