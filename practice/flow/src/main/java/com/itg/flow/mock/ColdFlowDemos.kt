package com.itg.flow.mock

import com.itg.flow.viewModes.ColdViewModel

internal data class ColdFlowDemoInfo(
    val label: String,
    val title: String,
    val description: String,
    val buttonText: String,
    val footer: String,
    val onClick: () -> Unit,
)

internal fun coldFlowDemos(vm: ColdViewModel): List<ColdFlowDemoInfo> = listOf(
    ColdFlowDemoInfo(
        label = "动手试试",
        title = "收集 1、2、3",
        description = "每点一次，示例都会重新创建并收集一个 Flow，依次发出 1、2、3。同一个 flow { } 中的 emit 必须依次执行，不能从多个协程并发调用。",
        buttonText = "开始收集",
        footer = "运行结果见 Logcat，搜索标签「基础冷流」。",
        onClick = vm::scene1Onclick,
    ),
    ColdFlowDemoInfo(
        label = "探索 flowOn",
        title = "模拟网络请求",
        description = "用 delay 模拟请求耗时。flowOn(Dispatchers.IO) 让上游在 IO 线程执行，collect 仍在主线程接收结果。点击后对比两处日志的线程名。",
        buttonText = "运行 flowOn 示例",
        footer = "运行结果见 Logcat，搜索标签「flowOn 模拟网络」。",
        onClick = vm::exploreFlowOn,
    ),
    ColdFlowDemoInfo(
        label = "从集合创建 Flow",
        title = "list.asFlow()",
        description = "将列表 1、2、3 转成冷流，收集时按顺序发送并接收三个元素。",
        buttonText = "运行 list.asFlow() 示例",
        footer = "运行结果见 Logcat，搜索「list.asFlow」。",
        onClick = vm::exploreListAsFlow,
    ),
    ColdFlowDemoInfo(
        label = "探索 buffer",
        title = "快发送，慢处理",
        description = "列表每 100 ms 发送一个值，收集者处理每个值需要 300 ms。对比无缓冲和 buffer(2)：缓冲让发送与处理重叠执行；缓冲满时默认暂停发送，不会丢值。",
        buttonText = "运行 buffer 对比",
        footer = "运行结果见 Logcat，搜索「buffer 对比」，观察顺序与总耗时。",
        onClick = vm::exploreBuffer,
    ),
    ColdFlowDemoInfo(
        label = "探索 flatMapMerge",
        title = "并发合并多个请求",
        description = "buffer(2) 让同一条流的发送与处理重叠，仍按原顺序收集；flatMapMerge(concurrency = 2) 为每个值启动独立的请求流，最多同时运行两个，谁先完成就先收到，结果可能乱序。",
        buttonText = "运行 flatMapMerge 示例",
        footer = "运行结果见 Logcat，搜索「flatMapMerge」，比较请求开始与结果到达的顺序。",
        onClick = vm::exploreFlatMapMerge,
    ),
    ColdFlowDemoInfo(
        label = "组合使用",
        title = "flatMapMerge + buffer",
        description = "flatMapMerge(2) 最多同时执行两个请求，结果可能乱序；后接 buffer(2) 为合并结果到慢收集者之间设置缓冲容量。两者相邻时缓冲会融合，不会叠加两层队列。",
        buttonText = "运行组合示例",
        footer = "运行结果见 Logcat，搜索「merge + buffer」，对比请求完成与结果处理的时间。",
        onClick = vm::exploreFlatMapMergeWithBuffer,
    ),
    ColdFlowDemoInfo(
        label = "探索 channelFlow",
        title = "两个协程并发发送",
        description = "收集开始后同时启动 A、B 两个生产者，分别用 send 发送数据。观察各自的发送顺序，以及两个生产者的结果如何交错到达 collect。",
        buttonText = "运行 channelFlow 示例",
        footer = "运行结果见 Logcat，搜索「channelFlow」。",
        onClick = vm::exploreChannelFlow,
    ),
    ColdFlowDemoInfo(
        label = "探索 callbackFlow",
        title = "把计时器回调变成 Flow",
        description = "CountDownTimer 会多次触发 onTick。示例用 trySend 将回调值发给 collect；计时结束或收集取消时，awaitClose 负责清理计时器。",
        buttonText = "运行 callbackFlow 示例",
        footer = "运行结果见 Logcat，搜索「callbackFlow」，观察回调、收集与清理。",
        onClick = vm::exploreCallbackFlow,
    ),
    ColdFlowDemoInfo(
        label = "探索 suspendCancellableCoroutine",
        title = "等待一次回调，并支持取消",
        description = "用 suspendCancellableCoroutine 将一次性的延时回调转成挂起结果。示例先等待回调成功，再取消一次尚未完成的等待；取消时移除回调。",
        buttonText = "运行单次回调示例",
        footer = "运行结果见 Logcat，搜索「suspendCancellableCoroutine」，观察返回结果与取消清理。",
        onClick = vm::exploreSuspendCancellableCoroutine,
    ),
)
