package com.itg.im

import com.itg.im.messages.ImReceiver
import com.itg.im.messages.ImSend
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

    val imSend : ImSend by lazy { ImSend() }

    val imReceiver: ImReceiver by lazy { ImReceiver() }
}
