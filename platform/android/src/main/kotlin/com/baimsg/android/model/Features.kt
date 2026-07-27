package com.baimsg.android.model

/**
 * Create by Baimsg on 2025/2/26
 *
 */
public object Features {
    /**
     * 具备 App Bundles
     */
    public const val SPLIT_APKS: Int = 1 shl 0

    /**
     * 具备 Kotlin
     */
    public const val KOTLIN_USED: Int = 1 shl 1

    /**
     * 具备 Android Gradle Plugin
     */
    public const val AGP: Int = 1 shl 2

    /**
     * 具备 Xposed Hook
     */
    public const val XPOSED_MODULE: Int = 1 shl 3

    /**
     * 具备 Google Signing
     */
    public const val PLAY_SIGNING: Int = 1 shl 4

    /**
     * 具备 Progressive Web Apps
     */
    public const val PWA: Int = 1 shl 5

    /**
     * 具备 Jetpack Compose
     */
    public const val JETPACK_COMPOSE: Int = 1 shl 6


    public const val NONE: Int = 1 shl 202
}
