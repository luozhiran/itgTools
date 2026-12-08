# `ObservableField<T>` 与 `ObservableInt` 等可观察字段

> **一句话理解：**Data Binding 的可观察字段保存一个值；字段变化时通知 XML 绑定或手动注册的回调。它们不自带 Android 生命周期管理。

## 1. 类型与用途

`ObservableField<T>` 包装一个对象值；`ObservableInt`、`ObservableBoolean`、`ObservableLong` 等包装基本类型。它们属于 Data Binding 的 `Observable` 体系，适合传统 XML 布局中少量独立字段。

```kotlin
import androidx.databinding.ObservableField
import androidx.databinding.ObservableInt

class UserFields {
    val name = ObservableField("小明")
    val age = ObservableInt(18)
}

val user = UserFields()
user.name.set("小红")
println(user.name.get()) // 小红
```

字段通常声明为 `val`：保持可观察字段对象不变，通过其 `set()` 改变里面的值。`ObservableField<String>()` 可以不提供初始值，此时 `get()` 为 `null`。

## 2. 何时注册？注册前后怎样取得值？

在启用 Data Binding 的 XML 布局里声明 `user` 变量并绑定 `android:text="@{user.name}"`，绑定系统会读取字段并为后续变化建立监听。绑定前的多次 `set` 不会作为历史逐条补发；首次绑定显示**当前字段值**。绑定解除后，布局不再跟随它更新。

若手动监听，使用 `addOnPropertyChangedCallback`：

```kotlin
import androidx.databinding.Observable

val callback = object : Observable.OnPropertyChangedCallback() {
    override fun onPropertyChanged(sender: Observable?, propertyId: Int) {
        println("当前姓名：${user.name.get()}")
    }
}
user.name.addOnPropertyChangedCallback(callback)
user.name.set("小华")
user.name.removeOnPropertyChangedCallback(callback)
```

手动注册回调不会自动向你发送一次当前值；若需要“当前值 + 后续变化”，应在注册时显式调用 `get()`，之后在回调中再读 `get()`。回调不感知 LifecycleOwner，必须在合适的生命周期位置移除。

例如 `val field = ObservableField(0)` 先执行 `field.set(1)`、`field.set(2)`，稍后才 `addOnPropertyChangedCallback(callback)`：**此时回调为 0 次**，但 `field.get()` 是 `2`；后续再执行有效的 `set(3)`，回调才收到变化通知。

## 3. 会接收几次？

| 情况 | 结果 |
| --- | --- |
| 注册前 `set("甲")`、`set("乙")` | 注册后直接 `get()` 为乙；回调不会补发甲、乙两条历史。 |
| 手动注册回调 | 注册动作本身不等同一次值变化通知。 |
| 注册后一次有效 `set` | 回调收到一次属性变化通知，再由 `get()` 读取当前值。 |
| 给字段设置与当前值相等的值 | 具体字段的相等判断可能跳过通知；不要把它当成每次赋值计数器。 |
| 注销回调后继续更新 | 该回调不再收到通知，字段仍保存最新值。 |

回调收到的是“属性变了”的信号，不直接附带完整的新旧值记录。若通知处理较晚，`get()` 读到的可能已是更晚的当前值；业务若必须逐条处理事件，应另用事件机制。

## 4. 与 Compose State、LiveData 的区别

- Compose 不会自动把 `ObservableField` 的变化当成重组依赖；需要手动桥接到 Compose `State`，或在 ViewModel 中转换为 `StateFlow` / `LiveData` 等可适配类型。
- `LiveData.observe(owner)` 感知生命周期；手动注册的 `ObservableField` 回调不感知，需要自行移除。
- `ObservableField` 主要服务 XML Data Binding；模块需要启用 Data Binding。当前 `componse` 模块没有开启它，上面代码适用于开启 Data Binding 的模块。

## 参考资料

- [Android：Data Binding 可观察数据对象](https://developer.android.com/topic/libraries/data-binding/observability)
- [Android API：ObservableField](https://developer.android.com/reference/android/databinding/ObservableField)
