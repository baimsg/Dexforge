@file:Suppress("unused")

package com.baimsg.common.ktx.log

import android.util.Log
import com.baimsg.common.ktx.any.name

/**
 * Create by baimsg on 2022/3/17.
 * Email 1469010683@qq.com
 *
 **/
private enum class LogLevel {
    VERBOSE, DEBUG, INFO, WARN, ERR;
}

@JvmField
public var msDebugAble: Boolean = true

public fun Any.logVf(format: String, vararg param: Any) {
    logWithLevel(obj = this, level = LogLevel.VERBOSE, format = format, param = param.asList())
}

public fun Any.logDf(format: String, vararg param: Any) {
    logWithLevel(obj = this, level = LogLevel.DEBUG, format = format, param = param.asList())
}

public fun Any.logIf(format: String, vararg param: Any) {
    logWithLevel(obj = this, level = LogLevel.INFO, format = format, param = param.asList())
}

public fun Any.logWf(format: String, vararg param: Any) {
    logWithLevel(obj = this, level = LogLevel.WARN, format = format, param = param.asList())
}

public fun Any.logEf(format: String, vararg param: Any) {
    logWithLevel(obj = this, level = LogLevel.ERR, format = format, param = param.asList())
}

public fun Any.logV(vararg param: Any?) {
    logWithLevel(obj = this, level = LogLevel.VERBOSE, param = param.asList())
}

public fun Any.logD(vararg param: Any?) {
    logWithLevel(obj = this, level = LogLevel.DEBUG, param = param.asList())
}

public fun Any.logI(vararg param: Any?) {
    logWithLevel(obj = this, level = LogLevel.INFO, param = param.asList())
}

public fun Any.logW(vararg param: Any?) {
    logWithLevel(obj = this, level = LogLevel.WARN, param = param.asList())
}

public fun Any.logE(vararg param: Any?) {
    logWithLevel(obj = this, level = LogLevel.ERR, param = param.asList())
}

private fun logWithLevel(obj: Any, level: LogLevel, format: String = "", param: List<Any?>) {
    if (msDebugAble || level == LogLevel.ERR) {
        val msg = buildString {
            append("==========> ")
            if (format.isNotEmpty()) {
                append(format.format(param))
            } else {
                append(param.joinToString(" | "))
            }
        }
        when (level) {
            LogLevel.VERBOSE -> {
                Log.v(obj.name, msg)
            }

            LogLevel.DEBUG -> {
                Log.d(obj.name, msg)
            }

            LogLevel.INFO -> {
                Log.i(obj.name, msg)
            }

            LogLevel.WARN -> {
                Log.w(obj.name, msg)
            }

            LogLevel.ERR -> {
                Log.e(obj.name, msg)
            }
        }
    }
}