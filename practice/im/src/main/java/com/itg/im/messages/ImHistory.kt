package com.itg.im.messages

import android.util.Log
import com.itg.im.messages.advancedHistory.AdvancedHistory
import com.itg.im.messages.advancedHistory.SimpleHistory
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMMessageListGetOption
import com.tencent.imsdk.v2.V2TIMValueCallback


/**
 * 功能描述
 *  拉取历史消息的 API 在类 V2TIMManager 和 V2TIMMessageManager中。
 *  除了支持单聊、群聊历史消息的拉取外，还提供了高级接口以支持按指定方向拉取、按指定起点和指定时间范围拉取。
 *  除了支持单独拉取本地历史消息外，还支持拉取云端历史消息。
 *
 * 拉取历史消息接口说明：
 *  如果没有触发登录，调用接口不会返回历史消息。
 *  如果登录失败，调用接口会返回本地历史消息。
 *  如果 SDK 检测到没有网络，调用接口会返回本地历史消息。
 *  如果登录成功且网络正常，调用接口会先请求云端历史消息，然后再和本地历史消息合并后返回。
 *  只有会议群（Meeting）才能拉取到进群前的历史消息，直播群（AVChatRoom）消息不存漫游和本地数据库，调用接口无效。
 */


/**
 * 本地存储的历史消息无时间限制，但云端存储的历史消息有存储时长的限制：
 *  体验版：免费存储 7 天，不支持延长。
 *  专业版：免费存储 7 天，支持延长。
 *  旗舰版：免费存储 30 天，支持延长。
 *  企业版：免费存储 90 天，支持延长。
 *
 * 说明：
 *  延长历史消息存储时长是增值服务，您可以登录 即时通信 IM 控制台 修改相关配置，具体计费说明请参见 增值服务详情 。
 *  富媒体消息（图片、文件、语音等）对应的文件存储时长，与历史消息存储时长保持一致。
 */
class ImHistory {


    private val advancedHistory: AdvancedHistory by lazy { AdvancedHistory() }

    private val simpleHistory : SimpleHistory by lazy { SimpleHistory() }


    fun getC2CHistoryMessageList(userID: String, count: Int) {
        simpleHistory.getC2CHistoryMessageList(userID,count)
    }


    fun getGroupHistoryMessageList(groupId: String, count: Int){
        simpleHistory.getGroupHistoryMessageList(groupId,count)
    }

    /**
     * 从 timeBegin 时间 向当前时间的前面拉取 timePeriod （ 1 * 24 * 60 * 60） 拉取一天时间的消息
     */
    fun getGroupHistoryMessageListForTimeBefore(
        groupId: String,
        timeBegin: Long,
        timePeriod: Long
    ) {
        advancedHistory.groupHistoryMessageList(
            groupId,
            timeBegin,
            timePeriod,
            V2TIMMessageListGetOption.V2TIM_GET_CLOUD_OLDER_MSG, // 指定 从锚点timeBegin时间向后开始timePeriod时间段
            onSuccess = {

            },
            onError = { code, desc ->

            }
        )
    }

    /**
     *  从 timeBegin 时间 向当前时间的后面拉取 timePeriod （ 1 * 24 * 60 * 60） 拉取一天时间的消息
     *  例如：2022-01-01 00:00:00 时间开始，向2022-01-02 00:00:00拉取 24小时时间的数据
     */
    fun getGroupHistoryMessageListForTimeAfter(groupId: String, timeBegin: Long, timePeriod: Long) {
        advancedHistory.groupHistoryMessageList(
            groupId,
            timeBegin,
            timePeriod,
            V2TIMMessageListGetOption.V2TIM_GET_CLOUD_NEWER_MSG,// 指定 从锚点timeBegin时间向前开始timePeriod时间段
            onSuccess = {

            },
            onError = { code, desc ->

            }
        )
    }


    /**
     * 从 timeBegin 时间 向当前时间的后面拉取 timePeriod （ 1 * 24 * 60 * 60） 拉取一天时间的消息，
     * 分页拉取
     */
    fun getGroupHistoryMessageListForTimeBeforeAndPage(
        groupId: String,
        timeBegin: Long,
        timePeriod: Long,
        count: Int,
        lastMsg: V2TIMMessage? = null
    ) {
        var lastMsg:V2TIMMessage?=null
        advancedHistory.groupHistoryMessageList(
            groupId,
            timeBegin,
            timePeriod,
            count,
            V2TIMMessageListGetOption.V2TIM_GET_CLOUD_OLDER_MSG,
            lastMsg,
            onSuccess = {

            },
            onError = {code, desc ->
            },
            onLastMsg = {
                lastMsg = it
            }
        )
    }

    /**
     * 从 timeBegin 时间 向当前时间的前面拉取 timePeriod （ 1 * 24 * 60 * 60） 拉取一天时间的消息，
     */
    fun getGroupHistoryMessageListForTimeAfterAndPage(
        groupId: String,
        timeBegin: Long,
        timePeriod: Long,
        count: Int,
        lastMsg: V2TIMMessage? = null
    ) {
        var lastMsg:V2TIMMessage?=null
        advancedHistory.groupHistoryMessageList(
            groupId,
            timeBegin,
            timePeriod,
            count,
            V2TIMMessageListGetOption.V2TIM_GET_CLOUD_NEWER_MSG,
            lastMsg,
            onSuccess = {

            },
            onError = {code, desc ->
            },
            onLastMsg = {
                lastMsg = it
            }
        )
    }



    /**
     * 从 timeBegin 时间 向当前时间的前面拉取 timePeriod （ 1 * 24 * 60 * 60） 拉取一天时间的消息
     */
    fun getUserHistoryMessageListForTimeBefore(
        userID: String,
        timeBegin: Long,
        timePeriod: Long
    ) {
        advancedHistory.userHistoryMessageList(
            userID,
            timeBegin,
            timePeriod,
            V2TIMMessageListGetOption.V2TIM_GET_CLOUD_OLDER_MSG, // 指定 从锚点timeBegin时间向后开始timePeriod时间段
            onSuccess = {

            },
            onError = { code, desc ->

            }
        )
    }




    /**
     *  从 timeBegin 时间 向当前时间的后面拉取 timePeriod （ 1 * 24 * 60 * 60） 拉取一天时间的消息
     *  例如：2022-01-01 00:00:00 时间开始，向2022-01-02 00:00:00拉取 24小时时间的数据
     */
    fun getUserHistoryMessageListForTimeAfter(userID: String, timeBegin: Long, timePeriod: Long) {
        advancedHistory.userHistoryMessageList(
            userID,
            timeBegin,
            timePeriod,
            V2TIMMessageListGetOption.V2TIM_GET_CLOUD_NEWER_MSG,// 指定 从锚点timeBegin时间向前开始timePeriod时间段
            onSuccess = {

            },
            onError = { code, desc ->

            }
        )
    }


    /**
     * 从 timeBegin 时间 向当前时间的后面拉取 timePeriod （ 1 * 24 * 60 * 60） 拉取一天时间的消息，
     * 分页拉取
     */
    fun getUserHistoryMessageListForTimeBeforeAndPage(
        userID: String,
        timeBegin: Long,
        timePeriod: Long,
        count: Int,
        lastMsg: V2TIMMessage? = null
    ) {
        var lastMsg:V2TIMMessage?=null
        advancedHistory.userHistoryMessageList(
            userID,
            timeBegin,
            timePeriod,
            count,
            V2TIMMessageListGetOption.V2TIM_GET_CLOUD_OLDER_MSG,
            lastMsg,
            onSuccess = {

            },
            onError = {code, desc ->
            },
            onLastMsg = {
                lastMsg = it
            }
        )
    }

    /**
     * 从 timeBegin 时间 向当前时间的前面拉取 timePeriod （ 1 * 24 * 60 * 60） 拉取一天时间的消息，
     */
    fun getUserHistoryMessageListForTimeAfterAndPage(
        userID: String,
        timeBegin: Long,
        timePeriod: Long,
        count: Int,
        lastMsg: V2TIMMessage? = null
    ) {
        var lastMsg:V2TIMMessage?=null
        advancedHistory.userHistoryMessageList(
            userID,
            timeBegin,
            timePeriod,
            count,
            V2TIMMessageListGetOption.V2TIM_GET_CLOUD_NEWER_MSG,
            lastMsg,
            onSuccess = {

            },
            onError = {code, desc ->
            },
            onLastMsg = {
                lastMsg = it
            }
        )
    }


}