package com.isaac.scrolltest

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.isaac.scrolltest.databinding.ActivityXmlListBinding

class XmlListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val binding = ActivityXmlListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }

        val rv = binding.recyclerView
        val info = binding.scrollInfo
        val layoutManager = LinearLayoutManager(this)
        rv.layoutManager = layoutManager
        rv.adapter = ScrollItemAdapter(ScrollItems.items)

        fun render() {
            val offset = rv.computeVerticalScrollOffset()
            val firstVisible = layoutManager.findFirstVisibleItemPosition()
            val firstView = if (firstVisible >= 0) layoutManager.findViewByPosition(firstVisible) else null
            val internal = firstView?.let { -it.top + rv.paddingTop } ?: 0
            info.text = "XML  |  offset: ${offset}px  |  item ${firstVisible} + ${internal}px"
        }

        var hasScrolled = false
        rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (dx != 0 || dy != 0) hasScrolled = true
                render()
            }

            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE && hasScrolled) {
                    val offset = rv.computeVerticalScrollOffset()
                    val firstVisible = layoutManager.findFirstVisibleItemPosition()
                    val firstView = layoutManager.findViewByPosition(firstVisible)
                    val internal = firstView?.let { -it.top + rv.paddingTop } ?: 0
                    Log.d(
                        SCROLL_TAG,
                        "XML settled: offset=${offset}px, item=$firstVisible+${internal}px",
                    )
                    hasScrolled = false
                }
            }
        })

        info.setOnClickListener {
            rv.scrollToPosition(0)
            hasScrolled = false
            render()
        }

        rv.post { render() }
    }

    companion object {
        private const val SCROLL_TAG = "@@@ScrollTest"
    }
}
