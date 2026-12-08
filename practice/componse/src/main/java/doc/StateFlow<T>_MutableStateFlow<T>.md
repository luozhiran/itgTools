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

这里的 `update { it + 1 }` 适合并发更新；直接写 `_count.value = _count.value + 1` 是一次读取和一次写入的组合，并发时可能丢失增量。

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

普通 `collect` 不会自动在页面进入后台时暂停；`collectAsStateWithLifecycle` 和 `repeatOnLifecycle` 会按生命周期启动、取消并重新启动收集。

## 4. 接收几次？

| 情况 | 收集者的行为 |
| --- | --- |
| 开始收集 | 先收到当前值一次。 |
| 在开始收集前连续写 1、2 | 只先收到 2，不重放 1。 |
| 连续写入与当前值 `equals` 相等的值 | 相等变化被合并，不产生新的值。 |
| 写入 1、2、3 的速度快于收集处理 | 慢收集者可能跳过 1、2，只看到后续最新值。 |
| 两个收集者 | 各自先收到当前值，之后各自收集更新；不互相抢占。 |
| 取消后再次收集 | 新一轮先收到当前值；之前错过的中间状态不补发。 |

`MutableStateFlow` 使用 `Any.equals` 判断相等并合并更新。它适合表达“现在是什么”，不能用 `collect` 次数统计所有赋值。如果业务要处理每一个事件，应选择能表达事件并配置缓冲行为的机制。

## 5. 与其他类型的区别

- 与 Compose `State`：都保存当前值，但 `StateFlow` 是协程 Flow；在 Compose 中需收集并转换为 Compose State 才能驱动重组。
- 与 `LiveData`：必须有初始值；普通 Flow 收集不内建 Android 生命周期控制。
- 与 `SharedFlow`：`StateFlow` 固定保留一个当前值并合并相等值；`SharedFlow` 的重放与缓冲可配置。
- 与普通冷 `flow {}`：`StateFlow` 对所有收集者共享同一个当前状态；冷流通常每次收集重新运行上游。

## 参考资料

- [Kotlin API：StateFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-state-flow/)
- [Kotlin API：MutableStateFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-mutable-state-flow/)
- [Android：StateFlow 与 SharedFlow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow)
