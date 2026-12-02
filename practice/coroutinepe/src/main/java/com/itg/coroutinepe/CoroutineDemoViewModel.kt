package com.itg.coroutinepe

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 对应 doc/创建协程方法.md 与 doc/取消协程.md。
 * 每个按钮都把关键执行顺序写到页面和 Logcat（CoroutineDemo），方便与文档对照。
 */
class CoroutineDemoViewModel : ViewModel() {
    private val _logs = MutableStateFlow(listOf("点击按钮观察 Job 的父子关系与执行顺序"))
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    fun log(message: String) {
        Log.d("CoroutineDemo", message)
        _logs.update { (it + message).takeLast(80) }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun creationAndResults() {
        // Android 主线程不使用 runBlocking：它会阻塞 UI。这里由 ViewModel 提供作用域。
        viewModelScope.launch {
            log("launch 立即返回 Job；下面的 coroutineScope 会等待内部任务")
            val total = coroutineScope {// 开辟一个局部、结构化的子作用域
                // async 适合并发取得两个结果；await 挂起等待，不阻塞主线程。
                val first = async { delay(180); 10 }
                val second = async { delay(4000); 20 }
                first.await() + second.await()
            }
            //等待 上面的coroutineScope执行完成后，在执行下面的代码
            log("coroutineScope 中的两个结果相加：$total")

            // withContext 适合切换执行环境，并顺序取得返回值。
            //withContext 会挂起当前协程（suspend），串行等待内部块执行完成之后，才继续后面代码
            val doubled = withContext(Dispatchers.Default) { total * 2 }
            log("withContext(Default) 返回：$doubled")

            // LAZY 不会立刻执行；start/await 才会启动它。
            val lazy = async(start = CoroutineStart.LAZY) {
                log("LAZY 任务开始")
                3
            }
            log("LAZY 任务已创建，尚未开始")
            log("LAZY 结果：${lazy.await()}")
        }
    }

    fun parentCompletion() {
        viewModelScope.launch {
            val parent = launch {
                launch {
                    delay(250)
                    log("子协程完成")
                }
                log("父协程代码块结束；父 Job 还在等子协程")
            }
            parent.join() // 等父代码块和它的所有子协程都结束。
            log("parent.join() 返回：父 Job 真正完成")
        }
    }

    fun cancelOneChild() {
        viewModelScope.launch {
            val first = launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    delay(600)
                    log("first 正常完成")
                } finally {
                    log("first 收到取消并执行 finally")
                }
            }
            val second = launch {
                delay(250)
                log("second 正常完成，不受 first.cancel() 影响")
            }
            first.cancelAndJoin() // 只取消 first 这棵子任务树，并等待清理结束。
            second.join()
        }
    }

    fun cancelParent() {
        viewModelScope.launch {
            val parent = launch(start = CoroutineStart.UNDISPATCHED) {
                launch(start = CoroutineStart.UNDISPATCHED) {
                    try {
                        delay(600)
                    } finally {
                        log("parent 的子任务随 parent 被取消")
                    }
                }
                log("parent 代码块已结束，仍在等待子任务")
            }
            val sibling = launch {
                delay(250)
                log("parent 的同级任务正常完成")
            }
            parent.cancelAndJoin() // 父 Job 处于等待子任务阶段，仍能取消它们。
            sibling.join()
        }
    }

    fun cancelWholeScope() {
        viewModelScope.launch {
            // 为演示临时创建一个独立作用域；真实对象应在自身生命周期结束时取消它。
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val first = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    try { delay(600) } finally { log("scope 中的 first 已清理") }
                }
                val second = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    try { delay(600) } finally { log("scope 中的 second 已清理") }
                }
                delay(80)
                scope.cancel() // 取消作用域根 Job，所有子孙任务一起收到取消。
                joinAll(first, second)
                log("scope 根 Job 仍活跃：${scope.coroutineContext[Job]?.isActive}")
            } finally {
                scope.cancel() // 如果外层 viewModelScope 提前取消，也不泄漏自建作用域。
            }
        }
    }

    fun nestedFailure() {
        viewModelScope.launch {
            // viewModelScope 的根是 SupervisorJob：它只隔离直接子任务的失败。
            val outerSibling = viewModelScope.launch {
                delay(300)
                log("parent 的兄弟任务正常完成")
            }
            val handler = CoroutineExceptionHandler { _, error ->
                // Handler 只报告异常，不能恢复已经失败的 parent。
                log("parent 失败已报告：${error.message}")
            }
            val parent = viewModelScope.launch(handler) {
                launch(start = CoroutineStart.UNDISPATCHED) {
                    try { awaitCancellation() }
                    finally { log("parent 内部的兄弟任务被取消") }
                }
                launch {
                    delay(80)
                    error("内部子任务失败")
                }
            }
            parent.join()
            outerSibling.join()
        }
    }

    fun handleAtSource() {
        viewModelScope.launch {
            val parent = launch {
                launch {
                    try {
                        delay(80)
                        error("可预期的请求失败")
                    } catch (e: CancellationException) {
                        throw e // 不吞掉协程取消。
                    } catch (e: IllegalStateException) {
                        log("异常在出错协程内部处理：${e.message}")
                    }
                }
                launch {
                    delay(160)
                    log("同一个普通 parent 的兄弟任务仍完成")
                }
            }
            parent.join()
        }
    }

    fun supervisedSiblings() {
        viewModelScope.launch {
            // 监督边界必须放在两个任务的共同父级；外层有 SupervisorJob 不够。
            supervisorScope {
                val failed = async<Int> {
                    delay(80)
                    error("任务 A 失败")
                }
                val sibling = async {
                    delay(160)
                    "任务 B 正常完成"
                }
                try {
                    failed.await() // 在监督关系内处理 async 的结果异常。
                } catch (e: IllegalStateException) {
                    log("A 的异常已处理：${e.message}")
                }
                log(sibling.await())
            } // supervisorScope 仍会等待所有直接子任务结束。
        }
    }

    fun jobVsSupervisorJob() {
        viewModelScope.launch {
            for (supervised in listOf(false, true)) {
                val root = if (supervised) SupervisorJob() else Job()
                val scope = CoroutineScope(root + Dispatchers.Default)
                try {
                    val sibling = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        try { delay(250); log("${rootName(supervised)}：兄弟完成") }
                        finally {
                            if (!isActive) log("${rootName(supervised)}：兄弟被取消")
                        }
                    }
                    val failed = scope.async<Int> {
                        delay(80)
                        error("子任务失败")
                    }
                    try { failed.await() }
                    catch (e: IllegalStateException) { log("${rootName(supervised)}：收到异常") }
                    sibling.join()
                    log("${rootName(supervised)} 根 Job 仍活跃：${root.isActive}")
                } finally {
                    scope.cancel() // 手动创建的作用域必须由创建者清理。
                }
            }
        }
    }

    fun cooperativeCancellation() {
        viewModelScope.launch {
            val worker = launch(Dispatchers.Default) {
                var iterations = 0L
                try {
                    while (true) {
                        ensureActive() // CPU 循环没有挂起点，需要主动检查取消。
                        iterations++
                    }
                } finally {
                    log("计算循环已停止，迭代次数：$iterations")
                }
            }
            delay(80)
            worker.cancelAndJoin()
        }
    }

    private fun rootName(supervised: Boolean) = if (supervised) "SupervisorJob" else "Job"
}
