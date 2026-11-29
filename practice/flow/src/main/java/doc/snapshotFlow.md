# `snapshotFlow`：把 Compose 快照状态转换为 Flow

> **一句话理解：**`snapshotFlow { ... }` 读取 Compose 的快照状态，并把读取结果作为冷流发出，方便用 Flow 操作符处理状态变化。

## 它怎样工作？

开始 `collect` 时，`snapshotFlow` 执行代码块，记录其中读到的 Compose 快照状态，并发出计算结果。之后，如果这些状态发生变化，它会重新执行代码块；只有新结果与上次发出的结果不相等时，才发出新值。

```text
mutableStateOf / LazyListState
            ↓ 读取
snapshotFlow { 状态表达式 }
            ↓ 发出不同的结果
       Flow 操作符 → collect
```

它观察的是代码块中**实际读取的快照状态**，例如 `mutableStateOf` 的值或 `LazyListState.firstVisibleItemIndex`。普通局部变量的变化不会自动触发它。`snapshotFlow` 是冷流，创建时不会开始观察，收集结束后也会停止观察。

## 可运行的 Compose 示例

点击按钮修改 Compose 状态；`LaunchedEffect` 中收集状态变化并打印结果：

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow

@Composable
fun SnapshotFlowCounter() {
    var count by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        snapshotFlow { count }
            .collect { value -> println("当前计数：$value") }
    }

    Column {
        Text("计数：$count")
        Button(onClick = { count++ }) {
            Text("加一")
        }
    }
}
```

开始收集时会先发出当前计数。按钮改变 `count` 后，代码块重新读取并发出新值。`LaunchedEffect` 离开组合时会取消收集；代码块中只读取状态，副作用放在 `collect` 中。

## 常见场景：观察列表滚动

如果要在列表滚过首项时记录事件，可以把 `LazyListState` 转成 Flow，再用操作符筛选：

```kotlin
val listState = rememberLazyListState()

LaunchedEffect(listState) {
    snapshotFlow { listState.firstVisibleItemIndex }
        .map { index -> index > 0 }
        .distinctUntilChanged()
        .filter { pastFirstItem -> pastFirstItem }
        .collect { println("已滚过首项") }
}

LazyColumn(state = listState) {
    items(100) { index -> Text("第 $index 项") }
}
```

这段代码应放在 `@Composable` 函数中，并导入 `rememberLazyListState`、`LazyColumn`、`items`、`map`、`distinctUntilChanged` 和 `filter`。`distinctUntilChanged()` 用在布尔映射之后，避免滚动到后续条目时重复记录同一状态；滚回首项后再次滚过，仍会记录一次。

## 使用时注意

| 要点 | 原因 |
| --- | --- |
| 代码块只读状态 | 它运行在只读快照中；修改快照状态会导致 `IllegalStateException`。 |
| 不依赖每一次中间变化 | 快速连续修改状态时，代码块可能只观察到最终值。 |
| 结果相等不会再次发出 | 发射行为类似对代码块结果执行 `distinctUntilChanged`；即使重新执行，也不代表一定有新值。 |
| 副作用放在收集端 | 代码块可能重复执行，应保持无副作用且可重复计算。 |

如果只是为了更新组合中的 UI，直接读取 Compose 状态即可；对于“是否已经滚过首项”这类用于控制 UI 的派生值，也可以考虑 `derivedStateOf`。当需要对状态变化使用 Flow 操作符，或在协程中执行日志、分析上报等操作时，使用 `snapshotFlow` 更合适。

## 参考资料

- [Android 官方 API：`snapshotFlow`](https://developer.android.com/reference/kotlin/androidx/compose/runtime/package-summary)
- [Android 官方指南：Compose 中的副作用](https://developer.android.com/develop/ui/compose/side-effects#snapshotFlow)
