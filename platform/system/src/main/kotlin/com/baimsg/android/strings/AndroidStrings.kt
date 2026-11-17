package com.baimsg.android.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * Create by Baimsg on 2024/4/22
 *
 **/
internal sealed class AndroidStrings : Strings<AndroidStrings>(Bindings) {
    data object Root : AndroidStrings()
    data object System : AndroidStrings()
    data object NoRoot : AndroidStrings()
    data object None : AndroidStrings()
    data object SignatureIssuer : AndroidStrings()
    data object SignatureSubject : AndroidStrings()
    data object SignatureIssuedDate : AndroidStrings()
    data object SignatureExpiryDate : AndroidStrings()
    data object SignatureType : AndroidStrings()
    data object SignatureVersion : AndroidStrings()
    data object SignatureValidity : AndroidStrings()
    data object SignatureValid : AndroidStrings()
    data object SignatureExpired : AndroidStrings()
    data object SignatureNotYetValid : AndroidStrings()
    data object SignatureSerialNumber : AndroidStrings()
    data object SignatureChecksums : AndroidStrings()
    data object SignatureSigning : AndroidStrings()
    data object SignatureAlgorithm : AndroidStrings()
    data object SignaturePublicKey : AndroidStrings()
    data object SignatureFormat : AndroidStrings()
    data object SignatureRsaExponent : AndroidStrings()
    data object SignatureRsaModulus : AndroidStrings()
    data object SignatureDsaAffineX : AndroidStrings()
    data object SignatureDsaAffineY : AndroidStrings()
    data object SignatureCriticalExt : AndroidStrings()
    data object SignatureNoCriticalExt : AndroidStrings()

    private object Bindings : StringsBindings<AndroidStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Root -> "Root"
                NoRoot -> "无 Root"
                System -> "系统"
                None -> "无"
                SignatureIssuer -> "发行商"
                SignatureSubject -> "名称"
                SignatureIssuedDate -> "发布日期"
                SignatureExpiryDate -> "到期日"
                SignatureType -> "类别"
                SignatureVersion -> "版本"
                SignatureValidity -> "有效性"
                SignatureValid -> "有效"
                SignatureExpired -> "已过期"
                SignatureNotYetValid -> "尚未生效"
                SignatureSerialNumber -> "序列号"
                SignatureChecksums -> "校验和"
                SignatureSigning -> "签名"
                SignatureAlgorithm -> "算法"
                SignaturePublicKey -> "公钥"
                SignatureFormat -> "格式"
                SignatureRsaExponent -> "RSA 指数"
                SignatureRsaModulus -> "RSA 模数"
                SignatureDsaAffineX -> "仿射 x 坐标"
                SignatureDsaAffineY -> "仿射 y 坐标"
                SignatureCriticalExt -> "关键扩展"
                SignatureNoCriticalExt -> "非关键扩展"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Root -> "Root"
                NoRoot -> "無 root"
                System -> "系統"
                None -> "無"
                SignatureIssuer -> "發行商"
                SignatureSubject -> "名稱"
                SignatureIssuedDate -> "發布日期"
                SignatureExpiryDate -> "到期日"
                SignatureType -> "類別"
                SignatureVersion -> "版本"
                SignatureValidity -> "有效性"
                SignatureValid -> "有效"
                SignatureExpired -> "已過期"
                SignatureNotYetValid -> "尚未生效"
                SignatureSerialNumber -> "序列號"
                SignatureChecksums -> "校驗和"
                SignatureSigning -> "簽名"
                SignatureAlgorithm -> "算法"
                SignaturePublicKey -> "公鑰"
                SignatureFormat -> "格式"
                SignatureRsaExponent -> "RSA 指數"
                SignatureRsaModulus -> "RSA 模數"
                SignatureDsaAffineX -> "仿射 x 坐標"
                SignatureDsaAffineY -> "仿射 y 坐標"
                SignatureCriticalExt -> "關鍵擴展"
                SignatureNoCriticalExt -> "非關鍵擴展"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Root -> "Root"
                NoRoot -> "no root"
                System -> "System"
                None -> "None"
                SignatureIssuer -> "Issuer"
                SignatureSubject -> "Subject"
                SignatureIssuedDate -> "Issued date"
                SignatureExpiryDate -> "Expiry date"
                SignatureType -> "Type"
                SignatureVersion -> "Version"
                SignatureValidity -> "Validity "
                SignatureValid -> "Valid"
                SignatureExpired -> "Expired"
                SignatureNotYetValid -> "Not yet valid"
                SignatureSerialNumber -> "Serial number"
                SignatureChecksums -> "Checksums"
                SignatureSigning -> "Signing"
                SignatureAlgorithm -> "Algorithm"
                SignaturePublicKey -> "Public key"
                SignatureFormat -> "格式"
                SignatureRsaExponent -> "Rsa exponent"
                SignatureRsaModulus -> "Rsa modulus"
                SignatureDsaAffineX -> "Dsa affine x"
                SignatureDsaAffineY -> "Dsa affine y"
                SignatureCriticalExt -> "Critical ext"
                SignatureNoCriticalExt -> "No critical ext"
            }
        })

}