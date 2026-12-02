# Android 自提供的协程作用域

> **先记住：** 任务要跟谁一起结束，就使用谁持有的作用域。`viewModelScope` 跟随 `ViewModel`；`lifecycleScope` 跟随某个 `LifecycleOwner`；`rememberCoroutineScope` 跟随调用它的位置在 Compose 组合中的生命周期。

这里的“Android 自提供”指 **AndroidX / Jetpack 提供或管理的协程作用域**，不是 Android 平台给每个 `Activity` 内置了一个 `CoroutineScope`。代码片段着重展示用法，省略常规 `import`。关于 `Job` 取消如何传递，可接着看 [取消协程](取消协程.md)。

## 先用一张表选择

| 作用域或 API | 持有者 | 取消或重新启动的时机 | 常见用途 |
| --- | --- | --- | --- |
| `viewModelScope` | 一个 `ViewModel` | `ViewModel` 被清除时取消；普通配置变化且同一个 `ViewModel` 被保留时继续存在 | 屏幕业务任务、准备 UI 状态 |
| `Activity.lifecycleScope` | 一个 `Activity` | 该 Activity 到 `DESTROYED` 时取消；进入后台的 `STOPPED` **不会直接取消** | Activity 自身的短期任务 |
| `Fragment.lifecycleScope` | 一个 `Fragment` | Fragment 到 `DESTROYED` 时取消；View 先销毁时它可能还在 | 不依赖当前 View 的 Fragment 任务 |
| `viewLifecycleOwner.lifecycleScope` | Fragment 的**当前 View** | 当前 View 到 `DESTROYED`，通常在 `onDestroyView()` 时取消 | 更新 View、收集与 View 绑定的 Flow |
| `其他LifecycleOwner.lifecycleScope` | Service、导航条目、自定义 `LifecycleOwner` 等 | **对应 owner** 的生命周期到 `DESTROYED` 时取消 | 与对应对象同生共死的任务 |
| `rememberCoroutineScope()` | Compose 中调用它的位置 | 离开 Composition 时取消；普通重组不会因重组本身取消 | 点击事件、Snackbar、动画等需要手动 `launch` 的 UI 任务 |
| `LaunchedEffect(keys)` | Compose 中这一次 effect | 离开 Composition 时取消；key 改变时取消旧协程并重启 | 随 UI 入场或参数变化执行挂起逻辑 |
| `produceState(keys)` | Compose 中这一次状态生产 | 离开 Composition 或 key 改变时取消旧生产协程 | 将挂起结果或外部数据转成 Compose `State` |

表中的 `viewModelScope`、各种 `lifecycleScope` 和 `rememberCoroutineScope()` 都会返回真正可用的 `CoroutineScope`；`LaunchedEffect`、`produceState` 是**内部管理协程的 Compose API**，不是要保存起来的作用域属性。`lifecycleScope` 的几种写法也不是不同类型的作用域：它们都基于 `LifecycleOwner.lifecycleScope`，只是 owner 不同。

## 1. `viewModelScope`：让任务跟随 ViewModel

```kotlin
class CounterViewModel : ViewModel() {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val newCount = withContext(Dispatchers.Default) {
                (1..10_000).sum()
            }
            _count.value = newCount
        }
    }
}
```

- `viewModelScope` 默认使用 `SupervisorJob` 和主线程调度器 `Main.immediate`。多个直接子任务可以分别失败，但**异常仍要处理**；需要 CPU 或 IO 工作时用 `withContext` 切换调度器。
- 它在 `ViewModel` 真正被清除时取消，不是每次 Activity 进入后台时取消。界面因配置变化重建而保留同一个 `ViewModel` 时，任务可继续。
- 若只想取消一次 `refresh()`，保存 `viewModelScope.launch` 返回的 `Job` 并取消该 Job；不要把整个 `viewModelScope` 取消掉。想让工作在页面彻底离开后仍可靠执行，应使用与页面无关的持有者或 WorkManager，而不是依赖这个作用域。

## 2. `lifecycleScope`：让任务跟随一个 LifecycleOwner

`LifecycleOwner.lifecycleScope` 与 `Lifecycle.coroutineScope` 是访问**同一生命周期所对应作用域**的两种方式：

```kotlin
val ownerScope = lifecycleOwner.lifecycleScope
val sameLifecycleScope = lifecycleOwner.lifecycle.coroutineScope
```

该作用域绑定 `Dispatchers.Main.immediate`，在对应 `Lifecycle` 到达 `DESTROYED` 时取消。**它不会仅因为 `STOPPED` 就取消所有任务。**想让工作在界面不可见时停止、重新可见时重启，应在其中使用 `repeatOnLifecycle`。

### Activity：`lifecycleScope`

```kotlin
class ExampleActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            delay(500)
            Log.d("ExampleActivity", "Activity 仍存在，任务完成")
        }
    }
}
```

Activity 到 `onDestroy()` 后，这个作用域中的任务会取消；按 Home 键导致 `onStop()` 时，以上任务仍可能继续。若希望仅在前台收集数据，见下文 `repeatOnLifecycle`。

### Fragment：`lifecycleScope` 与 `viewLifecycleOwner.lifecycleScope`

一个 Fragment 有**两个生命周期**：Fragment 自身和它当前创建的 View。Fragment 进入返回栈时，View 可以先销毁，而 Fragment 实例仍存在。因此，**只要协程会访问当前 View，就选 `viewLifecycleOwner.lifecycleScope`**。

```kotlin
class CountFragment : Fragment(R.layout.fragment_count) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val label = view.findViewById<TextView>(R.id.countLabel)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var count = 0
                while (true) {
                    label.text = (count++).toString()
                    delay(1_000)
                }
            }
        }
    }
}
```

例子中，View 不可见并低于 `STARTED` 时，`repeatOnLifecycle` 取消内部计数；再次进入 `STARTED` 会重新执行，计数从 0 开始；View 销毁时，外层 `viewLifecycleOwner.lifecycleScope` 也会取消。示例中的布局和 `R.id.countLabel` 需替换为项目实际资源。若直接用 `Fragment.lifecycleScope` 长时间持有 `label`，就可能在旧 View 销毁后仍引用旧 View。

### 其他 LifecycleOwner：还是同一个 `lifecycleScope`

| 持有者 | 访问方式 | 注意 |
| --- | --- | --- |
| `LifecycleService` | 在 Service 内调用 `lifecycleScope.launch { ... }` | 跟随该 Service 的生命周期，到 `DESTROYED` 时取消 |
| `NavBackStackEntry` | `entry.lifecycleScope.launch { ... }` | 导航条目从返回栈移除时，其生命周期被销毁；仅退到后台或停留在返回栈中不会因此销毁 |
| 自己实现的 `LifecycleOwner` | `owner.lifecycleScope.launch { ... }` | 由你正确推进这个 owner 的生命周期；取消时机取决于它何时到 `DESTROYED` |
| `ProcessLifecycleOwner.get()` | `ProcessLifecycleOwner.get().lifecycleScope` | 进程级生命周期**不会派发 `ON_DESTROY`**，因此不能指望这个作用域在应用进后台时自动取消 |

例如，在 Navigation 中拿到一个已存在的返回栈条目后，可以把任务绑定到这个条目：

```kotlin
val entry = navController.getBackStackEntry(R.id.profile)
entry.lifecycleScope.launch {
    // 这个条目被弹出返回栈时取消
    observeProfile()
}
```

上面的 `observeProfile()` 代表项目中的挂起函数。进程级作用域若要只在前台做事，也要显式配合 `repeatOnLifecycle(Lifecycle.State.STARTED)`；`ProcessLifecycleOwner` 的 `ON_STOP` 有延迟，适合粗粒度的前后台感知。

```kotlin
// LifecycleService 实现了 LifecycleOwner。
class SyncService : LifecycleService() {
    override fun onCreate() {
        super.onCreate()
        lifecycleScope.launch { delay(1_000); Log.d("SyncService", "完成") }
    }
}

// 进程级 owner 不派发 ON_DESTROY；用 repeatOnLifecycle 控制前台任务。
fun observeProcessForeground() {
    val processOwner = ProcessLifecycleOwner.get()
    processOwner.lifecycleScope.launch {
        processOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                Log.d("Process", "应用处于前台")
                delay(1_000)
            }
        }
    }
}
```

## 3. `repeatOnLifecycle`：让收集随可见状态重启

它**不是新的根作用域**，而是在已有生命周期内，按指定状态反复启动和取消一段协程代码。收集 `Flow` 时常与 `viewLifecycleOwner.lifecycleScope` 配合：

```kotlin
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        launch { viewModel.uiState.collect { render(it) } }
        launch { viewModel.events.collect { showEvent(it) } }
    }
}
```

外层协程直到 View 销毁才取消；两个收集任务在低于 `STARTED` 时取消，回到 `STARTED` 时重新创建。要并行收集两个 Flow，就像例子中分别 `launch`。`launchWhenStarted` 等旧 API 已弃用，持续收集通常选 `repeatOnLifecycle`。单条 Flow 也可用 `flowWithLifecycle`。

## 4. Compose：跟随 Composition 的任务

Compose 中要再区分**组合生命周期**和 **Activity/Fragment 的可见生命周期**。Composable 还留在 Composition 中时，Activity 进入后台不会自动使它离开 Composition。因此 `rememberCoroutineScope`、`LaunchedEffect` 的取消条件，不能直接理解为“页面 `STOPPED` 就取消”。

### `rememberCoroutineScope()`：事件回调里手动启动

```kotlin
@Composable
fun SaveButton() {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    Column {
        Button(onClick = {
            scope.launch { snackbar.showSnackbar("已保存") }
        }) {
            Text("保存")
        }
        SnackbarHost(hostState = snackbar)
    }
}
```

`onClick` 不是 `suspend` 函数，需要一个可用的 `CoroutineScope` 才能调用 `launch`。这个作用域在 `SaveButton` 调用位置离开 Composition 时取消；普通重组不会每次都创建需要手动清理的新作用域。

### `LaunchedEffect`：进入组合时运行，key 变化时重启

```kotlin
@Composable
fun DetailScreen(itemId: String) {
    LaunchedEffect(itemId) {
        delay(300)
        Log.d("DetailScreen", "加载 itemId=$itemId")
    }
}
```

`itemId` 不变的普通重组不会重启；`itemId` 改变会取消旧协程并启动新协程，离开 Composition 也会取消。它适合跟当前参数绑定的 UI 副作用；点击事件通常使用 `rememberCoroutineScope()`。

### `produceState`：用协程生产 Compose 状态

```kotlin
@Composable
fun greeting(userId: String): State<String> =
    produceState("加载中", userId) {
        delay(300)
        value = "你好，$userId"
    }
```

生产协程随 `userId` 改变而取消并重启，离开 Composition 时取消。若已经有 `StateFlow`，Android UI 通常直接用 `collectAsStateWithLifecycle()` 收集，它会按 Lifecycle 的可见状态管理收集；它是**收集 API**，不是可传递的 `CoroutineScope`。

## 容易混淆的其他 API

| API | 它提供什么 | 与本页作用域的关系 |
| --- | --- | --- |
| `CoroutineWorker.doWork()` | WorkManager 调用的 `suspend` 工作函数 | WorkManager 管理这次工作的运行与停止；它不是给你一个 `workerScope` 属性。适合需要脱离页面、可由系统调度的持久工作 |
| `liveData { ... }` | 在协程中产出 `LiveData` 的构建器 | 块内有 `LiveDataScope`，不等同于通用的 `CoroutineScope`，也不等同于 `viewModelScope` |
| `collectAsStateWithLifecycle()` | 在 Compose 中按生命周期收集 Flow，并转成 `State` | 管理这次收集，不返回通用 `CoroutineScope` |
| `flowWithLifecycle()` | 让单条 Flow 按生命周期收集 | 改变收集行为，不创建供业务代码持有的根作用域 |

**依赖提示：**本仓库的 `coroutinepe` 模块目前尚未配置 Kotlin、Lifecycle、Compose 依赖。本文示例是学习用代码；放入模块运行前，需先配置对应插件和依赖。`viewModelScope` 需要 Lifecycle ViewModel，`lifecycleScope` / `repeatOnLifecycle` 需要 Lifecycle Runtime，`ProcessLifecycleOwner`、`LifecycleService`、`NavBackStackEntry` 分别需要 Lifecycle Process、Lifecycle Service、Navigation 依赖；Compose 示例需要相应 Compose 依赖，`collectAsStateWithLifecycle` 另需 Lifecycle Runtime Compose。

参考：[Android 生命周期感知协程](https://developer.android.com/topic/libraries/architecture/coroutines)、[Lifecycle 与 Flow 收集](https://developer.android.com/topic/libraries/architecture/views/coroutines-views)、[Lifecycle API](https://developer.android.com/reference/kotlin/androidx/lifecycle/package-summary)、[Compose 副作用](https://developer.android.com/develop/ui/compose/side-effects)、[Compose 状态](https://developer.android.com/develop/ui/compose/state)、[ProcessLifecycleOwner](https://developer.android.com/reference/androidx/lifecycle/ProcessLifecycleOwner)、[NavBackStackEntry](https://developer.android.com/reference/androidx/navigation/NavBackStackEntry)、[CoroutineWorker](https://developer.android.com/reference/kotlin/androidx/work/CoroutineWorker)。
