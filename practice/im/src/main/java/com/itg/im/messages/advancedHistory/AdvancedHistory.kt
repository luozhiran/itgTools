package com.itg.im.messages.advancedHistory

import android.graphics.Path
import android.util.Log
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMMessageListGetOption
import com.tencent.imsdk.v2.V2TIMValueCallback

/**
 * 高级功能
 *  高级接口
 *  如果以上的普通接口无法满足您对拉取历史消息的需求，我们还提供了高级接口 getHistoryMessageList（Java / Swift / Objective-C / C++）。
 *  该接口除了支持普通拉取单聊、群聊历史消息外，还支持以下高级特性：
 *      1. 支持设置消息拉取时的起点。
 *      2. 支持设置拉取消息的时间范围。
 *      3. 支持设置拉取消息的位置：从本地拉取、从云端拉取。
 *      4. 支持按照指定的方向拉取：往消息时间更老的方向拉取、往消息时间更新的方向拉取。
 *      5. 支持拉取本地指定的消息类型：文本、图片、语音、视频、文件、表情、群 tips 消息、合并消息、自定义消息等。
 */
class AdvancedHistory {


    /**
     *  https://cloud.tencent.com/document/product/269/75321
     *  按照时间范围拉取
     *   您可以通过设置 getTimeBegin 和 getTimePeriod 来拉取指定的时间范围内的消息。
     *   例如设置 getTimeBegin（2022-01-01 00:00:00 开始（时间戳是 1640966400）） ，用这个值当作锚点，从2022-01-01 00:00:00
     *   开始，然后根据 getType，向前或向后，拉取getTimePeriod（假设值是1 * 24 * 60 * 60（一整天的消息））时间段的消息列表
     * @param groupId 群聊id
     * @param timeBegin 锚点，开始时间
     * @param timePeriod 从timeBegin锚点，开始时间段
     * @param getType
     */
    fun groupHistoryMessageList(
        groupId: String,
        timeBegin: Long,
        timePeriod: Long,
        getType: Int,
        onSuccess: ((v2TIMMessages: List<V2TIMMessage>?) -> Unit)? = null,
        onError: ((code: Int, desc: String?) -> Unit)? = null
    ) {
        val option = V2TIMMessageListGetOption()
        option.getType = getType // 指定方向
        option.getTimeBegin = timeBegin //开始锚点
        option.getTimePeriod = timePeriod// 锚点 向前或向后 一个时间段
        option.count = Integer.MAX_VALUE // 返回时间范围内所有的消息
        option.groupID = groupId
        V2TIMManager.getMessageManager()
            .getHistoryMessageList(option, object : V2TIMValueCallback<List<V2TIMMessage>> {
                override fun onSuccess(v2TIMMessages: List<V2TIMMessage>?) {
                    Log.i("imsdk", "success");
                    onSuccess?.invoke(v2TIMMessages)
                }

                override fun onError(code: Int, desc: String?) {
                    Log.i("imsdk", "failure, code:" + code + ", desc:" + desc);
                    onError?.invoke(code, desc)
                }
            });
    }


    /**
     * @param groupId 群聊id
     * @param timeBegin 锚点，开始时间
     * @param timePeriod 从timeBegin锚点，开始时间段
     * @param count 分页请求的数量
     * @param getType 定义取值方向
     * @param lastMsg 最后一次消息
     */
    fun groupHistoryMessageList(
        groupId: String,
        timeBegin: Long,
        timePeriod: Long,
        count: Int,
        getType: Int,
        lastMsg:V2TIMMessage?=null,
        onSuccess: ((v2TIMMessages: List<V2TIMMessage>?) -> Unit)? = null,
        onError: ((code: Int, desc: String?) -> Unit)? = null,
        onLastMsg: ((lastMsg:V2TIMMessage?) -> Unit)? = null,
    ) {
        // 分页拉取逻辑
        val option = V2TIMMessageListGetOption();
        option.getType = getType;            // 拉取云端的更老的消息
        option.getTimeBegin = timeBegin;     // 从 2022-01-01 00:00:00 开始
        option.getTimePeriod = timePeriod;  //  根据getType，向前或向后，拉取一整天的消息
        option.count = count;               // 每页 20 条
        option.setLastMsg(lastMsg);         // 上次拉取的位置 （每次返回的消息列表的最后一条消息）
        option.groupID = groupId;          // 拉取群聊消息
        V2TIMManager.getMessageManager()
            .getHistoryMessageList(option, object : V2TIMValueCallback<List<V2TIMMessage>> {
                override fun onSuccess(v2TIMMessages: List<V2TIMMessage>?) {
                    Log.i("imsdk", "success");
                    onSuccess?.invoke(v2TIMMessages)
                    onLastMsg?.invoke(v2TIMMessages?.lastOrNull())
                }

                override fun onError(code: Int, desc: String?) {
                    Log.i("imsdk", "failure, code:" + code + ", desc:" + desc);
                    onError?.invoke(code,desc)
                }
            });
    }




    /**
     * @param groupId 群聊id
     * @param timeBegin 锚点，开始时间
     * @param timePeriod 从timeBegin锚点，开始时间段
     */
    fun userHistoryMessageList(
        userID: String,
        timeBegin: Long,
        timePeriod: Long,
        getType: Int,
        onSuccess: ((v2TIMMessages: List<V2TIMMessage>?) -> Unit)? = null,
        onError: ((code: Int, desc: String?) -> Unit)? = null
    ) {
        val option = V2TIMMessageListGetOption()
        option.getType = getType // 指定方向
        option.getTimeBegin = timeBegin //开始锚点
        option.getTimePeriod = timePeriod// 锚点 向前或向后 一个时间段
        option.count = Integer.MAX_VALUE // 返回时间范围内所有的消息
        option.userID = userID // 拉取单聊消息列表
        V2TIMManager.getMessageManager()
            .getHistoryMessageList(option, object : V2TIMValueCallback<List<V2TIMMessage>> {
                override fun onSuccess(v2TIMMessages: List<V2TIMMessage>?) {
                    Log.i("imsdk", "success");
                    onSuccess?.invoke(v2TIMMessages)
                }

                override fun onError(code: Int, desc: String?) {
                    Log.i("imsdk", "failure, code:" + code + ", desc:" + desc);
                    onError?.invoke(code, desc)
                }
            });
    }


    /**
     * @param groupId 群聊id
     * @param timeBegin 锚点，开始时间
     * @param timePeriod 从timeBegin锚点，开始时间段
     * @param count 分页请求的数量
     * @param getType 定义取值方向
     * @param lastMsg 最后一次消息
     */
    fun userHistoryMessageList(
        userID: String,
        timeBegin: Long,
        timePeriod: Long,
        count: Int,
        getType: Int,
        lastMsg:V2TIMMessage?=null,
        onSuccess: ((v2TIMMessages: List<V2TIMMessage>?) -> Unit)? = null,
        onError: ((code: Int, desc: String?) -> Unit)? = null,
        onLastMsg: ((lastMsg:V2TIMMessage?) -> Unit)? = null,
    ) {
        // 分页拉取逻辑
        val option = V2TIMMessageListGetOption();
        option.getType = getType;            // 拉取云端的更老的消息
        option.getTimeBegin = timeBegin;     // 从 2022-01-01 00:00:00 开始
        option.getTimePeriod = timePeriod;  //  根据getType，向前或向后，拉取一整天的消息
        option.count = count;               // 每页 20 条
        option.setLastMsg(lastMsg);         // 上次拉取的位置 （每次返回的消息列表的最后一条消息）
        option.userID = userID             // 拉单聊聊消息
        V2TIMManager.getMessageManager()
            .getHistoryMessageList(option, object : V2TIMValueCallback<List<V2TIMMessage>> {
                override fun onSuccess(v2TIMMessages: List<V2TIMMessage>?) {
                    Log.i("imsdk", "success");
                    onSuccess?.invoke(v2TIMMessages)
                    onLastMsg?.invoke(v2TIMMessages?.lastOrNull())
                }

                override fun onError(code: Int, desc: String?) {
                    Log.i("imsdk", "failure, code:" + code + ", desc:" + desc);
                    onError?.invoke(code,desc)
                }
            });
    }
}