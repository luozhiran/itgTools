package com.itg.flow.activities

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itg.flow.components.FlowDemoCard
import com.itg.flow.f.ui.theme.ItgToolsTheme
import com.itg.flow.viewModes.ColdViewModel

class ColdFlowActivity : ComponentActivity() {

    private val vm: ColdViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ItgToolsTheme {
                ColdFlowScreen(
                    vm = vm,
                    onBack = ::finish,
                )
            }
        }
    }
}

@Composable
private fun ColdFlowScreen(
    vm: ColdViewModel,
    onBack: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Surface(
                modifier = Modifier.statusBarsPadding(),
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onBack) { Text("返回") }
                    Text(
                        text = "冷流 · Cold Flow",
                        modifier = Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "FLOW / 01",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "现点现做，\n每次收集都重新出发",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "冷流在调用 collect 后才开始执行。每次收集都有自己的一次生产过程。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "记住这三个特点",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            item {
                ColdFlowFeature(
                    number = "01",
                    title = "惰性启动",
                    description = "只创建 Flow 不会运行；调用 collect 才开始发送数据。",
                )
            }
            item {
                ColdFlowFeature(
                    number = "02",
                    title = "独立执行",
                    description = "每次 collect 都重新执行上游，多个收集者互不共享这次执行。",
                )
            }
            item {
                ColdFlowFeature(
                    number = "03",
                    title = "不保留上次结果",
                    description = "普通冷流不会回放上次收集的数据；再次收集就重新生产。",
                )
            }
            item {
                FlowDemoCard(
                    label = "动手试试",
                    title = "收集 1、2、3",
                    description = "每点一次，示例都会重新创建并收集一个 Flow，依次发出 1、2、3。同一个 flow { } 中的 emit 必须依次执行，不能从多个协程并发调用。",
                    buttonText = "开始收集",
                    footer = "运行结果见 Logcat，搜索标签「基础冷流」。",
                    onClick = vm::scene1Onclick,
                )
            }
            item {
                FlowDemoCard(
                    label = "探索 flowOn",
                    title = "模拟网络请求",
                    description = "用 delay 模拟请求耗时。flowOn(Dispatchers.IO) 让上游在 IO 线程执行，collect 仍在主线程接收结果。点击后对比两处日志的线程名。",
                    buttonText = "运行 flowOn 示例",
                    footer = "运行结果见 Logcat，搜索标签「flowOn 模拟网络」。",
                    onClick = vm::exploreFlowOn,
                )
            }
            item {
                FlowDemoCard(
                    label = "从集合创建 Flow",
                    title = "list.asFlow()",
                    description = "将列表 1、2、3 转成冷流，收集时按顺序发送并接收三个元素。",
                    buttonText = "运行 list.asFlow() 示例",
                    footer = "运行结果见 Logcat，搜索「list.asFlow」。",
                    onClick = vm::exploreListAsFlow,
                )
            }
            item {
                FlowDemoCard(
                    label = "探索 buffer",
                    title = "快发送，慢处理",
                    description = "列表每 100 ms 发送一个值，收集者处理每个值需要 300 ms。对比无缓冲和 buffer(2)：缓冲让发送与处理重叠执行；缓冲满时默认暂停发送，不会丢值。",
                    buttonText = "运行 buffer 对比",
                    footer = "运行结果见 Logcat，搜索「buffer 对比」，观察顺序与总耗时。",
                    onClick = vm::exploreBuffer,
                )
            }
            item {
                FlowDemoCard(
                    label = "探索 flatMapMerge",
                    title = "并发合并多个请求",
                    description = "buffer(2) 让同一条流的发送与处理重叠，仍按原顺序收集；flatMapMerge(concurrency = 2) 为每个值启动独立的请求流，最多同时运行两个，谁先完成就先收到，结果可能乱序。",
                    buttonText = "运行 flatMapMerge 示例",
                    footer = "运行结果见 Logcat，搜索「flatMapMerge」，比较请求开始与结果到达的顺序。",
                    onClick = vm::exploreFlatMapMerge,
                )
            }
            item {
                FlowDemoCard(
                    label = "组合使用",
                    title = "flatMapMerge + buffer",
                    description = "flatMapMerge(2) 最多同时执行两个请求，结果可能乱序；后接 buffer(2) 为合并结果到慢收集者之间设置缓冲容量。两者相邻时缓冲会融合，不会叠加两层队列。",
                    buttonText = "运行组合示例",
                    footer = "运行结果见 Logcat，搜索「merge + buffer」，对比请求完成与结果处理的时间。",
                    onClick = vm::exploreFlatMapMergeWithBuffer,
                )
            }
            item {
                FlowDemoCard(
                    label = "探索 channelFlow",
                    title = "两个协程并发发送",
                    description = "收集开始后同时启动 A、B 两个生产者，分别用 send 发送数据。观察各自的发送顺序，以及两个生产者的结果如何交错到达 collect。",
                    buttonText = "运行 channelFlow 示例",
                    footer = "运行结果见 Logcat，搜索「channelFlow」。",
                    onClick = vm::exploreChannelFlow,
                )
            }
            item {
                FlowDemoCard(
                    label = "探索 callbackFlow",
                    title = "把计时器回调变成 Flow",
                    description = "CountDownTimer 会多次触发 onTick。示例用 trySend 将回调值发给 collect；计时结束或收集取消时，awaitClose 负责清理计时器。",
                    buttonText = "运行 callbackFlow 示例",
                    footer = "运行结果见 Logcat，搜索「callbackFlow」，观察回调、收集与清理。",
                    onClick = vm::exploreCallbackFlow,
                )
            }
            item {
                FlowDemoCard(
                    label = "探索 suspendCancellableCoroutine",
                    title = "等待一次回调，并支持取消",
                    description = "用 suspendCancellableCoroutine 将一次性的延时回调转成挂起结果。示例先等待回调成功，再取消一次尚未完成的等待；取消时移除回调。",
                    buttonText = "运行单次回调示例",
                    footer = "运行结果见 Logcat，搜索「suspendCancellableCoroutine」，观察返回结果与取消清理。",
                    onClick = vm::exploreSuspendCancellableCoroutine,
                )
            }
        }
    }
}

@Composable
private fun ColdFlowFeature(
    number: String,
    title: String,
    description: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ColdFlowScreenPreview() {
    val app = LocalContext.current.applicationContext as Application
    ItgToolsTheme {
        ColdFlowScreen(vm = ColdViewModel(app), onBack = {})
    }
}
