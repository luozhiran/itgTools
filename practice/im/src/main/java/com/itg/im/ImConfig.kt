package com.itg.im

import android.app.Application

class ImConfig private constructor(
    internal val application: Application?,
    internal val SDKAppID: Int,
    internal val SecretKey: String,
) {
    fun toBuilder(): Builder = Builder().apply {
        this@ImConfig.application?.let { app(it) }
        sdkAppID(this@ImConfig.SDKAppID)
        secretKey(this@ImConfig.SecretKey)
    }

    class Builder {
        private var application: Application? = null
        private var SDKAppID: Int = 1600177776
        private var SecretKey: String = "d0d6afab7882ceb0251589e47b9809d0f7242e4f69f36b4f3a9f1129b8394087"

        fun app(app: Application): Builder = apply { application = app }

        fun sdkAppID(value: Int): Builder = apply { SDKAppID = value }

        fun secretKey(value: String): Builder = apply { SecretKey = value }

        fun build(): ImConfig = ImConfig(application, SDKAppID, SecretKey)
    }
}
