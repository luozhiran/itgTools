package com.itg.im.messages.sendMsg

import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMSendCallback


/**
 * 发送富媒体消息
 * 1.富媒体消息的发送步骤如下：
 * 2.调用 createXxxMessage 创建指定类型的富媒体消息对象，其中 Xxx 表示具体的消息类型。
 * 3.调用 sendMessage  发送消息。
 * 4.在消息回调中获取消息是否发送成功或失败。
 */
internal class RichTextMsg {


    /**
     * 图片消息:
     * 创建图片消息需要先获取到本地图片路径。
     * 发送消息过程中，会先将图片文件上传至服务器，同时回调上传进度。上传成功后再发送消息。
     * 发送图片消息时，SDK 最大支持发送单个图片大小为28MB。
     */
    fun sendImgMsg(imgLocalPath: String, receiverUserID: String) {
        // 创建图片消息
        val v2TIMMessage = V2TIMManager.getMessageManager().createImageMessage(imgLocalPath)
        // 发送消息
        V2TIMManager.getMessageManager().sendMessage(
            v2TIMMessage,
            receiverUserID,
            null,
            V2TIMMessage.V2TIM_PRIORITY_NORMAL,
            false,
            null,
            object : V2TIMSendCallback<V2TIMMessage?> {
                override fun onProgress(progress: Int) {
                    // 图片上传进度，progress 取值 [0, 100]
                }

                override fun onSuccess(message: V2TIMMessage?) {
                    // 图片消息发送成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 图片消息发送失败
                }
            })
    }


    /**
     * 语音消息
     * 创建语音消息需要先获取到本地语音文件路径和语音时长，其中语音时长可用于接收端 UI 显示。
     * 发送消息过程中，会先将语音文件上传至服务器，同时回调上传进度。上传成功后再发送消息。
     */
    fun sendSoundMessage(soundLocalPath: String, timeLength: Int, receiverUserID: String) {
        // 创建语音消息
        val v2TIMMessage =
            V2TIMManager.getMessageManager().createSoundMessage(soundLocalPath, timeLength)
        // 发送消息
        V2TIMManager.getMessageManager().sendMessage(
            v2TIMMessage,
            receiverUserID,
            null,
            V2TIMMessage.V2TIM_PRIORITY_NORMAL,
            false,
            null,
            object : V2TIMSendCallback<V2TIMMessage?> {
                override fun onProgress(progress: Int) {
                    // 语音上传进度，progress 取值 [0, 100]
                }

                override fun onSuccess(message: V2TIMMessage?) {
                    // 语音消息发送成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 语音消息发送失败
                }
            })
    }

    /**
     * 视频消息
     * 创建视频消息需要先获取到本地视频文件路径、视频时长和视频快照，其中时长和快照可用于接收端 UI 显示。
     * 发送消息过程中，会先将视频上传至服务器，同时回调上传进度。上传成功后再发送消息。
     *
     */
    fun sendVideoMessage(
        receiverUserID: String,
        videoLocalPath: String,
        videoType: String = "mp4",
        timeLength: Int,
        videoSnapshotLocalPath: String
    ) {
        // 创建视频消息
        val v2TIMMessage = V2TIMManager.getMessageManager()
            .createVideoMessage(videoLocalPath, "mp4", timeLength, videoSnapshotLocalPath)
        // 发送消息
        V2TIMManager.getMessageManager().sendMessage(
            v2TIMMessage,
            receiverUserID,
            null,
            V2TIMMessage.V2TIM_PRIORITY_NORMAL,
            false,
            null,
            object : V2TIMSendCallback<V2TIMMessage?> {
                override fun onProgress(progress: Int) {
                    // 视频上传进度，progress 取值 [0, 100]
                }

                override fun onSuccess(message: V2TIMMessage?) {
                    // 视频消息发送成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 视频消息发送失败
                }
            })
    }

    /**
     * 文件消息
     *
     * 创建文件消息需要先获取到本地文件路径。
     * 发送消息过程中，会先将文件上传至服务器，同时回调上传进度。上传成功后再发送消息。
     *
     */

    fun sendFileMessage(receiverUserID: String,filePath: String,fileName: String){
        // 创建文件消息
        val v2TIMMessage =
            V2TIMManager.getMessageManager().createFileMessage(filePath, fileName)
        // 发送消息
        V2TIMManager.getMessageManager().sendMessage(
            v2TIMMessage,
            receiverUserID,
            null,
            V2TIMMessage.V2TIM_PRIORITY_NORMAL,
            false,
            null,
            object : V2TIMSendCallback<V2TIMMessage?> {
                override fun onProgress(progress: Int) {
                    // 文件上传进度，progress 取值 [0, 100]
                }

                override fun onSuccess(message: V2TIMMessage?) {
                    // 文件消息发送成功
                }

                override fun onError(code: Int, desc: String?) {
                    // 文件消息发送失败
                }
            })
    }

    /**
     * 超大文件消息
     * 创建文件消息传入的本地文件最大只支持 100 MB，如果您需要发送超过 100MB 的文件，
     * 可以先把文件上传到自己的业务服务器生成下载地址 URL，然后通过自定义消息把下载地址 URL 后发送出去，
     * 对端收到消息后解析 URL 并从自己的业务服务器下载文件。
     */

    fun sendBigFileMessage(filePath: String) {

    }


}