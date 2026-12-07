package com.itg.uipe.xml_activity.recycles.listAdapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.ListAdapter
import com.itg.uipe.databinding.AdapterSimpleItemBinding
import com.itg.uipe.databinding.AdapterUserItemBinding

class UserAdapter : ListAdapter<User, UserViewHolder>(diff) {
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): UserViewHolder {
        val binding = AdapterUserItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: UserViewHolder,
        position: Int
    ) {

    }
}