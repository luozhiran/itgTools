package com.itg.coroutinepe

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 从首页进入，点击卡片即可在页面和 Logcat 观察对应协程行为。 */
class CoroutineDemoActivity : ComponentActivity() {
    private val vm by lazy { ViewModelProvider(this)[CoroutineDemoViewModel::class.java] }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // lifecycleScope 到 Activity DESTROYED 才取消；repeatOnLifecycle 则在 STOPPED
        // 取消内部工作，回到 STARTED 时重新运行。二者不是同一个取消时机。
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.log("Activity 进入 STARTED：可见期间的任务开始")
                try {
                    awaitCancellation()
                } finally {
                    vm.log("Activity 低于 STARTED：可见期间的任务停止")
                }
            }
        }

        setContent {
            CoroutineDemoScreen(
                vm = vm,
                onBack = ::finish,
                onOpenFragment = {
                    startActivity(Intent(this, FragmentScopeDemoActivity::class.java))
                },
                onActivityScope = {
                    // Activity 自己的工作：按 Home 进入 STOPPED 不会直接取消它。
                    lifecycleScope.launch {
                        vm.log("Activity.lifecycleScope 任务开始")
                        try {
                            delay(1_200)
                            vm.log("Activity.lifecycleScope 任务正常完成")
                        } finally {
                            if (!isActive) vm.log("Activity DESTROYED：任务被取消")
                        }
                    }
                },
            )
        }
    }
}

private data class DemoAction(
    val title: String,
    val explanation: String,
    val run: () -> Unit,
)

@Composable
private fun CoroutineDemoScreen(
    vm: CoroutineDemoViewModel,
    onBack: () -> Unit,
    onOpenFragment: () -> Unit,
    onActivityScope: () -> Unit,
) {
    // collectAsStateWithLifecycle 在界面低于 STARTED 时停止收集；ViewModel 中的
    // viewModelScope 任务并不会因此停止，返回前台后可读到最新日志。
    val logs by vm.logs.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val composeScope = rememberCoroutineScope()
    var effectKey by rememberSaveable { mutableIntStateOf(0) }

    // LaunchedEffect 随组合进入或 key 变化运行；离开组合或 key 变化时旧协程取消。
    LaunchedEffect(effectKey) {
        delay(200)
        vm.log("LaunchedEffect 完成，key=$effectKey")
    }
    // produceState 同样按 key 重新生产 State，而不是给调用方返回一个 Scope。
    val produced by produceState("等待生产", effectKey) {
        delay(100)
        value = "produceState 当前 key=$effectKey"
    }

    val actions = listOf(
        DemoAction("创建：launch / async / withContext / LAZY", "观察启动、等待与返回值", vm::creationAndResults),
        DemoAction("父代码块结束 ≠ 父 Job 完成", "parent.join() 等待子协程", vm::parentCompletion),
        DemoAction("只取消一个子 Job", "另一个兄弟任务继续完成", vm::cancelOneChild),
        DemoAction("取消父 Job", "子任务取消，父级的兄弟任务继续", vm::cancelParent),
        DemoAction("取消整个 Scope", "作用域内两项任务都取消", vm::cancelWholeScope),
        DemoAction("普通嵌套任务失败", "内部兄弟取消，外部兄弟继续", vm::nestedFailure),
        DemoAction("在出错任务内部捕获", "异常不离开任务，兄弟继续", vm::handleAtSource),
        DemoAction("supervisorScope", "直接子任务互不牵连", vm::supervisedSiblings),
        DemoAction("Job 与 SupervisorJob", "同一失败在两种根 Job 下的区别", vm::jobVsSupervisorJob),
        DemoAction("CPU 循环协作式取消", "ensureActive 检查取消状态", vm::cooperativeCancellation),
        DemoAction("Activity.lifecycleScope", "与 Activity 生命周期绑定", onActivityScope),
    )

    MaterialTheme {
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onBack) { Text("返回") }
                        Text("协程示例", style = MaterialTheme.typography.headlineMedium)
                        Text("点击示例后向下查看执行日志；Logcat 可筛选 CoroutineDemo。")
                        Text(produced)
                        Button(onClick = { effectKey++ }) { Text("改变 Compose effect 的 key") }
                        Button(onClick = {
                            // onClick 不是挂起函数；rememberCoroutineScope 返回可在事件里 launch 的作用域。
                            composeScope.launch { snackbar.showSnackbar("Snackbar 属于当前 Compose 组合") }
                        }) { Text("rememberCoroutineScope：显示 Snackbar") }
                        Button(onClick = onOpenFragment) { Text("查看 Fragment / View 作用域") }
                    }
                }

                items(actions, key = { it.title }) { action ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(action.title, style = MaterialTheme.typography.titleMedium)
                            Text(action.explanation, style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = action.run) { Text("运行") }
                        }
                    }
                }

                item {
                    TextButton(onClick = vm::clearLogs) { Text("清空日志") }
                    Text("执行日志", style = MaterialTheme.typography.titleLarge)
                }
                items(logs) { line ->
                    Text(line, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
