package com.baimsg.android.process

import android.annotation.SuppressLint
import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.android.ipc.LocalServices
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.log.logW
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 目标应用进程生命周期控制器（Process Controller）。
 *
 * ## 业务背景与执行时机
 * 在 DexForge 脱壳与恢复工作流中，进程生命周期的控制极其关键：
 * 1. **注入准备期**：在将 `config.json` 写入目标应用私有目录之前或之后，必须首先强杀（`force-stop`）目标进程，
 *    以确保清空其内存中已加载的 DexCache、隐藏 API 状态及历史任务句柄；
 * 2. **触发启动期**：DexForge Runtime 挂载在 ART 的 `VMRuntime.OnAppBind` 钩子点上。
 *    该入口仅在应用冷启动、初始化 `ActivityThread` 绑定应用环境时被触发一次。
 *    因此必须发起一次冷启动（通过 Launcher Intent 或 `am start`）才能激活 Runtime 的配置探测逻辑；
 * 3. **监控运行期**：需要实时轮询目标进程 PID，以便感知进程是否在脱壳过程中被反调试检测、Watchdog 超时杀掉或正常退出。
 */
@SuppressLint("MissingPermission")
public object ProcessController {

    /**
     * 强行终止（Force-stop）指定包名的所有进程。
     *
     * 优先通过 [LocalServices] 的 Root Binder 兼容层（[PackageManagerCompat.forceStopPackage]）
     * 实施微秒级强杀；若特权服务尚未连接，则自动降级为 `su -c am force-stop <package>` 执行。
     *
     * @param packageName 需要停止的目标应用包名
     * @return 执行结果
     */
    public suspend fun forceStop(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }

            // 优先走特权 Binder 隧道，避免 fork 子进程与字符串解析开销
            if (LocalServices.isAlive()) {
                val binderResult = runCatching {
                    PackageManagerCompat.forceStopPackage(packageName, 0)
                }
                if (binderResult.isSuccess) {
                    return@runCatching
                }
            }

            // 后备降级：通过 su 命令行执行 am force-stop
            val result = Shell.cmd("am force-stop '$packageName'").exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to force-stop $packageName: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 发起目标应用的冷启动，触发系统的 `app-bind` 流程与 DexForge 运行时注入。
     *
     * @param packageName 目标应用包名
     * @param mainActivityClass 可选的具体入口 Activity 类名（例如 `"com.example.MainActivity"`）。
     *                          若未传入或为空，则使用系统的 Monkey 工具模拟点击 Launcher 图标发起默认冷启动。
     * @return 执行结果
     */
    public suspend fun launch(
        packageName: String,
        mainActivityClass: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }

            if (!mainActivityClass.isNullOrBlank()) {
                val command = "am start -n '$packageName/$mainActivityClass'"
                logD("Launching explicit component: $command")
                val result = Shell.cmd(command).exec()
                if (!result.isSuccess) {
                    val err = result.err.joinToString("\n").ifBlank { result.out.joinToString("\n") }
                    throw IllegalStateException("Failed to launch component $packageName/$mainActivityClass (code=${result.code}): $err")
                }
            } else {
                val monkeyCmd = "monkey -p '$packageName' -c android.intent.category.LAUNCHER 1"
                logD("Attempting launch via monkey: $monkeyCmd")
                val monkeyResult = Shell.cmd(monkeyCmd).exec()
                if (!monkeyResult.isSuccess) {
                    logW("Monkey launch returned code ${monkeyResult.code}, fallback to resolve-activity")
                    val resolveCmd = "cmd package resolve-activity --brief '$packageName'"
                    val resolveResult = Shell.cmd(resolveCmd).exec()
                    val targetComponent = resolveResult.out.lastOrNull { it.contains("/") }?.trim()
                    if (!targetComponent.isNullOrBlank() && !targetComponent.startsWith("No activity")) {
                        logD("Resolved activity component: $targetComponent, launching with am start")
                        val amCmd = "am start -n '$targetComponent'"
                        val amResult = Shell.cmd(amCmd).exec()
                        if (!amResult.isSuccess) {
                            val err = amResult.err.joinToString("\n").ifBlank { amResult.out.joinToString("\n") }
                            throw IllegalStateException("Failed to launch resolved activity $targetComponent: $err")
                        }
                    } else {
                        val monkeyErr = monkeyResult.err.joinToString("\n").ifBlank { monkeyResult.out.joinToString("\n") }
                        throw IllegalStateException("Failed to launch $packageName via monkey: $monkeyErr")
                    }
                }
            }
        }
    }

    /**
     * 获取指定包名主进程的当前进程标识符（PID）。
     *
     * @param packageName 目标应用包名
     * @return 若目标进程正在运行则返回其 PID；若未运行或处于停止状态则返回 null；若执行失败则抛出异常
     */
    public suspend fun getPid(packageName: String): Result<Int?> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }

            val result = Shell.cmd("pidof '$packageName'").exec()
            if (!result.isSuccess || result.out.isEmpty()) {
                return@runCatching null
            }

            // pidof 可能返回多个 pid（如果是多进程），空格分隔，主进程通常是第一个或最后一个
            val rawOutput = result.out.firstOrNull()?.trim() ?: return@runCatching null
            if (rawOutput.isBlank()) return@runCatching null

            val pidString = rawOutput.split("\\s+".toRegex()).firstOrNull() ?: return@runCatching null
            pidString.toIntOrNull()
        }
    }

    /**
     * 判断目标应用是否当前至少有一个进程正在存活运行。
     *
     * @param packageName 目标应用包名
     * @return true 表示进程存活中，false 表示未运行
     */
    public suspend fun isProcessRunning(packageName: String): Boolean = withContext(Dispatchers.IO) {
        getPid(packageName).getOrNull() != null
    }

    /**
     * 发送系统信号杀死指定 PID 的进程。
     *
     * @param pid 目标进程 PID
     * @param signal 信号量，默认为 9（SIGKILL 强制终止）
     * @return 操作结果
     */
    public suspend fun killPid(pid: Int, signal: Int = 9): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(pid > 0) { "Invalid PID: $pid" }
            val result = Shell.cmd("kill -$signal $pid").exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to kill PID $pid with signal $signal: ${result.err.joinToString("\n")}")
            }
        }
    }
}
