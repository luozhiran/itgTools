package com.itg.flow.viewModes

import android.app.Application
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.itg.flow.state.UserState
import com.itg.itg_auxiliary.L
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

class ColdViewModel(app: Application) : AndroidViewModel(app) {

    /**
     * 1. collect必须在协程中执行
     * 2. 调用collect后，冷流才会执行
     */
    fun scene1Onclick() {
       val result: Flow<Int> =  flow {
            for (i in 1..3) {
                L.e("基础冷流","发送：$i")
                emit(i)
                delay(100.milliseconds)
            }
        }
        viewModelScope.launch {
            result.collect {
                L.e("基础冷流","收到：${it}")
            }
        }

    }

    fun exploreFlowOn() {
        val result = flow {
            L.e("flow", "上游开始请求 loading")
            emit(UserState.Loading)
            delay(800.milliseconds)
            L.e("flow", "上游开始请求，请求成功")
            emit(UserState.Success("模拟响应：请求成功"))
        }.flowOn(Dispatchers.IO)
        viewModelScope.launch {
            result
                .map {  L.e("map", "上游开始请求，请求成功") }
                .collect { response ->
                    L.e("collect", "下游收到 $response，线程：${Thread.currentThread().name}")
                }
        }
    }

    fun exploreListAsFlow() {
        val numbers = listOf(1, 2, 3)
            .asFlow()
            .onEach { L.e("list.asFlow", "发送：$it") }

        viewModelScope.launch {
            numbers.collect { value ->
                L.e("list.asFlow", "收到：$value")
            }
        }
    }

    fun exploreBuffer() {
        viewModelScope.launch {
            for (useBuffer in listOf(false, true)) {
                val mode = if (useBuffer) "buffer(2)" else "无缓冲"
                val source = listOf(1, 2, 3,4,5,6)
                    .asFlow()
                    .onEach { value ->
                        delay(100.milliseconds)
                        L.e("buffer 对比", "$mode 上游发送：$value")
                    }
                val numbers = if (useBuffer) source.buffer(capacity = 2) else source
                val startTime = SystemClock.elapsedRealtime()

                L.e("buffer 对比", "$mode 开始")
                numbers.collect { value ->
                    L.e("buffer 对比", "$mode 开始处理：$value")
                    delay(300.milliseconds)
                    L.e("buffer 对比", "$mode 处理完成：$value")
                }
                L.e("buffer 对比", "$mode 完成，耗时：${SystemClock.elapsedRealtime() - startTime} ms")
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun exploreFlatMapMerge() {
        viewModelScope.launch {
            listOf(1, 2, 3)
                .asFlow()
                .flatMapMerge(concurrency = 2) { requestId ->
                    flow {
                        val waitMillis = if (requestId == 1) 900L else 200L
                        L.e("flatMapMerge", "请求 $requestId 开始，耗时约 $waitMillis ms")
                        delay(waitMillis.milliseconds)
                        emit("请求 $requestId 的结果")
                    }
                }
                .collect { result ->
                    L.e("flatMapMerge", "收到：$result")
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun exploreFlatMapMergeWithBuffer() {
        viewModelScope.launch {
            val startTime = SystemClock.elapsedRealtime()

            listOf(1, 2, 3, 4)
                .asFlow()
                .flatMapMerge(concurrency = 2) { requestId ->
                    flow {
                        val waitMillis = when (requestId) {
                            1 -> 500L
                            2 -> 150L
                            3 -> 300L
                            else -> 100L
                        }
                        L.e("merge + buffer", "请求 $requestId 开始")
                        delay(waitMillis.milliseconds)
                        L.e("merge + buffer", "请求 $requestId 完成，发出结果")
                        emit("结果 $requestId")
                    }
                }
                .buffer(capacity = 2)
                .collect { result ->
                    L.e("merge + buffer", "开始处理：$result")
                    delay(400.milliseconds)
                    L.e("merge + buffer", "处理完成：$result")
                }

            L.e("merge + buffer", "全部完成，耗时：${SystemClock.elapsedRealtime() - startTime} ms")
        }
    }

    fun exploreChannelFlow() {
        val values = channelFlow {
            L.e("channelFlow", "开始收集，启动两个生产者")
            launch {
                repeat(3) { index ->
                    delay(200L)
                    val value = "A${index + 1}"
                    L.e("channelFlow", "生产者 A 发送：$value")
                    send(value)
                }
            }
            launch {
                repeat(2) { index ->
                    delay(350L)
                    val value = "B${index + 1}"
                    L.e("channelFlow", "生产者 B 发送：$value")
                    send(value)
                }
            }
        }

        viewModelScope.launch {
            values.collect { value ->
                L.e("channelFlow", "collect 收到：$value")
            }
            L.e("channelFlow", "两个生产者结束，收集完成")
        }
    }

    fun exploreCallbackFlow() {
        val ticks = callbackFlow {
            val timer = object : CountDownTimer(3_000L, 1_000L) {
                override fun onTick(millisUntilFinished: Long) {
                    L.e("callbackFlow", "计时器回调：剩余 $millisUntilFinished ms")
                    if (trySend(millisUntilFinished).isFailure) {
                        L.e("callbackFlow", "发送失败：通道已关闭或缓冲已满")
                    }
                }

                override fun onFinish() {
                    L.e("callbackFlow", "计时器结束，关闭 Flow")
                    close()
                }
            }

            L.e("callbackFlow", "开始收集，启动计时器")
            timer.start()
            awaitClose {
                timer.cancel()
                L.e("callbackFlow", "清理计时器")
            }
        }

        viewModelScope.launch {
            ticks.collect { remainingMillis ->
                L.e("callbackFlow", "collect 收到：剩余 $remainingMillis ms")
            }
        }
    }

    private suspend fun awaitOneShotCallback(delayMillis: Long): String =
        suspendCancellableCoroutine { continuation ->
            val handler = Handler(Looper.getMainLooper())
            val callback = Runnable {
                L.e("suspendCancellableCoroutine", "单次回调触发")
                continuation.resume("等待 $delayMillis ms 后返回结果")
            }

            handler.postDelayed(callback, delayMillis)
            continuation.invokeOnCancellation {
                handler.removeCallbacks(callback)
                L.e("suspendCancellableCoroutine", "等待被取消，已移除回调")
            }
        }

    fun exploreSuspendCancellableCoroutine() {
        viewModelScope.launch {
            L.e("suspendCancellableCoroutine", "开始等待成功回调")
            L.e("suspendCancellableCoroutine", "收到：${awaitOneShotCallback(800L)}")

            L.e("suspendCancellableCoroutine", "开始等待第二次回调，300 ms 后取消")
            val pending = launch {
                awaitOneShotCallback(1_200L)
                L.e("suspendCancellableCoroutine", "第二次回调成功返回")
            }
            delay(300L)
            pending.cancel()
        }
    }

}
