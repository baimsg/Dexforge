package com.baimsg.common.ktx.any

import android.util.Base64
import java.nio.charset.Charset

/**
 * Create by Baimsg on 2024/11/14
 *
 */

/**
 * 编码base64
 * @param flag 编码类型
 * @param charset 字符类型
 * @return 字符串
 */
public fun Any.encodeBase64String(flag: Int = Base64.NO_WRAP, charset: Charset = Charsets.UTF_8): String =
    String(encodeBase64bytes(flag), charset = charset)

/**
 * 编码base64
 * @param flag 编码类型
 * @return 字节数组
 */
public fun Any.encodeBase64bytes(flag: Int = Base64.NO_WRAP): ByteArray =
    Base64.encode(asByteArray(), flag)

/**
 * 解码base64
 * @param flag 编码类型
 * @param charset 字符类型
 * @return 字符串
 */
public fun Any.decodeBase64String(flag: Int = Base64.NO_WRAP, charset: Charset = Charsets.UTF_8): String =
    String(decodeBase64Bytes(flag), charset = charset)

/**
 * 解码base64
 * @param flag 编码类型
 * @return 字节数组
 */
public fun Any.decodeBase64Bytes(flag: Int = Base64.NO_WRAP): ByteArray =
    Base64.decode(asByteArray(), flag)
