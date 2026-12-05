package com.itg.uipe

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itg.uipe.ui.theme.ItgToolsTheme
import com.itg.uipe.xml_activity.LocationDemoActivity
import com.itg.uipe.xml_activity.recycles.RecycleViewActivity

private data class UiDemoDestination(
    val title: String,
    val description: String,
    val activityClass: Class<out Activity>,
)

private val uiDemos = listOf(
    UiDemoDestination(
        title = "View 坐标与显示区域",
        description = "观察屏幕、窗口、可见区域和显示尺寸的实际数值",
        activityClass = LocationDemoActivity::class.java,
    ),
    UiDemoDestination(
        title = "RecyclerView",
        description = "查看 RecyclerView 示例",
        activityClass = RecycleViewActivity::class.java,
    ),
)

class UiHomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ItgToolsTheme {
                UiHomeScreen { destination ->
                    startActivity(Intent(this@UiHomeActivity, destination.activityClass))
                }
            }
        }
    }
}

@Composable
private fun UiHomeScreen(onOpenDemo: (UiDemoDestination) -> Unit) {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "UI 示例",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            items(uiDemos, key = { it.activityClass.name }) { demo ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDemo(demo) },
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(demo.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            demo.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun UiHomeScreenPreview() {
    ItgToolsTheme {
        UiHomeScreen(onOpenDemo = {})
    }
}
