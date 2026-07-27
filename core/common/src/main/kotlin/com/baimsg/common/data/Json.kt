package com.baimsg.common.data

import kotlinx.serialization.json.Json

/**
 * Create by Baimsg on 2025/2/7
 *
 */
public fun defaultJson(): Json {
    return Json {
        encodeDefaults = true
        isLenient = true
        allowSpecialFloatingPointValues = true
        allowStructuredMapKeys = true
        prettyPrint = false
        useArrayPolymorphism = false
        ignoreUnknownKeys = true
    }
}
