package com.itg.im.messages.advancedHistory

import android.util.Log
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMValueCallback

class SimpleHistory {
    /**
     * 拉取单聊历史消息:
     *  您可以调用接口 getC2CHistoryMessageList 获取单聊历史消息。
     *  在网络正常的情况下会拉取最新的云端数据。如果网络出现异常，SDK 会返回本地存储的历史消息。
     *
     *  分页拉取:
     *    拉取单聊历史消息、群聊历史消息，及高级接口均可按照相同的方式实现分页，即使用 lastMsg 和 count 来实现：
     *      1. 首次拉取，设置 lastMsg 为空，此时 SDK 会拉取到最新的消息。
     *      2. 非首次拉取，使用上一次拉取到的消息列表中最后一条消息作为本次拉取的 lastMsg，拉取下一页数据。此时消息列表返回的消息不包含设置的 lastMsg。
     *      3. 如果成功回调中返回的消息列表为空，表示拉取完毕，没有更多数据了。
     */
    fun getC2CHistoryMessageList(userID: String, count: Int) {
        // 拉取单聊历史消息
        // 首次拉取，lastMsg 设置为 null
        // 再次拉取时，lastMsg 可以使用返回的消息列表中的最后一条消息
        var lastMsg: V2TIMMessage? = null
        V2TIMManager.getMessageManager().getC2CHistoryMessageList(
            userID,
            count,
            lastMsg,
            object : V2TIMValueCallback<List<V2TIMMessage>> {

                override fun onSuccess(v2TIMMessages: List<V2TIMMessage>?) {
                    // 记录下次拉取的 lastMsg, 用于下次拉取
                    if (v2TIMMessages != null) {
                        lastMsg = v2TIMMessages[v2TIMMessages.size - 1];
                    }
                    Log.i("imsdk", "success");
                }

                override fun onError(code: Int, desc: String?) {
                    Log.i("imsdk", "fail, $code, $desc");
                }
            })
    }


    /**
     * 拉取群聊历史消息
     * 您可以调用接口 getGroupHistoryMessageList 获取群聊历史消息。
     * 在网络正常的情况下会拉取最新的云端数据。如果网络出现异常，SDK 会返回本地存储的历史消息。
     *
     * 分页拉取:
     *      拉取单聊历史消息、群聊历史消息，及高级接口均可按照相同的方式实现分页，即使用 lastMsg 和 count 来实现：
     *        1. 首次拉取，设置 lastMsg 为空，此时 SDK 会拉取到最新的消息。
     *        2. 非首次拉取，使用上一次拉取到的消息列表中最后一条消息作为本次拉取的 lastMsg，拉取下一页数据。此时消息列表返回的消息不包含设置的 lastMsg。
     *        3. 如果成功回调中返回的消息列表为空，表示拉取完毕，没有更多数据了。
     * 注意：
     * 1. 只有会议群（Meeting）才能拉取到进群前的历史消息，更多关于群消息的限制，详情请参见 消息能力差异 。
     * 2. 直播群（AVChatRoom）消息不存云端漫游和本地数据库，调用此接口无效。旗舰版或企业版客户可以在 即时通信 IM 控制台 配置
     * “直播群新成员查看入群前消息量”，开启后会在加入直播群成功后，在 onRecvNewMessage 回调中获得入群前消息。
     * 最多支持新入群成员查看入群前 24h 产生的消息，最多可查看 50 条。控制台配置请参见 直播群新成员查看入群前消息配置。
     */
    fun getGroupHistoryMessageList(groupId: String, count: Int) {
        // 拉取群聊历史消息
        // 首次拉取，lastMsg 设置为 null
        // 再次拉取时，lastMsg 可以使用返回的消息列表中的最后一条消息
        var lastMsg: V2TIMMessage? = null
        V2TIMManager.getMessageManager().getGroupHistoryMessageList(
            groupId,
            count,
            lastMsg,
            object : V2TIMValueCallback<List<V2TIMMessage>> {

                override fun onSuccess(v2TIMMessages: List<V2TIMMessage>?) {
                    // 记录下次拉取的 lastMsg，用于下次拉取
                    if (v2TIMMessages != null) {
                        lastMsg = v2TIMMessages[v2TIMMessages.size - 1]
                    }
                    Log.i("imsdk", "success");
                }

                override fun onError(code: Int, desc: String?) {
                    Log.i("imsdk", "fail, " + code + ", " + desc);
                }
            })
    }
}