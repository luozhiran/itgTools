package com.itg.flow.mock

import com.itg.flow.viewModes.HotViewModel

internal data class HotFlowDemoInfo(
    val label: String,
    val title: String,
    val description: String,
    val buttonText: String,
    val footer: String,
    val onClick: () -> Unit,
)

internal fun hotFlowDemos(vm: HotViewModel): List<HotFlowDemoInfo> = listOf(
    HotFlowDemoInfo(
        label = "探索 StateFlow",
        title = "当前值与相同值去重",
        description = "先在无人收集时更新状态，再启动收集者。新收集者会立即拿到当前值；重复赋相同值不会再收到更新。",
        buttonText = "运行 StateFlow 示例",
        footer = "运行结果见 Logcat，搜索标签「StateFlow」。",
        onClick = vm::exploreStateFlow,
    ),
    HotFlowDemoInfo(
        label = "探索 SharedFlow",
        title = "一次发送，两个收集者",
        description = "先启动两个收集者，再向同一个 SharedFlow 发送一条消息。两个收集者都会收到它。",
        buttonText = "运行广播示例",
        footer = "运行结果见 Logcat，搜索标签「SharedFlow 广播」。",
        onClick = vm::exploreSharedFlowBroadcast,
    ),
    HotFlowDemoInfo(
        label = "探索 replay",
        title = "新订阅者收到哪些旧消息",
        description = "replay=2 的流先发出三条，再订阅时只回放后两条；默认 replay=0 时，无订阅者的消息会丢失。",
        buttonText = "运行回放示例",
        footer = "运行结果见 Logcat，搜索标签「SharedFlow 回放」。",
        onClick = vm::exploreSharedFlowReplay,
    ),
    HotFlowDemoInfo(
        label = "探索 stateIn",
        title = "冷流共享为当前状态",
        description = "两个收集者先看到 StateFlow 的初始值，再一起收到上游结果；上游只运行一次。",
        buttonText = "运行 stateIn 示例",
        footer = "运行结果见 Logcat，搜索标签「stateIn」。",
        onClick = vm::exploreStateIn,
    ),
    HotFlowDemoInfo(
        label = "探索 shareIn",
        title = "冷流共享为广播流",
        description = "两个收集者订阅同一个 SharedFlow；Lazily 在首个订阅者出现时启动上游，两个收集者共享结果。",
        buttonText = "运行 shareIn 示例",
        footer = "运行结果见 Logcat，搜索标签「shareIn」。",
        onClick = vm::exploreShareIn,
    ),
)
