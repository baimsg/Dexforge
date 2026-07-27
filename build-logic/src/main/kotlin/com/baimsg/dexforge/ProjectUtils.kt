package com.baimsg.dexforge

import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.api.Project
import org.gradle.kotlin.dsl.the

/**
 * Create by Baimsg on 2026/1/21
 *
 */
val Project.libs: LibrariesForLibs
    get() = the<LibrariesForLibs>()
