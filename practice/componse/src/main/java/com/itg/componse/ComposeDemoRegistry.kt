package com.itg.componse

import android.app.Activity
import androidx.annotation.StringRes
import com.itg.componse.activitys.ComposeLazyListSelectionActivity
import com.itg.componse.activitys.ComposeStateRetentionAndFlowActivity
import com.itg.componse.activitys.ComposeStateObservationActivity
import com.itg.componse.activitys.ComposeLazyListScrollStateActivity
import kotlin.jvm.java

internal data class ComposeDemoEntry(
    @field:StringRes val titleRes: Int,
    @field:StringRes val descriptionRes: Int,
    val activityClass: Class<out Activity>,
)

internal object ComposeDemoRegistry {
    val entries = listOf(
        ComposeDemoEntry(
            titleRes = R.string.compose_list_demo_title,
            descriptionRes = R.string.compose_list_demo_description,
            activityClass = ComposeLazyListSelectionActivity::class.java,
        ),
        ComposeDemoEntry(
            titleRes = R.string.compose_list_remember_title,
            descriptionRes = R.string.compose_list_remember_description,
            activityClass = ComposeStateRetentionAndFlowActivity::class.java,
        ),
        ComposeDemoEntry(
            titleRes = R.string.compose_list_remember_title2,
            descriptionRes = R.string.compose_list_remember_description2,
            activityClass = ComposeStateObservationActivity::class.java,
        ),
        ComposeDemoEntry(
            titleRes = R.string.compose_lazy_list_title,
            descriptionRes = R.string.compose_lazy_list_description,
            activityClass = ComposeLazyListScrollStateActivity::class.java,
        ),
    )
}
