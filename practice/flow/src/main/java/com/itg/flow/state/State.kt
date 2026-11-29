package com.itg.flow.state


sealed interface UserState {
    data object Loading: UserState  // 加载中
    data class  Success(val user: String): UserState // 成功，携带数据
    data class Error(val throwable: Throwable): UserState // 失败，携带异常
}
