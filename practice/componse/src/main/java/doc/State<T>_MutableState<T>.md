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

首次读取会得到 **2**。读取前的 `0 → 1 → 2` 不会被补发为三次通知。首次读取后若改为 `3`，相关界面会被安排更新，并在实际执行时读取当时的当前值。界面离开组合后不再保持那次读取关系；若状态对象由 ViewModel 等继续持有，再次进入组合时会读取最新值。

观察依赖也会随实际执行路径变化：

```kotlin
@Composable
fun ConditionalLabel(show: Boolean, count: State<Int>) {
    if (show) Text("${count.value}")
}
```

当 `show` 为 `false` 且这次执行没有读取 `count.value` 时，`count` 的变化不需要更新这个显示范围；下次 `show` 变为 `true` 时会读取最新值。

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

`by` 只是 Kotlin 属性委托语法：`val x by state` 相当于读取 `state.value`，`var x by mutableState` 的赋值相当于修改 `mutableState.value`。也可以完全不用 `by`：

```kotlin
val count = remember { mutableStateOf(0) }
Text("当前值：${count.value}")
Button(onClick = { count.value++ }) { Text("加一") }
```

`mutableIntStateOf` 等原生数值状态适合 `Int` 等基本类型；普通类型使用 `mutableStateOf(value)`。在 Composable 内创建状态时通常配合 `remember`，否则每次重新执行都可能创建新对象并丢失旧值。`remember` 保留到该处离开组合；需要保存可由 Bundle 保存的小型界面状态时可考虑 `rememberSaveable`，跨页面逻辑状态通常放在 ViewModel 中。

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

`mutableStateOf` 默认使用 `structuralEqualityPolicy()`，即用 `==` 判断新旧值是否等价。自定义 `SnapshotMutationPolicy` 可改变这条规则，但不会把 State 变成“每次赋值必发一次”的事件流。对可变对象，仅修改其内部普通字段而没有更新受 Compose 跟踪的状态，界面可能无法感知；列表可使用 `mutableStateListOf()`，或向 `MutableState<List<T>>` 赋新列表。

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

开始收集时，`snapshotFlow` 先读取并发出**当前值一次**；之后它跟踪代码块中读取的快照状态，结果发生变化且与上次发出的结果不相等时才继续发出。快速连续写入可能只观察到最终值，因此它也不保证逐条记录每一次赋值。`LaunchedEffect` 离开组合时会取消收集；再次进入并重新收集时会先得到当时的当前值。详见 [snapshotFlow 说明](../../../../../flow/src/main/java/doc/snapshotFlow.md)。

如果业务必须处理每个事件，应使用适合事件的通道或流，并按需求设计缓冲与消费方式；`State` 更适合表示“现在是什么”。

## 关键区别总结

| 问题 | `State<T>` / `MutableState<T>` 的行为 |
| --- | --- |
| 是否要显式注册？ | Compose 内通常不用；执行时读取状态，由 Compose 跟踪相关范围。 |
| 订阅前修改会怎样？ | 保留最新值；首次读取不会重放历史变化。 |
| 如何取得值？ | 直接读 `.value` 或使用 `by`；读取立即返回当前值。 |
| 每次赋值都能“接收”吗？ | 不能保证；默认相等值不触发重组，快速变化可合并到一次界面更新。 |
| 如何解除观察？ | 对组合读取而言，相关范围不再读取或离开组合后由 Compose 管理；`snapshotFlow` 则由收集协程的取消管理。 |
| 与 `StateFlow` 的关系？ | 两者都能表示当前状态，但属于不同机制；在 Compose 中可用 `collectAsStateWithLifecycle()` 把 `StateFlow` 转成 Compose State。 |

## 参考资料

- [Android API：`State<T>`](https://developer.android.com/reference/kotlin/androidx/compose/runtime/State)
- [Android API：`MutableState<T>`](https://developer.android.com/reference/kotlin/androidx/compose/runtime/MutableState)
- [Android：State and Jetpack Compose](https://developer.android.com/develop/ui/compose/state)
- [Android：Thinking in Compose](https://developer.android.com/develop/ui/compose/mental-model)
- [Android API：`snapshotFlow` 与 `mutableStateOf`](https://developer.android.com/reference/kotlin/androidx/compose/runtime/package-summary)
