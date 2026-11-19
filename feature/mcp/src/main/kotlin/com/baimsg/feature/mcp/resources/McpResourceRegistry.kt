package com.baimsg.feature.mcp.resources

import android.app.Application
import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.android.root.RootFileUtils
import com.baimsg.common.zip.compat.ZipFileCompat
import com.baimsg.feature.mcp.model.McpResource
import com.baimsg.feature.mcp.model.ReadResourceResult
import com.baimsg.feature.mcp.model.ResourceContent
import com.baimsg.framework.apk.parser.AndroidBinXmlDecoder
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * MCP Resource 静态与动态资源注册表（MCP Resource Registry）。
 *
 * ## 协议职责
 * 遵循 Model Context Protocol 资源规范，对外暴露 DexForge 运行时产生的流式日志与反编译元数据：
 * 1. `dexforge://tasks/{id}/events`: 实时流式读取目标任务在执行期间产生的事件与诊断日志（`events.jsonl`）；
 * 2. `dexforge://apps/{pkg}/manifest`: 借助端侧 `arsc-lib` 二进制解码引擎，即时解构目标已安装 APK 的原始 `AndroidManifest.xml` 并渲染为标准 XML 文本。
 */
@Inject
@SingleIn(AppScope::class)
public class McpResourceRegistry(
    private val application: Application,
) {

    /**
     * 获取支持的静态与动态资源 URI 模板清单。
     */
    public fun listResources(): List<McpResource> = listOf(
        McpResource(
            uri = "dexforge://tasks/{id}/events",
            name = "Task Event Log",
            description = "任务追加式生命周期诊断日志流（events.jsonl），包含每次 attempt、阶段流转与 reason 码",
            mimeType = "application/x-ndjson",
        ),
        McpResource(
            uri = "dexforge://apps/{pkg}/manifest",
            name = "Application AndroidManifest.xml",
            description = "目标已安装应用由 arsc-lib 深度解码呈现的标准 AndroidManifest.xml 文本",
            mimeType = "text/xml",
        ),
    )

    /**
     * 读取指定 URI 对应的具体资源内容。
     *
     * @param uri 资源统一标识符（例如 `dexforge://tasks/task_123/events` 或 `dexforge://apps/com.example/manifest`）
     * @return 包含内容文本与 MIME 类型的 [ReadResourceResult]
     */
    public suspend fun readResource(uri: String): ReadResourceResult = withContext(Dispatchers.IO) {
        val trimmed = uri.trim()
        when {
            trimmed.startsWith("dexforge://tasks/") && trimmed.endsWith("/events") -> {
                val taskId = trimmed
                    .removePrefix("dexforge://tasks/")
                    .removeSuffix("/events")
                readTaskEvents(taskId, uri)
            }

            trimmed.startsWith("dexforge://apps/") && trimmed.endsWith("/manifest") -> {
                val packageName = trimmed
                    .removePrefix("dexforge://apps/")
                    .removeSuffix("/manifest")
                readAppManifest(packageName, uri)
            }

            else -> throw IllegalArgumentException("Unsupported resource URI: $uri")
        }
    }

    private suspend fun readTaskEvents(taskId: String, uri: String): ReadResourceResult {
        require(taskId.isNotBlank()) { "Task ID cannot be blank in URI: $uri" }
        val taskDir = RootFileUtils.listFiles("/data/data/*/dexforge-output/tasks/$taskId")
            .getOrDefault(emptyList())
            .firstOrNull()
            ?: "/data/local/tmp/dexforge-output/tasks/$taskId"
        val eventsPath = "$taskDir/events.jsonl"

        if (!RootFileUtils.exists(eventsPath)) {
            return ReadResourceResult(
                contents = listOf(
                    ResourceContent(
                        uri = uri,
                        mimeType = "text/plain",
                        text = "# No events.jsonl found yet for task: $taskId",
                    ),
                ),
            )
        }

        val content = RootFileUtils.readText(eventsPath).getOrDefault("")
        return ReadResourceResult(
            contents = listOf(
                ResourceContent(
                    uri = uri,
                    mimeType = "application/x-ndjson",
                    text = content,
                ),
            ),
        )
    }

    private fun readAppManifest(packageName: String, uri: String): ReadResourceResult {
        require(packageName.isNotBlank()) { "Package name cannot be blank in URI: $uri" }

        val appInfo = try {
            PackageManagerCompat.getApplicationInfo(packageName, 0, 0)
        } catch (_: Throwable) {
            application.packageManager.getApplicationInfo(packageName, 0)
        }

        val apkPath = appInfo.sourceDir
            ?: throw IllegalStateException("Source APK path not found for package: $packageName")

        val xmlString = ZipFileCompat(apkPath).use { zip ->
            val entry = zip.getEntry("AndroidManifest.xml")
                ?: throw IllegalStateException("AndroidManifest.xml not found inside: $apkPath")
            val manifestBytes = zip.getInputStream(entry).use { it.readBytes() }
            AndroidBinXmlDecoder.decode(manifestBytes)
        }

        return ReadResourceResult(
            contents = listOf(
                ResourceContent(
                    uri = uri,
                    mimeType = "text/xml",
                    text = xmlString,
                ),
            ),
        )
    }
}
