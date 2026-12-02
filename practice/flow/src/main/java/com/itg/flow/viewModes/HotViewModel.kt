package com.itg.flow.viewModes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itg.itg_auxiliary.L
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

class HotViewModel : ViewModel() {

    fun exploreStateFlow() {
        val state = MutableStateFlow("初始值")

        // StateFlow 不需要收集者才能更新；新收集者会立刻拿到当前值。
        state.value = "收集前更新"
        L.e("StateFlow", "没有收集者时读取 value：${state.value}")

        state.asStateFlow()
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            state.take(2).collect { value ->
                L.e("StateFlow", "收集到：$value")
            }
        }

        // StateFlow 按 equals 去重；重复赋值不会让收集者再收到一条。
        state.value = "收集前更新"
        L.e("StateFlow", "重复赋相同值，收集者不会收到新值")
        state.value = "新状态"
    }

    fun exploreSharedFlowBroadcast() {
        viewModelScope.launch {
            val updates = MutableSharedFlow<Int>()

            // 先启动两个收集者，再发射；UNDISPATCHED 确保它们已经订阅。
            val collectorA = launch(start = CoroutineStart.UNDISPATCHED) {
                updates.take(1).collect { L.e("SharedFlow 广播", "收集者 A 收到：$it") }
            }
            val collectorB = launch(start = CoroutineStart.UNDISPATCHED) {
                updates.take(1).collect { L.e("SharedFlow 广播", "收集者 B 收到：$it") }
            }

            // 同一次 emit 会广播给当前的两个订阅者，不必为每个人分别发射。
            updates.emit(1)
            joinAll(collectorA, collectorB)
        }
    }

    fun exploreSharedFlowReplay() {
        viewModelScope.launch {
            val announcements = MutableSharedFlow<String>(replay = 2)

            // 先发射、后订阅：回放缓存只保留最近两条。
            announcements.emit("消息 1")
            announcements.emit("消息 2")
            announcements.emit("消息 3")
            announcements.take(2).collect { value ->
                L.e("SharedFlow 回放", "新订阅者收到：$value")
            }

            val noReplay = MutableSharedFlow<String>()
            // 默认 replay=0 且没有订阅者：tryEmit 返回 true，消息仍会丢失。
            val accepted = noReplay.tryEmit("无人接收的消息")
            L.e("SharedFlow 回放", "默认流 tryEmit=$accepted，回放缓存=${noReplay.replayCache}")
        }
    }

    fun exploreStateIn() {
        val source = flow {
            L.e("stateIn", "冷流上游启动")
            delay(200L)
            emit("加载完成")
        }

        // stateIn 将冷流变为 StateFlow；WhileSubscribed 在有订阅者时启动上游。
        val state = source.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = "加载中",
        )

        viewModelScope.launch {
            state.take(2).collect { L.e("stateIn", "收集者 A 收到：$it") }
        }
        viewModelScope.launch {
            state.take(2).collect { L.e("stateIn", "收集者 B 收到：$it") }
        }
        // 两个收集者共享同一次上游执行，都会先看到 StateFlow 的初始值。
    }

    fun exploreShareIn() {
        val source = flow {
            L.e("shareIn", "冷流上游启动")
            delay(200L)
            emit("共享消息")
        }

        // shareIn 将冷流变为 SharedFlow；replay=1 会向稍后加入的收集者回放最近值。
        val shared = source.shareIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            replay = 1,
        )
        viewModelScope.launch {
            shared.take(1).collect { L.e("shareIn", "收集者 A 收到：$it") }
        }
        viewModelScope.launch {
            shared.take(1).collect { L.e("shareIn", "收集者 B 收到：$it") }
        }
        // 两个收集者只会触发一次上游；这里的 take(1) 让示例收集完后自行结束。
    }
}
