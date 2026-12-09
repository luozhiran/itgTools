package com.itg.im.prepare

import com.itg.im.IM
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMSDKListener
import com.tencent.imsdk.v2.V2TIMUserFullInfo

/**
 * 使用imsdk的前置配置
 */
class IMInit {
    // SDK 初始化后，会通过 V2TIMSDKListener 抛出一些事件，例如连接状态、登录票据过期等。
    // 调用 addIMSDKListener接口添加 SDK 事件监听器，在对应回调中做一些逻辑处理。V2TIMSDKListener 相关回调如下表所示：
    private val sdkListener: V2TIMSDKListener by lazy {
        object : V2TIMSDKListener() {

            // 正在连接到腾讯云服务器,适合在 UI 上展示 “正在连接” 状态。
            override fun onConnecting() {
                super.onConnecting()
            }

            // 已经成功连接到腾讯云服务器
            override fun onConnectSuccess() {
                super.onConnectSuccess()
            }

            //连接腾讯云服务器失败,提示用户当前网络连接不可用。
            override fun onConnectFailed(code: Int, error: String?) {
                super.onConnectFailed(code, error)
            }

            // 当前用户被踢下线,此时可以 UI 提示用户 “您已经在其他端登录了当前账号，是否重新登录？”
            override fun onKickedOffline() {
                super.onKickedOffline()
            }

            // 登录票据已经过期,请使用新签发的 UserSig 进行登录。
            override fun onUserSigExpired() {
                // 如果收到 onUserSigExpired 回调，说明您登录用的 UserSig 票据已经过期，
                // 请使用新签发的 UserSig 进行重新登录。如果继续使用过期的 UserSig，
                // 会导致 IM SDK 登录进入死循环。
                super.onUserSigExpired()
            }

            // 当前用户的资料发生了更新,可以在 UI 上更新自己的头像和昵称。
            override fun onSelfInfoUpdated(info: V2TIMUserFullInfo?) {
                super.onSelfInfoUpdated(info)
            }
        }
    }


    /**
     * 初始化 imsdk
     */
    fun initSDK() {
        V2TIMManager.getInstance().addIMSDKListener(sdkListener)
        // 初始化 IM SDK，调用这个接口后，可以立即调用登录接口。
        V2TIMManager.getInstance()
            .initSDK(IM.imConfig.application, IM.imConfig.SDKAppID, IM.imConfig.v2TIMSDKConfig)
    }

    /**
     * 反初始化
     * 普通情况下，如果您的应用生命周期跟 IM SDK 生命周期一致，退出应用前可以不进行反初始化。
     * 但有些特殊场景，例如您只在进入特定界面后才初始化 IM SDK，退出界面后不再使用，可以对 IM SDK 进行反初始化。
     * 反初始化需要操作 2 步：
     * 1. 如果您前面调用了 addIMSDKListener 添加了 SDK 监听器，此时请调用 removeIMSDKListener 移除 SDK 监听器。
     * 2. 调用反初始化接口 unInitSDK
     */
    fun unInitSDK() {
        // 移除 V2TIMSDKListener 的事件监听器，sdkListener 是 V2TIMSDKListener 的实现类
        V2TIMManager.getInstance().removeIMSDKListener(sdkListener);
        // 反初始化 SDK
        V2TIMManager.getInstance().unInitSDK();
    }

}