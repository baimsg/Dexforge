package com.baimsg.android.users

import android.annotation.UserIdInt
import android.content.Context
import android.os.IUserManager
import android.os.Process
import android.os.UserHandle
import android.os.UserHandleHidden
import com.baimsg.android.compat.ManifestCompat
import com.baimsg.android.ipc.LocalServices
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.log.logW
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid10
import java.util.Collections

/**
 * Android 多用户查询与特权 UID 获取工具类（Users Manager）。
 */
public object Users {

    private val sUserInfoList: MutableList<UserInfo> = Collections.synchronizedList(mutableListOf())

    @Volatile
    private var sUnprivilegedMode = false

    /**
     * 获取所有用户列表。
     * 若在非 Root 或特权受限环境（如小米澎湃OS/MIUI）下无 MANAGE_USERS / CREATE_USERS 权限，
     * 自动回退至单用户兜底（User 0 / 当前主用户），确保不会返回空列表导致扫描逻辑跳过。
     */
    public fun getAllUsers(): List<UserInfo> {
        synchronized(sUserInfoList) {
            if (sUserInfoList.isEmpty() || sUnprivilegedMode) {
                val userManager = runCatching {
                    IUserManager.Stub.asInterface(ProxyBinder.getService(Context.USER_SERVICE))
                }.getOrNull()

                if (userManager != null && (
                    SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.Permission.MANAGE_USERS) ||
                    SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.Permission.CREATE_USERS)
                )) {
                    if (sUnprivilegedMode) {
                        sUnprivilegedMode = false
                        sUserInfoList.clear()
                    }
                    var userInfoList: List<android.content.pm.UserInfo> = emptyList()
                    runCatching {
                        userInfoList = userManager.getUsers(true)
                    }.onFailure {
                        if (isAtLeastAndroid10) {
                            runCatching {
                                userInfoList = userManager.getUsers(true, true, true)
                            }
                        }
                    }
                    sUserInfoList.addAll(userInfoList.map { it.asUserInfo() })
                }

                if (sUserInfoList.isEmpty()) {
                    sUnprivilegedMode = true
                    logD("Could not fetch list of users using privileged mode, falling back to no-root check")
                    if (userManager != null) {
                        runCatching {
                            userManager.getProfiles(
                                UserHandleHidden.getUserId(getSelfOrRemoteUid()), false
                            ).map { it.asUserInfo() }
                        }.onSuccess { profiles ->
                            sUserInfoList.addAll(profiles)
                        }.onFailure { e ->
                            logW("Failed to getProfiles from IUserManager: ${e.message}")
                        }
                    }
                }

                // 终极兜底：当在小米澎湃OS/MIUI或受限沙箱下运行导致用户列表依然为空时，
                // 保证至少返回当前主用户(User 0)，避免上层循环执行 0 次
                if (sUserInfoList.isEmpty()) {
                    val defaultUserId = runCatching { UserHandleHidden.myUserId() }.getOrDefault(0)
                    val currentHandle = runCatching { Process.myUserHandle() }.getOrNull()
                        ?: runCatching {
                            UserHandle::class.java.getConstructor(Int::class.javaPrimitiveType)
                                .newInstance(defaultUserId)
                        }.getOrNull()

                    if (currentHandle != null) {
                        sUserInfoList.add(
                            UserInfo(
                                userHandle = currentHandle,
                                id = defaultUserId,
                                name = "Owner"
                            )
                        )
                    }
                }
            }
            return sUserInfoList.toList()
        }
    }

    /**
     * 获取所有可用的用户 ID 数组，最少返回包含主用户 [0] 的数组。
     */
    public fun getAllUserIds(): IntArray {
        return getAllUsers().map { it.id }.ifEmpty { listOf(0) }.toIntArray()
    }

    /**
     * 兼容 AppManager 命名：获取所有可用用户 ID 数组。
     */
    public fun getUsersIds(): IntArray = getAllUserIds()

    public fun getUserHandle(@UserIdInt userId: Int): UserHandle? {
        synchronized(sUserInfoList) {
            for ((userHandle, id) in sUserInfoList) {
                if (id == userId) {
                    return userHandle
                }
            }
            val defaultUserId = runCatching { UserHandleHidden.myUserId() }.getOrDefault(0)
            return if (userId == defaultUserId) {
                runCatching { Process.myUserHandle() }.getOrNull()
                    ?: runCatching {
                        UserHandle::class.java.getConstructor(Int::class.javaPrimitiveType)
                            .newInstance(userId)
                    }.getOrNull()
            } else {
                runCatching {
                    UserHandle::class.java.getConstructor(Int::class.javaPrimitiveType)
                        .newInstance(userId)
                }.getOrNull()
            }
        }
    }

    /**
     * 获取当前环境的有效 UID：
     * 若已连接特权 [LocalServices]，则返回 Root UID (0)；否则返回应用自身沙箱的 UID。
     */
    public fun getSelfOrRemoteUid(): Int {
        val rootService = LocalServices.getService()
        if (rootService != null) {
            runCatching {
                return rootService.uid
            }
        }
        return runCatching { Process.myUid() }.getOrDefault(0)
    }
}
