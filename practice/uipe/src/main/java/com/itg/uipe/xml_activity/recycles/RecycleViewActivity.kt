package com.itg.uipe.xml_activity.recycles

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.itg.uipe.R
import com.itg.uipe.databinding.ActivityRecycleViewBinding
import com.itg.uipe.xml_activity.recycles.simple.SimpleRecycleViewAdapter

class RecycleViewActivity : AppCompatActivity() {

    lateinit var binding: ActivityRecycleViewBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRecycleViewBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        bindRecycler()
        loadData()
    }


    fun bindRecycler() {
        binding.recycler.adapter = SimpleRecycleViewAdapter()
        binding.recycler.layoutManager = LinearLayoutManager(this)
    }


    fun loadData() {
        adapter()?.updateList(listOf("基础列表", "卡片样式", "数据更新", "滚动体验"))
    }


    private fun adapter(): SimpleRecycleViewAdapter? {
        return binding.recycler.adapter as? SimpleRecycleViewAdapter
    }
}
