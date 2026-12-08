# `SharedFlow<T>` 与 `MutableSharedFlow<T>`

> **一句话理解：**`SharedFlow` 把发出的值广播给当前收集者；`MutableSharedFlow` 负责发出值。它可以配置向新收集者重放多少条旧值。

## 1. 类型与关键参数

```kotlin
private val _refresh = MutableSharedFlow<Unit>(
    replay = 0,
    extraBufferCapacity = 0
)
val refresh: SharedFlow<Unit> = _refresh.asSharedFlow()
```

`replay` 是新收集者可收到的最近值数量，默认 0。最近的值保存在 `replayCache` 中；缓存满后再发新值，会把最旧的值挤出。`extraBufferCapacity` 是在 `replay` 容量之外，为**已有但暂时跟不上的收集者**增加的缓冲空间，默认 0。两者用途不同，但 `replay` 缓存本身也能缓冲慢收集者；不能把它们理解为完全互不相关的两块物理队列。额外缓冲中的旧值不会因此变成供未来新收集者重放的值。

`onBufferOverflow` 决定有收集者且缓冲满时如何处理：

| 策略 | 缓冲满时 |
| --- | --- |
| `BufferOverflow.SUSPEND`（默认） | 让 `emit` 等待可用空间；`tryEmit` 在需要等待时返回 `false`。 |
| `BufferOverflow.DROP_OLDEST` | 丢弃缓冲中最旧的值，接纳新值，不挂起发送方。 |
| `BufferOverflow.DROP_LATEST` | 丢弃这次新值，保留原缓冲内容，不挂起发送方。 |

配置 `DROP_OLDEST` 或 `DROP_LATEST` 时，`replay + extraBufferCapacity` 必须大于 0。**没有收集者时不会发生缓冲溢出**：仅保留最近的 `replay` 条，额外缓冲和溢出策略此时不起作用。`SharedFlow` 默认没有初始值，也没有像 `StateFlow.value` 那样的当前值属性。

## 2. 收集前后会发生什么？

调用 `collect` 后成为收集者。新收集者先收到 `replayCache` 中至多 `replay` 条值，然后收到后续发出值。默认 `MutableSharedFlow()` 的 `replay = 0`、无额外缓冲：**没有收集者时发出的值会丢失**；有收集者时，`emit` 会等所有当前收集者接收该值后返回。这里的“接收”不等于收集 lambda 中的耗时业务逻辑全部执行完毕。

```text
replay = 0：先 emit(A) → 再 collect → 不会收到 A；随后 emit(B) → 收到 B
replay = 1：先 emit(A) → 再 collect → 先收到 A；随后 emit(B) → 收到 B
```

例如，在尚无收集者时先发 `1`、`2`，过一段时间才收集：

```kotlin
// 在挂起函数或协程中
val events = MutableSharedFlow<Int>(replay = 1)
events.emit(1)
events.emit(2)
println(events.first()) // 2；不是先收到 1 再收到 2
```

若改成默认的 `replay = 0`，这两次发出的值都不保留；此时调用 `first()` 会等待**未来**的新值，不能期待它立即返回。`replay = 2` 才会给新收集者重放本例中的 `1`、`2`。例如 `replay = 1` 时连续发送 A、B，缓存最终只有 B；重放缓存会随新值到来不断把最旧值挤出。

有缓冲容量时，`emit` 可先把新值放入缓冲，因此不一定立即挂起；只有缓冲满且策略为 `SUSPEND` 时才会因慢收集者等待。**只有额外缓冲、没有 replay，并不会让未来才加入的收集者收到过去的值。**

## 3. 如何发出和收集？

```kotlin
class RefreshViewModel : ViewModel() {
    private val _refresh = MutableSharedFlow<Unit>(replay = 0)
    val refresh: SharedFlow<Unit> = _refresh.asSharedFlow()

    fun requestRefresh() {
        viewModelScope.launch { _refresh.emit(Unit) }
    }
}

// Fragment 中：随可见生命周期收集
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.refresh.collect { reloadData() }
    }
}
```

`emit(value)` 是挂起函数，适合协程中发送。`tryEmit(value)` 不挂起，返回 `false` 只表示：当前有收集者、策略为 `SUSPEND`，如果改用 `emit` 就需要等待缓冲空间。返回 `true` **不保证有人收到，也不保证新值被保留**：默认无收集者且无 replay 时，值立即丢失；有慢收集者、使用 `DROP_LATEST` 且缓冲满时，新值也会被丢弃。不要把 `true` 当成业务事件已处理的确认。

### 热流与 `shareIn` 的上游启动

`MutableSharedFlow` 实例可以在没有收集者时存在，但它**不会自己启动生产任务**；要有人调用 `emit` / `tryEmit` 才有值。如果上游本来是冷 `Flow`，可以用 `shareIn(scope, started, replay)` 建立共享收集任务：

```kotlin
val shared: SharedFlow<Message> = messages
    .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)
```

| `started` 策略 | 上游任务何时运行 |
| --- | --- |
| `SharingStarted.Eagerly` | 建立共享流后立即启动，直到共享作用域结束；无订阅者时只保留 replay 值。 |
| `SharingStarted.Lazily` | 第一个订阅者出现后启动；之后即使订阅者都离开，仍运行到共享作用域结束。 |
| `SharingStarted.WhileSubscribed()` | 第一个订阅者出现时启动；最后一个离开后停止。可配置停止延迟与 replay 缓存过期时间。 |

这些策略控制的是 `shareIn` 创建的**上游共享协程**，不是 `MutableSharedFlow` 自身的“自动运行开关”。`WhileSubscribed()` 默认停止上游后仍保留 replay 缓存；若配置了缓存过期时间，晚订阅者的重放结果也会变化。

## 4. 到底会收到几次？

| 情况 | 结果 |
| --- | --- |
| 默认配置，订阅前发出 A | 新收集者收到 0 次 A。 |
| `replay = 2`，先发 A、B、C，再订阅 | 新收集者先收到 B、C 各一次。 |
| 两个收集者都在收集时发 X | 正常情况下两者各收到 X，不是两人合计只收一次。 |
| `emit(X)` 两次 | 不自动按相等值去重；收集者可收到两次 X。 |
| 收集被取消后又重新收集 | 只重放当前 replay 缓存中的值，其余历史不会补发。 |
| 缓冲满且配置丢弃策略 | 某些值可能被丢弃，收集次数随策略变化。 |

`SharedFlow` 广播给多个收集者，不保证某个值恰好由一个界面处理一次。对于页面恢复后必须显示的结果，优先把结果放入 `StateFlow` 等状态容器；对于一次性信号，要明确无订阅者时允许丢失还是需要另行保存。

## 5. 取消、异常与完成

- 取消某一个收集协程，只结束该收集者；其他收集者和 `SharedFlow` 实例不因此关闭。
- `MutableSharedFlow` 没有 `close()`、`onComplete` 或把异常直接发给所有收集者的 API。直接 `emit` 值不会自动携带错误；若需要让订阅者看见失败或完成，应把它们表示为业务值。
- 若来源是 `upstream.shareIn(scope, ...)`，上游正常结束**不会让订阅者完成**；上游抛异常会终止共享协程并由 `scope` 处理，**不会自动向所有收集者抛同一个异常**。可在 `shareIn` 之前用 `catch`、`retry` 或 `onCompletion` 处理，并按业务需要发出失败或完成状态。
- 收集端自己的处理代码抛异常，仍会使**该收集协程**失败；这是收集代码的异常，不是 `SharedFlow` 广播了一个错误事件。

## 6. 与 `StateFlow`、`Channel` 和事件场景的区别

| 类型 | 新收集者/接收者 | 同时有多个接收者 | 能否关闭 |
| --- | --- | --- | --- |
| `StateFlow` | 先得到固定的当前值；按相等性合并重复状态 | 每人观察同一当前状态 | 不以 `close()` 表示完成 |
| `SharedFlow` | 得到配置的 replay 值；默认没有历史 | 广播给每个当前收集者，默认不按相等值去重 | 不能 `close()` |
| `Channel` / `receiveAsFlow()` | 从通道中领取尚未消费的消息 | 通常竞争消费，一条消息只交给一个接收方 | 可以关闭通道 |

`SharedFlow` 连续两次 `emit(X)` 不会因 `X` 相等而自行去重；需要下游忽略相邻重复值可显式使用 `distinctUntilChanged()`。`StateFlow` 是 `SharedFlow` 面向**一个当前状态**的特化，其相等值合并是内建行为。

对 Toast、导航、弹窗等一次性信号，`MutableSharedFlow(replay = 0)` 适合“界面正在收集时收到”；若页面暂时不收集，先前信号会丢失。若结果不能丢，应把需要显示或处理的事实保存在可恢复的界面状态中，并设计消费确认，或使用持久化的业务存储。`replay = 1` 会让重新订阅者再次得到旧事件，不能单靠它保证“恰好处理一次”。

## 7. 使用边界

- 冷 `Flow` 每次收集通常重新启动上游；同一个 `SharedFlow` 可把同一发送流广播给多个收集者。
- `SharedFlow` 不感知 Android 生命周期；界面侧使用 `repeatOnLifecycle` 等管理收集。停止收集时错过的值是否回来，仍取决于 replay 配置。
- 缓冲与丢弃策略决定慢收集者可能看到哪些中间值；不要用“发送次数 = 每位收集者处理次数”作为业务保证。

## 参考资料

- [Kotlin API：SharedFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-shared-flow/)
- [Kotlin API：MutableSharedFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-mutable-shared-flow.html)
- [Android：StateFlow 与 SharedFlow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow)
- [Kotlin API：`shareIn`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/share-in.html)
- [Kotlin API：`tryEmit`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-mutable-shared-flow/try-emit.html)
- [Kotlin API：`BufferOverflow`](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.channels/-buffer-overflow/)
