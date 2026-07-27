package com.baimsg.common.ktx.coroutines

import com.baimsg.common.ktx.log.logE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Create by Baimsg on 2024/11/13
 *
 */

/**
 * 安全执行
 * @param block
 */
public inline fun <T, R> T.executeSafe(block: T.() -> R) {
    try {
        block()
    } catch (e: Exception) {
        (this ?: "executeSafe").logE(e.message)
        e.printStackTrace()
    }
}

/**
 * 安全执行并返回默认值
 * @param block
 * @param defaultValue
 */
public inline fun <T, R> T.executeSafe(
    block: T.() -> R,
    defaultValue: T.() -> R
): R {
    return try {
        block()
    } catch (e: Exception) {
        (this ?: "executeSafe").logE(e.message)
        e.printStackTrace()
        defaultValue()
    }
}

/**
 * 在UI线程执行
 */
public fun doOnUI(
    func: suspend () -> Unit,
): Job = CoroutineScope(Dispatchers.Main).launch {
    executeSafe { func() }
}

/**
 * 在UI线程执行
 */
public fun doOnIO(
    func: suspend () -> Unit,
): Job = CoroutineScope(Dispatchers.IO).launch {
    executeSafe { func() }
}

public fun CoroutineScope.launchOrThrow(
    context: CoroutineContext = EmptyCoroutineContext,
    start: CoroutineStart = CoroutineStart.DEFAULT,
    block: suspend CoroutineScope.() -> Unit,
): Job = launch(context, start, block).also {
    check(!it.isCancelled) {
        "launch failed. Job is already cancelled"
    }
}
