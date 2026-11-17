package com.baimsg.framework.apk.util

import java.nio.ByteBuffer

/**
 * Create by Baimsg on 2024/12/18
 *
 */
public object IntegerUtils {
    public fun getUInt8(buffer: ByteBuffer): Int {
        return buffer.get().toInt() and 0xff
    }

    public fun getUInt16(buffer: ByteBuffer): Int {
        return buffer.getShort().toInt() and 0xffff
    }

    public fun getUInt32(buffer: ByteBuffer): Long {
        return buffer.getInt().toLong() and 0xffffffffL
    }

    public fun getUInt32(buffer: ByteBuffer, position: Int): Long {
        return buffer.getInt(position).toLong() and 0xffffffffL
    }
}
