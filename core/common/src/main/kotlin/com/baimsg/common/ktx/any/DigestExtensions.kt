package com.baimsg.common.ktx.any

import com.baimsg.common.ktx.any.type.AlgorithmName
import com.baimsg.common.ktx.coroutines.executeSafe
import java.security.MessageDigest

/**
 * Create by Baimsg on 2024/11/14
 *
 */
/**
 * 哈希算法
 * @param algorithm 算法
 */
public fun Any.digestHex(algorithm: String = AlgorithmName.MD5.algorithm): String =
    digest(algorithm).toHexStringEfficient()

/**
 * 哈希算法
 * @param algorithm 算法
 */
public fun Any.digest(algorithm: String = AlgorithmName.MD5.algorithm): ByteArray {
    return executeSafe({
        val md = MessageDigest.getInstance(algorithm)
        md.update(asByteArray())
        md.digest()
    }) {
        byteArrayOf()
    }
}
