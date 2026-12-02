# `callbackFlow` 与 `suspendCancellableCoroutine`

> **一句话理解：** 旧 API 用监听器不断回调数据，`callbackFlow` 把这些回调接进一个 Flow，让调用方可以用 `collect`、`map`、`filter` 等 Flow 操作处理数据。

## 它解决什么问题？

有些 API 通过 `addListener` 注册监听器，并在未来多次调用 `onEvent`。调用方需要自己管理注册、注销、回调线程和数据传递。`callbackFlow` 将这一套过程封装成冷流：**开始收集时注册监听器，收集结束或取消时注销监听器**。

常见场景包括定位更新、传感器数据、网络连接状态和其他持续回调的事件。

```text
回调式 API：addListener → onEvent(1) → onEvent(2) → removeListener
                                  │              │
callbackFlow：                    trySend(1)    trySend(2) → collect
```

## 一个完整例子

假设某个 API 会持续发送字符串事件：

```kotlin
interface EventSource {
    interface Listener {
        fun onEvent(value: String)
        fun onError(error: Throwable)
        fun onComplete()
    }

    fun addListener(listener: Listener)
    fun removeListener(listener: Listener)
}

fun EventSource.events(): Flow<String> = callbackFlow {
    val listener = object : EventSource.Listener {
        override fun onEvent(value: String) {
            // 回调不是 suspend 函数，用 trySend 尝试发送。
            if (trySend(value).isFailure) {
                // 通道可能已关闭或缓冲已满；按业务需求处理。
            }
        }

        override fun onError(error: Throwable) {
            close(error)
        }

        override fun onComplete() {
            close()
        }
    }

    addListener(listener)
    awaitClose { removeListener(listener) }
}
```

调用方只需要收集 Flow：

```kotlin
source.events()
    .take(3)
    .collect { event -> println("收到：$event") }
```

`take(3)` 收到三个事件后会停止收集，`awaitClose` 中的注销逻辑也会执行。若订阅被取消，或回调主动调用 `close()`，同样会执行清理。

## 关键步骤

| 步骤 | 作用 |
| --- | --- |
| `callbackFlow { ... }` | 创建一个供回调发送数据的冷流 |
| `addListener(listener)` | 收集开始时注册回调 |
| `trySend(value)` | 在普通回调函数中非阻塞地尝试发送值 |
| `close()` / `close(error)` | 由回调通知正常结束或失败 |
| `awaitClose { removeListener(listener) }` | 保持 Flow 等待回调，并在结束或取消时注销监听器 |

### 为什么需要 `awaitClose`？

如果 `callbackFlow` 的代码块注册完监听器就直接返回，Flow 会随之结束，无法继续接收未来的回调。`awaitClose` 让代码块等待通道关闭或收集取消，并确保执行清理，避免监听器在页面离开后仍被持有。

> **记忆：**`addListener` 负责开门，`awaitClose { removeListener(...) }` 负责关门。

## `suspendCancellableCoroutine`：把一次回调转成挂起结果

如果一个 API **只回调一次**，例如“请求成功或失败”，调用方通常只想等待一个结果，而不是持续收集一条流。`suspendCancellableCoroutine` 可以把这样的 API 包装成挂起函数，返回一个值或抛出异常。

假设下面的 `OneShotApi` 在成功或失败后会自行释放回调；`cancel` 用于取消尚未完成的请求：

```kotlin
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface OneShotApi {
    interface Callback {
        fun onSuccess(value: String)
        fun onFailure(error: Throwable)
    }

    fun request(callback: Callback)
    fun cancel(callback: Callback)
}

suspend fun OneShotApi.awaitResult(): String =
    suspendCancellableCoroutine { continuation ->
        val callback = object : OneShotApi.Callback {
            override fun onSuccess(value: String) {
                continuation.resume(value)
            }

            override fun onFailure(error: Throwable) {
                continuation.resumeWithException(error)
            }
        }

        request(callback)
        continuation.invokeOnCancellation { cancel(callback) }
    }
```

调用方可以像调用普通挂起函数一样使用它：

```kotlin
val result = api.awaitResult() // 等待一次成功结果；失败时抛出异常
println(result)
```

`resume(value)` 让挂起函数返回结果，`resumeWithException(error)` 让它抛出错误。若调用方在等待期间取消协程，`invokeOnCancellation` 会尝试取消底层请求。**取消与回调可能同时发生**，因此底层 API 的取消操作要能安全处理这种竞争；即使回调已提交结果，协程仍可能因及时取消而不再成功返回。

### 与 `callbackFlow` 的区别

| 对比项 | `suspendCancellableCoroutine` | `callbackFlow` |
| --- | --- | --- |
| 适合的 API | 一次成功或失败回调 | 持续产生多个值的回调 |
| 给调用方什么 | 一个挂起结果 `T`，或异常 | 一条可收集多个值的 `Flow<T>` |
| 何时启动 | 调用挂起函数并执行到包装代码时 | 每次开始收集 Flow 时 |
| 回调如何交付数据 | `resume` / `resumeWithException` | `trySend` 等通道操作 |
| 取消时如何清理 | `invokeOnCancellation { ... }` | `awaitClose { ... }` |
| 是否需要考虑缓冲 | 不需要处理连续值的缓冲 | 需要按生产与消费速度考虑通道缓冲 |

**选择口诀：**只等一次结果，用 `suspendCancellableCoroutine`；要持续接收事件，用 `callbackFlow`。

## 与 `flow {}`、`channelFlow {}` 的关系

| 构建方式 | 更适合什么场景 | 如何发送 |
| --- | --- | --- |
| `flow {}` | 在同一协程上下文中顺序生产数据 | `emit(value)` |
| `callbackFlow {}` | 将外部 API 的多次回调桥接为 Flow | `trySend(value)` 等通道操作 |
| `channelFlow {}` | 主动从多个协程并发生产数据 | `send(value)` 等通道操作 |

`callbackFlow` **仍是冷流**：每次 `collect` 都会重新运行代码块，因此可能为每个收集者各注册一个监听器。若多个收集者需要共用同一份上游订阅，可以再考虑 `shareIn`。

## 使用时注意

- 回调函数通常不是 `suspend` 函数，直接用 `trySend`；它可能因通道关闭或缓冲已满而失败，不能默认每次调用都发送成功。
- 如果回调产生数据的速度超过收集速度，可在结果 Flow 上使用 `buffer(...)` 配置容量或溢出策略。
- 注册与注销方法需要能安全处理异步取消：`awaitClose` 的清理可能与回调或注册过程并发发生。
- 对**只回调一次**的 API，优先考虑 `suspendCancellableCoroutine`；`callbackFlow` 更适合持续产生多个值的回调。

## 项目中的可运行示例

项目中还可以运行 [ColdFlowActivity 的计时器示例](../com/itg/flow/activities/ColdFlowActivity.kt)：它用 `CountDownTimer` 的 `onTick` 多次发送值，并在 `awaitClose` 中取消计时器。

## 参考资料

- [Kotlin 官方 API：`callbackFlow`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/callback-flow.html)
- [Kotlin 官方 API：`awaitClose`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.channels/await-close.html)
- [Kotlin 官方 API：`suspendCancellableCoroutine`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html)
