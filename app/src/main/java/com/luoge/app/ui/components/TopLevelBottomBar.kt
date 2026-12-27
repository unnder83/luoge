package com.luoge.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luoge.app.ui.theme.Border
import com.luoge.app.ui.theme.Surface2
import com.luoge.app.ui.theme.Surface3
import com.luoge.app.ui.theme.TextPrimary
import com.luoge.app.ui.theme.TextTertiary

enum class TopLevelTab {
    Home,
    Archive,
}

@Composable
fun TopLevelBottomBar(
    selected: TopLevelTab,
    onSelect: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xF20F131B),
        border = BorderStroke(1.dp, Border),
        shadowElevation = 12.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(54.dp)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BottomBarItem(
                modifier = Modifier.weight(1f),
                symbol = "▦",
                label = "落格",
                selected = selected == TopLevelTab.Home,
                onClick = { onSelect(TopLevelTab.Home) },
            )
            BottomBarItem(
                modifier = Modifier.weight(1f),
                symbol = "▣",
                label = "归档箱",
                selected = selected == TopLevelTab.Archive,
                onClick = { onSelect(TopLevelTab.Archive) },
            )
        }
    }
}

@Composable
private fun BottomBarItem(
    modifier: Modifier,
    symbol: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) Surface3 else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = symbol,
            color = if (selected) TextPrimary else TextTertiary,
            fontSize = 12.sp,
        )
        Text(
            text = label,
            color = if (selected) TextPrimary else TextTertiary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}
