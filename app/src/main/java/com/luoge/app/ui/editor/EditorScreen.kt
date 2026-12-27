package com.luoge.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luoge.app.model.Quadrant
import com.luoge.app.ui.LuogeViewModel
import com.luoge.app.ui.components.LuogeTopBar
import com.luoge.app.ui.components.color
import com.luoge.app.ui.theme.Border
import com.luoge.app.ui.theme.Surface2
import com.luoge.app.ui.theme.TextPrimary
import com.luoge.app.ui.theme.TextSecondary
import com.luoge.app.ui.theme.TextTertiary

@Composable
fun EditorScreen(
    taskId: Long,
    viewModel: LuogeViewModel,
    onBack: () -> Unit,
) {
    val storedTask by remember(taskId) { viewModel.task(taskId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val task = storedTask

    if (task == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            Text("这条事项已经不存在", color = TextSecondary)
        }
        return
    }

    var content by rememberSaveable(task.id) { mutableStateOf(task.content) }
    var quadrantId by rememberSaveable(task.id) { mutableIntStateOf(task.quadrant) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(task.id) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
        ) {
            LuogeTopBar(
                title = "编辑事项",
                subtitle = "修改会即时写入本机",
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
            ) {
                Text(
                    text = "要做什么",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 14.dp, bottom = 10.dp),
                )
                BasicTextField(
                    value = content,
                    onValueChange = {
                        content = it
                        viewModel.updateTaskText(task.id, it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .background(Surface2, RoundedCornerShape(16.dp))
                        .border(1.dp, Border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 21.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(TextPrimary),
                    minLines = 7,
                    maxLines = 14,
                    decorationBox = { innerTextField ->
                        Box {
                            if (content.isEmpty()) {
                                Text(
                                    text = "例如：下楼买鸡蛋",
                                    color = TextTertiary,
                                    fontSize = 21.sp,
                                    lineHeight = 31.sp,
                                )
                            }
                            innerTextField()
                        }
                    },
                )

                Text(
                    text = "所在象限",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 22.dp, bottom = 10.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Quadrant.entries.forEach { quadrant ->
                        val selected = quadrantId == quadrant.id
                        val tint = quadrant.color()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    color = if (selected) tint.copy(alpha = 0.13f) else Surface2,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) tint.copy(alpha = 0.6f) else Border,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    if (quadrantId != quadrant.id) {
                                        quadrantId = quadrant.id
                                        viewModel.moveTaskFromEditor(task.id, quadrant)
                                    }
                                }
                                .padding(horizontal = 3.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = quadrant.compactLabel,
                                color = if (selected) tint else TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Text(
                    text = "没有保存按钮。返回即收起键盘，内容已经落格。",
                    color = TextTertiary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}
