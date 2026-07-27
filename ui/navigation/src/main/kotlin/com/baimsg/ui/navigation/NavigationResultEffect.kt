package com.baimsg.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import io.github.irgaly.navigation3.resultstate.LocalNavigationResultConsumer
import io.github.irgaly.navigation3.resultstate.SerializableNavigationResultKey
import io.github.irgaly.navigation3.resultstate.getResultState
import kotlinx.serialization.json.Json
import org.koin.compose.koinInject

/**
 * 监听指定导航结果并在收到后消费它
 *
 * 该组件封装 `navigation3-result-state` 的读取、反序列化和清理流程结果只要被成功读取并传给
 * [onResult]，就会立即从 [LocalNavigationResultConsumer] 清除，避免配置变更后重复消费
 *
 * @param key 需要监听的可序列化结果 key
 * @param onResult 收到结果后的挂起回调
 */
@Composable
public fun <T> NavigationResultEffect(
    key: SerializableNavigationResultKey<T>,
    onResult: suspend (T) -> Unit
) {
    val json = koinInject<Json>()
    val resultConsumer = LocalNavigationResultConsumer.current
    val currentOnResult by rememberUpdatedState(onResult)
    val navigationResult by remember(resultConsumer) {
        resultConsumer.getResultState(key, json)
    }
    LaunchedEffect(navigationResult) {
        val result = navigationResult
        if (result != null) {
            val screenResult = result.getResult()
            currentOnResult(screenResult)
            resultConsumer.clearResult(result.resultKey)
        }
    }
}
