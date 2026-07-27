package com.baimsg.ui.toast

import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.collections.iterator

/**
 * 监听 toast 状态，在添加/更新 toast 时显示/更新，为空时关闭.
 *
 * 这就需要读取块中的[State]值，而不是正常的值.
 */
@JvmName("listenToState")
public suspend inline fun ToasterState.listen(crossinline readStateBlock: () -> Toast?) {
    listen(snapshotFlow { readStateBlock() })
}

/**
 * 监听 Toast 集合状态，在添加/更新 Toast 时显示/更新，在删除 Toast 时关闭 Toast.
 *
 * 这就需要读取块中的[State]值，而不是正常的值.
 */
@JvmName("listenToStateMany")
public suspend inline fun ToasterState.listenMany(crossinline readStateBlock: () -> Iterable<Toast>) {
    listenMany(snapshotFlow { readStateBlock() })
}

/**
 * 监听 Toast 流，在添加/更新 Toast 时显示/更新，在流发出 null 时关闭.
 */
@JvmName("listenToFlow")
public suspend fun ToasterState.listen(flow: Flow<Toast?>) {
    val mapped = flow.map { if (it != null) listOf(it) else emptyList() }
    listenMany(flow = mapped)
}

/**
 * 监听 Toast 收集流程，在添加/更新 Toast 时显示/更新，在删除 Toast 时关闭.
 */
@JvmName("listenToFlowMany")
public suspend fun ToasterState.listenMany(flow: Flow<Iterable<Toast>>) {
    var previousMap = mutableMapOf<Any, Toast>()
    flow.collect { newList ->
        // 追加或更新
        val newMap = mutableMapOf<Any, Toast>()
        for (toast in newList) {
            newMap[toast.id] = toast
            val previous = previousMap[toast.id]
            if (previous == null || toast != previous) {
                show(toast)
            }
        }
        // 移除
        for ((id, _) in previousMap) {
            if (!newMap.contains(id)) {
                dismiss(id)
            }
        }
        previousMap = newMap
    }
}
