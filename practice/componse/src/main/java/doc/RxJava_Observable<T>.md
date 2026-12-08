# RxJava 的 `Observable<T>`

> **一句话理解：**RxJava `Observable` 描述可连续发送值、结束或失败的序列。调用 `subscribe` 建立订阅；是否重放旧值取决于具体上游。

## 1. 它与 Data Binding 的 `Observable` 不同

这里指 `io.reactivex.rxjava3.core.Observable<T>`（RxJava 3），不是 `androidx.databinding.Observable`。RxJava `Observable` 可以通过 `map`、`filter`、`combineLatest` 等操作符组成数据链；订阅成功可得到 `Disposable`，用于停止接收。当前 `componse` 模块没有直接声明 RxJava 依赖，以下示例适用于已引入 RxJava 3 的模块。

## 2. 订阅前后会发生什么？

```kotlin
import io.reactivex.rxjava3.core.Observable

val source = Observable.just(1, 2, 3)
val disposable = source.subscribe { println("收到：$it") }
disposable.dispose()
```

`Observable.just(1, 2, 3)` 是有限序列：这次订阅会依次得到三个值，随后正常结束；再次订阅会重新得到这三个值。它并非“订阅前已经发出并保存三条历史”。

不同上游有不同语义：热的 `PublishSubject` 通常只把订阅**之后**的值送给该订阅者；`BehaviorSubject` 可向新订阅者提供最近一个值（如果已有值）。所以不能只凭 `Observable<T>` 类型回答“订阅前发的值会不会收到”。

```kotlin
val publish = PublishSubject.create<Int>()
publish.onNext(1)
publish.onNext(2)
val publishDisposable = publish.subscribe { println("PublishSubject: $it") } // 此时不打印
publish.onNext(3) // 打印 3
publishDisposable.dispose()

val behavior = BehaviorSubject.createDefault(0)
behavior.onNext(1)
behavior.onNext(2)
val behaviorDisposable = behavior.subscribe { println("BehaviorSubject: $it") } // 先打印 2
behaviorDisposable.dispose()
```

上例的 `PublishSubject`、`BehaviorSubject` 来自 `io.reactivex.rxjava3.subjects`；实际使用中仍要保存并释放 `subscribe` 返回的 `Disposable`。

## 3. 如何接收值、错误和完成？

```kotlin
val disposable = source.subscribe(
    { value -> println("值：$value") },
    { error -> println("错误：$error") },
    { println("正常完成") }
)

// 组件不再需要时停止订阅
disposable.dispose()
```

长期运行的上游可能一直不完成；一次性来源如 `just` 会结束。订阅时应处理错误，并按界面生命周期保存和释放 `Disposable`。`Observable` 不会自动识别 Activity / Fragment 是否停止。线程由上游与 `subscribeOn`、`observeOn` 等配置决定；更新 Android View 时要确保回到主线程。

在 Compose 中，如已添加对应的 `androidx.compose.runtime:runtime-rxjava3` 适配依赖，可用 `subscribeAsState(initial = ...)` 把 RxJava 数据转成 Compose State；具体初始值和错误处理仍要按上游语义设计。

## 4. 会收到几次？

| 来源与场景 | 结果 |
| --- | --- |
| `Observable.just(1, 2, 3)` 订阅一次 | 正常情况下收到三个值，然后完成。 |
| 对同一 `just` 订阅两次 | 两次订阅各自得到三个值。 |
| `PublishSubject` 在订阅前发 A、订阅后发 B | 新订阅者通常只收到 B。 |
| `BehaviorSubject` 已保存 A，随后订阅再发 B | 新订阅者先收到当前 A，之后收到 B。 |
| 上游调用 `onNext(X)` 两次 | `Observable` 不天然按相等值去重；除非加了过滤操作符，否则可收到两次。 |
| `dispose()` 后继续发送 | 已释放的订阅者不再接收后续值。 |

操作符会改变次数：`filter` 可丢弃值，`distinctUntilChanged` 可去掉相邻重复值，`take(1)` 收一项后结束，`debounce` 可跳过短时间内的中间值。错误会终止该次订阅；它不是一个“每次发送都必定抵达”的统一保证。

## 5. 与其他来源的区别

- `Observable` 只是抽象类型，不规定它必须持有当前值；需要当前状态语义应检查具体上游，例如 `BehaviorSubject`。
- 与 Kotlin `Flow` 类似，都可链式转换；但订阅、取消、背压和线程 API 属于不同体系。
- RxJava `Observable` 不提供背压协议；需要背压时考虑 RxJava `Flowable`。
- 与 Compose State、LiveData 不同，它不内建 Compose 重组或 Android 生命周期观察，需要适配或自行管理。

## 参考资料

- [RxJava 3 API：Observable](https://reactivex.io/RxJava/3.x/javadoc/3.1.12/io/reactivex/rxjava3/core/Observable.html)
- [Android：Compose 中使用 RxJava 数据源](https://developer.android.com/develop/ui/compose/state#other-supported-types-of-state)
