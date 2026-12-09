package com.itg.im.messages.sendMsg

import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMSendCallback
import com.tencent.imsdk.v2.V2TIMValueCallback


/**
 * 发送文本消息
 *
 * 文本消息区分单聊和群聊，涉及的接口、传参有所区别。
 * 发送文本消息可以采用两种接口：普通接口和高级接口。高级接口比普通接口能设置更多的发送参数（例如优先级、离线推送信息等）。
 * 普通接口参考下文具体描述，高级接口就是上文中提到的 sendMessage。
 */
internal class TextMsg {


    /**
     * 单聊文本消息
     *    普通接口:
     *      调用 sendC2CTextMessage 发送单聊文本消息，直接传入消息内容和接收者的 userID 即可。
     *      https://cloud.tencent.com/document/product/269/75315
     */

    fun sendMessage(msg: String, toUserId: String) {
        V2TIMManager.getInstance()
            .sendC2CTextMessage(msg, toUserId, object : V2TIMValueCallback<V2TIMMessage> {
                override fun onSuccess(p0: V2TIMMessage?) {
                    // 发送单聊文本消息成功
                }

                override fun onError(p0: Int, p1: String?) {
                    // 发送单聊文本消息失败
                }

            })
    }

    /**
     * 单聊文本消息
     *      高级接口:
     *          1. 调用 createTextMessage 创建文本消息。
     *          2. 调用 sendMessage 发送消息。
     */
    fun sendMessage1(msg: String, toUserId: String) {
        // 创建文本消息
        val v2TIMMessage = V2TIMManager.getMessageManager().createTextMessage(msg)
        // 发送消息
        V2TIMManager.getMessageManager().sendMessage(
            v2TIMMessage,
            toUserId,
            null,
            V2TIMMessage.V2TIM_PRIORITY_NORMAL,
            false,
            null,
            object : V2TIMSendCallback<V2TIMMessage?> {
                override fun onProgress(progress: Int) {
                    // 文本消息不会回调进度
                }

                override fun onSuccess(message: V2TIMMessage?) {
                    // 文本消息发送成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 文本消息发送失败
                }
            })

    }


    /**
     * 群聊文本消息
     *      普通接口:
     *          调用 sendGroupTextMessage 发送群聊文本消息，直接传递消息内容、群聊的 groupID 和消息优先级即可。
     *          消息优先级可参考 V2TIMMessagePriority 定义。
     */

    fun sendGroupMessage(msg: String,receiverGroupID: String): String {
        // API 返回 msgID，按需使用
        val msgID = V2TIMManager.getInstance().sendGroupTextMessage(msg, receiverGroupID, V2TIMMessage.V2TIM_PRIORITY_NORMAL, object : V2TIMValueCallback<V2TIMMessage?> {
                override fun onSuccess(message: V2TIMMessage?) {
                    // 发送群聊文本消息成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 发送群聊文本消息失败
                }
            })
        return msgID
    }


    /**
     * 群聊文本消息
     *      高级接口:
     *          调用高级接口发送群聊文本消息分两步：
     *                  1. 调用 createTextMessage (Java / Swift / Objective-C / C++)  创建文本消息。
     *                  2. 调用 sendMessage (Java / Swift / Objective-C / C++) 发送消息。
     *
     */


    fun sendGroupMessage1(msg: String,receiverGroupID: String): String {
        // 创建文本消息
        val v2TIMMessage = V2TIMManager.getMessageManager().createTextMessage(msg)
        // 发送消息
        return V2TIMManager.getMessageManager().sendMessage(v2TIMMessage, null, receiverGroupID, V2TIMMessage.V2TIM_PRIORITY_NORMAL, false, null, object : V2TIMSendCallback<V2TIMMessage?> {
                override fun onProgress(progress: Int) {
                    // 文本消息不会回调进度
                }

                override fun onSuccess(message: V2TIMMessage?) {
                    // 发送群聊文本消息成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 发送群聊文本消息失败
                }
            })
    }
}