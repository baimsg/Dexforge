package com.baimsg.common.ktx.string

import android.util.Base64
import com.baimsg.common.ktx.any.decodeBase64Bytes
import com.baimsg.common.ktx.any.encodeBase64String
import com.baimsg.common.ktx.coroutines.executeSafe
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.Charset

/**
 * Create by Baimsg on 2024/11/13
 *
 */
public fun String.urlEncode(character: Charset = Charsets.UTF_8): String = executeSafe({
    URLEncoder.encode(this, character.name())
}) { this }

public fun String.urlDecode(character: Charset = Charsets.UTF_8): String = executeSafe({
    URLDecoder.decode(this, character.name())
}) { this }

public fun String.isUrl(): Boolean = startsWith("http://") || startsWith("https://")

public fun String.toLink(isHttps: Boolean = true): String = buildString {
    if (this@toLink.startsWith("http")) {
        append(this@toLink)
    } else {
        append(if (isHttps) "https://" else "http://")
        append(this@toLink)
    }
}

public inline fun <reified T> String.base64StringToObject(flag: Int = Base64.NO_WRAP): T? {
    ByteArrayInputStream(decodeBase64Bytes(flag = flag)).use { stream ->
        ObjectInputStream(stream).use {
            return it.readObject() as? T
        }
    }
}

public fun Serializable.objectToBase64String(flag: Int = Base64.NO_WRAP): String {
    ByteArrayOutputStream().use { bos ->
        ObjectOutputStream(bos).use {
            it.writeObject(this)
            return bos.toByteArray().encodeBase64String(flag = flag)
        }
    }
}

/**
 * 显示指定长度内容
 * @param limit 指定长度
 * @param ellipsize 结尾符号
 */
public fun CharSequence.truncate(limit: Int, ellipsize: String = "..."): CharSequence {
    if (length > limit) {
        return substring(0, limit) + ellipsize
    }
    return this
}

/**
 * 每4个字符一个空格分割
 */
public fun String.addSpaceAfterEvery4Chars(): String = replace("....".toRegex(), "$0 ")

/**
 * 每3个字符一个空格分割
 */
public fun String.addSpaceAfterEvery3Chars(): String = replace("...".toRegex(), "$0 ")

/**
 * 包含字母
 */
public val String.containsLetters: Boolean get() = matches(".*[a-zA-Z].*".toRegex())

/**
 * 包含数字
 */
public val String.containsNumbers: Boolean get() = matches(".*[0-9].*".toRegex())

/**
 * 没有数字
 */
public fun String.noNumbers(): Boolean = matches(Regex(".*\\d.*"))

/**
 * 只有数字
 */
public fun String.onlyNumbers(): Boolean = !matches(Regex("\\d+"))

/**
 * 全是大写
 */
public fun String.allUpperCase(): Boolean = uppercase() != this

/**
 * 全是小写
 */
public fun String.allLowerCase(): Boolean = lowercase() != this

/**
 * 至少一个小写
 */
public fun String.atLeastOneLowerCase(): Boolean = matches(Regex("[A-Z0-9]+"))

/**
 * 至少一个大写
 */
public fun String.atLeastOneUpperCase(): Boolean = matches(Regex("[a-z0-9]+"))

/**
 * 至少一个数字
 */
public fun String.atLeastOneNumber(): Boolean = !matches(Regex(".*\\d.*"))

/**
 * 以数字开头
 */
public fun String.startsWithNonNumber(): Boolean = Character.isDigit(this[0])

/**
 * 无特殊字符
 */
public fun String.noSpecialCharacter(): Boolean = !matches(Regex("[A-Za-z0-9]+"))

/**
 * 至少一个特殊字符
 */
public fun String.atLeastOneSpecialCharacter(): Boolean = matches(Regex("[A-Za-z0-9]+"))


public fun String.Companion.empty(): String = ""
public fun String?.orEmpty(defaultValue: String = String.empty()): String = this ?: defaultValue
