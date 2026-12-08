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

`replay` 是新收集者可收到的最近值数量，默认 0。`extraBufferCapacity` 是额外缓冲容量，默认 0；`onBufferOverflow` 可配置缓冲满时的策略。`SharedFlow` 不是“当前状态”容器，默认没有初始值，也没有像 `StateFlow.value` 那样的当前值属性。

## 2. 收集前后会发生什么？

调用 `collect` 后成为收集者。新收集者先收到 `replayCache` 中至多 `replay` 条值，然后收到后续发出值。默认 `MutableSharedFlow()` 的 `replay = 0`、无额外缓冲：**没有收集者时发出的值会丢失**；有收集者时，`emit` 可能挂起等待所有收集者接收。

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

若改成默认的 `replay = 0`，这两次发出的值都不保留；此时调用 `first()` 会等待**未来**的新值，不能期待它立即返回。`replay = 2` 才会给新收集者重放本例中的 `1`、`2`。

`extraBufferCapacity` 主要用于有慢收集者时缓冲后续值；**只有额外缓冲、没有 replay，并不会让未来才加入的收集者收到过去的值**。`SharedFlow` 的正常收集不会自己完成，也不能像通道一样 `close()`；结束和错误要用业务值表示或取消收集。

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

`emit(value)` 是挂起函数，适合协程中发送；`tryEmit(value)` 不挂起，应检查返回值，但**成功不代表有人收到**。例如默认无收集者且无 replay 时，`tryEmit` 可成功返回而值被丢弃。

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

## 5. 与其他类型的区别

- `StateFlow` 必须有一个当前值且合并相等更新；`SharedFlow` 可无当前值，可重放多条，默认不去重。
- 冷 `Flow` 每次收集通常重新启动上游；同一个 `SharedFlow` 可把同一发送流广播给多个收集者。
- `SharedFlow` 不感知 Android 生命周期；界面侧使用 `repeatOnLifecycle` 等管理收集。

## 参考资料

- [Kotlin API：SharedFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-shared-flow/)
- [Kotlin API：MutableSharedFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-mutable-shared-flow.html)
- [Android：StateFlow 与 SharedFlow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow)
