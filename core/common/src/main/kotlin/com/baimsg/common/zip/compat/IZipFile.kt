package com.baimsg.common.zip.compat

import java.io.Closeable
import java.io.InputStream
import java.util.Enumeration
import java.util.zip.ZipEntry

/**
 * Create by Baimsg on 2023/12/4
 *
 **/
public interface IZipFile : Closeable {
    public fun getZipEntries(): Enumeration<out ZipEntry>

    public fun getInputStream(entry: ZipEntry): InputStream

    public fun getEntry(name: String): ZipEntry?
}
