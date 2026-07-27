package com.baimsg.common.ktx.any.type

/**
 * Create by Baimsg on 2024/11/14
 *
 */
public enum class AlgorithmName(public val algorithm: String, public val requiredKey: Boolean, public val reversible: Boolean) {
    /**
     * MessageDigest Algorithms
     */
    MD2(algorithm = "MD2", requiredKey = false, reversible = false),
    MD5(algorithm = "MD5", requiredKey = false, reversible = false),
    SHA1(algorithm = "SHA-1", requiredKey = false, reversible = false),
    SHA224(algorithm = "SHA-224", requiredKey = false, reversible = false),
    SHA256(algorithm = "SHA-256", requiredKey = false, reversible = false),
    SHA384(algorithm = "SHA-384", requiredKey = false, reversible = false),
    SHA512_224(algorithm = "SHA-512/224", requiredKey = false, reversible = false),
    SHA512_256(algorithm = "SHA-512/256", requiredKey = false, reversible = false),
    SHA3_224(algorithm = "SHA3-224", requiredKey = false, reversible = false),
    SHA3_256(algorithm = "SHA3-256", requiredKey = false, reversible = false),
    SHA3_384(algorithm = "SHA3-384", requiredKey = false, reversible = false),
    SHA3_512(algorithm = "SHA3-512", requiredKey = false, reversible = false),

    /**
     * Mac Algorithms
     */
    HmacMD5(algorithm = "HmacMD5", requiredKey = true, reversible = false),
    HmacSHA1(algorithm = "HmacSHA1", requiredKey = true, reversible = false),
    HmacSHA224(algorithm = "HmacSHA224", requiredKey = true, reversible = false),
    HmacSHA256(algorithm = "HmacSHA256", requiredKey = true, reversible = false),
    HmacSHA384(algorithm = "HmacSHA384", requiredKey = true, reversible = false),
    HmacSHA512(algorithm = "HmacSHA512", requiredKey = true, reversible = false),

    /**
     * 数据加密算法
     */
    AES(algorithm = "AES", requiredKey = true, reversible = true),
    DES(algorithm = "DES", requiredKey = true, reversible = true),
    DESede(algorithm = "DESede", requiredKey = true, reversible = true),
    Blowfish(algorithm = "Blowfish", requiredKey = true, reversible = true),
    IDEA(algorithm = "IDEA", requiredKey = true, reversible = true),
    RC4(algorithm = "RC4", requiredKey = true, reversible = true),
    RC2(algorithm = "RC2", requiredKey = true, reversible = true),
    RSA(algorithm = "RSA", requiredKey = true, reversible = true)
}