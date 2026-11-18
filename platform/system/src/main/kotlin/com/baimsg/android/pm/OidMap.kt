package com.baimsg.android.pm

/**
 * X.509 证书常用 OID（对象标识符）与可读名称映射字典。
 */
internal object OidMap {
    private val oidNameMap: Map<String, String> = buildMap {
        put("2.5.29.9", "subjectDirectoryAttributes")
        put("2.5.29.14", "subjectKeyIdentifier")
        put("2.5.29.15", "keyUsage")
        put("2.5.29.16", "privateKeyUsagePeriod")
        put("2.5.29.17", "subjectAltName")
        put("2.5.29.18", "issuerAltName")
        put("2.5.29.19", "basicConstraints")
        put("2.5.29.20", "cRLNumber")
        put("2.5.29.21", "reasonCode")
        put("2.5.29.23", "instructionCode")
        put("2.5.29.24", "invalidityDate")
        put("2.5.29.27", "deltaCRLIndicator")
        put("2.5.29.28", "issuingDistributionPoint")
        put("2.5.29.29", "certificateIssuer")
        put("2.5.29.30", "nameConstraints")
        put("2.5.29.31", "cRLDistributionPoints")
        put("2.5.29.32", "certificatePolicies")
        put("2.5.29.33", "policyMappings")
        put("2.5.29.35", "authorityKeyIdentifier")
        put("2.5.29.36", "policyConstraints")
        put("2.5.29.37", "extKeyUsage")
        put("2.5.29.38", "authorityAttributeIdentifier")
        put("2.5.29.39", "roleSpecCertIdentifier")
        put("2.5.29.40", "cRLStreamIdentifier")
        put("2.5.29.41", "basicAttConstraints")
        put("2.5.29.42", "delegatedNameConstraints")
        put("2.5.29.43", "timeSpecification")
        put("2.5.29.44", "cRLScope")
        put("2.5.29.45", "statusReferrals")
        put("2.5.29.46", "freshestCRL")
        put("2.5.29.47", "orderedList")
        put("2.5.29.48", "attributeDescriptor")
        put("2.5.29.49", "userNotice")
        put("2.5.29.50", "sOAIdentifier")
        put("2.5.29.51", "baseUpdateTime")
        put("2.5.29.52", "acceptableCertPolicies")
        put("2.5.29.53", "deltaInfo")
        put("2.5.29.54", "inhibitAnyPolicy")
        put("2.5.29.55", "targetInformation")
        put("2.5.29.56", "noRevAvail")
        put("2.5.29.57", "acceptablePrivilegePolicies")
        put("2.5.29.61", "indirectIssuer")
        put("2.5.29.62", "noAssertion")
        put("2.5.29.63", "aAissuingDistributionPoint")
        put("2.5.29.64", "issuedOnBehalfOf")
        put("2.5.29.65", "singleUse")
        put("2.5.29.66", "groupAC")
        put("2.5.29.67", "allowedAttributeAssignments")
        put("2.5.29.68", "attributeMappings")
        put("2.5.29.69", "holderNameConstraints")
    }

    public fun getName(oid: String): String? {
        return oidNameMap[oid]
    }
}
