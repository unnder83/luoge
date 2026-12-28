package com.luoge.app.ui.archive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luoge.app.data.local.TaskEntity
import com.luoge.app.model.Quadrant
import com.luoge.app.ui.LuogeViewModel
import com.luoge.app.ui.components.LuogeTopBar
import com.luoge.app.ui.components.TopBarTextAction
import com.luoge.app.ui.components.color
import com.luoge.app.ui.displayName
import com.luoge.app.ui.theme.Border
import com.luoge.app.ui.theme.BorderStrong
import com.luoge.app.ui.theme.Danger
import com.luoge.app.ui.theme.Surface
import com.luoge.app.ui.theme.Success
import com.luoge.app.ui.theme.TextPrimary
import com.luoge.app.ui.theme.TextSecondary
import com.luoge.app.ui.theme.TextTertiary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class ArchivedRow(
    val task: TaskEntity,
    val group: String,
    val time: String,
)

@Composable
fun ArchiveScreen(
    viewModel: LuogeViewModel,
    onBack: (() -> Unit)?,
) {
    val archived by viewModel.archivedTasks.collectAsStateWithLifecycle()
    val rows = remember(archived) { archiveRows(archived) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }

    LaunchedEffect(archived) {
        val availableIds = archived.mapTo(mutableSetOf()) { it.id }
        selectedIds = selectedIds.intersect(availableIds)
        if (archived.isEmpty()) selectionMode = false
    }

    val allSelected = archived.isNotEmpty() && archived.all { it.id in selectedIds }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            LuogeTopBar(
                title = "归档箱",
                subtitle = when {
                    selectionMode -> "点选要恢复或清空的事项"
                    archived.isEmpty() -> "做完的事情会留在这里"
                    else -> "${archived.size} 条已归档"
                },
                onBack = onBack,
                actions = {
                    if (selectionMode) {
                        TopBarTextAction(
                            text = if (allSelected) "取消全选" else "全选",
                            onClick = {
                                selectedIds = if (allSelected) {
                                    emptySet()
                                } else {
                                    archived.mapTo(mutableSetOf()) { it.id }
                                }
                            },
                            tint = TextPrimary,
                        )
                        TopBarTextAction(
                            text = "完成",
                            onClick = {
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                        )
                    } else {
                        TopBarTextAction(
                            text = "选择",
                            onClick = { selectionMode = true },
                            enabled = archived.isNotEmpty(),
                        )
                        TopBarTextAction(
                            text = "清空",
                            onClick = viewModel::clearAllArchived,
                            tint = Danger,
                            enabled = archived.isNotEmpty(),
                        )
                    }
                },
            )

            if (rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("归档箱是空的", color = TextSecondary, fontSize = 15.sp)
                        Text(
                            "四象限里点 ○ 的事项会收进来",
                            color = TextTertiary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    rows.forEachIndexed { index, row ->
                        val previousGroup = rows.getOrNull(index - 1)?.group
                        if (row.group != previousGroup) {
                            item(key = "header-${row.group}") {
                                Text(
                                    text = row.group,
                                    color = TextTertiary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(
                                        start = 4.dp,
                                        top = if (index == 0) 8.dp else 12.dp,
                                        bottom = 2.dp,
                                    ),
                                )
                            }
                        }
                        item(key = row.task.id) {
                            ArchivedTaskCard(
                                row = row,
                                selectionMode = selectionMode,
                                selected = row.task.id in selectedIds,
                                onToggleSelection = {
                                    selectedIds = if (row.task.id in selectedIds) {
                                        selectedIds - row.task.id
                                    } else {
                                        selectedIds + row.task.id
                                    }
                                },
                                onRestore = { viewModel.restoreArchived(row.task.id) },
                                onDelete = { viewModel.deleteTask(row.task.id) },
                            )
                        }
                    }
                }
            }

            if (selectionMode) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Surface,
                    border = BorderStroke(1.dp, BorderStrong),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "已选 ${selectedIds.size} 条",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                viewModel.restoreSelectedArchived(selectedIds)
                                selectedIds = emptySet()
                                selectionMode = false
                            },
                            enabled = selectedIds.isNotEmpty(),
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Success.copy(alpha = 0.18f),
                                contentColor = Success,
                                disabledContainerColor = Color(0xFF202632),
                                disabledContentColor = TextTertiary,
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selectedIds.isEmpty()) Border else Success.copy(alpha = 0.4f),
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text("恢复所选 (${selectedIds.size})", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                viewModel.clearSelectedArchived(selectedIds)
                                selectedIds = emptySet()
                                selectionMode = false
                            },
                            enabled = selectedIds.isNotEmpty(),
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Danger.copy(alpha = 0.2f),
                                contentColor = Danger,
                                disabledContainerColor = Color(0xFF202632),
                                disabledContentColor = TextTertiary,
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selectedIds.isEmpty()) Border else Danger.copy(alpha = 0.4f),
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.padding(start = 6.dp),
                        ) {
                            Text("清空所选 (${selectedIds.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedTaskCard(
    row: ArchivedRow,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelection: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    val quadrant = Quadrant.fromId(row.task.quadrant)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selectionMode) {
                    Modifier.clickable(onClick = onToggleSelection)
                } else {
                    Modifier
                },
            ),
        color = if (selected) Color(0xFF201B24) else Surface,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(
            1.dp,
            if (selected) Danger.copy(alpha = 0.45f) else Border,
        ),
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (selectionMode) 11.dp else 12.dp,
                top = 10.dp,
                bottom = 10.dp,
                end = 7.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(if (selected) Danger else Color.Transparent)
                        .border(
                            1.5.dp,
                            if (selected) Danger else TextTertiary,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Text(
                            text = "✓",
                            color = Color(0xFF1B0B10),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.task.content.displayName(),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    textDecoration = TextDecoration.LineThrough,
                    maxLines = 2,
                )
                Row(
                    modifier = Modifier.padding(top = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(quadrant.color()),
                    )
                    Text(
                        text = "${quadrant.label} · ${row.time}",
                        color = TextTertiary,
                        fontSize = 10.sp,
                    )
                }
            }

            if (!selectionMode) {
                TextButton(onClick = onRestore) {
                    Text(
                        text = "恢复",
                        color = Success,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                TextButton(onClick = onDelete) {
                    Text(
                        text = "删除",
                        color = Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

private fun archiveRows(tasks: List<TaskEntity>): List<ArchivedRow> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val yesterday = today.minusDays(1)
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val dateFormatter = DateTimeFormatter.ofPattern("M月d日")

    return tasks.mapNotNull { task ->
        val archivedAt = task.archivedAt ?: return@mapNotNull null
        val moment = Instant.ofEpochMilli(archivedAt).atZone(zone)
        val date = moment.toLocalDate()
        val group = when {
            date == today -> "今天"
            date == yesterday -> "昨天"
            date.year == today.year -> date.format(dateFormatter)
            else -> "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
        }
        ArchivedRow(task, group, moment.format(timeFormatter))
    }
}
