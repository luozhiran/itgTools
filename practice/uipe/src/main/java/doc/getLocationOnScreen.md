# Android View 的坐标、可见区域与显示尺寸

这几个方法分别回答：**View 在屏幕哪里、View 在所属窗口哪里、内容在哪里可见、显示区域有多大**。前两个返回 View 左上角的点，第三个返回矩形，`getRealSize` 返回宽高。坐标和尺寸的单位都是 **px**，不是 dp。

## 1. `getLocationOnScreen(int[] outLocation)`

获取当前 View **左上角在屏幕坐标系中的位置**。`outLocation[0]` 是 x，`outLocation[1]` 是 y，原点通常可理解为设备屏幕左上角。系统栏不会把坐标原点改成内容区左上角；例如状态栏下方的 View，其 y 值仍从屏幕顶端算起。

它适合需要和屏幕上的其他元素对齐的场景，例如定位浮层、计算拖动位置。即使应用处于分屏，坐标仍以整个设备屏幕为参照，而非以当前分屏窗口左上角为参照。

## 2. `getLocationInWindow(int[] outLocation)`

获取当前 View **左上角在其所属 Window 坐标系中的位置**，数组中的 x、y 含义与上一个方法相同。普通 Activity、`Dialog`、`PopupWindow` 等可能属于不同的窗口；这个方法只相对于 **该 View 所在的窗口** 计算。它适合在同一个 Window 内定位其他 View 或绘制内容。

窗口位于屏幕左上角时，两个 `getLocation...` 的结果可能相同；窗口发生偏移时，两者通常不同。**不能固定用“状态栏高度”作为两者的差值**，实际差值取决于窗口的位置、窗口类型和布局方式。在分屏模式中，窗口坐标的原点是当前窗口左上角；全屏模式下，Android 文档描述其原点为设备屏幕左上角。

例如，一个浮动窗口左上角位于屏幕 `(200, 300)`，窗口内某 View 左上角位于窗口 `(20, 40)`，则该 View 的窗口坐标为 `(20, 40)`，屏幕坐标约为 `(220, 340)`。这是说明坐标系的简化例子，实际值应以运行时结果为准。

## 3. `getWindowVisibleDisplayFrame(Rect outRect)`

获取**该 View 所属窗口所在显示区域中可供内容保持可见的矩形范围**，将结果写入 `Rect`。`left`、`top`、`right`、`bottom` 是矩形的四条边；宽高分别是 `right - left`、`bottom - top`。这些边界描述的是显示区域中的位置，不能直接当作 View 在窗口内的局部坐标使用。它返回的是**区域**，不是当前 View 的位置、大小，也不等于当前 View 的可见部分。

这个范围会考虑窗口上方的屏幕装饰及遮挡区域，例如系统栏；软键盘出现时，可见范围也可能变化。因此可以用它观察可见区域变化，但不要把 `top` 永远当成状态栏高度，也不要把 `bottom` 的变化永远当成键盘高度：沉浸式、边到边、分屏、浮动键盘以及窗口软输入模式都可能改变结果。需要准确处理状态栏、导航栏或输入法时，优先读取对应的 `WindowInsets` 类型。View 尚未附着到窗口时，官方文档说明返回的是原始显示尺寸。

## 4. `decor.display?.getRealSize(screenSize)`

这里的 `decor` 通常是 Activity 的 `window.decorView`；`decor.display` 取得该 View 所在的 `Display`。`Display.getRealSize(Point)` 把**当前系统状态下应用可访问的最大显示区域尺寸**写入 `Point`：`screenSize.x` 是宽，`screenSize.y` 是高。它不会扣除状态栏、导航栏等窗口装饰，结果会随屏幕旋转改变；它返回的是**尺寸**，不是屏幕坐标或可见矩形，也不一定是面板的物理像素分辨率。

```kotlin
val decor = window.decorView // 在 Activity 中
val screenSize = android.graphics.Point()
decor.display?.getRealSize(screenSize)
// 调用成功后，screenSize.x / screenSize.y 是显示区域宽 / 高，单位 px
```

`?.` 表示 `decor.display` 为 `null` 时不调用方法，此时 `screenSize` 保持原值；上例中新建的 `Point` 会保持 `(0, 0)`，不能把它当作有效屏幕尺寸。View 尚未附着到 Display 时尤其要注意。

在普通单一区域设备上，它通常接近包含系统栏区域的整屏宽高；**分屏不会让它变成当前 Activity 的窗口宽高**。折叠屏等把显示区域划分为多个分区的设备上，它可能只报告应用能访问的那个分区，而非整个面板的尺寸。

`getRealSize` 从 **API 31** 起已弃用。若目的是给当前 Activity 选择布局，应使用 `windowManager.currentWindowMetrics.bounds`（API 30+）；它反映当前窗口的范围，包括未扣除的系统栏区域，分屏时会随窗口大小变化。需要可用内容区域时，再结合 `WindowInsets` 计算。

## 核心区别

| 方法 | 返回内容 | 参照对象 | 典型用途 |
| --- | --- | --- | --- |
| `getLocationOnScreen` | View 左上角 `(x, y)` | 设备屏幕 | 跨窗口或以屏幕为参照定位 |
| `getLocationInWindow` | View 左上角 `(x, y)` | 当前 View 所属 Window | 在同一窗口内定位 |
| `getWindowVisibleDisplayFrame` | 可见显示区域 `Rect` | 窗口所在的显示区域 | 了解内容可见边界 |
| `getRealSize` | 最大可访问显示区域的宽高 `Point(x, y)` | 当前 `Display` | 了解显示区域尺寸 |

可以记成：**两个 `getLocation...` 问“这个 View 在哪”；`getWindowVisibleDisplayFrame` 问“内容可见的范围在哪”；`getRealSize` 问“显示区域有多大”。**

## 一起读取

```kotlin
// 假设这段代码位于 Activity 中，view 是页面上的目标 View。
val onScreen = IntArray(2)
val inWindow = IntArray(2)
val visibleFrame = android.graphics.Rect()
val screenSize = android.graphics.Point()

// 在 View 已附着并完成布局后读取
view.getLocationOnScreen(onScreen)             // 目标 View 左上角相对屏幕的 x、y
view.getLocationInWindow(inWindow)             // 同一个点相对所属 Window 的 x、y
view.getWindowVisibleDisplayFrame(visibleFrame) // 内容可见范围的左、上、右、下边界
window.decorView.display?.getRealSize(screenSize) // Display 宽高；display 为 null 时不执行

// 读取结果：
// onScreen[0]、onScreen[1] -> 屏幕坐标 x、y
// inWindow[0]、inWindow[1] -> 窗口坐标 x、y
// visibleFrame.width()   -> right - left，不是 right 本身
// visibleFrame.height()  -> bottom - top，不是 bottom 本身
// screenSize.x、screenSize.y -> 显示区域的宽、高；调用前应确认 display 非 null
```

位置依赖当前布局状态；View 移动、滚动、窗口位置变化或键盘弹出后，应重新读取。布局完成前的位置可能还不是最终值，可以在 `doOnLayout` 或 `OnGlobalLayoutListener` 回调中读取。`getLeft()` / `getTop()` 则是相对于**直接父 View** 的布局位置，不能直接当作屏幕坐标。

## 用数字看结果

以下数值只用于理解坐标系，实际设备上的系统栏、窗口和输入法尺寸会变化。示意中的 `->` 表示**调用后写入参数的值**，这些方法本身都不直接返回坐标或尺寸。

### 例 1：窗口从屏幕左上角开始

假设屏幕是 `1080 × 2400 px`，Window 原点为屏幕 `(0, 0)`，一个按钮左上角在屏幕 `(100, 300)`：

```text
getLocationOnScreen(button)       -> [100, 300]  // 从屏幕左上角量到按钮
getLocationInWindow(button)       -> [100, 300]  // 窗口原点恰好与屏幕原点重合
getRealSize(screenSize)           -> (1080, 2400) // 显示区域的宽高，不是按钮的宽高
```

这里两个位置相同，**只是因为假设中的两个原点重合**，不是两个方法总会返回相同值。

### 例 2：浮动窗口移到屏幕中间

假设浮动窗口左上角在屏幕 `(200, 300)`，按钮左上角在该窗口内部 `(20, 40)`：

```text
屏幕左上角 (0, 0)
    └── 窗口左上角 (200, 300)
            └── 按钮左上角 (20, 40) [相对窗口]

getLocationInWindow(button) -> [20, 40]   // 只量窗口内部的偏移
getLocationOnScreen(button) -> [220, 340] // 加上窗口在屏幕上的偏移
```

因此如果要在**同一窗口**里对齐两个 View，可比较它们的窗口坐标；如果要定位屏幕上的元素，应使用屏幕坐标。这里的加法仅针对这个没有缩放等变换的简化例子。

### 例 3：状态栏、导航栏与可见区域

假设显示区域仍为 `1080 × 2400 px`，顶部 `80 px`、底部 `100 px` 被系统区域占用，窗口可放置可见内容的范围为：

```text
getRealSize(screenSize)             -> (1080, 2400)          // 整个可访问显示区域的尺寸
getWindowVisibleDisplayFrame(rect) -> Rect(0, 80, 1080, 2300)
                                       // 左=0，上=80，右=1080，下=2300
rect.width()                        -> 1080                  // 1080 - 0
rect.height()                       -> 2220                  // 2300 - 80
```

`rect.bottom = 2300` 是**下边界的坐标**，不是可见高度。按钮即使位于 `(100, 300)`，这个 `Rect` 也仍描述窗口所在显示区域，而不是按钮自身。软键盘弹出后，`Rect` 的下边界可能上移，但具体行为取决于窗口配置。

### 例 4：分屏时的“显示区域”和“当前窗口”

假设设备的可访问显示区域为 `1080 × 2400 px`，当前 Activity 只占其中 `1080 × 1100 px` 的一块分屏窗口：

```text
getRealSize(screenSize)                 -> (1080, 2400) // 显示区域大小
windowManager.currentWindowMetrics.bounds -> 当前窗口的 Rect // API 30+；尺寸约 1080 × 1100
```

如果根据 Activity 当前可用宽高决定双栏或单栏布局，应看**当前窗口**的 `bounds`，而不是把 `getRealSize` 当成窗口尺寸。折叠屏有显示分区时，`getRealSize` 的结果还可能只覆盖应用可访问的分区。

## 参考

- [Android `View` API：`getLocationOnScreen`、`getLocationInWindow`、`getWindowVisibleDisplayFrame`](https://developer.android.com/reference/android/view/View)
- [Android `Display.getRealSize` API](https://developer.android.com/reference/android/view/Display#getRealSize(android.graphics.Point))
- [Android `WindowManager.getCurrentWindowMetrics` API](https://developer.android.com/reference/android/view/WindowManager#getCurrentWindowMetrics())
- [Android `WindowInsets.Type` API](https://developer.android.com/reference/android/view/WindowInsets.Type)
