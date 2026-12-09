package com.itg.im.messages

import com.itg.im.messages.receiverMsg.AdvancedReceiver
import com.itg.im.messages.receiverMsg.SimpleReceiver
import com.tencent.imsdk.v2.V2TIMGroupMemberInfo
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMSimpleMsgListener
import com.tencent.imsdk.v2.V2TIMUserInfo

/**
 * 功能描述
 * 通过 addSimpleMsgListener 监听接收文本、自定义消息，相关回调在 V2TIMSimpleMsgListener 协议中定义。
 * 通过 addAdvancedMsgListener 监听接收所有类型消息（文本、自定义、富媒体消息），相关回调在 V2TIMAdvancedMsgListener 协议中定义。
 */


/**
 * 设置消息监听器
 *  SDK 提供了 2 种消息监听器，简单消息监听器 V2TIMSimpleMsgListener 和高级消息监听器 V2TIMAdvancedMsgListener。
 *      两者的区别在于:
 *          简单消息监听器只能接收文本、自定义消息。如果您的业务只需要这两种消息，可以仅使用简单消息监听器。
 *          高级消息监听器可以接收所有类型的消息。如果您的业务还需要支持富媒体、合并消息等其他类型，请使用高级消息监听器。
 *
 * 注意：
 * addSimpleMsgListener 和 addAdvancedMsgListener 请使用其中之一，切勿混用，以免产生不可预知的逻辑 bug。
 * 如果想要正常接收下面各种类型的消息，必须先添加消息监听器，否则无法正常接收。
 *
 */

class ImReceiver {

    private val simpleReceiver: SimpleReceiver by lazy { SimpleReceiver() }

    private val advancedReceiver: AdvancedReceiver by lazy { AdvancedReceiver() }

}