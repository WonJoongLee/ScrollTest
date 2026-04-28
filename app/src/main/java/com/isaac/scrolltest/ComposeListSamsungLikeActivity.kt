package com.isaac.scrolltest

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

class ComposeListSamsungLikeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SamsungLikeScreen()
        }
    }
}

@Composable
private fun SamsungLikeScreen() {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val baseFling = ScrollableDefaults.flingBehavior()
    val flingBehavior = remember(baseFling) {
        SamsungLikeFlingBehavior(baseFling)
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
                    "ComposeSamsungLike settled: offset=${total}px, item=${state.firstVisibleItemIndex}+${state.firstVisibleItemScrollOffset}px",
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
            prefix = "SamsungLike",
            onClick = { scope.launch { state.scrollToItem(0) } },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(1f)
                .alpha(0.7f),
        )
    }
}
