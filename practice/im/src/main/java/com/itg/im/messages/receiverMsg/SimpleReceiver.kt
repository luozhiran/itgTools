package com.itg.im.messages.receiverMsg

import android.util.Log
import com.tencent.imsdk.v2.V2TIMGroupMemberInfo
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMSimpleMsgListener
import com.tencent.imsdk.v2.V2TIMUserInfo

class SimpleReceiver {
    private val simpleMsgListener by lazy {
        object : V2TIMSimpleMsgListener() {

            // 收到 C2C 自定义（信令）消息
            /**
             * 接收单聊自定义消息
             * @param msgID 消息 ID
             * @param sender 发送方信息
             * @param customData 发送内容
             */
            override fun onRecvC2CCustomMessage(
                msgID: String?,
                sender: V2TIMUserInfo?,
                customData: ByteArray?
            ) {
                Log.i("onRecvC2CCustomMessage", "msgID:" + msgID + ", from:" + sender?.getNickName() + ", content:" + java.lang.String(customData));

            }

            // 收到 C2C 文本消息
            /**
             *  接收单聊文本消息
             *   @param msgID 消息唯一标识
             *   @param sender 发送方信息
             *  @param text 发送内容
             */
            override fun onRecvC2CTextMessage(
                msgID: String?,
                sender: V2TIMUserInfo?,
                text: String?
            ) {
                super.onRecvC2CTextMessage(msgID, sender, text)
                // 可解析消息并展示到 UI
            }

            // 收到群自定义（信令）消息
            /**
             * 接收方使用简单消息监听器接收群聊自定义消息，需要以下几步：
             * 调用 addSimpleMsgListener 设置事件监听器。
             * 监听 onRecvGroupCustomMessage (Java / Swift / Objective-C / C++) 回调，在其中接收群聊自定义消息。
             * 希望停止接收消息，调用 removeSimpleMsgListener 移除监听。该步骤不是必须的，客户可以按照业务需求调用。
             */
            override fun onRecvGroupCustomMessage(
                msgID: String?,
                groupID: String?,
                sender: V2TIMGroupMemberInfo?,
                customData: ByteArray?
            ) {
                Log.i("onRecvGroupCustomMessage", "msgID:" + msgID + ", groupID:" + groupID + ", from:" + sender?.nickName + ", content:" + customData.toString());

            }

            // 收到群文本消息
            /**
             * 接收群聊文本消息
             *  @param msgID 消息唯一标识
             *  @param groupID 群 ID
             *  @param sender 发送方群成员信息
             *  @param text 发送内容
             */
            override fun onRecvGroupTextMessage(
                msgID: String?,
                groupID: String?,
                sender: V2TIMGroupMemberInfo?,
                text: String?
            ) {
                // 可解析消息并展示到 UI
                super.onRecvGroupTextMessage(msgID, groupID, sender, text)
            }
        }
    }

    /**
     * 简单消息监听器
     *  添加监听器
     *  接收方调用 addSimpleMsgListener 添加简单消息监听器。
     *  一般建议在比较靠前的时间点调用，例如聊天消息界面初始化后，确保 App 能及时收到消息。
     */

    fun registerSimpleMsgReceiver() {
        V2TIMManager.getInstance().addSimpleMsgListener(simpleMsgListener);
    }

    /**
     * 移除监听器
     * 如果想停止接收消息，接收方可调用 removeSimpleMsgListener 移除简单消息监听器。
     *
     */
    fun unRegisterSimpleMsgReceiver() {
        V2TIMManager.getInstance().removeSimpleMsgListener(simpleMsgListener);
    }
}