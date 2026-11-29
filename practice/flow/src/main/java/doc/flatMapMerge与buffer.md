# `flatMapMerge` 与 `buffer`

> **先记住：**`buffer` 让一条流的上游与下游可以重叠工作；`flatMapMerge` 让多个内部 Flow 同时运行，并把结果合并成一条流。

## 1. `buffer`：在发送与处理之间设置缓冲

普通 Flow 默认按顺序执行：上游发送一个值，下游处理完这个值，上游才继续发送下一个。如果下游处理较慢，上游也会跟着等待。

`buffer(capacity = 2)` 会在调用位置分开上游与下游的执行，让上游可以在下游处理当前值时继续生产后面的值。`capacity` 是两者之间的缓冲容量。

```kotlin
suspend fun bufferExample() {
    listOf(1, 2, 3).asFlow()
        .onEach { value ->
            delay(100)
            println("发送 $value")
        }
        .buffer(capacity = 2)
        .collect { value ->
            delay(300)
            println("处理完成 $value")
        }
}
```

这里发送每个值需要约 100 ms，处理需要约 300 ms。加入 `buffer` 后，发送和处理可以重叠。**默认缓冲满时，上游会挂起等待；不会自动丢值。**因此，这个例子收集到的顺序仍是 `1、2、3`。

> **类比：**一个人做菜，一个人端菜；中间放一个能暂存两份菜的台面。端菜慢时，做菜的人可以先准备后面的菜；台面放满后就要等。

### 使用 `buffer` 时要记住

- 它解决的是**同一条处理链上游快、下游慢**的问题，不会把每个元素自动变成一个并发请求。
- `buffer` 会让上下游在不同协程中重叠执行，**不等于必然切换到不同线程**。需要指定上游执行环境时使用 `flowOn`。
- 默认的溢出策略是 `SUSPEND`；如果显式改为丢弃旧值或新值，结果就可能不再包含所有元素。

## 2. `flatMapMerge`：并发收集多个内部 Flow

`flatMapMerge` 将上游的**每个值**转换成一个内部 Flow，再并发收集这些内部 Flow，并把它们发出的值合并起来。`concurrency` 限制**同时收集的内部 Flow 数量**，不是线程数量。

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
suspend fun flatMapMergeExample() {
    listOf(1, 2, 3).asFlow()
        .flatMapMerge(concurrency = 2) { requestId ->
            flow {
                val waitMillis = if (requestId == 1) 900L else 200L
                println("请求 $requestId 开始")
                delay(waitMillis)
                emit("请求 $requestId 的结果")
            }
        }
        .collect { result -> println("收到 $result") }
}
```

示例最多同时运行两个请求。1 号请求较慢，2 号和随后启动的 3 号可能先返回；**合并结果按到达顺序收集，不保证与原列表顺序一致**。

> **类比：**把订单交给最多两名厨师同时制作。哪份先做好，就先端出哪份。

### 使用 `flatMapMerge` 时要记住

- `transform` 会依次调用，**并发的是它返回的内部 Flow 的收集**。要模拟或执行请求，应把耗时操作放在内部 `flow { ... }` 中。
- 它适合各任务彼此独立、允许结果交错到达的场景。如果必须按原顺序逐个完成，不应期待 `flatMapMerge` 保序。
- `flatMapMerge` 当前标记为 `ExperimentalCoroutinesApi`，示例使用 `@OptIn` 明确启用。

## 3. 两者的区别

| 对比项 | `buffer` | `flatMapMerge` |
| --- | --- | --- |
| 主要作用 | 缓解同一条流中发送与处理的速度差 | 将多个内部 Flow 并发收集并合并结果 |
| 并发发生在哪里 | `buffer` 前的上游与后的下游重叠执行 | 多个内部 Flow 同时运行 |
| 控制参数 | `capacity`：缓冲容量 | `concurrency`：同时收集的内部 Flow 数量 |
| 结果顺序 | 默认不改变原流元素的顺序 | 不保证不同内部 Flow 的结果按原输入顺序到达 |
| 慢下游的影响 | 缓冲满时默认挂起上游 | 合并结果仍可能受下游处理速度限制 |
| 常见场景 | 上游生产快、下游处理慢 | 多个独立请求并发执行 |

**选择口诀：**一条流水线前后速度不一致，用 `buffer`；每个输入都要启动一条独立任务流，用 `flatMapMerge`。

### 组合使用

```kotlin
listOf(1, 2, 3).asFlow()
    .flatMapMerge(concurrency = 2) { id ->
        flow {
            delay(200)
            emit("结果 $id")
        }
    }
    .buffer(capacity = 2)
    .collect { result ->
        delay(300)
        println("处理 $result")
    }
```

这里 `flatMapMerge(2)` 控制同时运行的内部 Flow 数，`buffer(2)` 配置合并结果与慢收集者之间的缓冲。**紧邻 `flatMapMerge` 的 `buffer` 会与合并操作融合**，不是机械地叠加出两层独立队列。

## 参考资料

- [Kotlin 官方 API：`buffer`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/buffer.html)
- [Kotlin 官方 API：`flatMapMerge`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/flat-map-merge.html)
