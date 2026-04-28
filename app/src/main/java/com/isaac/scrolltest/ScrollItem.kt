package com.isaac.scrolltest

import androidx.annotation.ColorInt

data class ScrollItem(
    val title: String,
    val subtitle: String,
    @param:ColorInt val color: Int,
)

object ScrollItems {
    private val palette = intArrayOf(
        0xFFE57373.toInt(),
        0xFFBA68C8.toInt(),
        0xFF64B5F6.toInt(),
        0xFF4DB6AC.toInt(),
        0xFF81C784.toInt(),
        0xFFFFB74D.toInt(),
        0xFF7986CB.toInt(),
        0xFFA1887F.toInt(),
    )

    val items: List<ScrollItem> = List(100) { index ->
        val number = index + 1
        ScrollItem(
            title = "Item #$number",
            subtitle = "This is the description for item $number",
            color = palette[index % palette.size],
        )
    }
}
