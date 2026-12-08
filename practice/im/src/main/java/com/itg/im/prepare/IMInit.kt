package com.itg.im.prepare

import com.itg.im.IM
import com.tencent.imsdk.v2.V2TIMManager

class IMInit {

    fun init(){
        V2TIMManager.getInstance().initSDK(IM.imConfig.application, IM.imConfig.SDKAppID,null)
    }

}