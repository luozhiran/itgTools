package com.itg.im

import com.itg.im.prepare.IMInit

object IM {
    internal var imConfig: ImConfig = ImConfig.Builder().build()
        private set

    fun configure(config: ImConfig) {
        imConfig = config
    }

    fun updateConfig(update: ImConfig.Builder.() -> Unit) {
        imConfig = imConfig.toBuilder().apply(update).build()
    }

    val imInit: IMInit by lazy { IMInit() }
}
