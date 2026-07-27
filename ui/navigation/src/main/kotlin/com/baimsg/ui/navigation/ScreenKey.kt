package com.baimsg.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.baimsg.ui.navigation3.NavKeyEntry
import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

/**
 *
 * 该注解不是 Nav3 metadata，而是依赖注入层的标识；shared 模块会通过它拿到
 * `rememberNavigator(startKey = ...)` 的起始 key
 */
public object StartNavigationKey

/**
 *
 * 这是业务模块最常用的 entry 注册入口它把三个职责合并在一个固定模板里：
 *
 * - 通过 [clazzContentKey] 生成 Nav3 的 contentKey，用于 scene 身份判断和共享元素匹配
 * - 通过 [metadata] 给 scene strategy 或 decorator 注入附加语义，例如 pane 归属、动画参数
 *
 * 注意：[metadata] 是在 entry 注册时绑定的，不会随着业务 route wrapper 自动携带
 * 如果某个 NavKey 需要进入 pane scene，必须在对应 `entryScreen` 里显式传入 pane metadata
 *
 * @param clazzContentKey 指定 Nav3 contentKey；默认使用 NavKey 类名，适合页面级动画匹配
 * @param metadata 注入给 NavEntry 的 metadata，例如 pane scene、bottom sheet、动画偏好
 * @param content 页面的 Compose UI 实现
 */
public inline fun <reified T : NavKey> EntryProviderScope<NavKey>.entryScreen(
    noinline clazzContentKey: (key: @JvmSuppressWildcards T) -> Any = {
        it::class.qualifiedName ?: it.toString()
    },
    metadata: Map<String, Any> = emptyMap(),
    noinline content: @Composable (T) -> Unit,
) {
    entry<T>(
        clazzContentKey = clazzContentKey,
        metadata = metadata,
    ) {
        content(it)
    }
}

/**
 * 把具体 NavKey serializer 转成 shell 统一收集的多态 serializer pair
 *
 * Kotlin 泛型无法直接把 `KSerializer<T>` 当成 `KSerializer<NavKey>` 使用，因此这里集中处理
 * 受控强转调用方只应传入当前 reified 类型自己的 serializer
 */
@Suppress("UNCHECKED_CAST")
public inline fun <reified T : NavKey> KSerializer<T>.asEntry(): NavKeyEntry =
    (T::class as KClass<NavKey>) to (this as KSerializer<NavKey>)