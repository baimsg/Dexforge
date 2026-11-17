package com.baimsg.framework.apk.parser

/**
 * Create by Baimsg on 2024/12/24
 *
 */
public data class ManifestOverlay(
    val priority: Int = 0,
    val targetPackage: String = "",
    val category: String = "",
) {
}