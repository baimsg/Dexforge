package com.baimsg.common.ktx.context

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Create by Baimsg on 2025/2/12
 *
 */
public inline fun <reified T : Activity> Context.findActivityOrNull(): T? {
    var context = this
    while (context is ContextWrapper) {
        if (context is T) return context
        context = context.baseContext
    }
    return null
}

public inline fun <reified T : Activity> Context.findActivity(): T =
    findActivityOrNull<T>() ?: error("${T::class.simpleName} not found. Unknown error.")