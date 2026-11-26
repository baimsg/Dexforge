package com.baimsg.android.policy

import com.baimsg.android.root.RootFileUtils
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * DexForge 运行时编译策略管理器（no-dexopt Policy Manager）。
 *
 * ## 设计背景与底层机制
 * 在 Android 运行时机制中，系统后台服务（如 dexopt / installd）会对已安装的应用进行 AOT（Ahead-Of-Time）预编译，
 * 将原始 DEX 转换为包含本地机器码的 Oat/Odex 结构，甚至在执行阶段由 JIT/Profile 引导优化覆盖原始指令。
 * 当应用被预编译后，ART 解释器执行路径会被短路，导致 DexForge 运行时无法完整拦截并抽取原始方法的 `CodeItem`。
 *
 * 为了解决该问题，DexForge 在 AOSP 底层针对 `installd` 引入了免编译策略白名单。
 * 策略文件固定路径位于：`/data/misc/installd/dexforge-no-dexopt.list`。
 * 列在该文件中的应用在安装、更新或系统闲时维护时，系统均会跳过常规的 dexopt 优化，
 * 强制应用保持在最适合动态脱壳与指令还原的解释执行（interpreter）模式。
 */
public object PolicyManager {

    /**
     * 底层 installd 读取的策略白名单文件路径。
     */
    public const val POLICY_PATH: String = "/data/misc/installd/dexforge-no-dexopt.list"

    /**
     * 白名单文件所在的上级目录。
     */
    private const val POLICY_DIR: String = "/data/misc/installd"

    /**
     * 检查目标应用是否已被纳入 no-dexopt 豁免白名单。
     *
     * @param packageName 目标应用的包名
     * @return true 表示已被配置豁免，系统不会对其进行预编译；false 表示未配置或白名单文件不存在
     */
    public suspend fun isNoDexoptEnabled(packageName: String): Boolean = withContext(Dispatchers.IO) {
        if (packageName.isBlank()) return@withContext false
        val packages = listNoDexoptPackages().getOrDefault(emptySet())
        packages.contains(packageName.trim())
    }

    /**
     * 读取当前设备中所有已启用 no-dexopt 豁免策略的应用包名列表。
     *
     * @return 包含去重包名的集合，若白名单文件不存在则返回空集合
     */
    public suspend fun listNoDexoptPackages(): Result<Set<String>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!RootFileUtils.exists(POLICY_PATH)) {
                return@runCatching emptySet()
            }
            val content = RootFileUtils.readText(POLICY_PATH).getOrThrow()
            content.lineSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.startsWith("#") }
                .toSet()
        }
    }

    /**
     * 将目标应用添加至 no-dexopt 白名单中。
     *
     * 操作步骤说明：
     * 1. 确保上级目录 `/data/misc/installd/` 存在；
     * 2. 读取现有白名单内容，合并新包名并执行去重；
     * 3. 将更新后的名单写回，并执行 `chmod 644` 确保底层 installd 守护进程具有读取权限；
     * 4. （可选建议）添加后建议通过系统命令将应用当前编译模式重置为 `verify` 或纯解释模式。
     *
     * @param packageName 需要豁免预编译的目标应用包名
     * @return 操作结果
     */
    public suspend fun enableNoDexopt(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            val cleanPkg = packageName.trim()

            RootFileUtils.mkdirs(POLICY_DIR).getOrThrow()
            val currentPackages = listNoDexoptPackages().getOrDefault(emptySet()).toMutableSet()
            if (currentPackages.add(cleanPkg)) {
                writePackagesList(currentPackages).getOrThrow()
            }
        }
    }

    /**
     * 将目标应用从 no-dexopt 白名单中移除，恢复系统的默认编译策略。
     *
     * @param packageName 需要取消豁免的应用包名
     * @return 操作结果
     */
    public suspend fun disableNoDexopt(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            val cleanPkg = packageName.trim()

            if (!RootFileUtils.exists(POLICY_PATH)) return@runCatching

            val currentPackages = listNoDexoptPackages().getOrDefault(emptySet()).toMutableSet()
            if (currentPackages.remove(cleanPkg)) {
                writePackagesList(currentPackages).getOrThrow()
            }
        }
    }

    /**
     * 将已安装的目标应用的编译模式强制重置为 `verify`（仅验证，不执行 AOT 编译）。
     *
     * 当应用之前已经被系统优化（例如 compiled filter 为 `speed` 或 `speed-profile`）时，
     * 仅将包名加入白名单可能不足以清除已有 Odex/Oat 产物。
     * 此时调用本方法可强制重置其编译滤镜，使其回归解释模式。
     *
     * @param packageName 目标应用包名
     * @return 操作结果
     */
    public suspend fun resetCompilerFilterToVerify(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            val result = Shell.cmd("cmd package compile -m verify -f '$packageName'").exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to reset compiler filter for $packageName: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 通过 Root `appops` 自动静默授予指定包名 `SYSTEM_ALERT_WINDOW`（显示在其他应用上层）权限。
     *
     * @param packageName 宿主应用包名
     * @return 操作结果
     */
    public suspend fun grantOverlayPermission(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            val result = Shell.cmd("appops set '$packageName' SYSTEM_ALERT_WINDOW allow").exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to grant overlay permission for $packageName: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 内部辅助方法：格式化并安全持久化包名集合至策略文件。
     */
    private suspend fun writePackagesList(packages: Set<String>): Result<Unit> = runCatching {
        val sortedList = packages.sorted().joinToString("\n")
        RootFileUtils.writeText(POLICY_PATH, if (sortedList.isBlank()) "" else "$sortedList\n").getOrThrow()
        // 设置 644 权限，允许系统 installd 及其他进程只读
        RootFileUtils.chmod(POLICY_PATH, "644").getOrThrow()
    }
}
