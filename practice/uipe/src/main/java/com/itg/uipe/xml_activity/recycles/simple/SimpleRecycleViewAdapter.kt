package com.itg.uipe.xml_activity.recycles.simple

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.itg.uipe.databinding.AdapterSimpleItemBinding

class SimpleRecycleViewAdapter : RecyclerView.Adapter<SimpleViewHolder>() {


    private val list = arrayListOf<String>()


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SimpleViewHolder {
        val binding =
            AdapterSimpleItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SimpleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SimpleViewHolder, position: Int) {
        holder.itemViewBinding.title.text = list[position]
        holder.itemViewBinding.number.text = (position + 1).toString().padStart(2, '0')
    }

    override fun getItemCount(): Int {
        return list.size
    }

    fun updateList(its: List<String>) {
        if (its.isEmpty()) return
        val start = list.size
        list.addAll(its)
        notifyItemRangeInserted(start, its.size)
    }


}
