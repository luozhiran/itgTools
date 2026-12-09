package com.itg.im.messages.sendMsg

import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMSendCallback
import com.tencent.imsdk.v2.V2TIMValueCallback


/**
 * 发送自定义消息
 *
 * 自定义消息区分单聊和群聊，涉及的接口或者传参有所区别。发送自定义消息可以采用两种接口：普通接口和高级接口。
 * 高级接口即上文中已介绍过的 sendMessage，比普通接口能设置更多的发送参数（例如优先级、离线推送信息等）。
 */
internal class CustomMsg {


    /**
     * 单聊自定义消息
     *  普通接口:
     *      调用 sendC2CCustomMessage 发送单聊自定义消息，直接传递消息二进制内容、单聊接收者 userID 即可。
     */

    fun sendMessage(msg: String,receiverUserID: String): String {
        val msgID = V2TIMManager.getInstance().sendC2CCustomMessage(msg.toByteArray(), receiverUserID, object : V2TIMValueCallback<V2TIMMessage?> {
                override fun onSuccess(message: V2TIMMessage?) {
                    // 发送单聊自定义消息成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 发送单聊自定义消息失败
                }
            })
        return msgID
    }

    /**
     * 单聊自定义消息
     * 高级接口
     *  调用高级接口发送单聊自定义消息分两步：
     *  调用 createCustomMessage 创建自定义消息。
     *  调用 sendMessage 发送消息。
     */
    fun sendMessage1(msg: String,receiverUserID: String): String {
        // 创建自定义消息
        val v2TIMMessage =
            V2TIMManager.getMessageManager().createCustomMessage(msg.toByteArray())
        // 发送消息
        return V2TIMManager.getMessageManager().sendMessage(v2TIMMessage, receiverUserID, null, V2TIMMessage.V2TIM_PRIORITY_NORMAL, false, null, object : V2TIMSendCallback<V2TIMMessage?> {
                override fun onProgress(progress: Int) {
                    // 自定义消息不会回调进度
                }

                override fun onSuccess(message: V2TIMMessage?) {
                    // 发送单聊自定义消息成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 发送单聊自定义消息失败
                }
            })
    }


    /**
     * 群聊自定义消息
     *  普通接口
     *      调用 sendGroupCustomMessage 发送群聊自定义消息，直接传递消息二进制内容、群聊 groupID 和优先级即可。
     *      消息优先级可参考 V2TIMMessagePriority 定义。
     */
    fun sendGroupMessage(msg: String,receiverUserID: String): String{
        val msgID = V2TIMManager.getInstance().sendGroupCustomMessage(msg.toByteArray(), receiverUserID, V2TIMMessage.V2TIM_PRIORITY_NORMAL, object : V2TIMValueCallback<V2TIMMessage?> {
                override fun onSuccess(message: V2TIMMessage?) {
                    // 发送群聊自定义消息成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 发送群聊自定义消息失败
                }
            })
        return msgID
    }

    /**
     * 群聊自定义消息
     *  调用高级接口发送群聊自定义消息分两步：
     *      调用 createCustomMessage 创建自定义消息。
     *      调用 sendMessage 发送消息。
     */
    fun sendGroupMessage1(msg: String,receiverUserID: String): String{
        // 创建自定义消息
        val v2TIMMessage =
            V2TIMManager.getMessageManager().createCustomMessage(msg.toByteArray())
        // 发送消息
        return V2TIMManager.getMessageManager().sendMessage(v2TIMMessage, null, receiverUserID, V2TIMMessage.V2TIM_PRIORITY_NORMAL, false, null, object : V2TIMSendCallback<V2TIMMessage?> {
                override fun onProgress(progress: Int) {
                    // 自定义消息不会回调进度
                }

                override fun onSuccess(message: V2TIMMessage?) {
                    // 发送群聊自定义消息成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 发送群聊自定义消息失败
                }
            })
    }

}