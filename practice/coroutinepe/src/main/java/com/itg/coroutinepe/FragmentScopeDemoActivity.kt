package com.itg.coroutinepe

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 对应 doc/Android自提供作用域.md 中 Fragment 与 View 的两种生命周期。 */
class FragmentScopeDemoActivity : FragmentActivity() {
    private lateinit var output: TextView
    private lateinit var outputScroll: ScrollView
    private val recentMessages = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        root.addView(TextView(this).apply {
            text = "Fragment 与 View 的作用域\n重建 View 后，观察下方日志。"
            textSize = 20f
        })
        root.addView(Button(this).apply {
            text = "只重建 Fragment 的 View"
            setOnClickListener {
                val fragment = supportFragmentManager.findFragmentByTag(FRAGMENT_TAG)
                    ?: return@setOnClickListener
                // 必须分成两次事务：同一事务内 detach + attach 会互相抵消。
                supportFragmentManager.beginTransaction().detach(fragment).commitNow()
                supportFragmentManager.beginTransaction().attach(fragment).commitNow()
            }
        })
        root.addView(Button(this).apply {
            text = "返回协程示例"
            setOnClickListener { finish() }
        })
        root.addView(FrameLayout(this).apply {
            id = R.id.coroutine_fragment_container
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120)))

        output = TextView(this).apply { text = "执行日志：\n" }
        outputScroll = ScrollView(this).apply { addView(output) }
        root.addView(outputScroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .add(R.id.coroutine_fragment_container, FragmentScopeDemoFragment(), FRAGMENT_TAG)
                .commitNow()
        }
    }

    fun report(message: String) {
        Log.d("CoroutineDemo", message)
        // 配置变化恢复 Fragment 时，回调可能先于 Activity 重新创建日志 View。
        if (::output.isInitialized) {
            recentMessages += message
            if (recentMessages.size > 60) recentMessages.removeAt(0)
            output.text = "执行日志：\n" + recentMessages.joinToString("\n")
            outputScroll.post { outputScroll.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private companion object {
        const val FRAGMENT_TAG = "fragment_scope_demo"
    }
}

class FragmentScopeDemoFragment : Fragment() {
    private fun report(message: String) {
        (activity as? FragmentScopeDemoActivity)?.report(message)
            ?: Log.d("CoroutineDemo", message)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Fragment.lifecycleScope 属于 Fragment 实例。只销毁 View 时，它继续运行。
        lifecycleScope.launch {
            var ticks = 0
            try {
                while (true) {
                    delay(500)
                    report("Fragment.lifecycleScope 仍在运行：${++ticks}")
                }
            } finally {
                report("Fragment.lifecycleScope 被取消：Fragment 已销毁")
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = TextView(requireContext()).apply {
        text = "当前 Fragment View 已创建"
        textSize = 18f
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val label = view as TextView
        report("View 创建，开始使用 viewLifecycleOwner.lifecycleScope")
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // repeatOnLifecycle 在低于 STARTED 时取消内部工作；回到 STARTED 时重启。
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    var ticks = 0
                    try {
                        while (true) {
                            label.text = "当前 View 的计数：${++ticks}"
                            delay(500)
                        }
                    } finally {
                        report("View 低于 STARTED，内部计数已停止")
                    }
                }
            } finally {
                // View 销毁会取消整个 viewLifecycleOwner.lifecycleScope，避免持有旧 label。
                report("旧 View 的 lifecycleScope 已取消")
            }
        }
    }

    override fun onDestroyView() {
        report("onDestroyView：Fragment 本身仍可能存活")
        super.onDestroyView()
    }
}
