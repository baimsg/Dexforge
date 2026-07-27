package com.baimsg.android.model

import kotlinx.serialization.Serializable

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Serializable
internal data class KotlinToolingMetadata(
    val schemaVersion: String,
    val buildSystem: String,
    val buildSystemVersion: String,
    val buildPlugin: String,
    val buildPluginVersion: String,
)