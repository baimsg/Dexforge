package com.baimsg.ui.navigation.screen.element

import com.baimsg.ui.sharedelements.SharedTransitionKey

/**
 * 应用信息相关页面使用的共享元素 key
 *
 * [packageName] 用于区分不同应用，[elementType] 用于区分同一应用中的图标、标题、背景等元素
 */
public data class AppSharedTransitionKey(
    /** 应用包名 */
    val packageName: String,
    /** 参与共享元素动画的具体元素类型 */
    val elementType: ElementType
) : SharedTransitionKey {
    /** 应用详情共享元素的元素类型 */
    public enum class ElementType {
        /** 背景或容器区域 */
        Background,
        /** 应用图标 */
        IconImage,
        /** 应用名称 */
        AppName,
        /** 包名文本 */
        PackageName,
        /** 版本信息文本 */
        Version,
    }
}
