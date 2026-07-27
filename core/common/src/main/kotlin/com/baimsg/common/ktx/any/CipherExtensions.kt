package com.baimsg.common.ktx.any

import android.util.Base64
import com.baimsg.common.ktx.any.type.AlgorithmMode
import com.baimsg.common.ktx.any.type.AlgorithmName
import com.baimsg.common.ktx.any.type.AlgorithmPadding
import com.baimsg.common.ktx.bool.isTrue
import com.baimsg.common.ktx.coroutines.executeSafe
import com.baimsg.common.ktx.string.empty
import java.nio.charset.Charset
import java.security.KeyFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Create by Baimsg on 2024/11/14
 *
 */
public fun Any.cipherToBase64(
    algorithmName: AlgorithmName = AlgorithmName.AES,
    algorithmMode: AlgorithmMode? = AlgorithmMode.CBC,
    algorithmPadding: AlgorithmPadding? = AlgorithmPadding.PKCS5Padding,
    decrypt: Boolean = false,
    keyBytes: ByteArray = byteArrayOf(),
    ivBytes: ByteArray = byteArrayOf(),
    flag: Int = Base64.NO_WRAP,
    charset: Charset = Charsets.UTF_8
): String = executeSafe({
    cipher(
        algorithmName = algorithmName,
        algorithmMode = algorithmMode,
        algorithmPadding = algorithmPadding,
        decrypt = decrypt,
        keyBytes = keyBytes,
        ivBytes = ivBytes
    ).encodeBase64String(flag = flag, charset = charset)
}) { String.empty() }

public fun Any.cipherToString(
    algorithmName: AlgorithmName = AlgorithmName.AES,
    algorithmMode: AlgorithmMode? = AlgorithmMode.CBC,
    algorithmPadding: AlgorithmPadding? = AlgorithmPadding.PKCS5Padding,
    decrypt: Boolean = false,
    keyBytes: ByteArray = byteArrayOf(),
    ivBytes: ByteArray = byteArrayOf(),
    charset: Charset = Charsets.UTF_8
): String = executeSafe({
    String(
        bytes = cipher(
            algorithmName = algorithmName,
            algorithmMode = algorithmMode,
            algorithmPadding = algorithmPadding,
            decrypt = decrypt,
            keyBytes = keyBytes,
            ivBytes = ivBytes
        ),
        charset = charset
    )
}) { String.empty() }

public fun Any.cipher(
    algorithmName: AlgorithmName = AlgorithmName.AES,
    algorithmMode: AlgorithmMode? = AlgorithmMode.CBC,
    algorithmPadding: AlgorithmPadding? = AlgorithmPadding.PKCS5Padding,
    decrypt: Boolean = false,
    keyBytes: ByteArray = byteArrayOf(),
    ivBytes: ByteArray = byteArrayOf()
): ByteArray = executeSafe({
    val transformation = buildString {
        append(algorithmName.algorithm)
        algorithmMode?.mode?.let {
            append("/$it")
        }
        algorithmPadding?.padding?.let {
            append("/$it")
        }
    }

    val keySpec = if (algorithmName == AlgorithmName.RSA) {
        val keyFactory =
            KeyFactory.getInstance(algorithmName.algorithm)
        if (keyBytes.isNotEmpty()) {
            if (decrypt) {
                keyFactory.generatePrivate(
                    PKCS8EncodedKeySpec(
                        keyBytes
                    )
                )
            } else {
                keyFactory.generatePublic(
                    X509EncodedKeySpec(
                        keyBytes
                    )
                )
            }
        } else {
            error("Algorithm $transformation fail key is empty")
        }
    } else {
        SecretKeySpec(keyBytes, algorithmName.algorithm)
    }

    val cipher = Cipher.getInstance(transformation)
    if (algorithmMode?.requiredIV.isTrue()) {
        if (ivBytes.isEmpty()) error("Algorithm $transformation fail iv is empty")
        val ivParameterSpec = IvParameterSpec(ivBytes)
        cipher.init(
            if (decrypt) Cipher.DECRYPT_MODE else Cipher.ENCRYPT_MODE,
            keySpec, ivParameterSpec
        )
    } else {
        cipher.init(
            if (decrypt) Cipher.DECRYPT_MODE else Cipher.ENCRYPT_MODE,
            keySpec
        )
    }
    cipher.doFinal(asByteArray())
}) {
    byteArrayOf()
}

