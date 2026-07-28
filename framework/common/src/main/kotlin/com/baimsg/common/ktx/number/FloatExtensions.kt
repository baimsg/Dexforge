package com.baimsg.common.ktx.number

import java.math.RoundingMode

/**
 * Create by Baimsg on 2025/4/6
 *
 */
public fun Float.toFixed(fixed: Int = 2): Float {
    return toBigDecimal().setScale(fixed, RoundingMode.HALF_UP).toFloat()
}