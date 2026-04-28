package com.isaac.scrolltest

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ScrollOverlay(
    state: LazyListState,
    prefix: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text by remember(state, prefix) {
        derivedStateOf {
            val itemSize = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
            val total = state.firstVisibleItemIndex * itemSize +
                state.firstVisibleItemScrollOffset
            "$prefix  |  offset: ${total}px  |  item ${state.firstVisibleItemIndex} + ${state.firstVisibleItemScrollOffset}px"
        }
    }
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFEEEEEE))
            .clickable { onClick() }
            .padding(12.dp),
        fontSize = 13.sp,
        color = Color.Black,
        fontFamily = FontFamily.Monospace,
        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
    )
}
