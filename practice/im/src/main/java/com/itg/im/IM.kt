package com.itg.im

object IM {
    internal var imConfig: ImConfig = ImConfig.Builder().build()
        private set

    fun configure(config: ImConfig) {
        imConfig = config
    }

    fun updateConfig(update: ImConfig.Builder.() -> Unit) {
        imConfig = imConfig.toBuilder().apply(update).build()
    }
}
