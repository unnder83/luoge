package com.luoge.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.luoge.app.data.local.DailyTaskEntity
import com.luoge.app.ui.theme.Border
import com.luoge.app.ui.theme.Surface
import com.luoge.app.ui.theme.TextPrimary
import com.luoge.app.ui.theme.TextSecondary
import com.luoge.app.ui.theme.TextTertiary
import com.luoge.app.ui.theme.TodayAccent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun TodayPanel(
    modifier: Modifier,
    dayKey: String,
    tasks: List<DailyTaskEntity>,
    revealedTaskId: Long?,
    placementMode: Boolean,
    isDropTarget: Boolean,
    onBounds: (Rect) -> Unit,
    onReveal: (Long?) -> Unit,
    onAdd: () -> Unit,
    onPlacePending: () -> Unit,
    onEditTask: (Long) -> Unit,
    onArchiveTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
) {
    val highlighted = isDropTarget || placementMode
    val panelColor = if (highlighted) {
        Color(
            red = Surface.red * 0.94f + TodayAccent.red * 0.06f,
            green = Surface.green * 0.94f + TodayAccent.green * 0.06f,
            blue = Surface.blue * 0.94f + TodayAccent.blue * 0.06f,
            alpha = 1f,
        )
    } else {
        Surface
    }
    val dateLabel = remember(dayKey) {
        runCatching {
            LocalDate.parse(dayKey).format(
                DateTimeFormatter.ofPattern("M月d日 EEE", Locale.CHINA),
            )
        }.getOrDefault(dayKey)
    }
    val listState = rememberLazyListState()
    val topTaskId = tasks.firstOrNull()?.id

    LaunchedEffect(topTaskId) {
        if (topTaskId != null) listState.scrollToItem(0)
    }

    Surface(
        modifier = modifier
            .height(128.dp)
            .onGloballyPositioned { onBounds(it.boundsInRoot()) },
        color = panelColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isDropTarget) 1.5.dp else 1.dp,
            color = when {
                isDropTarget -> TodayAccent.copy(alpha = 0.9f)
                placementMode -> TodayAccent.copy(alpha = 0.5f)
                else -> TodayAccent.copy(alpha = 0.2f)
            },
        ),
        shadowElevation = if (isDropTarget) 8.dp else 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .padding(start = 9.dp, end = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isDropTarget) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(TodayAccent),
                    )
                    Text(
                        text = "今日待办",
                        color = TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    Text(
                        text = dateLabel,
                        color = TodayAccent.copy(alpha = 0.82f),
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    if (tasks.isNotEmpty()) {
                        Text(
                            text = "· ${tasks.size}",
                            color = TextTertiary,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (isDropTarget) {
                        Text(
                            text = "松手加入今日",
                            color = TextPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(end = 5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(TodayAccent.copy(alpha = 0.22f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    } else if (tasks.any { it.archivedAt != null }) {
                        Text(
                            text = "点已归档圆圈可恢复",
                            color = TextTertiary,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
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
                            .clickable(onClick = onAdd),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "把快捷池项目拖到这里，或点右上角 ＋",
                            color = TextTertiary,
                            fontSize = 10.sp,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        state = listState,
                        contentPadding = PaddingValues(start = 5.dp, end = 5.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(tasks, key = { it.id }) { task ->
                            SwipeableTaskCard(
                                itemId = task.id,
                                content = task.content,
                                archived = task.archivedAt != null,
                                compact = true,
                                draggable = false,
                                revealed = revealedTaskId == task.id,
                                onRevealChange = { open ->
                                    onReveal(if (open) task.id else null)
                                },
                                onEdit = { onEditTask(task.id) },
                                onArchive = { onArchiveTask(task.id) },
                                onDelete = { onDeleteTask(task.id) },
                                onDragStart = {},
                                onDrag = {},
                                onDragEnd = {},
                                onDragCancel = {},
                            )
                        }
                    }
                }
            }

            if (placementMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(3f)
                        .clickable(onClick = onPlacePending),
                )
            }
        }
    }
}
