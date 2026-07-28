package com.baimsg.common.ktx.any.type

/**
 * Create by Baimsg on 2024/11/14
 *
 */
public enum class AlgorithmPadding(public val padding: String) {
    NoPadding(padding = "NoPadding"),
    PKCS1Padding(padding = "PKCS1Padding"),
    PKCS5Padding(padding = "PKCS5Padding"),
    PKCS7Padding(padding = "PKCS7Padding"),
    ISO10126Padding(padding = "ISO10126Padding"),
    OAEPWithMD5AndMGF1Padding(padding = "OAEPWithMD5AndMGF1Padding"),
    OAEPWithSHA1AndMGF1Padding(padding = "OAEPWithSHA-1AndMGF1Padding"),
    OAEPWithSHA256AndMGF1Padding(padding = "OAEPWithSHA-256AndMGF1Padding"),
    OAEPWithSHA384AndMGF1Padding(padding = "OAEPWithSHA-384AndMGF1Padding"),
}