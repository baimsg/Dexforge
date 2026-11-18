package com.baimsg.android.compat

import androidx.annotation.IntDef

/**
 * 存储管理器兼容常量与标志定义。
 *
 * 1:1 对标 AppManager 的 [StorageManagerCompat]。
 */
public object StorageManagerCompat {

    /**
     * Flag indicating that a disk space allocation request should be allowed to
     * clear up to all reserved disk space.
     */
    public const val FLAG_ALLOCATE_DEFY_ALL_RESERVED: Int = 1 shl 1

    /**
     * Flag indicating that a disk space allocation request should be allowed to
     * clear up to half of all reserved disk space.
     */
    public const val FLAG_ALLOCATE_DEFY_HALF_RESERVED: Int = 1 shl 2

    @IntDef(
        flag = true,
        value = [
            FLAG_ALLOCATE_DEFY_ALL_RESERVED,
            FLAG_ALLOCATE_DEFY_HALF_RESERVED,
        ]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class AllocateFlags
}
