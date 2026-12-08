# `LiveData<T>` 与 `MutableLiveData<T>`

> **一句话理解：**`LiveData` 保存一个可观察的最新值；`MutableLiveData` 允许修改这个值。`observe(owner)` 只向处于活跃生命周期的观察者派发数据。

## 1. 两者是什么关系？

`MutableLiveData<T>` 继承 `LiveData<T>`，公开 `setValue` / `postValue`。通常由 ViewModel 持有可写对象，只向界面暴露 `LiveData<T>`。无参构造可以处于“尚未赋值”状态；显式赋值为 `null` 与“尚未赋值”不是同一回事。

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

调用 `observe(owner)` 建立观察关系。`owner` 至少处于 `STARTED` 时才是活跃观察者；进入 `DESTROYED` 后该关系自动移除。观察者不活跃期间，`LiveData` 仍可更新其最新值，但不会把期间的每个中间值排队补发。重新活跃时，如果有尚未交付给该观察者的新版本，就收到**最新值**。注册时已有值且观察者活跃，也会收到当前值；尚未赋值则不会因为注册而收到一个默认值。

```text
尚未观察：setValue(1) → setValue(2)
开始活跃观察：收到 2，不补发 1
不活跃期间：setValue(3) → setValue(4)
重新活跃：收到最新的 4，而不是 3、4 各一次
```

`observeForever(observer)` 不绑定 LifecycleOwner，始终视为活跃；必须在不再需要时调用 `removeObserver(observer)`。普通 `observe(owner)` 也可主动移除。

## 3. 如何读取和更新？

`liveData.value` 直接读取**当前保存的值**，但若尚未赋值也会得到 `null`，因此仅凭这个返回值不能判断是否曾发出过 `null`。主线程调用 `mutableLiveData.value = x`；后台线程可以调用 `postValue(x)`，由主线程稍后派发。`postValue` 尚未派发时连续调用多次，可能只派发最后一次值。

在 Compose 中，添加 `androidx.compose.runtime:runtime-livedata` 适配依赖后，可使用：

```kotlin
val name by viewModel.name.observeAsState("等待用户名")
Text(name)
```

`observeAsState` 将 `LiveData` 的最新值表示为 Compose `State`；传入的初始值用于 LiveData 尚未设置值的阶段。多个来源需要合成一个值时可使用 [MediatorLiveData 说明](../../../../../flow/src/main/java/doc/MediatorLiveData.md)。

## 4. 到底会接收几次？

| 情况 | 观察者的行为 |
| --- | --- |
| 未设置值就注册 | 不会因为注册而收到一次空通知。 |
| 注册前依次设为 1、2 | 活跃后收到最新的 2；旧值 1 不重放。 |
| 活跃时调用两次 `setValue(2)` | `LiveData` 不按 `equals` 自动去重；通常两次写入都会触发派发。 |
| 不活跃期间多次更新 | 恢复活跃时交付最新版本，不逐条补发中间值。 |
| 后台连续 `postValue(1)`、`postValue(2)` | 若主线程尚未执行派发任务，可能只收到 2。 |
| 两个观察者同时活跃 | 各自接收符合自身版本和生命周期状态的更新。 |

不要用回调次数计算“所有写入次数”；生命周期、`postValue` 合并、观察者自己的已接收版本都会影响次数。若需要每个事件都被处理，应选择专门的事件流或队列。

## 5. 特点与边界

- 优点：与 Activity / Fragment 生命周期直接集成，适合传统 View 界面和现有 LiveData 项目。
- `LiveData` 本身只保留最新值，不是历史记录；多个来源的合并规则需要显式写在 `MediatorLiveData` 等逻辑中。
- `value` 的更新应在主线程；`postValue` 适合后台提交最新状态，但不保证每个中间状态都派发。
- 与 `StateFlow` 相比，`LiveData` 可没有初始值，并且 `observe(owner)` 自带生命周期活跃判断。

## 参考资料

- [Android API：LiveData](https://developer.android.com/reference/androidx/lifecycle/LiveData)
- [Android：LiveData 概览](https://developer.android.com/topic/libraries/architecture/livedata)
- [Android API：MediatorLiveData](https://developer.android.com/reference/androidx/lifecycle/MediatorLiveData)
