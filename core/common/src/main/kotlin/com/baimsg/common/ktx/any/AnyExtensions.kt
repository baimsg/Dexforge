package com.baimsg.common.ktx.any

import java.nio.charset.Charset

/**
 * Create by Baimsg on 2024/11/13
 *
 */
public inline val <T : Any> T.simpleName: String get() = this.javaClass.kotlin.simpleName ?: "Unknown"

public inline val <T : Any> T.name: String get() = this.javaClass.name

public fun Any?.isNull(): Boolean = this == null

public fun Any?.asString(): String = when (this) {
    is String -> this
    is ByteArray -> String(this)
    else -> this.toString()
}

public fun Any.asByteArray(charset: Charset = Charsets.UTF_8): ByteArray = when (this) {
    is ByteArray -> this
    is String -> toByteArray()
    else -> toString().toByteArray(charset)
}

/**
 * 挂起的 apply 函数
 */
public suspend fun <T> T.applyAsync(block: suspend T.() -> Unit): T {
    block()
    return this
}

/**
 * 挂起的 also 函数
 */
public suspend inline fun <T> T.alsoAsync(crossinline block: suspend (T) -> Unit): T {

    block(this)
    return this
}

/**
 * 挂起的 let 函数
 */
public suspend inline fun <T, R> T.letAsync(crossinline block: suspend (T) -> R): R {
    return block(this)
}
