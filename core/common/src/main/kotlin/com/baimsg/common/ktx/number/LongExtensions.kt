package com.baimsg.common.ktx.number

import java.text.DecimalFormat

/**
 * Create by Baimsg on 2025/5/6
 *
 */

/**
 * 转换文件大小/bit
 */
public fun Int.toFileSize(): String = toLong().toFileSize()

public fun Long.toFileSize(): String {
    val bytes = StringBuffer()
    val format = DecimalFormat("###.0")
    val size = this
    when {
        size <= 0 -> bytes.append("0B")
        size >= 1024 * 1024 * 1024 -> bytes.append(
            format.format(size / (1024.0 * 1024.0 * 1024.0))
        ).append("GB")

        size >= 1024 * 1024 -> bytes.append(
            format.format(size / (1024.0 * 1024.0))
        ).append("MB")

        size >= 1024 -> bytes.append(format.format(size / 1024.0)).append("KB")
        else -> bytes.append(size).append("B")
    }
    return bytes.toString()
}


/**
 * 转换(分:秒)格式
 * @param isSecond 是否是秒为单位
 */
public fun Long.translateTime(isSecond: Boolean = true): String {
    val time = if (isSecond) this else this / 1000
    val hh = time / 3600
    val mm = time % 3600 / 60
    val ss = time % 3600 % 60
    val sb = StringBuilder()
    val s = "%02d"
    if (hh != 0L) sb.append("$s:".format(hh))
    if (mm != 0L) sb.append("$s:".format(mm))
    sb.append(s.format(ss))
    return sb.toString()
}