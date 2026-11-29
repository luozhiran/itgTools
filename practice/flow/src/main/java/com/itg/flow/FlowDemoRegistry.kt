package com.itg.flow

import android.app.Activity
import androidx.annotation.StringRes
import com.itg.flow.activities.ColdFlowActivity
import com.itg.flow.activities.HotFlowActivity
import kotlin.jvm.java

data class FlowDemoEntry(
    @field:StringRes val titleRes: Int,
    @field:StringRes val descriptionRes: Int,
    val activityClass: Class<out Activity>,
)

internal object FlowDemoRegistry {
    val entries = listOf(
        FlowDemoEntry(
            titleRes = R.string.cold_flow_title,
            descriptionRes = R.string.cold_flow_description,
            activityClass = ColdFlowActivity::class.java
        ),
        FlowDemoEntry(
            titleRes = R.string.hot_flow_title,
            descriptionRes = R.string.hot_flow_description,
            activityClass = HotFlowActivity::class.java
        ),
    )
}
