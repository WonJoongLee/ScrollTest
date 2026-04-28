package com.isaac.scrolltest

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

internal const val SCROLL_TAG = "@@@ScrollTest"

class ComposeListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state = rememberLazyListState()
            val scope = rememberCoroutineScope()
            val baseFling = ScrollableDefaults.flingBehavior()
            val flingBehavior = remember(baseFling) {
                LoggingFlingBehavior("ComposeDefault", baseFling)
            }

            LaunchedEffect(state) {
                snapshotFlow { state.isScrollInProgress }
                    .drop(1)
                    .filter { !it }
                    .collect {
                        val itemSize = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
                        val total = state.firstVisibleItemIndex * itemSize +
                            state.firstVisibleItemScrollOffset
                        Log.d(
                            SCROLL_TAG,
                            "Compose settled: offset=${total}px, item=${state.firstVisibleItemIndex}+${state.firstVisibleItemScrollOffset}px",
                        )
                    }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                    state = state,
                    flingBehavior = flingBehavior,
                ) {
                    items(ScrollItems.items) { item ->
                        ScrollItemRow(item)
                    }
                }
                ScrollOverlay(
                    state = state,
                    prefix = "Compose",
                    onClick = { scope.launch { state.scrollToItem(0) } },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(1f)
                        .alpha(0.7f),
                )
            }
        }
    }
}

internal val TitleStyle = TextStyle(
    fontSize = 16.sp,
    color = Color.Black,
    fontWeight = FontWeight.Bold,
    fontFamily = FontFamily.SansSerif,
    letterSpacing = 0.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

internal val SubtitleStyle = TextStyle(
    fontSize = 14.sp,
    color = Color(0xFF666666),
    fontWeight = FontWeight.Normal,
    fontFamily = FontFamily.SansSerif,
    letterSpacing = 0.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

@Composable
fun ScrollItemRow(item: ScrollItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(item.color)),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = item.title,
                style = TitleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = item.subtitle,
                style = SubtitleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
