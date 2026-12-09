package com.itg.im.messages.receiverMsg

import android.util.Log
import com.tencent.imsdk.v2.V2TIMAdvancedMsgListener
import com.tencent.imsdk.v2.V2TIMDownloadCallback
import com.tencent.imsdk.v2.V2TIMElem.V2ProgressInfo
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMMessageReceipt
import com.tencent.imsdk.v2.V2TIMUserFullInfo
import java.io.File


/**
 * 高级消息监听器
 */
class AdvancedReceiver {

    private val advancedMsgListener by lazy { object : V2TIMAdvancedMsgListener(){
        // 收到新消息
        override fun onRecvNewMessage(msg: V2TIMMessage?) {
            // 解析出 groupID 和 userID
            val groupID = msg?.groupID
            val userID = msg?.userID
            // 判断当前是单聊还是群聊：
            // 如果 groupID 不为空，表示此消息为群聊；如果 userID 不为空，表示此消息为单聊

            // 解析出 msg 中的文本消息
            if (msg?.elemType == V2TIMMessage.V2TIM_ELEM_TYPE_TEXT) {//文本消息
                val textElem = msg.textElem
                val text = textElem.text
                Log.i("onRecvNewMessage", "text:" + text)
            } else if (msg?.elemType == V2TIMMessage.V2TIM_ELEM_TYPE_CUSTOM) {//自定义消息
                val customElem = msg.customElem
                val data = customElem.data
                Log.i("onRecvNewMessage", "data:" + data.contentToString())
            } else if (msg?.elemType == V2TIMMessage.V2TIM_ELEM_TYPE_IMAGE) {// 图片消息
                //一个图片消息会包含三种格式大小的图片，分别为原图、大图、微缩图（SDK 会在发送图片消息的时候自动生成微缩图、大图，客户不需要关心）：
                //大图：将原图等比压缩。压缩后宽、高中较小的一个等于 720 像素。
                //缩略图：将原图等比压缩。压缩后宽、高中较小的一个等于 198 像素。
                //接收端收到图片消息后，我们推荐您调用 SDK 的 downloadImage 将图片下载到本地，再取出图片渲染到 UI 层。
                //为了避免重复下载，节省资源，我们推荐您将 V2TIMImage 对象的 uuid 属性值设置到图片的下载路径中，作为图片的标识。
                val v2TIMImageElem = msg.getImageElem()
                val imageList = v2TIMImageElem.getImageList()
                for (v2TIMImage in imageList) {
                    // 图片 ID，内部标识，可用于外部缓存 key
                    val uuid = v2TIMImage.getUUID()
                    // 图片类型，三种类型，分别为 V2TIM_IMAGE_TYPE_ORIGIN（原图），V2TIM_IMAGE_TYPE_THUMB（缩略图）和 V2TIM_IMAGE_TYPE_LARGE（大图）
                    val imageType = v2TIMImage.getType()
                    // 图片大小（字节）
                    val size = v2TIMImage.getSize()
                    // 图片宽度
                    val width = v2TIMImage.getWidth()
                    // 图片高度
                    val height = v2TIMImage.getHeight()
                    // 图片的原始下载地址
                    val url = v2TIMImage.getUrl()
                    // 设置图片下载路径 imagePath，这里可以用 uuid 作为标识，避免重复下载
                    val imagePath = "/sdcard/im/image/" + "myUserID" + uuid
                    val imageFile = File(imagePath)
                    // 判断 imagePath 下有没有已经下载过的图片文件
                    if (!imageFile.exists()) {
                        // 下载图片
                        v2TIMImage.downloadImage(imagePath, object : V2TIMDownloadCallback {
                            override fun onProgress(progressInfo: V2ProgressInfo?) {
                                // 下载进度回调：已下载大小 v2ProgressInfo.getCurrentSize()；总文件大小 v2ProgressInfo.getTotalSize()
                            }

                            override fun onError(code: Int, desc: String?) {
                                // 下载失败
                            }

                            override fun onSuccess() {
                                // 下载完成
                            }
                        })
                    } else {
                        // 图片已存在
                    }
                }
            } else  if (msg?.elemType == V2TIMMessage.V2TIM_ELEM_TYPE_VIDEO) {// 视频消息
                //接收方收到视频消息后，一般需要在聊天界面显示一个视频预览图，当用户点击消息后，才会触发视频的播放。
                //所以这里需要两步：
                //下载视频截图。我们推荐您调用 SDK 的 downloadSnapshot (Java / Swift / Objective-C / C++) 进行下载。
                //下载视频。我们推荐您调用 SDK 的 downloadVideo (Java / Swift / Objective-C / C++)  进行下载。
                //为了避免重复下载，节省资源，我们推荐您将 V2TIMVideoElem 对象的 videoUUID 属性值设置到视频的下载路径中，作为视频的标识。

                val v2TIMVideoElem = msg.getVideoElem()
                // 视频截图 ID,内部标识，可用于外部缓存 key
                val snapshotUUID = v2TIMVideoElem.getSnapshotUUID()
                // 视频截图文件大小
                val snapshotSize = v2TIMVideoElem.getSnapshotSize()
                // 视频截图宽
                val snapshotWidth = v2TIMVideoElem.getSnapshotWidth()
                // 视频截图高
                val snapshotHeight = v2TIMVideoElem.getSnapshotHeight()
                // 视频 ID,内部标识，可用于外部缓存 key
                val videoUUID = v2TIMVideoElem.getVideoUUID()
                // 视频文件大小
                val videoSize = v2TIMVideoElem.getVideoSize()
                // 视频时长
                val duration = v2TIMVideoElem.getDuration()
                // 设置视频截图文件路径，这里可以用 uuid 作为标识，避免重复下载
                val snapshotPath = "/sdcard/im/snapshot/" + "myUserID" + snapshotUUID
                val snapshotFile = File(snapshotPath)
                if (!snapshotFile.exists()) {
                    v2TIMVideoElem.downloadSnapshot(snapshotPath, object : V2TIMDownloadCallback {
                        override fun onProgress(progressInfo: V2ProgressInfo?) {
                            // 下载进度回调：已下载大小 v2ProgressInfo.getCurrentSize()；总文件大小 v2ProgressInfo.getTotalSize()
                        }

                        override fun onError(code: Int, desc: String?) {
                            // 下载失败
                        }

                        override fun onSuccess() {
                            // 下载完成
                        }
                    })
                } else {
                    // 文件已存在
                }

                // 设置视频文件路径，这里可以用 uuid 作为标识，避免重复下载
                val videoPath = "/sdcard/im/video/" + "myUserID" + videoUUID
                val videoFile = File(videoPath)
                if (!videoFile.exists()) {
                    v2TIMVideoElem.downloadVideo(videoPath, object : V2TIMDownloadCallback {
                        override fun onProgress(progressInfo: V2ProgressInfo?) {
                            // 下载进度回调：已下载大小 v2ProgressInfo.getCurrentSize()；总文件大小 v2ProgressInfo.getTotalSize()
                        }

                        override fun onError(code: Int, desc: String?) {
                            // 下载失败
                        }

                        override fun onSuccess() {
                            // 下载完成
                        }
                    })
                } else {
                    // 文件已存在
                }
            } else if (msg?.getElemType() == V2TIMMessage.V2TIM_ELEM_TYPE_SOUND) {// 语音消息
                // 接收端收到语音消息后，我们推荐您调用 SDK 的 downloadSound (Java / Swift / Objective-C / C++) 将语音下载到本地，再获取本地语音文件播放。
                //为了避免重复下载，节省资源，我们推荐您将 V2TIMSoundElem 对象的 uuid 属性值设置到语音的下载路径中，作为语音的标识。
                val v2TIMSoundElem = msg.getSoundElem()
                // 语音 ID,内部标识，可用于外部缓存 key
                val uuid = v2TIMSoundElem.getUUID()
                // 语音文件大小
                val dataSize = v2TIMSoundElem.getDataSize()
                // 语音时长
                val duration = v2TIMSoundElem.getDuration()
                // 设置语音文件路径 soundPath，这里可以用 uuid 作为标识，避免重复下载
                val soundPath = "/sdcard/im/sound/" + "myUserID" + uuid
                val imageFile = File(soundPath)
                // 判断 soundPath 下有没有已经下载过的语音文件
                if (!imageFile.exists()) {
                    v2TIMSoundElem.downloadSound(soundPath, object : V2TIMDownloadCallback {
                        override fun onProgress(progressInfo: V2ProgressInfo?) {
                            // 下载进度回调：已下载大小 v2ProgressInfo.getCurrentSize()；总文件大小 v2ProgressInfo.getTotalSize()
                        }

                        override fun onError(code: Int, desc: String?) {
                            // 下载失败
                        }

                        override fun onSuccess() {
                            // 下载完成
                        }
                    })
                } else {
                    // 文件已存在
                }
            } else if (msg?.getElemType() == V2TIMMessage.V2TIM_ELEM_TYPE_FILE) { // 文件消息
                // 接收端收到文件消息后，我们推荐您调用 SDK 的 downloadFile 将文件下载到本地，再获取本地文件展示。
                //为了避免重复下载，节省资源，我们推荐您将 V2TIMFileElem 对象的 uuid 属性值设置到文件的下载路径中，作为文件的标识。
                val v2TIMFileElem = msg.getFileElem()
                // 文件 ID,内部标识，可用于外部缓存 key
                val uuid = v2TIMFileElem.getUUID()
                // 文件名称
                val fileName = v2TIMFileElem.getFileName()
                // 文件大小
                val fileSize = v2TIMFileElem.getFileSize()
                // 设置文件路径，这里可以用 uuid 作为标识，避免重复下载
                val filePath = "/sdcard/im/file/" + "myUserID" + uuid
                val file = File(filePath)
                if (!file.exists()) {
                    v2TIMFileElem.downloadFile(filePath, object : V2TIMDownloadCallback {
                        override fun onProgress(progressInfo: V2ProgressInfo?) {
                            // 下载进度回调：已下载大小 v2ProgressInfo.getCurrentSize()；总文件大小 v2ProgressInfo.getTotalSize()
                        }

                        override fun onError(code: Int, desc: String?) {
                            // 下载失败
                        }

                        override fun onSuccess() {
                            // 下载完成
                        }
                    })
                } else {
                    // 文件已存在
                }
            } else if (msg?.getElemType() == V2TIMMessage.V2TIM_ELEM_TYPE_LOCATION) {// 地理位置消息
                // 接收到地理位置消息后，接收方可直接从 V2TIMLocationElem 中解析出经纬度信息。
                val v2TIMLocationElem = msg.getLocationElem()
                // 地理位置信息描述
                val desc = v2TIMLocationElem.getDesc()
                // 经度
                val longitude = v2TIMLocationElem.getLongitude()
                // 纬度
                val latitude = v2TIMLocationElem.getLatitude()
            } else if (msg?.getElemType() == V2TIMMessage.V2TIM_ELEM_TYPE_FACE) {   // 表情消息
                // SDK 仅为表情消息提供消息透传的通道，消息内容字段参考 V2TIMFaceElem (Java / Swift / Objective-C / C++) 定义。其中 index 和 data 的内容由客户自定义。
                //示例：
                //发送方可设置 index = 1, data = "x12345"，表示 “微笑” 表情。
                //接收方收到表情消息后解析出 1 和 "x12345"，按照预设的规则将其展示为 “微笑” 表情。

                val v2TIMFaceElem = msg.getFaceElem()
                // 表情所在的位置
                val index = v2TIMFaceElem.getIndex()
                // 表情自定义数据
                val data = v2TIMFaceElem.getData()
            } else if (msg?.isBroadcastMessage == true) {// 收到了广播消息
                // 您只能调用 REST API 直播群广播消息 向同一个 AppID 下面所有的直播群发送广播消息，所有直播群在线群成员均能收到此消息。
                //SDK 不能发送广播消息，只能接收来自于 REST API 的消息。
                //接收消息依然是在上文所述的 onRecvNewMessage 通知里。您可以在收到消息后，根据消息的 isBroadcastMessage 判断该消息是否是广播消息。
            }
        }



        // C2C 对端用户会话已读通知（对端用户调用 markC2CMessageAsRead，自己会收到该通知）
        override fun onRecvC2CReadReceipt(receiptList: List<V2TIMMessageReceipt?>?) {
            super.onRecvC2CReadReceipt(receiptList)
        }

        // 消息已读回执通知（如果自己发送的消息支持已读回执，消息接收端调用 sendMessageReadReceipts，自己会收到该通知）
        override fun onRecvMessageReadReceipts(receiptList: List<V2TIMMessageReceipt?>?) {
            super.onRecvMessageReadReceipts(receiptList)
        }

        // 收到消息撤回的通知
        override fun onRecvMessageRevoked(msgID: String?, operateUser: V2TIMUserFullInfo?, reason: String?
        ) {
            super.onRecvMessageRevoked(msgID, operateUser, reason)
        }

        // 消息内容被修改
        override fun onRecvMessageModified(msg: V2TIMMessage?) {
            super.onRecvMessageModified(msg)
        }

    } }


    /**
     * 添加监听器
     * 接收方调用 addAdvancedMsgListener 添加高级消息监听器。
     * 一般建议在比较靠前的时间点调用，例如聊天消息界面初始化后，确保 App 能及时收到消息。
     */

    fun registerSimpleMsgReceiver(){
        V2TIMManager.getMessageManager().addAdvancedMsgListener(advancedMsgListener);
    }

    /**
     * 如果想停止接收消息，接收方可调用 removeAdvancedMsgListener 移除高级消息监听器。
     *
     */
    fun unRegisterSimpleMsgReceiver() {
        V2TIMManager.getMessageManager().removeAdvancedMsgListener(advancedMsgListener);
    }
}