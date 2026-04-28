package com.isaac.scrolltest

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private val MULTIPLIERS = listOf(1.0f, 1.3f, 1.5f, 1.7f, 2.0f)

class ComposeListTunedActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TunedScreen()
        }
    }
}

@Composable
private fun TunedScreen() {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var velocityScale by rememberSaveable { mutableFloatStateOf(1.5f) }

    val baseFlingBehavior = ScrollableDefaults.flingBehavior()
    val flingBehavior = remember(baseFlingBehavior, velocityScale) {
        if (velocityScale == 1.0f) baseFlingBehavior
        else VelocityScaledFlingBehavior(baseFlingBehavior, velocityScale)
    }

    LaunchedEffect(state, velocityScale) {
        snapshotFlow { state.isScrollInProgress }
            .drop(1)
            .filter { !it }
            .collect {
                val itemSize = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
                val total = state.firstVisibleItemIndex * itemSize +
                    state.firstVisibleItemScrollOffset
                Log.d(
                    SCROLL_TAG,
                    "ComposeTuned(${velocityScale}x) settled: offset=${total}px, item=${state.firstVisibleItemIndex}+${state.firstVisibleItemScrollOffset}px",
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
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(1f)
                .alpha(0.7f),
        ) {
            MultiplierBar(
                current = velocityScale,
                onSelect = { velocityScale = it },
            )
            ScrollOverlay(
                state = state,
                prefix = "Tuned(${velocityScale}x)",
                onClick = { scope.launch { state.scrollToItem(0) } },
            )
        }
    }
}

@Composable
private fun MultiplierBar(current: Float, onSelect: (Float) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFDDDDDD)),
    ) {
        MULTIPLIERS.forEach { scale ->
            val isSelected = scale == current
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (isSelected) Color(0xFF1976D2) else Color.Transparent)
                    .clickable { onSelect(scale) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${scale}x",
                    color = if (isSelected) Color.White else Color.Black,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

private class VelocityScaledFlingBehavior(
    private val delegate: FlingBehavior,
    private val scale: Float,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        return with(delegate) { performFling(initialVelocity * scale) }
    }
}
