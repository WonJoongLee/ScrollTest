package com.isaac.scrolltest

import android.os.Bundle
import android.util.Log
import android.widget.OverScroller
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class ComposeListOverScrollerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OverScrollerScreen()
        }
    }
}

@Composable
private fun OverScrollerScreen() {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val flingBehavior = remember(context) {
        OverScrollerFlingBehavior(OverScroller(context))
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
                    "ComposeOverScroller settled: offset=${total}px, item=${state.firstVisibleItemIndex}+${state.firstVisibleItemScrollOffset}px",
                )
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars),
    ) {
        ScrollOverlay(
            state = state,
            prefix = "OverScroller",
            onClick = { scope.launch { state.scrollToItem(0) } },
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White),
            state = state,
            flingBehavior = flingBehavior,
        ) {
            items(ScrollItems.items) { item ->
                ScrollItemRow(item)
            }
        }
    }
}

/**
 * FlingBehavior backed by [android.widget.OverScroller] — the same scroller
 * RecyclerView uses internally. This matches RecyclerView's fling decay,
 * scroll friction (via ViewConfiguration.getScrollFriction()), and
 * spline interpolation exactly.
 *
 * The remaining gap vs RecyclerView (if any) is the input velocity, which is
 * still measured by Compose's own VelocityTracker rather than the platform one.
 */
private class OverScrollerFlingBehavior(
    private val scroller: OverScroller,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) <= 1f) return 0f

        scroller.fling(
            0,
            0,
            0,
            initialVelocity.roundToInt(),
            Int.MIN_VALUE,
            Int.MAX_VALUE,
            Int.MIN_VALUE,
            Int.MAX_VALUE,
        )

        var lastY = 0
        var velocity = initialVelocity
        while (scroller.computeScrollOffset()) {
            val currentY = scroller.currY
            val deltaY = (currentY - lastY).toFloat()
            val consumed = scrollBy(deltaY)
            lastY = currentY
            velocity = scroller.currVelocity
            if (abs(deltaY - consumed) > 0.5f) {
                scroller.forceFinished(true)
                break
            }
            withFrameNanos { }
        }
        return velocity
    }
}
