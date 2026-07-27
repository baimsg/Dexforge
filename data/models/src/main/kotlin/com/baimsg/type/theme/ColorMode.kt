package com.baimsg.type.theme

/**
 * Create by Baimsg on 2026/1/27
 *
 */
public enum class ColorMode {
    Light,
    Dark,
    System;

    public fun isLight(): Boolean = this == Light

    public fun isDark(): Boolean = this == Dark

    public fun isAuto(): Boolean = this == System
}