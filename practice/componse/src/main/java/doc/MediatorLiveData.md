# `MediatorLiveData`：组合多个 LiveData 数据源

> **一句话理解：**`MediatorLiveData` 是可修改的 `LiveData`，可以监听多个 `LiveData`，并把它们的变化整理成一个结果供界面观察。

## 作用

普通 `LiveData` 表示一个可观察的数据源。当界面状态取决于多个来源，例如用户名和在线状态，界面分别观察并拼装数据会让逻辑分散。`MediatorLiveData` 可以把这些来源集中到 ViewModel：任一来源变化时，按业务规则计算新的界面状态，界面只观察最终结果。

```text
用户名 LiveData ──┐
                 ├── MediatorLiveData<UserUiState> ──> 界面
在线状态 LiveData ┘
```

它也适合合并数据库与网络数据、过滤不需要的更新，或按条件切换当前监听的数据源。

## 特性

| 特性 | 说明 |
| --- | --- |
| 继承 `MutableLiveData` | 可以在来源回调中通过 `value = ...` 更新结果，也可以使用 `postValue(...)` 从后台线程提交结果。 |
| 多个来源 | 每次 `addSource(source) { value -> ... }` 都把**一个来源**与**它自己的回调**关联起来；来源的类型可以不同。 |
| 感知活跃状态 | 只有 `MediatorLiveData` 有活跃观察者时，才观察其来源并接收来源回调；重新活跃时会接收尚未处理的最新值。 |
| 可动态管理来源 | `removeSource(source)` 停止监听指定来源，例如搜索条件变化后移除旧查询结果。 |
| 保留 LiveData 的生命周期行为 | 界面使用 `observe(lifecycleOwner)` 时，只会在对应生命周期处于活跃状态时收到更新。 |

**注意：**`addSource` 只负责监听。它不会自动决定怎样合并多个值，也不会自动去重；需要在回调中明确写出计算和过滤规则。

### `addSource`：一个来源对应一个回调

`addSource` 有两个要点：第一个参数指定要观察的 `LiveData`，第二个参数是这个来源的 `onChanged` 回调。Kotlin 的尾随 lambda 写法把第二个参数放在括号外，所以 `addSource(name) { ... }` 仍然是**一次调用、传入两个参数**。

```kotlin
addSource(name) { newName ->
    // 只有 name 向 MediatorLiveData 派发值时，才执行这里
    // newName 是 name 本次派发的值
    update()
}

addSource(online) { isOnline ->
    // 只有 online 向 MediatorLiveData 派发值时，才执行这里
    // isOnline 是 online 本次派发的值
    update()
}
```

这里注册了**两个来源和两个独立回调**。`name` 变化不会直接调用 `online` 对应的回调，反之亦然；两个回调只是碰巧都调用同一个 `update()`，所以任一来源派发新值时都会重新读取两个来源的当前 `.value` 并计算结果。也可以在两个回调里写不同逻辑，或直接使用回调参数。调用 `addSource` **不保证立即执行回调**：`MediatorLiveData` 有活跃观察者时才观察来源；来源已有值时，开始观察也可能立即派发该值并触发对应回调。

## 常用功能

- **合并状态：** 读取多个来源的最新值，组装成一个界面状态。
- **转换和过滤：** 在来源回调里转换数据，只在满足条件时更新 `MediatorLiveData.value`。
- **切换来源：** 移除旧来源后添加新来源，让界面继续观察同一个结果对象。

`addSource`、`removeSource` 以及直接设置 `value` 应在主线程调用；后台线程需要更新结果时可用 `postValue`。对于连续快速更新，`postValue` 可能合并尚未派发的值，不适合用来保证每个中间值都被观察到。

## Kotlin 示例：组合用户名与在线状态

```kotlin
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

data class UserUiState(
    val name: String,
    val isOnline: Boolean
)

class UserViewModel : ViewModel() {
    private val name = MutableLiveData("小明")
    private val online = MutableLiveData(false)

    private val _uiState = MediatorLiveData<UserUiState>().apply {
        fun update() {
            val currentName = name.value ?: return
            val currentOnline = online.value ?: return
            value = UserUiState(currentName, currentOnline)
        }

        addSource(name) { update() }   // name 派发时，执行这个回调
        addSource(online) { update() } // online 派发时，执行另一个回调
    }

    val uiState: LiveData<UserUiState> = _uiState

    fun rename(newName: String) {
        name.value = newName
    }

    fun setOnline(isOnline: Boolean) {
        online.value = isOnline
    }
}
```

在 Fragment 中观察这个结果：

```kotlin
viewModel.uiState.observe(viewLifecycleOwner) { state ->
    nameTextView.text = state.name
    statusTextView.text = if (state.isOnline) "在线" else "离线"
}
```

当 `rename("小红")` 或 `setOnline(true)` 被调用时，对应来源发生变化，`_uiState` 重新计算并通知活跃的界面观察者。示例在两个来源都有值后才发布状态；初次激活时，两个已初始化的来源可能各触发一次回调，因此可能收到内容相同的状态。需要去重时，可在赋值前比较新旧状态。如果 `null` 也是有效业务数据，应把空值处理规则明确写进 `update()`。

例如界面已在活跃观察 `_uiState`：执行 `rename("小红")` 时，`name` 来源派发 `"小红"`，只执行 `addSource(name)` 里的 `update()`；执行 `setOnline(true)` 时，`online` 来源派发 `true`，只执行 `addSource(online)` 里的 `update()`。`update()` 对 `_uiState.value` 的赋值，才会进一步通知观察 `_uiState` 的界面。这是**来源回调 → 计算结果 → 结果观察者**两层不同的观察关系。

## 使用时注意

- 如果同一个来源已通过 `addSource` 加入，再用**不同的 Observer** 重复添加会抛出 `IllegalArgumentException`。切换监听逻辑时，先 `removeSource`，再重新添加。
- `removeSource` 只移除指定来源，不会删除 `MediatorLiveData` 当前保存的值；是否清空结果由业务决定。
- 多个来源先后变化时，观察者可能看到多次中间状态。需要一个不可分割的状态更新时，应在上游统一产生完整状态，或设计明确的合并规则。

## 参考资料

- [Android 官方 API：`MediatorLiveData`](https://developer.android.com/reference/androidx/lifecycle/MediatorLiveData)
- [Android 官方文档：合并多个 LiveData 来源](https://developer.android.com/topic/libraries/architecture/livedata#merge_livedata)
