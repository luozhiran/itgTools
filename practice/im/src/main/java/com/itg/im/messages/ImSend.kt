package com.itg.im.messages

import com.itg.im.messages.sendMsg.CustomMsg
import com.itg.im.messages.sendMsg.RichTextMsg
import com.itg.im.messages.sendMsg.TextMsg

/**
 * 发送消息方法在核心类 V2TIMManager 和 V2TIMMessageManager中。
 * 支持发送文本、自定义、富媒体消息，消息类型都是 V2TIMMessage。
 * V2TIMMessage 中可以携带 V2TIMElem 的不同类型子类，表示不同类型的消息。
 *
 *  单聊、群聊消息，单条消息最大长度限制为 12K。
 *
 *  单聊消息：客户端发送单聊消息无限制；REST API 发送有频率限制，可查看相应接口的文档。
 *  群聊消息：每个群限 40 条/秒（针对所有群类型、所有平台接口）。不同群内发消息，限频互不影响。
 *
 *  发送文件消息时，SDK 最大支持发送单个文件大小为 100MB。
 *
 *
 *说明：
 * 消息数量超过限制后，后台优先下发优先级相对较高的消息，同等优先级的消息随机排序。如果同一秒内高优先级消息总数超过 40 条/秒，高优先级消息也会被抛弃。
 * 被频控限制的消息，不会下发，不会存入历史消息，但会给发送人返回成功，会触发 群内发言之前回调，但不会触发 群内发言之后回调。
 * REST API 发送群组消息接口调用限频默认为 200次/秒，与上述 “每个群发送消息限 40 条/秒” 是不同概念，请区分开。
 */
class ImSend {


    /**
     * 发送文本消息
     */
    private val textMsg: TextMsg by lazy { TextMsg() }


    /**
     * 发送自定义消息
     */
    private val customMsg: CustomMsg by lazy { CustomMsg() }


    /**
     * 发送富媒体消息
     */
    private val richTextMsg: RichTextMsg by lazy { RichTextMsg() }
}