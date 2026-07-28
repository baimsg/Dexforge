package com.baimsg.ui.overlay

import kotlin.annotation.AnnotationRetention.BINARY


/**
 * [ReadOnlyOverlayApi] 是一个 Opt-in 注解，标记该 API 是 Overlay 系统内部或只读版本
 * 
 * 标注了此注解的 API 通常不建议在应用层直接实现或修改，主要用于内部管理或特定的读取场景
 */
@RequiresOptIn
@Retention(BINARY)
public annotation class ReadOnlyOverlayApi