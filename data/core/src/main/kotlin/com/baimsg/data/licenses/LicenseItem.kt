package com.baimsg.data.licenses

import kotlinx.serialization.Serializable

/**
 * Create by Baimsg on 2025/1/4
 *
 */
@Serializable
public data class LicenseItem(
    val groupId: String,
    val artifactId: String,
    val version: String,
    val spdxLicenses: List<SpdxLicense>? = null,
    val name: String? = null,
    val scm: Scm? = null,
)

@Serializable
public data class SpdxLicense(
    val identifier: String,
    val name: String,
    val url: String,
)

@Serializable
public data class Scm(
    val url: String,
)