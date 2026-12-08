# `StateFlow<T>` 与 `MutableStateFlow<T>`

> **一句话理解：**`StateFlow` 是始终有当前值的热流；每个新收集者先收到当前值，再观察后续变化。`MutableStateFlow` 允许修改它。

## 1. 类型与用途

`MutableStateFlow(initialValue)` 必须提供初始值，`.value` 可随时读取。ViewModel 常把可写对象设为私有，对界面公开 `asStateFlow()` 得到的只读 `StateFlow`。

```kotlin
class CountViewModel : ViewModel() {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    fun increase() { _count.update { it + 1 } }
}
```

这里的 `update { it + 1 }` 适合并发更新。它会根据当前值计算新值，并原子地提交；并发冲突时，转换 lambda **可能执行多次**。调用方不需要自行加锁，但不能由此推断 `StateFlow` 的内部实现完全无锁。因此 lambda 内只做纯转换，不放日志计数、IO、网络请求等副作用；也要避免依赖可能同时变化的外部可变变量，否则即使提交是原子的，业务计算仍可能不一致。

`val current = count.value` 只读到那一刻的值，适合一次性查看。`_count.value = _count.value + 1` 则是“读取 → 计算 → 写入”三个步骤；其他协程可能在读写之间修改值，导致增量丢失。单次 `.value` 读写是线程安全的，但这段组合操作不是原子更新；需要基于旧值计算时使用 `update`。

## 2. 何时开始收集？开始前后的值怎样交付？

调用 `collect` 时开始收集；`StateFlow` 本身不因没有收集者而失去当前值。新收集者首先得到收集开始时的当前值。开始前的旧值不按历史顺序重放。停止收集后，状态仍可被更新；再次收集会重新先得到**当时的当前值**。

```text
状态：0 → 1 → 2    （尚无人收集）
开始 collect       → 先收到 2
状态变为 3         → 可收到 3
取消 collect；变为 4、5
再次 collect       → 先收到 5
```

`StateFlow` 是热流，正常收集通常不会自行完成。取消收集任务才会停止该收集者；对 `StateFlow` 的引用或上游共享作用域可继续存在。

## 3. 如何读取、收集并交给界面？

```kotlin
val current = viewModel.count.value // 立即取得当前值

viewModelScope.launch {
    count.collect { latest -> println("最新值：$latest") }
}
```

Android Compose 界面通常用 `collectAsStateWithLifecycle()` 将它变为 Compose `State`；传统 View 可在 `repeatOnLifecycle` 中收集：

```kotlin
// Composable 中，需 lifecycle-runtime-compose
val count by viewModel.count.collectAsStateWithLifecycle()
Text("计数：$count")

// Fragment 中
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.count.collect { value -> countTextView.text = "$value" }
    }
}
```

`collectAsStateWithLifecycle()` 来自 `androidx.lifecycle:lifecycle-runtime-compose`；若找不到函数，检查依赖与版本、`androidx.lifecycle.compose.collectAsStateWithLifecycle` 导入。普通 `collect` 不会自动随 Android 页面生命周期停止；`collectAsStateWithLifecycle` 和 `repeatOnLifecycle` 控制的是**收集协程**的启停，不直接关闭 `StateFlow`。ViewModel 中手动持有的状态仍可继续更新；若状态由 `stateIn(SharingStarted.WhileSubscribed(...))` 创建，零订阅者时上游是否停止还取决于该共享策略。

## 4. 接收几次？

| 情况 | 收集者的行为 |
| --- | --- |
| 开始收集 | 先收到当前值一次。 |
| 在开始收集前连续写 1、2 | 只先收到 2，不重放 1。 |
| 连续写入与当前值 `equals` 相等的值 | 相等变化被合并，不产生新的值。 |
| 写入 1、2、3 的速度快于收集处理 | 慢收集者可能跳过 1、2，只看到后续最新值。 |
| 两个收集者 | 各自先收到当前值，之后各自收集更新；不互相抢占。 |
| 取消后再次收集 | 新一轮先收到当前值；之前错过的中间状态不补发。 |

`MutableStateFlow` 使用 `Any.equals`，而非引用是否相同，判断相等并合并更新。例如两个内容相等的新实例通常不会再次下发。若保存的是可变对象，只修改其内部字段，`StateFlow` 无法感知；即使再赋回同一对象，也可能因相等而不下发。UI 状态优先使用不可变数据类，并以 `update { it.copy(...) }` 产生新值。它适合表达“现在是什么”，不能用 `collect` 次数统计所有赋值。如果业务要处理每一个事件，应选择能表达事件并配置缓冲行为的机制。

## 5. 用 `stateIn` 将冷流转换为状态流

不必总是手动创建 `MutableStateFlow`；已有冷流可以共享为 `StateFlow`：

```kotlin
val uiState: StateFlow<UiState> = coldFlow
    .catch { emit(UiState.Error(it)) } // 在 stateIn 之前处理上游异常
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading
    )
```

`SharingStarted` 控制**上游**运行时机：

| 策略 | 上游何时运行 |
| --- | --- |
| `Eagerly` | 创建共享流后立即启动，直到共享作用域取消。 |
| `Lazily` | 首个收集者出现后启动；所有收集者离开后仍继续运行。 |
| `WhileSubscribed` | 有收集者时启动；最后一个离开后按配置的延时停止，默认保留最新值。 |

上游正常完成不会使 `StateFlow` 完成；它保留最后一个值。`WhileSubscribed` 下，后续订阅还可能重新启动上游。上游抛异常时，**异常不会自动传给各个 `StateFlow` 收集者**；共享协程会终止，异常由 `stateIn` 所在的作用域处理。需要给 UI 显示错误时，在 `stateIn` **之前**用 `catch` 转换成错误状态，必要时配合 `retry`。直接对 `MutableStateFlow` 调用 `emit` / `update` 不会把异常当作值广播；收集者自己的处理代码抛错，则由该收集协程处理。

## 6. 与其他类型的区别

- 与 Compose `State`：都保存当前值，但 `StateFlow` 是协程 Flow；在 Compose 中需收集并转换为 Compose State 才能驱动重组。
- 与 `LiveData`：`LiveData.observe(owner)` 只对活跃观察者派发，可处于未设置值状态；`StateFlow` 必有初始值，本身不绑定 Android 生命周期，收集侧用 `repeatOnLifecycle` / `collectAsStateWithLifecycle` 控制。二者放在保留的 ViewModel 中都可跨配置变更保留状态；进程被杀后仍需另行恢复。
- 与 `SharedFlow`：`StateFlow` 是 `SharedFlow` 的状态特化，可将其发送行为理解为 `MutableSharedFlow(replay = 1, onBufferOverflow = DROP_OLDEST)` 加初始值和 `distinctUntilChanged()`；此外还提供可直接读取的 `.value`。`SharedFlow` 可配置重放与缓冲，默认不按相等值去重，也不要求当前值。
- 与普通冷 `flow {}`：`StateFlow` 对所有收集者共享同一个当前状态；冷流通常每次收集重新运行上游。

保存多订阅者共享的当前 UI 状态用 `StateFlow`；需要广播信号和配置重放用 `SharedFlow`；Compose 局部 UI 状态可用 `remember { mutableStateOf(...) }`；传统 View 项目可继续使用 `LiveData`。

## 参考资料

- [Kotlin API：StateFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-state-flow/)
- [Kotlin API：MutableStateFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-mutable-state-flow/)
- [Kotlin API：update](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/update.html)
- [Kotlin API：stateIn](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/state-in.html)
- [Android：StateFlow 与 SharedFlow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow)
