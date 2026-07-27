package com.baimsg.android.settings

import android.os.Process
import androidx.annotation.StringDef

/**
 * Create by Baimsg on 2024/5/8
 *
 **/
public object Ops {

    @StringDef(MODE_AUTO, MODE_ROOT, MODE_NO_ROOT)
    @Retention(AnnotationRetention.SOURCE)
    public annotation class Mode

    public const val MODE_AUTO: String = "auto"
    public const val MODE_ROOT: String = "root"
    public const val MODE_NO_ROOT: String = "no-root"

    public const val STATUS_SUCCESS: Int = 0
    public const val STATUS_FAILURE: Int = 1

    public var ROOT_UID: Int = 0
    public var SHELL_UID: Int = 2000
    public var PHONE_UID: Int = Process.PHONE_UID
    public var SYSTEM_UID: Int = Process.SYSTEM_UID


    public var workingUid: Int = Process.myUid()

    private val sDirectRoot = false // AM has root AND that root is being used

    public fun isWorkingUidRoot(): Boolean = workingUid == ROOT_UID


}