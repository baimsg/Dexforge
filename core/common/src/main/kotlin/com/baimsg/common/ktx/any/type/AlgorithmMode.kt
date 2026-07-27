package com.baimsg.common.ktx.any.type

/**
 * Create by Baimsg on 2024/11/14
 *
 */
public enum class AlgorithmMode(public val mode: String, public val requiredIV: Boolean) {
    ECB(mode = "ECB", requiredIV = false),
    CCM(mode = "CCM", requiredIV = true),
    GCM(mode = "GCM", requiredIV = true),
    CBC(mode = "CBC", requiredIV = true),
    CFB(mode = "CFB", requiredIV = true),
    CTR(mode = "CTR", requiredIV = true),
    CTS(mode = "CTS", requiredIV = true),
    PCBC(mode = "PCBC", requiredIV = true),
    OFB(mode = "OFB", requiredIV = true),
    OFB8(mode = "OFB8", requiredIV = true),
    OFB16(mode = "OFB16", requiredIV = true),
    OFB24(mode = "OFB24", requiredIV = true),
    OFB32(mode = "OFB32", requiredIV = true),
    OFB40(mode = "OFB40", requiredIV = true),
    OFB48(mode = "OFB48", requiredIV = true),
    OFB56(mode = "OFB56", requiredIV = true),
    OFB64(mode = "OFB64", requiredIV = true),
    OFB72(mode = "OFB72", requiredIV = true),
    OFB80(mode = "OFB80", requiredIV = true),
    OFB88(mode = "OFB88", requiredIV = true),
    OFB96(mode = "OFB96", requiredIV = true),
    OFB104(mode = "OFB104", requiredIV = true),
    OFB112(mode = "OFB112", requiredIV = true),
    OFB120(mode = "OFB120", requiredIV = true),
    OFB128(mode = "OFB128", requiredIV = true),
}