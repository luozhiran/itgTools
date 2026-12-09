package com.itg.im

import android.app.Application
import com.tencent.imsdk.v2.V2TIMLogListener
import com.tencent.imsdk.v2.V2TIMSDKConfig

class ImConfig private constructor(
    internal val application: Application?,
    internal val SDKAppID: Int,
    internal val SecretKey: String,
    internal val imLogLevel: Int = V2TIMSDKConfig.V2TIM_LOG_NONE,
    internal val v2TIMLogListener: V2TIMLogListener? = null
) {
    fun toBuilder(): Builder = Builder().apply {
        this@ImConfig.application?.let { app(it) }
        sdkAppID(this@ImConfig.SDKAppID)
        secretKey(this@ImConfig.SecretKey)
    }


    val v2TIMSDKConfig: V2TIMSDKConfig by lazy { V2TIMSDKConfig() }


    class Builder {
        private var application: Application? = null
        private var SDKAppID: Int = 1600177776
        private var SecretKey: String =
            "d0d6afab7882ceb0251589e47b9809d0f7242e4f69f36b4f3a9f1129b8394087"

        private var imLogLevel: Int = V2TIMSDKConfig.V2TIM_LOG_NONE

        private var v2TIMLogListener: V2TIMLogListener? = null

        fun app(app: Application): Builder = apply { application = app }

        fun sdkAppID(value: Int): Builder = apply { SDKAppID = value }

        fun secretKey(value: String): Builder = apply { SecretKey = value }

        fun imLogLevel(level: Int): Builder = apply { imLogLevel = level }

        fun v2TIMLogListener(v2Listener: V2TIMLogListener) = apply { v2TIMLogListener = v2Listener }

        fun build(): ImConfig = ImConfig(application, SDKAppID, SecretKey)
    }
}
