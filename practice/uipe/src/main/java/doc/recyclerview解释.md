# RecyclerView 解释

> **一句话理解：**`RecyclerView` 是 Android View 体系中展示可滚动数据列表的组件。它只维护屏幕附近需要的条目 View，并把离开屏幕的 View 回收后用于新条目。数据可以有很多条，但不必为每条数据都创建一套 View。

本文先讲作用与性能，再讲组成部分和运行流程，最后给出一个能照着写的最小例子。项目里现成的代码可对照 [MainActivity](../../../../../../app/src/main/java/com/itg/itgtools/MainActivity.kt) 和 [HomeExploreAdapter](../../../../../../app/src/main/java/com/itg/itgtools/HomeExploreAdapter.kt)。

## 1. 它解决什么问题？

假设有 1,000 个联系人。若把 1,000 个条目 View 全部放进普通 `LinearLayout`，创建、测量和持有这些 View 都要花时间与内存。屏幕一次只能显示少量条目，屏幕外的大部分 View 暂时没有显示价值。

`RecyclerView` 把**数据条数**与**同时存在的条目 View 数量**分开：屏幕附近需要哪些条目，就创建或复用对应的 View。它适合消息列表、商品列表、搜索结果、设置项等内容较多或经常更新的界面。

```text
数据：      [0] [1] [2] [3] [4] ... [999]
屏幕附近：          [2] [3] [4] [5]
条目 View：         A   B   C   D   ← 滚动时可以重新绑定给其他数据
```

这里的数量只是示意；实际会根据布局、缓存、预取等情况保留一些屏幕外的 View。**回收的是条目 View，不是把原始数据删除。**

## 2. 四个最核心的角色

| 角色 | 做什么 | 你通常要写什么 |
| --- | --- | --- |
| `RecyclerView` | 容纳条目，负责滚动并协调复用 | 在 XML 或代码中放一个 RecyclerView |
| `LayoutManager` | 决定条目怎样排布、哪些条目需要布局 | 选择 `LinearLayoutManager`、`GridLayoutManager` 等 |
| `Adapter` | 把数据交给条目 View；告知列表数据变化 | 实现创建、绑定和条目数量，或使用 `ListAdapter` |
| `ViewHolder` | 持有**一条**条目 View 及其子 View 的引用 | 定义条目 View 与绑定时要用的控件引用 |

常见扩展还有 `ItemDecoration`（分割线、间距等）和 `ItemAnimator`（插入、删除、移动等变化的动画）。它们有用，但入门时先掌握上面四个角色。

`LayoutManager` 常见选择：

- `LinearLayoutManager`：纵向或横向的单列列表。
- `GridLayoutManager`：规则网格，可指定列数。
- `StaggeredGridLayoutManager`：交错网格，适合条目高度不一致的布局。

## 3. 创建、绑定、回收是怎样发生的？

```text
需要展示某个位置
  ↓
有可复用的同类型 ViewHolder？ ── 有 ──→ 直接复用
  │ 没有                              ↓
  └────────→ onCreateViewHolder()   onBindViewHolder()
                创建条目 View          把当前位置的数据完整写进 View
                                         ↓
                                      显示条目
                                         ↓ 滚出屏幕且不再需要
                                      缓存 / 回收，等待下次复用
```

三个常见方法各司其职：

1. `onCreateViewHolder()`：**需要新条目 View 时**调用，创建 ViewHolder；不是每出现一条数据就调用一次。
2. `onBindViewHolder(holder, position)`：让某个 ViewHolder 显示 `position` 对应的数据；同一个 holder 可能被多次绑定到不同数据。
3. `getItemCount()`：告诉 RecyclerView 当前有多少条数据。使用 `ListAdapter` 时，这部分由它管理。

**最容易忽略的点：绑定必须完整。** 例如 A 条目的“已选中”图标显示后，这个 ViewHolder 被复用到未选中的 B 条目；如果绑定 B 时只设置标题、不把图标隐藏，B 就会错误地显示“已选中”。不要把某条数据的长期状态只藏在 ViewHolder 中，应以数据模型中的状态为准，每次绑定都设置相关 View 属性。

## 4. 为什么性能通常比“全部添加 View”好？

RecyclerView 的性能主要来自两件事：

- **按需布局**：主要处理当前可见区域及附近需要预取、缓存的条目，避免一次创建所有条目 View。
- **复用 ViewHolder**：滚出屏幕的 View 可被重新绑定，减少重复创建 View、解析布局以及查找子 View 的开销。

但“会回收”**不等于一定流畅**。如果每次 `onBindViewHolder()` 都做图片解码、数据库查询、复杂计算，或者每次数据变化都要求整表刷新，滚动仍可能卡顿。回收 View 省下的是创建成本，绑定和布局仍要执行。

| 做法 | 为什么 |
| --- | --- |
| 绑定里只做轻量 UI 更新，耗时工作提前完成或交给合适的异步层 | 绑定可能在滚动中频繁执行，主线程耗时会影响帧率 |
| 更新频繁或条目较复杂时，用精确通知或 `ListAdapter` + `DiffUtil` | 减少无关可见条目的重新绑定和布局；小列表、低频、轻量绑定时，`notifyDataSetChanged()` 也可能足够快 |
| 使用 `ListAdapter.submitList(newList)` 时提交新的列表实例，不直接改正在展示的列表 | 差异计算需要可比较的旧列表和新列表 |
| 只有在 **RecyclerView 自身尺寸不受 Adapter 内容变化影响** 时才用 `setHasFixedSize(true)` | 它让 RecyclerView 跳过部分尺寸无关的布局工作；这不表示每个条目高度必须相同 |
| 需要图片时按显示尺寸加载，并处理 View 复用时的旧请求 | 避免大图占用与错误图片闪现 |

条目非常多且数据需要逐页加载时，可以进一步学习 [Paging](paging解释.md)；它解决的是**数据分批获取与展示**，和 RecyclerView 的 **View 回收复用**是两层问题。

## 5. 一个最小例子：显示用户列表

先在布局里放 RecyclerView：

```xml
<androidx.recyclerview.widget.RecyclerView
    android:id="@+id/userList"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

下面用 `ListAdapter` 减少手写列表更新逻辑。代码省略 `import`，放入 Android 项目时需要 `androidx.recyclerview:recyclerview` 依赖。

```kotlin
data class User(val id: Long, val name: String)

class UserAdapter(
    private val onUserClick: (User) -> Unit,
) : ListAdapter<User, UserAdapter.UserHolder>(DIFF) {

    class UserHolder(val nameView: TextView) : RecyclerView.ViewHolder(nameView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserHolder {
        val text = TextView(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
        return UserHolder(text)
    }

    override fun onBindViewHolder(holder: UserHolder, position: Int) {
        // 同一个 holder 会被复用，所以每次绑定都写入当前数据。
        holder.nameView.text = getItem(position).name
        holder.itemView.setOnClickListener {
            // 点击发生时位置可能已经变化，不能直接使用绑定时捕获的 position。
            val currentPosition = holder.bindingAdapterPosition
            if (currentPosition != RecyclerView.NO_POSITION) {
                onUserClick(getItem(currentPosition))
            }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<User>() {
            override fun areItemsTheSame(old: User, new: User): Boolean =
                old.id == new.id // 是不是同一个用户

            override fun areContentsTheSame(old: User, new: User): Boolean =
                old == new // 同一个用户的显示内容有没有变化
        }
    }
}
```

在 Activity 中连接布局、排列方式和数据：

```kotlin
val adapter = UserAdapter { user -> println("点击了 ${user.name}") }
findViewById<RecyclerView>(R.id.userList).apply {
    layoutManager = LinearLayoutManager(this@UserActivity)
    this.adapter = adapter
}
adapter.submitList(listOf(User(1, "小明"), User(2, "小红")))
```

上面的 `UserActivity` 代表你放置这段代码的 Activity。实际项目通常用 XML 条目布局和 ViewBinding 创建 ViewHolder；这里直接用 `TextView`，便于先看清 RecyclerView 的四个角色。

## 6. 数据更新时，`DiffUtil` 在比较什么？

例如旧列表是 `[小明(id=1), 小红(id=2)]`，新列表是 `[小明(id=1, 名称已修改), 小刚(id=3)]`：

- `areItemsTheSame()` 看**身份**：`id=1` 仍是同一人；`id=2` 与 `id=3` 不是同一人。
- `areContentsTheSame()` 看**显示内容**：同一个 `id=1` 的名称若变了，需要重新绑定。
- `ListAdapter` 根据差异发送精确的列表更新通知。已有列表时，差异计算可在后台线程执行，更新通知在主线程发出。

不要把“位置相同”当作“条目相同”：列表前面插入一条后，原来的条目位置都会改变，但它们还是原来的数据。稳定的业务 ID 比位置更适合作为身份。
这里用 `id` 比较身份，不代表必须调用 `Adapter.setHasStableIds(true)`；后者是另一套可选的条目 ID 机制，入门时先掌握 `DiffUtil` 即可。

## 7. `notifyDataSetChanged()` 与其他更新方式，究竟省在哪里？

**先回答“屏幕只显示 8 行，全量刷新不也很快吗？”：是的，完全可能。**`notifyDataSetChanged()` 不会给 1,000 条数据都创建 View；但它只告诉 RecyclerView“数据可能全部变了”，没有指出哪条变了。**当列表已显示、当前有可见条目时，LayoutManager 会让这些可见条目全部重新绑定和布局**，即使实际变化只发生在屏幕外。这里的“可能”应该形容刷新是否足够快，不能用来形容可见条目是否需要重新绑定。

`notifyDataSetChanged()` 发出的是**更新通知**，并不是在调用这一行代码的瞬间就逐个执行 `onBindViewHolder()`。RecyclerView 会在后续布局时处理；如果此时尚未附着到窗口、没有可见条目，自然也没有“当前可见的 8 条”可立即重绑。这是执行**时机**的区别，不表示它会识别出没变化的可见条目并跳过。

下面假设列表有 1,000 条数据，屏幕当前显示 8 条，只改了其中 1 条。表格比较的是更新通知使 RecyclerView 要处理的主要范围：

| 更新方式 | 你告诉 RecyclerView 什么 | 如果改的是可见第 3 条 | 如果改的是屏幕外第 900 条 | 主要代价 |
| --- | --- | --- | --- | --- |
| `notifyDataSetChanged()` | 整份数据可能变化 | 这 8 条可见条目都要重新绑定和布局 | 这 8 条可见条目仍要重新绑定和布局 | 调用简单，无须计算差异；主线程做更多可见条目的工作 |
| `notifyItemChanged(index)` | `index` 位置的内容变了 | 主要更新这 1 条，不必把其他无关条目都重新绑定 | 该条目前不在屏幕上，通常无需立即绑定它；滚动到那里时显示新数据 | 需要你准确维护数据和位置 |
| `notifyItemChanged(index, payload)` | `index` 位置的某部分内容变了 | 若实现了带 `payloads` 的绑定，可只改相关子 View | 屏幕外的 payload 可能不会保留，之后要能完整绑定 | 需要额外实现局部绑定，且必须有完整绑定作为兜底 |
| `ListAdapter.submitList(newList)` | 提交一份新的列表 | 先比较新旧列表，再对真正变化的条目发精确通知 | 比较列表有成本，但可避免无关可见条目的整表刷新 | 差异计算、创建新列表；已有列表时差异计算可在后台进行 |

如果是**插入、删除、移动**，手动 Adapter 还有 `notifyItemInserted()`、`notifyItemRemoved()`、`notifyItemMoved()` 等精确通知。它们能告诉 RecyclerView 哪些条目的结构发生变化，便于更新布局和执行对应动画；结构变化仍可能使附近条目重新布局，不能理解成“只有一条 View 做事”。调用前要先正确修改数据，并传入对应的新旧位置。`ListAdapter` 可以替你计算并发送这些通知。

### 对照代码：只改一条用户名

手写 `RecyclerView.Adapter` 时，两种通知**二选一**：

```kotlin
users[index] = users[index].copy(name = "新名字")
adapter.notifyDataSetChanged() // 简单：所有可见条目重新绑定与布局

// 如果能确定只有这一条的内容变化，就改用：
// adapter.notifyItemChanged(index)
```

使用前面的 `ListAdapter` 时，不直接修改 `currentList`，而是提交新列表：

```kotlin
adapter.submitList(
    adapter.currentList.map { user ->
        if (user.id == targetId) user.copy(name = "新名字") else user
    }
)
```

`DiffUtil` 会比较新旧列表，找出内容改变的用户，再发出相应通知。它节省的主要是**无关可见条目的绑定和布局**，不是“避免创建其余 999 个 View”——RecyclerView 本来就不会一次创建 1,000 个条目 View。它自身也有遍历、比较列表的成本，所以**小列表、更新少、`onBindViewHolder()` 很轻**时，直接 `notifyDataSetChanged()` 完全可以先用；更新频繁、绑定昂贵、需要准确的插入删除动画时，再选精确通知或 `ListAdapter`。

还要区分**滚动复用**与**数据更新**：滑动时 ViewHolder 回收复用，解决的是大量条目 View 的创建成本；`notifyItem...()` / `DiffUtil` 解决的是数据变化时不必要的重新绑定和布局成本。这是两条不同的优化路径。

## 8. 在本项目里从哪里开始看？

1. [MainActivity](../../../../../../app/src/main/java/com/itg/itgtools/MainActivity.kt) 给首页 RecyclerView 设置 `LinearLayoutManager` 和 Adapter。
2. [HomeExploreAdapter](../../../../../../app/src/main/java/com/itg/itgtools/HomeExploreAdapter.kt) 展示 `ListAdapter`、ViewHolder、`onCreateViewHolder()`、`onBindViewHolder()` 与 `DiffUtil.ItemCallback` 的实际用法。
3. [RecycleViewActivity](../com/itg/uipe/xml_activity/recycles/RecycleViewActivity.kt) 目前只是 `uipe` 中的空页面骨架，还没有列表实现；学习时先对照首页的现成实现。

**建议练习顺序：** 先显示 20 条文本 → 滚动时在 `onCreateViewHolder` / `onBindViewHolder` 打日志，观察复用 → 增删一条数据并用 `submitList` 更新 → 加一个“选中”状态，检查回收后是否串位。

参考：[Android RecyclerView 入门](https://developer.android.com/develop/ui/views/layout/recyclerview)、[RecyclerView API 与回收机制](https://developer.android.com/reference/androidx/recyclerview/widget/RecyclerView)、[Adapter 更新通知](https://developer.android.com/reference/androidx/recyclerview/widget/RecyclerView.Adapter)、[ListAdapter 与差异计算](https://developer.android.com/reference/androidx/recyclerview/widget/ListAdapter)。
