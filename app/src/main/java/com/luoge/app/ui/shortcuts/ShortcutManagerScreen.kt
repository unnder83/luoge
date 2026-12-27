package com.luoge.app.ui.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luoge.app.data.local.CategoryEntity
import com.luoge.app.data.local.ShortcutItemEntity
import com.luoge.app.ui.LuogeViewModel
import com.luoge.app.ui.components.ConfirmDeleteDialog
import com.luoge.app.ui.components.LuogeTopBar
import com.luoge.app.ui.components.TextInputDialog
import com.luoge.app.ui.components.TopBarTextAction
import com.luoge.app.ui.theme.Background
import com.luoge.app.ui.theme.Border
import com.luoge.app.ui.theme.BorderStrong
import com.luoge.app.ui.theme.Danger
import com.luoge.app.ui.theme.Surface
import com.luoge.app.ui.theme.Surface2
import com.luoge.app.ui.theme.Surface3
import com.luoge.app.ui.theme.TextPrimary
import com.luoge.app.ui.theme.TextSecondary
import com.luoge.app.ui.theme.TextTertiary

@Composable
fun ShortcutManagerScreen(
    viewModel: LuogeViewModel,
    onBack: () -> Unit,
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allShortcuts by viewModel.allShortcuts.collectAsStateWithLifecycle()
    var selectedCategoryId by rememberSaveable { mutableLongStateOf(viewModel.selectedCategoryId.value) }

    LaunchedEffect(categories, selectedCategoryId) {
        if (categories.isNotEmpty() && categories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = categories.first().id
            viewModel.chooseCategory(categories.first().id)
        }
    }

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val shortcuts = remember(allShortcuts, selectedCategoryId) {
        allShortcuts.filter { it.categoryId == selectedCategoryId }
    }

    var addingCategory by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var addingItemToCategory by remember { mutableStateOf<Long?>(null) }
    var editingItem by remember { mutableStateOf<ShortcutItemEntity?>(null) }
    var deletingItem by remember { mutableStateOf<ShortcutItemEntity?>(null) }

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
                title = "快捷池管理",
                subtitle = "选择、新增或整理常用项目",
                onBack = onBack,
                actions = {
                    TopBarTextAction(
                        text = "＋ 分类",
                        onClick = { addingCategory = true },
                        tint = TextPrimary,
                    )
                },
            )

            if (categories.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("还没有快捷分类", color = TextSecondary, fontSize = 15.sp)
                        Button(
                            onClick = { addingCategory = true },
                            modifier = Modifier.padding(top = 14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextPrimary,
                                contentColor = Background,
                            ),
                        ) {
                            Text("新建第一个分类")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    categories.forEach { category ->
                        val selected = category.id == selectedCategoryId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) TextPrimary else Surface2)
                                .clickable {
                                    selectedCategoryId = category.id
                                    viewModel.chooseCategory(category.id)
                                }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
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

                if (selectedCategory != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedCategory.name,
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${shortcuts.size} 个常用项目 · 点得越多排得越前",
                                color = TextTertiary,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        TextButton(onClick = { editingCategory = selectedCategory }) {
                            Text("改名", color = TextSecondary, fontSize = 12.sp)
                        }
                        TextButton(onClick = { deletingCategory = selectedCategory }) {
                            Text("删除", color = Danger, fontSize = 12.sp)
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
                                "这个分类还没有项目，点下面新增一个",
                                color = TextTertiary,
                                fontSize = 12.sp,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            items(shortcuts, key = { it.id }) { item ->
                                ShortcutItemRow(
                                    item = item,
                                    onEdit = { editingItem = item },
                                    onDelete = { deletingItem = item },
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { addingItemToCategory = selectedCategory.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextPrimary,
                            contentColor = Background,
                        ),
                    ) {
                        Text("＋ 新增项目", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (addingCategory) {
        TextInputDialog(
            title = "新建快捷分类",
            initialValue = "",
            placeholder = "例如：周末采购",
            confirmLabel = "新建",
            onConfirm = viewModel::addCategory,
            onDismiss = { addingCategory = false },
        )
    }
    editingCategory?.let { category ->
        TextInputDialog(
            title = "分类改名",
            initialValue = category.name,
            placeholder = "分类名称",
            confirmLabel = "保存",
            onConfirm = { viewModel.renameCategory(category.id, it) },
            onDismiss = { editingCategory = null },
        )
    }
    deletingCategory?.let { category ->
        ConfirmDeleteDialog(
            title = "删除「${category.name}」？",
            message = "分类里的所有快捷项目都会一起删除，已经落进四象限的事情不受影响。",
            onConfirm = { viewModel.deleteCategory(category.id) },
            onDismiss = { deletingCategory = null },
        )
    }
    addingItemToCategory?.let { categoryId ->
        TextInputDialog(
            title = "新增快捷项目",
            initialValue = "",
            placeholder = "例如：鸡蛋",
            confirmLabel = "添加",
            onConfirm = { viewModel.addShortcut(categoryId, it) },
            onDismiss = { addingItemToCategory = null },
        )
    }
    editingItem?.let { item ->
        TextInputDialog(
            title = "项目改名",
            initialValue = item.name,
            placeholder = "项目名称",
            confirmLabel = "保存",
            onConfirm = { viewModel.renameShortcut(item.id, it) },
            onDismiss = { editingItem = null },
        )
    }
    deletingItem?.let { item ->
        ConfirmDeleteDialog(
            title = "删除「${item.name}」？",
            message = "它只会从快捷池里移除，不会影响已经加入四象限的事情。",
            onConfirm = { viewModel.deleteShortcut(item.id) },
            onDismiss = { deletingItem = null },
        )
    }
}

@Composable
private fun ShortcutItemRow(
    item: ShortcutItemEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (item.useCount > 0) {
                    Text(
                        text = "用过 ${item.useCount} 次",
                        color = TextTertiary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            TextButton(onClick = onEdit) {
                Text("改名", color = TextSecondary, fontSize = 12.sp)
            }
            TextButton(onClick = onDelete) {
                Text("删除", color = Danger, fontSize = 12.sp)
            }
        }
    }
}
