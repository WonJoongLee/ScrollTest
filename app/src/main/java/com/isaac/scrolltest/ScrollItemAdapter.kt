package com.isaac.scrolltest

import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.isaac.scrolltest.databinding.ItemScrollBinding

class ScrollItemAdapter(
    private val items: List<ScrollItem>,
) : RecyclerView.Adapter<ScrollItemAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemScrollBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScrollBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.binding.root.context
        val cornerPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            8f,
            context.resources.displayMetrics,
        )
        val avatarDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerPx
            setColor(item.color)
        }
        holder.binding.avatar.background = avatarDrawable
        holder.binding.title.text = item.title
        holder.binding.subtitle.text = item.subtitle
    }

    override fun getItemCount(): Int = items.size
}
