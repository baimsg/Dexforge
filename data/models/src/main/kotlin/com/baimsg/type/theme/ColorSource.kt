package com.baimsg.type.theme

/**
 * Create by Baimsg on 2026/1/27
 *
 */
public enum class ColorSource {
    Default,
    MaterialYou;

    public fun isDynamic(): Boolean {
        return this === MaterialYou
    }

    public fun not(): ColorSource {
        return if (this == MaterialYou) Default else MaterialYou
    }

}