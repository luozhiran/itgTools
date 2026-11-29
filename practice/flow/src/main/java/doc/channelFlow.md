# `channelFlow`：从多个协程并发发送数据

> **一句话理解：**`channelFlow` 创建冷流，并提供一个可由多个协程并发调用 `send` 的通道。每次收集都会重新执行代码块。

## 什么时候使用？

普通的 `flow {}` 通常在同一协程中依次调用 `emit`。如果几个独立任务要同时产生数据，例如并发请求多个数据源，可以在 `channelFlow {}` 中启动子协程，让它们各自调用 `send`。`send` 是挂起函数：当通道暂时无法接收更多数据时，它会等待，从而形成背压。

```text
任务 A ── send(A1) ───── send(A2) ─┐
                                  ├── channelFlow ── collect
任务 B ─────── send(B1) ───────────┘
```

## 可运行示例

下面的两个生产者同时工作。它们各自按顺序发送，但收集到的跨生产者顺序取决于实际调度和完成时间。

```kotlin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

fun concurrentValues(): Flow<String> = channelFlow {
    launch {
        repeat(3) { index ->
            delay(100)
            send("A${index + 1}")
        }
    }

    launch {
        repeat(2) { index ->
            delay(150)
            send("B${index + 1}")
        }
    }
}

fun main() = runBlocking {
    concurrentValues().collect { println("收到：$it") }
}
```

调用 `concurrentValues()` 只创建 Flow；调用 `collect` 后才启动两个生产者。代码块运行完后，`channelFlow` 仍会等待其中启动的子协程结束，随后正常完成。示例不需要手动调用 `close()` 或 `awaitClose()`。

## 关键行为

| 行为 | 说明 |
| --- | --- |
| 冷流 | 每次 `collect` 都会重新执行 `channelFlow` 代码块，并启动新的生产任务。 |
| 并发发送 | `ProducerScope` 可以安全地从不同协程或上下文调用 `send`。 |
| 完成时机 | 代码块和它启动的所有子协程都结束后，流才完成。 |
| 取消 | 收集协程取消时，生产者的子协程也会取消；不要把生产任务放到与该作用域无关的协程中。 |
| 缓冲 | 默认使用带缓冲的通道；可在结果 Flow 上使用 `buffer(capacity)` 调整容量和背压行为。 |

并发发送**不保证不同生产者之间的固定顺序**。如果业务需要严格的全局顺序，应在发送前排序或改为顺序生产。

## 与其他构建方式的区别

| 构建方式 | 常见用途 | 发送方式 |
| --- | --- | --- |
| `flow {}` | 在一个生产协程中顺序生成值 | `emit(value)` |
| `channelFlow {}` | 主动启动多个协程，并发生成值 | `send(value)` |
| `callbackFlow {}` | 把外部 API 的持续回调转成 Flow | 回调中通常用 `trySend(value)` |

`callbackFlow` 也提供可并发发送的通道，但它侧重于注册外部监听器。监听器可能在代码块返回后继续回调，因此通常要以 `awaitClose { 注销监听器 }` 作为最后一步。对于上面的有限子协程任务，直接让子协程结束即可；只有确实需要等待外部事件并清理资源时才使用 `awaitClose`。参见 [callbackFlow 说明](callbackFlow.md)。

## 使用时注意

- `send` 可以挂起，适合在协程中发送；普通非挂起回调不能直接调用它，可以使用 `trySend` 并检查结果。
- 下游很慢时，可用 `buffer(...)` 明确配置容量；相邻的 `channelFlow`、`flowOn`、`buffer`、`produceIn` 会融合为一个通道，不应把它们理解为层层独立缓冲。
- 生产任务若抛出异常，会使该流失败，并取消同一作用域中的其他子任务；需要容错时应在相应任务中处理异常。

## 项目中的可运行示例

在 [ColdFlowActivity](../com/itg/flow/activities/ColdFlowActivity.kt) 中点击 `channelFlow` 卡片，再到 Logcat 搜索 `channelFlow`，查看两个生产者的发送与收集顺序。

## 参考资料

- [Kotlin 官方 API：`channelFlow`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/channel-flow.html)
- [Kotlin 官方文档：Flows](https://kotlinlang.org/docs/coroutines-flow.html)
- [Kotlin 官方 API：`send`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.channels/-send-channel/send.html)
