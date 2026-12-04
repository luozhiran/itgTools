# Paging 解释

> **一句话理解：**Jetpack Paging（以下以 Paging 3 为例）让应用按需、分批读取数据，并把陆续到达的数据交给列表展示。它主要解决**数据怎么加载**；[RecyclerView](recyclerview解释.md) 主要解决**条目 View 怎么布局和复用**。

本文沿用前一篇文档的例子：有 1,000 条用户数据，屏幕只显示约 8 行。先理解问题与流程，再看组件、性能和一个最小示例。

## 1. 已经有 RecyclerView，为什么还要 Paging？

RecyclerView 不会给 1,000 条数据创建 1,000 个条目 View；但如果你先调用接口取回全部 1,000 条，再交给 Adapter，**网络、数据库和内存仍然处理了全部 1,000 条数据**。View 的复用解决不了这部分成本。

如果一次只读取 20 条，用户接近已加载内容末尾时再读取下一批，就能缩短首次等待时间，避免一开始就获取暂时看不到的数据。Paging 帮你协调后续请求、把结果交给 UI，并提供加载、失败、重试等状态。

```text
RecyclerView：只创建和复用屏幕附近需要的条目 View
Paging：       先读取一批数据，接近边缘时再读取下一批

数据源（网络 / 数据库） → PagingSource → Pager → PagingData
                                             ↓
                                   PagingDataAdapter → RecyclerView
```

两者可以一起用，也可以分开：RecyclerView 可以展示一次性加载的完整列表；Paging 也可以把分页数据交给 Compose 的 `LazyColumn`。

## 2. 这几个角色各做什么？

| 角色 | 负责的事 | 可以怎样理解 |
| --- | --- | --- |
| `PagingSource<Key, Value>` | 定义**从哪里、用什么 key、怎样读取一批数据** | “给我第几页或哪个位置起的一批” |
| `PagingConfig` | 设置每批建议大小、接近边缘时何时预加载等 | 加载策略 |
| `Pager` | 连接配置与 `PagingSource` 工厂，产出分页数据流 | 分页调度入口 |
| `PagingData<Value>` | 一代分页数据的表示，供 UI 逐步呈现 | 不是事先装满全部数据的普通 `List` |
| `PagingDataAdapter` | 在 RecyclerView 中呈现 `PagingData`，处理条目变化 | 分页版列表 Adapter |
| `LoadState` | 描述首次加载、追加、前向加载的进行中、成功或失败 | 控制进度条、错误提示和重试按钮 |

`PagingSource.load()` 返回 `LoadResult.Page`（数据与前后页 key）或 `LoadResult.Error`。当数据源失效或主动刷新时，Paging 会建立新一代 `PagingSource` / `PagingData`；`getRefreshKey()` 用于决定新一代从哪里附近重新加载。

## 3. 滑动时会发生什么？

假设配置 `pageSize = 20`、`initialLoadSize = 20`、`prefetchDistance = 5`，数据源也支持每次取 20 条：

1. 页面开始收集数据，`PagingSource` 读取第一批（例如第 1～20 条）。
2. `PagingDataAdapter` 把已得到的数据交给 RecyclerView；RecyclerView 仍只维护屏幕附近需要的条目 View。
3. 用户浏览到离**已加载内容边缘**约 5 条的位置时，Paging 开始请求下一批。
4. 下一批返回后，Adapter 展示新增数据；读取失败则通过 `LoadState.Error` 告诉 UI。

这是帮助理解的时间线，不保证网络请求一定赶在用户滑到末尾前完成。`prefetchDistance` 是**数据页的预加载距离**，与 RecyclerView 预取或缓存**条目 View**不是同一个机制。`pageSize` 也是加载大小的配置/提示，实际一次返回多少还取决于数据源；首次加载可由 `initialLoadSize` 另行设置。

## 4. 性能省在哪里？有没有代价？

| 方案 | 条目 View | 数据获取与持有 | 适合 |
| --- | --- | --- | --- |
| `RecyclerView` + 普通 Adapter / `ListAdapter`，先加载全量数据 | 复用屏幕附近的 View | 业务层仍可能一次获取并持有全部数据 | 数据量小、数据本来已在内存中 |
| `RecyclerView` + `PagingDataAdapter` | 同样复用屏幕附近的 View | 按需获取数据页，避免首次加载全量数据 | 大列表、网络/数据库分批读取 |

Paging 主要节省**首次等待、无须提前读取的数据量、相应的网络/数据库与内存开销**；它不会让复杂条目的 `onBindViewHolder()` 自动变快，也不能代替 RecyclerView 的 View 回收机制。分页还要维护 key、加载状态和新旧页变化，本身有管理成本，所以小而简单的列表不必为了“性能”硬上 Paging。

**不要把“分页”理解成内存永远只留一页。**Paging 会保留已加载的页面以支持滚动返回；如果需要控制已加载条目的数量，可研究 `PagingConfig.maxSize`。它是尽力遵守的上限，不能当成严格的内存限额。`cachedIn(viewModelScope)` 缓存的是作用域内的分页数据流，便于配置变化后的重新收集；它**不是磁盘缓存**，不代表应用重启后能离线读取。

## 5. 一个最小例子：网络按页加载用户

下面是教学示例，假设接口使用从 **1 开始的页码**，每次返回至多 20 条。代码省略常规 `import`、依赖注入和实际网络实现；本仓库 `uipe` 模块目前没有添加 Paging 依赖，直接复制编译前需要加入 `androidx.paging:paging-runtime`。

### 第一步：定义数据源

```kotlin
data class User(val id: Long, val name: String)

interface UserApi {
    suspend fun loadUsers(page: Int, size: Int): List<User>
}

class UserPagingSource(private val api: UserApi) : PagingSource<Int, User>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, User> {
        val page = params.key ?: 1
        return try {
            // 这个示例的接口按固定页码 + 固定 20 条分页。
            val users = api.loadUsers(page = page, size = 20)
            LoadResult.Page(
                data = users,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (users.size < 20) null else page + 1,
            )
        } catch (e: CancellationException) {
            throw e // 协程取消不是“加载失败”，不能吞掉。
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, User>): Int? {
        val anchor = state.anchorPosition ?: return null
        val page = state.closestPageToPosition(anchor) ?: return null
        return page.prevKey?.plus(1) ?: page.nextKey?.minus(1)
    }
}
```

`nextKey = null` 表示后面没有更多页。这里用“返回不足 20 条”判断结束；若最后一页恰好有 20 条，会再尝试读取下一页，读到空页后才确认结束。真实接口如果返回 `hasMore` 或下一页 token，应优先使用接口给出的信息。此示例固定按 20 条取数，避免“页码 + 不同 `loadSize`”造成跳过或重复；如果接口使用 offset，则应设计相应的 offset key。

### 第二步：在 ViewModel 中提供分页数据

```kotlin
class UserViewModel(api: UserApi) : ViewModel() {
    val users: Flow<PagingData<User>> = Pager(
        config = PagingConfig(
            pageSize = 20,
            initialLoadSize = 20,
            prefetchDistance = 5,
            enablePlaceholders = false,
        ),
        pagingSourceFactory = { UserPagingSource(api) },
    ).flow.cachedIn(viewModelScope)
}
```

`PagingSource` 使用工厂创建，是因为刷新时需要新的实例。`cachedIn(viewModelScope)` 让同一 ViewModel 生命周期中的分页流可以重新收集，常用于界面重建场景；页面销毁、ViewModel 清除后不应把它当成永久缓存。

### 第三步：交给 RecyclerView 展示

`PagingDataAdapter` 的 ViewHolder 与普通 Adapter 很像，区别是它从分页数据中取当前条目：

```kotlin
class UserPagingAdapter : PagingDataAdapter<User, UserPagingAdapter.Holder>(DIFF) {
    class Holder(val nameView: TextView) : RecyclerView.ViewHolder(nameView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(TextView(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        })

    override fun onBindViewHolder(holder: Holder, position: Int) {
        // getItem() 是可空的；启用占位符时，未加载位置可能得到 null。
        holder.nameView.text = getItem(position)?.name ?: "加载中…"
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<User>() {
            override fun areItemsTheSame(old: User, new: User) = old.id == new.id
            override fun areContentsTheSame(old: User, new: User) = old == new
        }
    }
}
```

在 Activity 可用自身，在 Fragment 更新 View 时应使用 `viewLifecycleOwner` 作为下面的 `owner`：

```kotlin
fun bindUsers(owner: LifecycleOwner, list: RecyclerView, vm: UserViewModel) {
    val adapter = UserPagingAdapter()
    list.layoutManager = LinearLayoutManager(list.context)
    list.adapter = adapter

    owner.lifecycleScope.launch {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            vm.users.collectLatest { pagingData ->
                adapter.submitData(pagingData)
            }
        }
    }
}
```

`submitData()` 接收 `PagingData`，不是普通 `List<User>`；`collectLatest` 在新一代分页数据到来时停止旧一代的提交。上面只展示基本数据，真正页面还要提供加载中、错误和重试 UI。

## 6. 首次加载、加载更多、失败怎么区分？

`PagingDataAdapter.loadStateFlow` 给出当前加载状态：

| 类型 | 含义 | 常见 UI |
| --- | --- | --- |
| `refresh` | 首次加载或整份数据重新加载 | 页面级进度条、错误页 |
| `append` | 向列表末尾加载下一批 | 底部进度条、底部重试 |
| `prepend` | 向列表开头加载前一批 | 顶部进度条；单向“加载更多”常不需要 |

每类状态可为 `LoadState.Loading`、`LoadState.NotLoading` 或 `LoadState.Error`。`NotLoading` 的 `endOfPaginationReached` 可表示已到达数据末尾。UI 可以监听：

```kotlin
owner.lifecycleScope.launch {
    owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        adapter.loadStateFlow.collectLatest { states ->
            progressBar.isVisible = states.refresh is LoadState.Loading
            retryButton.isVisible = states.refresh is LoadState.Error
            footerProgress.isVisible = states.append is LoadState.Loading
        }
    }
}

retryButton.setOnClickListener { adapter.retry() }   // 重试失败的加载
refreshButton.setOnClickListener { adapter.refresh() } // 开始新一代刷新
```

这里的 `progressBar`、`retryButton`、`footerProgress` 和 `refreshButton` 代表页面中的 View。需要把加载/错误条目直接放进列表底部时，可以使用 `LoadStateAdapter` 和 `withLoadStateFooter()`。

## 7. 与 `ListAdapter`、Room、Compose 的关系

- **`ListAdapter`：** 输入是你已经拿到的一份完整 `List<T>`，帮你比较新旧列表；它不会自动向网络或数据库索取下一页。
- **`PagingDataAdapter`：** 输入是 `PagingData<T>`，负责把逐步加载的条目呈现到 RecyclerView；也会处理分页数据变化，但数据获取由 `PagingSource` / `Pager` 驱动。
- **Room：** DAO 可返回 `PagingSource`，省去手写数据库分页逻辑；数据更新时可以让旧的数据源失效并重新加载。
- **网络 + Room：** 想让数据库作为 UI 数据源、网络负责补齐缓存，可进一步使用 `RemoteMediator`；它协调网络写库，不直接取代数据库 `PagingSource`。
- **Compose：** 仍使用 `Pager` / `PagingSource`，UI 侧使用 Paging Compose 的 `collectAsLazyPagingItems()` 和 `LazyColumn`，不需要 `PagingDataAdapter`。

## 8. 什么时候值得用？怎么练习？

**适合：**数据量大、后端本来支持分页、数据库查询结果多、首次加载全量数据成本高，或需要统一处理“加载更多 / 失败 / 重试”的列表。**暂时不必用：**几十条已在内存中的固定数据，或几乎不更新的小列表；普通 RecyclerView + `ListAdapter` 已足够。

建议按顺序实践：先用 [RecyclerView 文档](recyclerview解释.md)理解 ViewHolder → 用一个返回固定页的假 `UserApi` 观察 `PagingSource.load()` 的 key → 记录首次加载和追加加载的时机 → 显示 `refresh` / `append` 的 `LoadState` → 最后再尝试 Room 或 `RemoteMediator`。

参考：[Android Paging 3 总览](https://developer.android.com/topic/libraries/architecture/paging/v3-overview)、[加载和展示分页数据](https://developer.android.com/topic/libraries/architecture/paging/v3-paged-data)、[PagingConfig API](https://developer.android.com/reference/kotlin/androidx/paging/PagingConfig)、[加载状态](https://developer.android.com/topic/libraries/architecture/views/paging/load-state-views)、[网络与数据库协作](https://developer.android.com/topic/libraries/architecture/views/paging/v3-network-db-views)。
