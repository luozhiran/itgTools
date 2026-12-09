package com.itg.itgtools

import android.app.Application
import android.content.pm.ApplicationInfo
import android.util.Log
import com.itg.im.IM
import com.itg.im.ImConfig
import com.itg.itgtools.pages.matrixtrace.MatrixTraceDemoEvents
import com.itg.matrixtracecanary.MatrixTraceCanary
import com.itg.matrixtracecanary.MatrixTraceConfig
import com.tencent.imsdk.v2.V2TIMLogListener
import com.tencent.imsdk.v2.V2TIMSDKConfig

class DemoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val isDebuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        MatrixTraceCanary.install(
            this,
            MatrixTraceConfig.Builder()
                .debug(isDebuggable)
                .slowMethodThresholdMs(700)
                .build(),
        ) { event ->
            Log.d("MatrixTraceDemo", "${event.kind}: ${event.contentJson}")
            MatrixTraceDemoEvents.add(event)
        }
        val config = ImConfig.Builder()
            .app(this)
            .sdkAppID(1600177776)
            .secretKey("d0d6afab7882ceb0251589e47b9809d0f7242e4f69f36b4f3a9f1129b8394087")
            .imLogLevel(V2TIMSDKConfig.V2TIM_LOG_DEBUG)
            .v2TIMLogListener(object :V2TIMLogListener(){

            }).build()
        IM.configure(config)
        IM.imInit.init()
    }
}
