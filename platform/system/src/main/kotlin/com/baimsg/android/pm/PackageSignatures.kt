package com.baimsg.android.pm

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.content.res.Configuration
import com.baimsg.android.strings.AndroidStrings
import com.baimsg.common.ktx.any.toHexStringEfficient
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid9
import java.io.ByteArrayInputStream
import java.io.IOException
import java.security.cert.CertificateException
import java.security.cert.CertificateExpiredException
import java.security.cert.CertificateFactory
import java.security.cert.CertificateNotYetValidException
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.text.DateFormat
import java.util.Locale

@Suppress("DEPRECATION")
public fun PackageInfo.getSignatures(): Array<Signature> {
    return if (isAtLeastAndroid9) {
        signingInfo?.let {
            if (it.hasMultipleSigners()) {
                it.apkContentsSigners
            } else {
                it.signingCertificateHistory
            }
        } ?: signatures ?: arrayOf()
    } else {
        signatures ?: arrayOf()
    }
}

/**
 * 获取应用的签名详情描述序列。
 *
 * @param context 上下文环境
 * @return 签名详情序列
 */
public fun PackageInfo.getSignature(context: Context): Sequence<Map<String, String>> {
    val localedContext = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
        setLocale(Locale.getDefault())
    })
    val dateFormat = DateFormat.getDateTimeInstance(
        DateFormat.LONG, DateFormat.LONG, Locale.getDefault()
    )
    return getSignatures().asSequence().map {
        describeSignature(dateFormat, it)
    }
}

/**
 * 获取应用签名的颁发者与签名算法名称。
 */
public fun PackageInfo.getIssuerAndAlg(): Pair<String, String> {
    val signatures: Array<Signature> = getSignatures()
    var name = ""
    var algoName = ""
    for (sg in signatures) {
        try {
            ByteArrayInputStream(sg.toByteArray()).use { stream ->
                val certificate = CertificateFactory.getInstance("X.509").generateCertificate(stream) as X509Certificate
                name = certificate.issuerX500Principal.name
                algoName = certificate.sigAlgName
            }
            break
        } catch (ignore: IOException) {
        } catch (ignore: CertificateException) {
        }
    }
    return Pair(name, algoName)
}

/**
 * 格式化并输出 X.509 签名的详细元数据字典。
 */
public fun describeSignature(
    dateFormat: DateFormat,
    signature: Signature,
): Map<String, String> {
    val bytes = signature.toByteArray()
    ByteArrayInputStream(bytes).use { stream ->
        val certificate = CertificateFactory.getInstance("X.509").generateCertificate(stream) as X509Certificate
        val serialNumber = "0x${certificate.serialNumber.toString(16)}"

        val source = buildString {
            appendLine("Signer Certificate")
            append(AndroidStrings.SignatureSubject.asString())
            append(":")
            appendLine(certificate.subjectX500Principal.name)

            append(AndroidStrings.SignatureIssuer.asString())
            append(":")
            appendLine(certificate.issuerX500Principal.name)

            append(AndroidStrings.SignatureIssuedDate.asString())
            append(":")
            appendLine(dateFormat.format(certificate.notBefore))

            append(AndroidStrings.SignatureExpiryDate.asString())
            append(":")
            appendLine(dateFormat.format(certificate.notAfter))

            append(AndroidStrings.SignatureType.asString())
            append(": ")
            append(certificate.type)
            append(", ")
            append(AndroidStrings.SignatureVersion.asString())
            append(": ")
            append(certificate.version)
            append(", ")
            val validity = try {
                certificate.checkValidity()
                AndroidStrings.SignatureValid.asString()
            } catch (e: CertificateExpiredException) {
                AndroidStrings.SignatureExpired.asString()
            } catch (e: CertificateNotYetValidException) {
                AndroidStrings.SignatureNotYetValid
            }
            append(AndroidStrings.SignatureValidity.asString())
            append(": ")
            appendLine(validity)

            append(AndroidStrings.SignatureSerialNumber.asString())
            append(":")
            appendLine(serialNumber)

            // Signature
            appendLine()
            appendLine(AndroidStrings.SignatureSigning.asString())
            append(AndroidStrings.SignatureAlgorithm.asString())
            append(":")
            appendLine(certificate.sigAlgName)
            appendLine("OID:" + certificate.sigAlgOID)
            append(AndroidStrings.SignatureSigning.asString())
            append(":")
            appendLine(certificate.signature.toHexStringEfficient(false))

            val publicKey = certificate.publicKey
            appendLine()
            appendLine(AndroidStrings.SignaturePublicKey.asString())
            append(AndroidStrings.SignatureAlgorithm.asString())
            append(":")
            appendLine(publicKey.algorithm)
            append(AndroidStrings.SignatureFormat.asString())
            append(":")
            appendLine(publicKey.format)
            when (publicKey) {
                is RSAPublicKey -> {
                    append(AndroidStrings.SignatureRsaExponent.asString())
                    append(":")
                    append(publicKey.publicExponent)
                    appendLine("(0x" + publicKey.publicExponent.toString(16) + ")")
                    append(AndroidStrings.SignatureRsaModulus.asString())
                    append(":")
                    appendLine(
                        publicKey.modulus.toByteArray().toHexStringEfficient(false)
                    )
                }

                is ECPublicKey -> {
                    append(AndroidStrings.SignatureDsaAffineX.asString())
                    append(":")
                    appendLine(publicKey.w.affineX)
                    append(AndroidStrings.SignatureDsaAffineY.asString())
                    append(":")
                    appendLine(publicKey.w.affineY)
                }
            }
            // 为每个扩展添加描述
            val critSet = certificate.criticalExtensionOIDs
            if (!critSet.isNullOrEmpty()) {
                appendLine()
                appendLine(AndroidStrings.SignatureCriticalExt.asString())
                critSet.forEach { oid ->
                    val oidName = OidMap.getName(oid)
                    append("- ")
                    appendLine(oidName ?: oid)
                    append(":")
                    appendLine(
                        certificate.getExtensionValue(oid).toHexStringEfficient(false)
                    )
                }
            }

            val nonCritSet = certificate.nonCriticalExtensionOIDs
            if (!nonCritSet.isNullOrEmpty()) {
                appendLine()
                append(AndroidStrings.SignatureNoCriticalExt.asString())
                nonCritSet.forEach { oid ->
                    val oidName = OidMap.getName(oid)
                    append("- ")
                    appendLine(oidName ?: oid)
                    append(":")
                    appendLine(
                        certificate.getExtensionValue(oid).toHexStringEfficient(false)
                    )
                }
            }
        }

        return mapOf(serialNumber to source)
    }
}
