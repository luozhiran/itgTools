# `Flow<T>`：按收集运行的数据流

> **一句话理解：**`Flow<T>` 定义一条可异步发出多个值的流；普通 `flow {}` 是冷流，调用 `collect` 才执行代码块，每次重新收集会重新执行。

## 1. `Flow` 是接口，冷流是常见实现

```kotlin
val numbers: Flow<Int> = flow {
    println("开始生产")
    emit(1)
    emit(2)
}
```

仅创建 `numbers` 不会执行代码块。普通 `flow {}` 把生产逻辑留到收集时运行；但**不能只看变量类型 `Flow<T>` 就断言它一定是冷流**：`StateFlow`、`SharedFlow` 也实现 `Flow`，它们是热流。

## 2. 收集前后发生什么？

```kotlin
numbers.collect { println("第一次：$it") }
numbers.collect { println("第二次：$it") }
```

对上面的有限 `flow {}`，每次 `collect` 都会运行一次生产代码，并分别收到 1、2；执行到代码块结束后收集正常完成。收集前没有“待补发的历史”；生产本来尚未开始。取消收集会取消相应上游工作；下一次收集通常从头执行。

如果你在**收集前改变的是外部数据**，第一次收集时会按上游代码读取当时的数据。例如：

```kotlin
// 在挂起函数或协程中
var latest = 0
val source = flow { emit(latest) }
latest = 1
latest = 2
source.collect { println(it) } // 输出 2；没有提前生产 0、1
```

这与 `flow { emit(0); emit(1); emit(2) }` 不同：后者在开始收集时会依次生产三个值。普通 `Flow<T>` 的晚订阅结果取决于上游逻辑，不能仅凭接口类型推断。

```text
创建 flow { emit(1); emit(2) } → 生产 0 次
第一次 collect                 → 生产 1 次，收到 1、2
第二次 collect                 → 再生产 1 次，再收到 1、2
```

## 3. 如何取得值并接入 Android？

`Flow` 没有通用的 `.value`；通过 `collect`、`first()`、`toList()` 等终止操作取得值。`collect` 是挂起函数，须在挂起函数或协程中调用。`map`、`filter`、`combine` 等操作符描述转换，通常不会单独启动收集。

```kotlin
val evenNumbers = numbers.filter { it % 2 == 0 }

viewModelScope.launch {
    evenNumbers.collect { value -> println(value) }
}
```

界面侧收集 `Flow` 要管理生命周期。在 Compose 中可用 `collectAsStateWithLifecycle(initialValue = ...)`，因为普通 `Flow` 不一定有可立即取得的当前值；ViewModel 也可用 `stateIn` 把它转成 `StateFlow`，共享最新界面状态。

## 4. “收到几次”由什么决定？

| 情况 | 结果 |
| --- | --- |
| `flow { emit(1); emit(2) }` 收集一次 | 正常完成时收到两项。 |
| 同一冷流收集两次 | 上游通常执行两次，每次各收到两项。 |
| `take(1)` | 收到第一项后停止该次收集。 |
| `filter { ... }` | 不满足条件的值不会到达下游。 |
| `distinctUntilChanged()` | 相邻相等值被过滤。 |
| `conflate()` 或 `collectLatest` | 慢下游可能跳过或取消处理中间值。 |
| 上游异常或收集取消 | 可能只收到部分值；异常通常向收集端传播。 |

默认 `flow {}` 的 `emit` 与 `collect` 按流的执行和挂起规则协作；“每次 `emit` 都由某次 `collect` 收到”仍取决于是否取消、是否有过滤、缓冲或合并等操作符。若上游实际是 `StateFlow` / `SharedFlow`，应按对应热流文档理解。

## 5. 适用场景与边界

- 适合数据库观察查询、网络请求结果、回调桥接，以及异步转换与组合。
- `flow {}` 适合由一个生产协程顺序 `emit`；外部持续回调可用 `callbackFlow`，多个协程并发发送可用 `channelFlow`。
- 对昂贵上游，多个收集者可能各启动一次工作；可按需求使用 `shareIn` / `stateIn` 共享。
- 它不是天然持有最新值的状态容器；需要当前值时选 `StateFlow` 等类型。

## 参考资料

- [Kotlin API：Flow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-flow/)
- [Kotlin 文档：Flows](https://kotlinlang.org/docs/flow.html)
- [项目文档：Flow 总览](../../../../../flow/src/main/java/doc/流.md)
