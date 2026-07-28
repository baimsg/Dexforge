package com.baimsg.common.ktx.any

import java.nio.charset.Charset

/**
 * Create by Baimsg on 2024/11/14
 *
 */

/**
 * 16进制转字符串
 */
public fun Any.hexToString(charset: Charset = Charsets.UTF_8): String =
    String(hexToBytes(), charset = charset)

/**
 * 16进制转字节数组
 */
public fun Any.hexToBytes(): ByteArray = asString().run {
    require(length % 2 == 0) { "Unexpected hex string: $this" }
    val result = ByteArray(length / 2)
    for (i in result.indices) {
        val d1 = decodeHexDigit(this[i * 2]) shl 4
        val d2 = decodeHexDigit(this[i * 2 + 1])
        result[i] = (d1 + d2).toByte()
    }
    result
}

/**
 * 转换成16进制数据
 */
public fun Any.toHexString(hasSpace: Boolean = false): String = buildString {
    for (i in this@toHexString.asByteArray()) {
        if (hasSpace && this.isNotBlank()) append(" ")
        append(String.format("%02X", i))
    }
}

/**
 * ByteArray 转16进制字符串（性能比较高）
 * @param hasSpace 是否有空格
 */
public fun Any.toHexStringEfficient(hasSpace: Boolean = false): String {
    val bytes = this.asByteArray()
    val sb = StringBuilder(bytes.size * 2)
    for (byte in bytes) {
        if (sb.isNotBlank() && hasSpace) sb.append(" ")
        sb.append(HEX_DIGITS[byte.toInt() ushr 4 and 0xf])
        sb.append(HEX_DIGITS[byte.toInt() and 0xf])
    }
    return sb.toString()
}

private val HEX_DIGITS = charArrayOf(
    '0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'
)

private fun decodeHexDigit(c: Char): Int {
    return when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> throw IllegalArgumentException("Unexpected hex digit: $c")
    }
}

