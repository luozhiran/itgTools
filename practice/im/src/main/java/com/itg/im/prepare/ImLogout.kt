package com.itg.im.prepare

import android.util.Log
import com.tencent.imsdk.v2.V2TIMCallback
import com.tencent.imsdk.v2.V2TIMManager


class ImLogout {

    /**
     * 通情况下，如果您的应用生命周期跟 IM SDK 生命周期一致，退出应用前可以不登出，直接退出即可。
     * 但有些特殊场景，例如您只在进入特定界面后才使用 IM SDK，退出界面后不再使用，此时可以调用logout接口登出SDK,
     * 登出成功后，不会再收到其他人发送的新消息。
     * 注意这种情况下，登出成功后还需要调 unInitSDK对 SDK 进行反初始化。
     *
     * 账号切换：
     * 如果您希望在应用中实现账号切换的需求，只需要每次切换账号时调用 login 即可。
     * 例如已经登录了 alice，现在要切换到 bob，只需要直接 login bob 即可。login bob 前无需调用 logout alice，IM SDK 内部会自动处理。
     */
    fun logout(){
        V2TIMManager.getInstance().logout(object : V2TIMCallback {
            override fun onSuccess() {
                Log.i("imsdk", "success")
            }

            override fun onError(code: Int, desc: String?) {
                Log.i("imsdk", "failure, code:" + code + ", desc:" + desc)
            }
        })
    }

}