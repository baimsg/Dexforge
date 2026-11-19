package com.baimsg.data.environment

import com.baimsg.android.policy.PolicyManager
import com.baimsg.android.root.RootFileUtils
import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.data.task.DexforgePaths
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.withContext

/**
 * DexForge 运行环境探测结果。
 *
 * @property art64Patched 64 位 `libart.so` 是否包含 DexForgeRuntime 符号
 * @property art32Patched 32 位 `libart.so` 是否包含 DexForgeRuntime 符号
 * @property noDexoptPackages `no-dexopt` 白名单中的应用包名
 * @property activeConfigsCount 仍残留在应用私有目录中的注入配置数量
 * @property totalTasksCount 设备上已产生的任务输出目录数量
 */
public data class DexforgeEnvironment(
    val art64Patched: Boolean,
    val art32Patched: Boolean,
    val noDexoptPackages: Set<String>,
    val activeConfigsCount: Int,
    val totalTasksCount: Int,
)

/**
 * DexForge 运行环境的探测与清理（需要 Root）。
 */
@Inject
@SingleIn(AppScope::class)
public class EnvironmentRepository(
    private val dispatchers: AppCoroutineDispatchers,
) {

    /**
     * 探测 ART 补丁、免编译策略与任务残留状态。
     */
    public suspend fun probe(): DexforgeEnvironment = withContext(dispatchers.io) {
        DexforgeEnvironment(
            art64Patched = RootFileUtils.fileContainsSymbol(ART_LIB64_PATH, RUNTIME_SYMBOL),
            art32Patched = RootFileUtils.fileContainsSymbol(ART_LIB32_PATH, RUNTIME_SYMBOL),
            noDexoptPackages = PolicyManager.listNoDexoptPackages().getOrDefault(emptySet()),
            activeConfigsCount = countFiles(DexforgePaths.INJECTED_CONFIG_GLOB),
            totalTasksCount = countFiles(DexforgePaths.ALL_TASK_DIRS_GLOB),
        )
    }

    /**
     * 清理所有应用中残留的注入配置。
     *
     * @return 清理前检测到的配置数量
     */
    public suspend fun cleanInjectedConfigs(): Int = withContext(dispatchers.io) {
        val count = countFiles(DexforgePaths.INJECTED_CONFIG_GLOB)
        RootFileUtils.deleteGlob(*DexforgePaths.INJECTED_CONFIG_CLEANUP_GLOBS.toTypedArray())
        count
    }

    private suspend fun countFiles(glob: String): Int =
        RootFileUtils.listFiles(glob).getOrDefault(emptyList()).size

    private companion object {
        const val ART_LIB64_PATH = "/apex/com.android.art/lib64/libart.so"
        const val ART_LIB32_PATH = "/apex/com.android.art/lib/libart.so"
        const val RUNTIME_SYMBOL = "DexForgeRuntime"
    }
}
