package com.itg.flow.activities

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itg.flow.components.FlowDemoCard
import com.itg.flow.f.ui.theme.ItgToolsTheme
import com.itg.flow.mock.coldFlowDemos
import com.itg.flow.viewModes.ColdViewModel

class ColdFlowActivity : ComponentActivity() {

    private val vm: ColdViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ItgToolsTheme {
                ColdFlowScreen(
                    vm = vm,
                    onBack = ::finish,
                )
            }
        }
    }
}

private data class ColdFlowFeatureInfo(
    val number: String,
    val title: String,
    val description: String,
)

@Composable
private fun ColdFlowScreen(
    vm: ColdViewModel,
    onBack: () -> Unit,
) {
    val features = listOf(
        ColdFlowFeatureInfo("01", "惰性启动", "只创建 Flow 不会运行；调用 collect 才开始发送数据。"),
        ColdFlowFeatureInfo("02", "独立执行", "每次 collect 都重新执行上游，多个收集者互不共享这次执行。"),
        ColdFlowFeatureInfo("03", "不保留上次结果", "普通冷流不会回放上次收集的数据；再次收集就重新生产。"),
    )
    val demos = remember(vm) { coldFlowDemos(vm) }
    var featuresExpanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Surface(
                modifier = Modifier.statusBarsPadding(),
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onBack) { Text("返回") }
                    Text(
                        text = "冷流 · Cold Flow",
                        modifier = Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "FLOW / 01",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "现点现做，\n每次收集都重新出发",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "冷流在调用 collect 后才开始执行。每次收集都有自己的一次生产过程。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            item {
                TextButton(
                    onClick = { featuresExpanded = !featuresExpanded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "记住这三个特点",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(if (featuresExpanded) "收起" else "展开")
                    }
                }
            }

            if (featuresExpanded) {
                items(features, key = { "feature-${it.number}" }) { feature ->
                    ColdFlowFeature(
                        number = feature.number,
                        title = feature.title,
                        description = feature.description,
                    )
                }
            }
            items(demos, key = { "demo-${it.label}" }) { demo ->
                FlowDemoCard(
                    label = demo.label,
                    title = demo.title,
                    description = demo.description,
                    buttonText = demo.buttonText,
                    footer = demo.footer,
                    onClick = demo.onClick,
                )
            }
        }
    }
}

@Composable
private fun ColdFlowFeature(
    number: String,
    title: String,
    description: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ColdFlowScreenPreview() {
    val app = LocalContext.current.applicationContext as Application
    ItgToolsTheme {
        ColdFlowScreen(vm = ColdViewModel(app), onBack = {})
    }
}
