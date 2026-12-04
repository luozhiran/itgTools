package com.itg.uipe.xml_activity

import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.itg.itg_auxiliary.L
import com.itg.uipe.R

/** 对照 doc/getLocationOnScreen.md：读取 View 坐标、可见区域和显示尺寸。 */
class LocationDemoActivity : AppCompatActivity() {
    private lateinit var target: View
    private lateinit var result: TextView
    private lateinit var root: View
    private var lastSnapshot: String? = null

    // 布局、滚动、键盘和分屏变化都可能触发重新布局；只在结果改变时写日志。
    private val layoutListener = android.view.ViewTreeObserver.OnGlobalLayoutListener {
        updateActivitySnapshot()
    }
    private val scrollListener = android.view.ViewTreeObserver.OnScrollChangedListener {
        // 滚动可能只改变 View 的屏幕位置，不一定触发全局布局回调。
        updateActivitySnapshot()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_location_demo)

        root = findViewById(R.id.locationDemoRoot)
        target = findViewById(R.id.locationTarget)
        result = findViewById(R.id.locationResult)

        findViewById<View>(R.id.locationRefresh).setOnClickListener {
            // 手动读取当前值；点击后即使数值没变，也会输出一次日志。
            updateActivitySnapshot(forceLog = true)
        }
        findViewById<View>(R.id.locationShowDialog).setOnClickListener {
            showFloatingWindowExample()
        }

        root.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
        root.viewTreeObserver.addOnScrollChangedListener(scrollListener)
        // onCreate 时还可能没完成布局，post 让首次读取发生在布局之后。
        target.post { updateActivitySnapshot(forceLog = true) }
    }

    override fun onDestroy() {
        root.viewTreeObserver.removeOnGlobalLayoutListener(layoutListener)
        root.viewTreeObserver.removeOnScrollChangedListener(scrollListener)
        super.onDestroy()
    }

    private fun updateActivitySnapshot(forceLog: Boolean = false) {
        if (!target.isAttachedToWindow || target.width == 0 || target.height == 0) return

        val snapshot = readLocation(target)
        val windowSize = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // API 30+：当前 Activity 窗口的边界；分屏时会随窗口大小变化。
            val bounds = windowManager.currentWindowMetrics.bounds
            "当前 Activity 窗口：${bounds.width()} × ${bounds.height()} px"
        } else {
            "当前窗口尺寸：此示例仅在 API 30+ 显示 WindowMetrics"
        }
        val text = "${snapshot.toDisplayText()}\n$windowSize"
        // TextView.setText 会请求布局；内容没变时不再设置，避免布局回调反复触发。
        if (result.text.toString() != text) result.text = text

        if (forceLog || text != lastSnapshot) {
            lastSnapshot = text
            // L 来自 implementation(project(":itg-auxiliary"))，Logcat 的 tag 是 itglog。
            L.d(TAG, "Activity 目标 View\n$text")
        }
    }

    private fun showFloatingWindowExample() {
        val padding = (20 * resources.displayMetrics.density).toInt()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }
        val dialogTarget = TextView(this).apply {
            text = "弹窗内的目标 View"
            textSize = 18f
        }
        val dialogResult = TextView(this).apply {
            setPadding(0, padding, 0, 0)
        }
        content.addView(dialogTarget)
        content.addView(dialogResult)

        val dialog = AlertDialog.Builder(this)
            .setTitle("浮动窗口坐标")
            .setView(content)
            .setPositiveButton("关闭", null)
            .create()
        dialog.setOnShowListener {
            // Dialog 属于另一个 Window。必须等它显示并布局，才读取弹窗 View 的位置。
            dialogTarget.post {
                if (!dialogTarget.isAttachedToWindow) return@post
                val snapshot = readLocation(dialogTarget)
                val text = snapshot.toDisplayText()
                dialogResult.text = text
                L.d(TAG, "Dialog 目标 View\n$text")
            }
        }
        dialog.show()
    }

    @Suppress("DEPRECATION") // 教学示例特意展示 Display.getRealSize；API 31 起已弃用。
    private fun readLocation(view: View): LocationSnapshot {
        val screen = IntArray(2)
        val window = IntArray(2)
        val visible = Rect()

        view.getLocationOnScreen(screen) // View 左上角相对于屏幕左上角
        view.getLocationInWindow(window) // 同一个点相对于所属 Window 左上角
        view.getWindowVisibleDisplayFrame(visible) // 可见显示区域，不是 View 自身的矩形

        val displaySize = Point()
        val display = view.rootView.display
        display?.getRealSize(displaySize) // 最大可访问显示区域的宽高，不扣除系统栏

        return LocationSnapshot(screen, window, visible, display?.let { displaySize })
    }

    private data class LocationSnapshot(
        val screen: IntArray,
        val window: IntArray,
        val visible: Rect,
        val displaySize: Point?,
    ) {
        fun toDisplayText(): String = buildString {
            appendLine("getLocationOnScreen: (${screen[0]}, ${screen[1]}) px")
            appendLine("getLocationInWindow: (${window[0]}, ${window[1]}) px")
            appendLine("两组坐标之差: (${screen[0] - window[0]}, ${screen[1] - window[1]}) px")
            appendLine("getWindowVisibleDisplayFrame: $visible")
            appendLine("可见矩形宽高: ${visible.width()} × ${visible.height()} px")
            append("getRealSize: ")
            if (displaySize == null) {
                append("Display 尚不可用")
            } else {
                append("${displaySize.x} × ${displaySize.y} px")
            }
        }
    }

    companion object {
        private const val TAG = "LocationDemo"
    }
}
