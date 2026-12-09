package com.itg.im.prepare

import android.util.Log
import com.tencent.imsdk.v2.V2TIMCallback
import com.tencent.imsdk.v2.V2TIMManager

class ImLogin {

    private var isLoginSuccess: Boolean = false

    /**
     * @param userID 登录用户唯一标识
     * @param userSig 登录票据 由您的业务服务器进行计算以保证安全。计算方法请参考 UserSig 后台 API。
     *
     * 您需要在以下场景调用 login 接口：
     * 1. App 启动后首次使用 IM SDK 的功能。
     * 2. 登录时票据过期：login 接口的回调会返回 ERR_USER_SIG_EXPIRED（6206） 或 ERR_SVR_ACCOUNT_USERSIG_EXPIRED（70001） 错误码，此时请您生成新的 userSig 重新登录。
     * 3. 在线时票据过期：用户在线期间也可能收到 onUserSigExpired(Java / Swift / Objective-C / C++) 回调，此时需要您生成新的 userSig 并重新登录。
     * 4. 在线时被踢下线：用户在线情况下被踢，IM SDK 会通过 onKickedOffline(Java / Swift / Objective-C / C++) 回调通知给您，此时可以在 UI 提示用户，并调用 login 重新登录。
     * 5. 离线时被踢下线：用户离线情况下被踢，重新上线时默认会登录成功。如果需要返回离线被踢的错误码 ERR_LOGIN_KICKED_OFF_BY_OTHER（6208）需要在控制台单独开启接收被踢离线状态开关。
     *
     * 以下场景无需调用 login 接口:
     * 1. 用户的网络断开并重新连接后，不需要调用 login 函数，IM SDK 会自动上线。
     * 2. 当一个登录过程在进行时，不需要进行重复登录。
     *
     * 注意：
     * 1. 调用 IM SDK 接口成功登录后，将会开始计算 DAU，请根据业务场景合理调用登录接口，避免出现 DAU 过高的情况。
     * 2. 在一个 App 中，IM SDK 不支持多个账号同时在线，如果同时登录多个账号，只有最后登录的账号在线。
     */
    fun loginIm(userID: String, userSig: String) {
        V2TIMManager.getInstance().login(userID, userSig, object : V2TIMCallback {
            override fun onSuccess() {
                isLoginSuccess = true
                Log.i("imsdk", "success");
            }

            override fun onError(code: Int, desc: String?) {
                // 如果返回以下错误码，表示使用 UserSig 已过期，请您使用新签发的 UserSig 进行再次登录。
                // 1. ERR_USER_SIG_EXPIRED（6206）
                // 2. ERR_SVR_ACCOUNT_USERSIG_EXPIRED（70001）
                // 注意：其他的错误码，请不要在这里调用登录接口，避免 IM SDK 登录进入死循环。
                Log.i("imsdk", "failure, code:" + code + ", desc:" + desc);
                isLoginSuccess = false
            }

        })
    }

    /**
     * 在登录成功后，通过调用getLoginUser 获取登录用户 UserID。
     * 如果登录失败，获取的登录用户 UserID 为空。
     */
    fun getImUserId(): String {
        if (isLoginSuccess) {
            return V2TIMManager.getInstance().loginUser;
        }
        return ""
    }

    /**
     * 通过调用getLoginStatus 获取登录状态，如果用户已经处于已登录和登录中状态，
     * 请勿再频繁调用登录接口登录。IM SDK 支持的登录状态，如下表所示：
     * 1. V2TIM_STATUS_LOGINED：已登录。
     * 2. V2TIM_STATUS_LOGINING：登录中。
     * 3. V2TIM_STATUS_LOGOUT：无登录。
     */
    fun getLoginStatus() = V2TIMManager.getInstance().loginStatus

    //已登录
    fun isLogined(): Boolean = getLoginStatus() == V2TIMManager.V2TIM_STATUS_LOGINED

    //无登录
    fun isLogout(): Boolean = getLoginStatus() == V2TIMManager.V2TIM_STATUS_LOGINING

    //登录中
    fun isLogining(): Boolean = getLoginStatus() == V2TIMManager.V2TIM_STATUS_LOGOUT
}