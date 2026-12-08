# Compose 的 `State<T>` 与 `MutableState<T>`

> **一句话理解：**`State<T>` 提供当前值；`MutableState<T>` 在此基础上允许修改值。Composable 在执行时读取它，Compose 才会跟踪这次读取，并在值变化后更新相关界面。

## 1. 两者是什么关系？

```kotlin
interface State<out T> {
    val value: T
}

interface MutableState<T> : State<T> {
    override var value: T
}
```

上面是便于理解的简化接口。`mutableStateOf(initialValue)` 创建 `MutableState<T>`；同一个对象可以用 `State<T>` 类型对外暴露，限制调用方通过该接口赋值，但其持有者仍能修改底层状态。

```kotlin
class CounterState {
    private val _count = mutableStateOf(0)
    val count: State<Int> = _count

    fun increase() {
        _count.value += 1
    }
}
```

`State<T>` 是**当前值容器**，不是保存每一次变化的消息队列。读取 `value` 会立即得到当前值，不需要等待通知；`MutableState<T>.value = newValue` 更新它。`T` 可以是可空类型，例如 `State<String?>`。

## 2. “注册观察”发生在什么时候？

Compose 通常不需要调用 `observe()` 或 `addObserver()`。当某个 Composable **执行期间读取** `state.value`，Compose 会记录“这个重组范围依赖该状态”。之后这个状态发生有效变化时，相关范围会被安排更新。

```kotlin
@Composable
fun CountLabel(count: State<Int>) {
    Text("计数：${count.value}") // 在组合中读取：Compose 跟踪它
}
```

这和普通 Kotlin 代码读取同一个值不同：

```kotlin
val now = count.value // 在普通函数或点击回调中：立即取当前值
```

普通读取**不会因此为某个 Composable 建立重组依赖**。同一个状态可被多个 Composable 读取，各自的相关范围会被跟踪；具体哪些函数重新执行，仍由 Compose 的重组范围与跳过优化决定。

### 首次读取前与首次读取后

假设一个状态由界面外部持有：

```kotlin
val count = mutableStateOf(0)
count.value = 1
count.value = 2

// 稍后界面首次执行并读取 count.value
```

首次读取会得到 **2**。读取前的 `0 → 1 → 2` 不会被补发为三次通知。首次读取后若改为 `3`，相关界面会被安排更新，并在实际执行时读取当时的当前值。**赋值只安排更新，不会让所有读取者立刻同步执行**：重组可能批量进行、跳过无关范围，也可能取消后重试。界面离开组合后不再保持那次读取关系；若状态对象由 ViewModel 等继续持有，再次进入组合时会读取最新值。

观察依赖也会随实际执行路径变化：

```kotlin
@Composable
fun ConditionalLabel(show: Boolean, count: State<Int>) {
    if (show) Text("${count.value}")
}
```

当 `show` 为 `false` 且这次执行没有读取 `count.value` 时，`count` 的变化不需要更新这个显示范围；下次 `show` 变为 `true` 时会读取最新值。每次组合或重组都会根据**实际执行的分支**更新读取依赖：从 `true` 切到 `false` 后，旧的 `count` 读取依赖也不应被理解成永久注册。这与显式调用 `LiveData.observe(...)` 建立观察关系不同。

## 3. 如何创建、读取和修改？

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun Counter() {
    var count by remember { mutableIntStateOf(0) }

    Column {
        Text("当前值：$count") // 读取当前值，建立组合依赖
        Button(onClick = { count++ }) { // 点击回调中修改
            Text("加一")
        }
    }
}
```

`by` 使用 Kotlin 属性委托语法，Compose 为 `State` / `MutableState` 提供 `getValue`、`setValue` 操作符扩展：`val x by state` 转发到 `state.value`，`var x by mutableState` 的赋值转发到 `mutableState.value`。这里没有一个必须存在、叫作 `StateDelegate` 的额外对象。也可以完全不用 `by`：

```kotlin
val count = remember { mutableStateOf(0) }
Text("当前值：${count.value}")
Button(onClick = { count.value++ }) { Text("加一") }
```

`mutableIntStateOf` 等原生数值状态适合 `Int` 等基本类型；普通类型使用 `mutableStateOf(value)`。在 Composable 内创建状态时通常配合 `remember`，否则每次重新执行都可能创建新对象并丢失旧值。即使外层使用了 `by`，若每次重组都重新创建被委托的 `MutableState`，状态仍会被重置。`remember` 保留到该处离开组合；需要保存可由 Bundle 保存的小型界面状态时可考虑 `rememberSaveable`，跨页面逻辑状态通常放在 ViewModel 中。

## 4. “接收几次”应怎样理解？

这里需要区分三件事：**赋值次数**、**Composable 读取次数**和**实际重组次数**。它们没有固定的 1:1 对应关系。

| 场景 | 会发生什么 |
| --- | --- |
| 创建 `mutableStateOf(0)`，还没有 Composable 读取 | 值为 0；没有界面依赖需要更新。 |
| 首次执行 `Text("${state.value}")` | 读取一次当时的当前值，并建立组合依赖；不是收到一条“初始化事件”。 |
| 写入与当前值相等的值 | 默认的结构相等策略下，不会因这次写入安排重组。 |
| 写入不同值一次 | 已读取它的相关范围会被安排更新；执行时再读取当前值。 |
| 很快写入 `1`、`2`、`3` | 界面可能直接读到 3，不保证依次展示 1、2、3。 |
| 其他状态或参数也变化 | Composable 可能因为别的原因重新执行，再次读取相同的 `state.value`。 |
| 离开组合后再次进入 | 若状态对象仍存在，重新读取当时的最新值；旧中间值不会补发。 |

因此，不能用“Composable 执行了几次”反推“`MutableState` 被修改了几次”。Compose 可以合并变化、跳过无关范围，也可能取消并重启一次尚未完成的重组。**不要在 Composable 函数体中把读取次数当作业务事件次数，也不要直接放必须执行一次的副作用。**

### 快照：读取一致的状态，批量提交修改

Compose 的快照状态读取和写入参与 Snapshot 机制；重组也在快照中计算。普通点击回调修改 `MutableState` 后，变化会在快照提交或全局变更通知时使相关读取范围失效，之后由 Compose 调度重组。读取者看到的是其所在快照的一致状态，不能把每次赋值理解为一次立即同步执行的界面回调。

需要把多个状态作为一组提交时，可以显式使用可变快照：

```kotlin
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot

val first = mutableStateOf(0)
val second = mutableStateOf(0)

Snapshot.withMutableSnapshot {
    first.value = 1
    second.value = 1
}
```

`withMutableSnapshot` 成功提交后，其他快照才会**原子地看到**这一组修改；不会看到仅有 `first` 更新的半成品。它有助于减少独立提交造成的中间状态，但不保证“写两个值就只重组一次”。提交冲突可能失败；其代码块也不能挂起。普通互不相关的赋值不自动获得这种跨多个状态的原子性。

### `SnapshotMutationPolicy`：什么算变化？

| 策略 | 判断规则 | 适用提示 |
| --- | --- | --- |
| `structuralEqualityPolicy()`（默认） | `old == new` 视为等价 | 适合值对象、不可变数据类等常见状态。 |
| `referentialEqualityPolicy()` | `old === new` 才视为等价 | 内容相同但换了新实例也算变化；同一对象内部普通字段变了仍可能不可见。 |
| `neverEqualPolicy()` | 每次写入都视为变化 | 仅在确实需要把相等赋值也标为变化时使用；不保证每次写入都对应一次重组。 |

```kotlin
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy

data class Item(val name: String)

val item = mutableStateOf(
    Item("A"),
    policy = referentialEqualityPolicy()
)
```

策略作用于**整个 `MutableState.value` 的赋值**，不会递归监听一个普通可变对象的内部字段。列表或复杂对象通常优先使用不可变值并赋新对象，或使用专门的可观察快照集合；不应仅为解决内部修改不可见而盲目改用 `neverEqualPolicy`。

### 稳定性也影响重组范围

`MutableState` 自身被 Compose 视为稳定类型，但 `value` 里的业务对象不一定稳定。Compose 根据 Composable 参数的稳定性与新旧值，判断是否能跳过某个函数；现代编译器启用 Strong Skipping 时，不稳定参数也可能在**引用相同**时被跳过。因而“状态变了，所有父子 Composable 都重新执行”不成立；反过来，某个 Composable 也可能因其他参数变化而重新执行，即使这里的 State 值没变。

状态是否被读取决定**谁需要因它失效**，参数稳定性影响**重组过程中哪些调用可以跳过**。不要只靠执行次数判断状态通知是否正确。

### `mutableStateListOf` / `mutableStateMapOf`

它们分别创建 `SnapshotStateList` / `SnapshotStateMap`。对集合本身执行 `add`、`remove`、`put` 或按索引替换，相关读取可以被 Compose 感知，不必把整个集合重新赋值：

```kotlin
val names = mutableStateListOf("甲")
names.add("乙")

val flags = mutableStateMapOf("ready" to false)
flags["ready"] = true
```

快照集合依然遵循 Snapshot 的提交与观察规则；操作是否产生有效变化还取决于该集合的语义。若集合元素本身是普通可变对象，只改元素的内部字段而没有更新可观察状态，仍不能保证界面感知。

## 5. 如果想在协程中“收到值”

`State<T>` 没有类似 `LiveData.observe()` 的公开订阅方法。需要在协程里观察其变化，可使用 `snapshotFlow`：

```kotlin
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collect

@Composable
fun CounterLog(count: State<Int>) {
    LaunchedEffect(count) {
        snapshotFlow { count.value }.collect { current ->
            println("观察到：$current")
        }
    }
}
```

开始收集时，`snapshotFlow` 先读取并发出**当前结果一次**；之后它跟踪代码块在本次执行中**实际读到的所有快照状态**。若读取了多个状态，任一相关状态提交变化都可能让代码块重新计算；但只有新结果与上次发出的结果不相等时才继续发出。分支改变后，跟踪集合也会随重新执行时的读取而改变：

```kotlin
snapshotFlow {
    if (useFirst.value) first.value else second.value
}
```

这里始终读取 `useFirst`，另一个被读取的值取决于当前分支；**未被该次执行读取的状态**不应理解为永久订阅。快速连续写入可能只观察到最终值，代码块也可能对相等输入重复计算，因此应保持无副作用。`snapshotFlow` 观察的是状态结果，不保证逐条记录每一次赋值。

如果只想跳过每次开始收集时的当前结果，可在流上使用 `drop(1)`：`snapshotFlow { count.value }.drop(1).collect { ... }`。这只是跳过该次订阅的**第一项**；它不会把快照状态变成可靠的逐条事件流，也不能替代对订阅启动时机的管理。`LaunchedEffect` 离开组合时取消收集；再次进入并重新收集时又会先计算当时的当前结果。详见 [snapshotFlow 说明](../../../../../flow/src/main/java/doc/snapshotFlow.md)。

如果业务必须处理每个事件，应使用适合事件的通道或流，并按需求设计缓冲与消费方式；`State` 更适合表示“现在是什么”。

### 状态变化与副作用的执行时机

| API | 何时使用 | 清理与次数边界 |
| --- | --- | --- |
| `LaunchedEffect(key)` | 进入组合时启动协程，收集 `snapshotFlow` 等 | key 变化或离开组合时取消并可能重启；不等于每次赋值启动一次。 |
| `SideEffect { ... }` | 成功完成组合或重组后，把状态同步到外部对象 | 初次组合也会执行；其他原因引发的重组也可能执行。 |
| `DisposableEffect(key) { onDispose { ... } }` | 注册外部监听器、资源，并在结束时清理 | key 改变或离开组合时执行 `onDispose`；适合成对注册和注销。 |

这些 API 处理副作用的生命周期；它们不是 `MutableState` 的三种“逐次赋值回调”。

### 与 `StateFlow` / `SharedFlow` 的衔接

`collectAsStateWithLifecycle()` 把 Flow 最新收到的值表示为 Compose `State`，界面再通过读取这个 State 参与快照重组。转换不会替上游制造历史：`StateFlow` 在开始收集时给出当前值；默认 `SharedFlow(replay = 0)` 在无人收集期间发出的值不会因稍后转换为 Compose State 而补发。普通 `SharedFlow` 等没有必备当前值的 Flow，在转换时还需要为 Compose State 提供 `initialValue`。生命周期停止收集期间能否收到旧值，仍由上游缓存或重放规则决定。

## 关键区别总结

| 问题 | `State<T>` / `MutableState<T>` 的行为 |
| --- | --- |
| 是否要显式注册？ | Compose 内通常不用；执行时读取状态，由 Compose 跟踪相关范围。 |
| 订阅前修改会怎样？ | 保留最新值；首次读取不会重放历史变化。 |
| 如何取得值？ | 直接读 `.value` 或使用 `by`；读取立即返回当前值。 |
| 每次赋值都能“接收”吗？ | 不能保证；默认相等值不触发重组，快速变化可合并到一次界面更新。 |
| 如何解除观察？ | 对组合读取而言，相关范围不再读取或离开组合后由 Compose 管理；`snapshotFlow` 则由收集协程的取消管理。 |
| 与 `StateFlow` 的关系？ | 两者都能表示当前状态，但属于不同机制；在 Compose 中可用 `collectAsStateWithLifecycle()` 把 `StateFlow` 转成 Compose State。 |
| 修改后会立刻同步执行所有 Composable 吗？ | 不会；有效变化使相关范围失效，再由 Compose 调度、合并或重试重组。 |
| 快照集合内部修改能观察到吗？ | 对 `SnapshotStateList` / `SnapshotStateMap` 的结构或映射操作可以；普通元素对象内部字段仍需可观察。 |

## 参考资料

- [Android API：`State<T>`](https://developer.android.com/reference/kotlin/androidx/compose/runtime/State)
- [Android API：`MutableState<T>`](https://developer.android.com/reference/kotlin/androidx/compose/runtime/MutableState)
- [Android：State and Jetpack Compose](https://developer.android.com/develop/ui/compose/state)
- [Android：Thinking in Compose](https://developer.android.com/develop/ui/compose/mental-model)
- [Android API：`snapshotFlow` 与 `mutableStateOf`](https://developer.android.com/reference/kotlin/androidx/compose/runtime/package-summary)
- [Android API：Snapshot 与 `withMutableSnapshot`](https://developer.android.com/reference/kotlin/androidx/compose/runtime/snapshots/Snapshot)
- [Android：Compose 类型稳定性](https://developer.android.com/develop/ui/compose/performance/stability)
- [Android：Compose 副作用](https://developer.android.com/develop/ui/compose/side-effects)
