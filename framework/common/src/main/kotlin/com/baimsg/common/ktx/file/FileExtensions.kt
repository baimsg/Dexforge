package com.baimsg.common.ktx.file

import com.baimsg.common.ktx.packageutils.isAtLeastAndroid8
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths

/**
 * Create by Baimsg on 2024/11/13
 *
 */
public val File.extension: String
    get() = name.substringAfterLast('.', "")

public fun String?.exists(): Boolean = this?.let { File(it).exists() } == true

public fun File.fileSize(): Long = path.pathFileSize()

public fun String.pathFileSize(): Long {
    return if (isAtLeastAndroid8) {
        runCatching {
            Files.size(Paths.get(this))
        }.getOrDefault(0L)
    } else {
        val file = File(this)
        if (file.exists()) file.length() else 0
    }
}

public fun File?.exists(): Boolean = this !== null && this.exists()