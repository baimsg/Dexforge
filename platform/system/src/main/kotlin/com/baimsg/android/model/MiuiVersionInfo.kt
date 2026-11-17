package com.baimsg.android.model

/**
 * Create by Baimsg on 2025/2/26
 *
 * https://www.xiaomist.com/2020/08/what-do-letters-and-numbers-that.html
 *
 **/
public class MiuiVersionInfo(
    public val version: String,
    private val letters: String?,
    isBeta: Boolean
) {
    private val isBeta: Boolean = isBeta || letters == null

    public fun getMiuiVersion(): String? {
        if (isBeta) {
            return null
        }
        val splits = version.split("\\.".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        return splits[0] + '.' + splits[1]
    }

    public fun getRomVersion(): String? {
        if (isBeta) {
            return null
        }
        val splits = version.split("\\.".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        return splits[2] + '.' + splits[3]
    }

    public fun getAndroidVersionCodeName(): String? {
        if (letters == null) {
            return null
        }
        val splits = letters.split("\\.".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        return splits[0]
    }

    public fun getTargetDevice(): String? {
        if (letters == null) {
            return null
        }
        val splits = letters.split("\\.".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        return splits[1] + splits[2]
    }

    public fun getRegion(): String? {
        if (letters == null) {
            return null
        }
        val splits = letters.split("\\.".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        return splits[3] + splits[4]
    }

   public fun getOrigin(): String? {
        if (letters == null) {
            return null
        }
        val splits = letters.split("\\.".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        return splits[5] + splits[6]
    }
}

