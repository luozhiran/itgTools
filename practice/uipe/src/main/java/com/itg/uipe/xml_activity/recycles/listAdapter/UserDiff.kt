package com.itg.uipe.xml_activity.recycles.listAdapter

import androidx.recyclerview.widget.DiffUtil

 val diff: DiffUtil.ItemCallback<User> by lazy {
    object : DiffUtil.ItemCallback<User>() {
        override fun areItemsTheSame(
            oldItem: User,
            newItem: User
        ): Boolean {
           return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: User,
            newItem: User
        ): Boolean {
           return oldItem == newItem
        }

    }
}