# `BaseObservable`、`ObservableList` 与 `ObservableMap`

> **一句话理解：**它们是 Data Binding 的可观察对象和集合：修改属性或集合时发出变化通知，让 XML 绑定重新读取相关数据。

## 1. 三者分别负责什么？

| 类型 | 保存什么 | 如何通知 |
| --- | --- | --- |
| `BaseObservable` | 对象的多个属性 | 属性 setter 主动调用 `notifyPropertyChanged(BR.xxx)`，或调用 `notifyChange()`。 |
| `ObservableList<T>` | 可变列表 | 列表结构或元素位置变化时触发列表回调。常用实现为 `ObservableArrayList<T>`。 |
| `ObservableMap<K, V>` | 可变映射 | 键对应的值变化时触发映射回调。常用实现为 `ObservableArrayMap<K, V>`。 |

三者属于同一 Data Binding 观察体系，适合 XML 布局；`BaseObservable` 不会自动观察对象里每个普通字段，仍需开发者在适当位置通知。

## 2. 怎样创建、修改和读取？

下面代码应放在启用 Data Binding 的模块；`BR` 由该模块生成。

```kotlin
import androidx.databinding.BaseObservable
import androidx.databinding.Bindable
import androidx.databinding.ObservableArrayList
import androidx.databinding.ObservableArrayMap

class User : BaseObservable() {
    @get:Bindable
    var name: String = "小明"
        set(value) {
            if (field == value) return
            field = value
            notifyPropertyChanged(BR.name)
        }
}

val user = User()
user.name = "小红"               // setter 发出属性变化通知
println(user.name)               // 直接读取当前属性

val items = ObservableArrayList<String>()
items.add("第一项")              // 列表变化通知
println(items[0])

val flags = ObservableArrayMap<String, Boolean>()
flags["ready"] = true            // 映射变化通知
println(flags["ready"])
```

`@get:Bindable` 让 Data Binding 为属性生成 `BR.name` 标识。`notifyPropertyChanged(BR.name)` 通知指定属性；`notifyChange()` 通知整个对象。修改一个**普通对象属性**却不调用通知方法，Data Binding 不会仅凭字段赋值自动知道它变了。

## 3. 注册前后如何接收值？

在 XML 中把对象或集合绑定到布局时，绑定系统先读取它们的**当前内容**，之后监听通知并重新读取。绑定前的多次修改不按历史补发。脱离绑定后，布局不再跟踪变化。

例如对象的 `name` 在无人观察时先从“甲”改为“乙”、再改为“丙”：稍后手动注册回调**不会立即收到两次变化通知**；直接读取 `user.name` 得到“丙”。列表和映射同理：晚注册的回调不接收旧的增删通知，但可以主动读取当前集合内容。

手动观察对象时可使用：

```kotlin
import androidx.databinding.Observable

val callback = object : Observable.OnPropertyChangedCallback() {
    override fun onPropertyChanged(sender: Observable?, propertyId: Int) {
        println("当前姓名：${user.name}")
    }
}
user.addOnPropertyChangedCallback(callback)
// 使用结束后：user.removeOnPropertyChangedCallback(callback)
```

`ObservableList` 对应 `addOnListChangedCallback` / `removeOnListChangedCallback`；`ObservableMap` 对应 `addOnMapChangedCallback` / `removeOnMapChangedCallback`。这几类手动回调均不内建 LifecycleOwner 管理。注册动作不自动发送当前对象快照；需要当前内容时应主动读取属性、列表或映射。

## 4. “接收几次”与通知次数

| 情况 | 结果 |
| --- | --- |
| 注册前修改三次 | 注册后读取到当前内容；旧修改不会逐条补发。 |
| `BaseObservable` setter 改变值并调用一次通知 | 手动对象回调收到一次对应属性通知。 |
| setter 改值却忘了调用通知 | 手动回调和绑定布局不会因为这次赋值自动收到属性通知。 |
| 调用 `notifyChange()` | 发出整个对象变化通知，不代表每个属性各收到一次独立事件。 |
| 对 `ObservableArrayList` 先 `add` 再 `remove` | 集合回调可收到两类变化通知；具体回调方法由操作决定。 |
| 把列表元素对象的普通内部字段改掉 | 列表结构没有变化，不应假定列表回调会收到该元素内部变化。 |
| 注销回调后修改 | 该回调不再接收通知；对象或集合仍保持最新内容。 |

XML 绑定的重算与界面刷新次数不应直接当作通知次数。需要可靠的逐条事件记录时，使用专门的事件流或日志，而不是依赖 Data Binding 的刷新行为。

## 5. 使用边界

- `BaseObservable` 适合需要按属性通知的传统 XML 绑定模型；少量独立字段可考虑 `ObservableField`。
- 列表和映射的**结构变化**可被观察；内部元素若是普通可变对象，改变其内部属性需要该元素自身可观察或显式更新集合位置。
- Compose 不会自动订阅 Data Binding 的对象或集合；Compose 页面优先使用 Compose State 或把已有数据桥接成 Compose State。
- 这些类型不自动感知 Android 生命周期；手动注册的回调要对称移除。

## 参考资料

- [Android：Data Binding 可观察数据对象](https://developer.android.com/topic/libraries/data-binding/observability)
- [Android API：BaseObservable](https://developer.android.com/reference/android/databinding/BaseObservable)
- [Android API：ObservableList](https://developer.android.com/reference/android/databinding/ObservableList)
- [Android API：ObservableMap](https://developer.android.com/reference/android/databinding/ObservableMap)
