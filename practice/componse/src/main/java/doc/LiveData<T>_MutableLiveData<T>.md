# `LiveData<T>` 与 `MutableLiveData<T>`

> **一句话理解：**`LiveData` 保存一个可观察的最新值；`MutableLiveData` 允许修改这个值。`observe(owner)` 只向处于活跃生命周期的观察者派发数据。

## 1. 两者是什么关系？

`MutableLiveData<T>` 继承 `LiveData<T>`，公开 `setValue` / `postValue`。通常由 ViewModel 持有可写对象，只向界面暴露 `LiveData<T>`。`MutableLiveData()` 无参构造时读取 `value` 得到 `null`，但语义上是**尚未设置值**；主动 `setValue(null)` 则产生一个已设置的新版本，活跃观察者可以收到 `null`。可用 `isInitialized()` 区分（该 API 从 Lifecycle 2.6.0 提供）。

```kotlin
class NameViewModel : ViewModel() {
    private val _name = MutableLiveData("小明")
    val name: LiveData<String> = _name

    fun rename(newName: String) { _name.value = newName }
}
```

## 2. 何时注册？注册前后会收到什么？

```kotlin
viewModel.name.observe(viewLifecycleOwner) { name ->
    nameTextView.text = name
}
```

调用 `observe(owner)` 建立观察关系。`owner` 处于 `STARTED` 或 `RESUMED` 时是活跃观察者；进入 `STOPPED` 后暂不回调，进入 `DESTROYED` 后观察关系自动移除。观察者不活跃期间，`LiveData` 仍可更新其最新值，但不会把期间的每个中间值排队补发；ViewModel 中的 LiveData 也不会仅因页面停止就停止更新。重新活跃时，如果有尚未交付给该观察者的新版本，就收到**最新值**。注册时已有值且观察者活跃，也会收到当前值；尚未赋值则不会因为注册而收到一个默认值。

```text
尚未观察：setValue(1) → setValue(2)
开始活跃观察：收到 2，不补发 1
不活跃期间：setValue(3) → setValue(4)
重新活跃：收到最新的 4，而不是 3、4 各一次
```

`observeForever(observer)` 不绑定 LifecycleOwner，始终视为活跃；必须在不再需要时调用 `removeObserver(observer)`。普通 `observe(owner)` 也可主动移除。

## 3. 如何读取和更新？

`liveData.value` 直接读取**当前保存的值**，但若尚未赋值也会得到 `null`，因此仅凭这个返回值不能判断是否曾发出过 `null`。`mutableLiveData.value = x`（即 `setValue(x)`）必须在主线程调用，后台线程调用会抛异常；`postValue(x)` 可以从任意线程调用。

`postValue` 先保存待处理值，并把设置值的任务排到主线程；**在该任务执行前**多次调用会覆盖待处理值，只派发最后一个。如果上一次任务已经执行，后续 `postValue` 会安排下一轮派发。它最终也会通过主线程设置 LiveData 的 `value`，但调用 `postValue` 后立刻读取 `.value`，不保证已经看到新值。主线程上若先 `postValue("a")` 再 `setValue("b")`，可能先派发 `b`，随后待处理任务再派发 `a`。

LiveData 的单次 `postValue` 可跨线程调用，但不要把 `.value` 的读取再写入当作原子更新；并发读改写需要自己协调。后台线程读取 `.value` 也不保证取得刚刚提交的最新值。更新 UI 状态时优先集中到主线程处理。

在 Compose 中，添加 `androidx.compose.runtime:runtime-livedata` 适配依赖后，可使用：

```kotlin
val name by viewModel.name.observeAsState("等待用户名")
Text(name)
```

`observeAsState` 是 Compose 对 LiveData 的适配层，返回 Compose `State`，并非 LiveData 原生接口。传入的初始值只在 LiveData 尚未设置值时使用；若一直没有值，界面便持续显示该初始值。它使用当前 `LifecycleOwner` 观察，在组合离开时移除观察者；底层仍遵循 LiveData 的活跃生命周期规则。

多个来源需要合成一个值时可使用 [MediatorLiveData 说明](../../../../../flow/src/main/java/doc/MediatorLiveData.md)。它用 `addSource` 监听多个 LiveData，源更新时调用各自的回调；**是否转发、如何转换及是否去重都要由业务决定**，并不会自动合并源数据。

## 4. 到底会接收几次？

| 情况 | 观察者的行为 |
| --- | --- |
| 未设置值就注册 | 不会因为注册而收到一次空通知。 |
| 注册前依次设为 1、2 | 活跃后收到最新的 2；旧值 1 不重放。 |
| 活跃时调用两次 `setValue(2)` | `LiveData` 不按 `equals` 自动去重；通常两次写入都会触发派发。 |
| 不活跃期间多次更新 | 恢复活跃时交付最新版本，不逐条补发中间值。 |
| 后台连续 `postValue(1)`、`postValue(2)` | 若主线程尚未执行待处理任务，只派发 2。 |
| 两个观察者同时活跃 | 各自接收符合自身版本和生命周期状态的更新。 |

LiveData 内部为每次 `setValue` 更新版本号，观察者记住自己已接收的版本；活跃时只派发比其已接收版本新的值。它**不按 `equals` 去重**：连续两次 `setValue(2)` 会产生两个版本，活跃观察者通常会收到两次。恢复活跃时，即使最新值与之前相等，只要版本更新过仍会回调；若版本没变，同一个观察者不会仅因恢复活跃就再收到一次。

不要用回调次数计算“所有写入次数”；生命周期、`postValue` 待处理值覆盖、观察者自己的已接收版本都会影响次数。若需要每个事件都被处理，应选择专门的事件流或队列。

## 5. 特点与边界

- 与 Activity / Fragment 生命周期直接集成，适合传统 View 界面和现有 LiveData 项目；`hasActiveObservers()` 可用于查看当前是否有活跃观察者，业务逻辑不宜依赖这次检查结果决定是否发送数据。
- `LiveData` 只保留最新值，没有历史缓冲或广播策略；`postValue` 适合后台提交最新状态，但不保证每个中间值都派发。
- `LiveData.observe(owner)` 自带生命周期活跃判断，可没有初始值，不自动去重，属于 Android 组件；`StateFlow` 必有初始值，本身不绑定 Android 生命周期，收集侧用 `repeatOnLifecycle` / `collectAsStateWithLifecycle` 控制，并按 `equals` 合并相等值。`StateFlow` 属于 Kotlin 协程 Flow，可跨平台使用。

**一次性事件注意：**把 Toast 或导航命令作为 LiveData 最新值保存，如果事件在页面不活跃期间写入，恢复活跃时会收到它；配置变更后若注册了新观察者，也可能再次收到已处理的旧事件。同一个已收到该版本的观察者仅仅停止再恢复，并不会重复收到它。事件可明确记录消费状态，或按丢失与重放要求选择 `SharedFlow` 等机制。

选型上，传统 View 或存量项目可继续使用 LiveData；需要跨平台、自动相等值去重或精细的共享与缓冲策略时，使用 Flow 体系，并根据“状态”或“事件”选择 `StateFlow` 或 `SharedFlow`。

## 参考资料

- [Android API：LiveData](https://developer.android.com/reference/androidx/lifecycle/LiveData)
- [Android：LiveData 概览](https://developer.android.com/topic/libraries/architecture/livedata)
- [Android API：MediatorLiveData](https://developer.android.com/reference/androidx/lifecycle/MediatorLiveData)
- [Compose API：observeAsState](https://developer.android.com/reference/kotlin/androidx/compose/runtime/livedata/package-summary)
