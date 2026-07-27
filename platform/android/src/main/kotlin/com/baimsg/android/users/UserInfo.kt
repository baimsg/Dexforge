package com.baimsg.android.users

import android.os.UserHandle
import android.os.UserHandleHidden
import dev.rikka.tools.refine.Refine

/**
 * Create by Baimsg on 2023/12/8
 *
 **/
public data class UserInfo(
    val userHandle: UserHandle,
    val id: Int,
    val name: String,
)

public fun android.content.pm.UserInfo.asUserInfo(): UserInfo = UserInfo(
    userHandle = userHandle, id = id, name = name ?: ""
)

public fun UserHandle.asUserInfo(name: String?): UserInfo {
    val id = Refine.unsafeCast<UserHandleHidden>(this).identifier
    return UserInfo(
        userHandle = this,
        id = Refine.unsafeCast<UserHandleHidden>(this).identifier,
        name = name ?: if (id == UserHandleHidden.myUserId()) "Main" else "Work"
    )
}


