package com.baimsg.android.root

import android.util.Base64
import com.baimsg.android.ipc.LocalServices
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * 基于 libsu Root Shell 与特权 NIO 文件系统的文件操作工具类。
 *
 * 在 Android 系统中，受沙箱安全隔离限制，普通应用进程无法直接读写其他应用的私有目录（例如 `/data/data/<package>/`）
 * 以及系统保留目录（例如 `/data/misc/installd/` 和 `/data/local/tmp/`）。
 * 本工具类优先使用 [LocalServices] 提供的特权 NIO 文件系统进行强类型直接读写；
 * 当特权服务尚未就绪时，透明降级至提权的 Root Shell 执行安全的文件读写与所有权修复（chown/chmod）。
 */
public object RootFileUtils {

    /**
     * 以 Root 权限向指定文件路径写入文本内容。
     *
     * 为避免文本中包含特殊字符、换行或单双引号引发 Shell 解析注入漏洞或截断，
     * 本实现内部将内容统一转换为 Base64 字符串后再通过解码管道原子写入目标文件。
     *
     * @param path 目标绝对路径，例如 `/data/data/com.example/dexforge/config.json`
     * @param content 需要写入的完整文本字符串
     * @return 执行结果包装，成功返回 [Result.success]，失败则包含对应异常
     */
    public suspend fun writeText(path: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(path.isNotBlank()) { "Path cannot be blank" }

            val base64Content = Base64.encodeToString(
                content.toByteArray(StandardCharsets.UTF_8),
                Base64.NO_WRAP,
            )
            // 先写入同一目录下的临时文件，然后再移动覆盖，防止写到一半进程崩溃导致文件损坏
            val tempPath = "$path.tmp_${System.currentTimeMillis()}"
            val writeCommand = "echo '$base64Content' | base64 -d > '$tempPath' && mv -f '$tempPath' '$path'"

            val result = Shell.cmd(writeCommand).exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to write to $path: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 以 Root 权限读取指定文件的完整文本内容。
     *
     * @param path 目标文件的绝对路径
     * @return 文件的全部文本内容，若文件不存在或读取失败则返回失败结果
     */
    public suspend fun readText(path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(path.isNotBlank()) { "Path cannot be blank" }

            val result = Shell.cmd("cat '$path'").exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to read from $path: ${result.err.joinToString("\n")}")
            }
            result.out.joinToString("\n")
        }
    }

    /**
     * 检查目标文件或目录在文件系统中是否存在。
     *
     * @param path 需要检查的绝对路径
     * @return true 表示存在，false 表示不存在或无法检查
     */
    public suspend fun exists(path: String): Boolean = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext false
        LocalServices.getFileSystemManager()?.let { fs ->
            runCatching {
                return@withContext fs.getFile(path).exists()
            }
        }
        val result = Shell.cmd("[ -e '$path' ]").exec()
        result.isSuccess
    }

    /**
     * 递归创建多级目录（类似 `mkdir -p`）。
     *
     * @param dirPath 目标目录路径
     * @return 结果对象，成功返回 Unit，失败抛出对应错误
     */
    public suspend fun mkdirs(dirPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(dirPath.isNotBlank()) { "DirPath cannot be blank" }
            LocalServices.getFileSystemManager()?.let { fs ->
                val dir = fs.getFile(dirPath)
                if (dir.exists() || dir.mkdirs()) {
                    return@runCatching
                }
            }
            val result = Shell.cmd("mkdir -p '$dirPath'").exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to mkdir $dirPath: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 递归删除指定的文件或目录（类似 `rm -rf`）。
     *
     * @param path 需要删除的绝对路径
     * @return 结果对象
     */
    public suspend fun delete(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(path.isNotBlank()) { "Path cannot be blank" }
            LocalServices.getFileSystemManager()?.let { fs ->
                val file = fs.getFile(path)
                if (file.exists() && file.delete()) {
                    return@runCatching
                }
            }
            val result = Shell.cmd("rm -rf '$path'").exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to delete $path: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 修改目标文件或目录的用户（UID）和用户组（GID）所有权。
     *
     * 关键应用场景：当通过 Root 权限向目标应用的私有沙箱目录注入配置文件后，该文件的所有者默认是 `root:root`，
     * 目标应用进程（运行在独立的非 root UID 下）将无权读取。
     * 必须调用此方法将其修改为目标应用的 UID/GID。
     *
     * @param path 目标绝对路径
     * @param uid 目标用户标识符（UID）
     * @param gid 目标用户组标识符（GID）
     * @param recursive 是否对子目录及文件递归应用所有权修改
     * @return 结果对象
     */
    public suspend fun chown(
        path: String,
        uid: Int,
        gid: Int,
        recursive: Boolean = false,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(path.isNotBlank()) { "Path cannot be blank" }
            val recursiveFlag = if (recursive) "-R " else ""
            val command = "chown $recursiveFlag$uid:$gid '$path'"
            val result = Shell.cmd(command).exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to chown $path to $uid:$gid: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 修改目标文件或目录的访问权限位（chmod）。
     *
     * @param path 目标绝对路径
     * @param mode POSIX 权限模式，例如 `"755"`（目录执行/读取）或 `"644"`（文件常规可读）
     * @param recursive 是否递归修改权限
     * @return 结果对象
     */
    public suspend fun chmod(
        path: String,
        mode: String,
        recursive: Boolean = false,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(path.isNotBlank()) { "Path cannot be blank" }
            val recursiveFlag = if (recursive) "-R " else ""
            val command = "chmod $recursiveFlag$mode '$path'"
            val result = Shell.cmd(command).exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to chmod $path to $mode: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 查询指定路径的所有者 UID。
     *
     * 常见用法：传入目标应用的数据目录 `/data/data/<package>`，直接获取系统分配给该应用的基础 UID。
     *
     * @param path 目标路径
     * @return 整数形式的 UID，查询失败或路径不存在则返回失败
     */
    public suspend fun getFileOwnerUid(path: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(path.isNotBlank()) { "Path cannot be blank" }
            // 优先尝试跟随符号链接 stat -L -c %u，若失败再尝试普通 stat -c %u
            val result = Shell.cmd("stat -L -c %u '$path'").exec()
            val effectiveResult = if (result.isSuccess && result.out.isNotEmpty()) {
                result
            } else {
                Shell.cmd("stat -c %u '$path'").exec()
            }
            if (!effectiveResult.isSuccess || effectiveResult.out.isEmpty()) {
                val errOutput = effectiveResult.err.joinToString("\n").ifBlank { effectiveResult.out.joinToString("\n") }
                throw IllegalStateException("Failed to get owner uid for $path (exit=${effectiveResult.code}): $errOutput")
            }
            val uidString = effectiveResult.out.firstOrNull()?.trim()
                ?: throw IllegalStateException("Empty output when querying UID of $path")
            uidString.toInt()
        }
    }

    /**
     * 以 Root 权限复制文件或目录。
     *
     * @param source 源文件或通配符路径，例如 `"/data/local/tmp/.../dex_01.dex"`
     * @param destination 目标路径或目标目录
     * @return 操作结果
     */
    public suspend fun copy(source: String, destination: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(source.isNotBlank()) { "Source cannot be blank" }
            require(destination.isNotBlank()) { "Destination cannot be blank" }
            val result = Shell.cmd("cp -f $source '$destination/'").exec()
            if (!result.isSuccess) {
                throw IllegalStateException("Failed to copy $source to $destination: ${result.err.joinToString("\n")}")
            }
        }
    }

    /**
     * 以 Root 权限列出匹配模式的文件列表。
     *
     * @param pattern 路径模式或通配符，例如 `"/sdcard/Download"` 下的特定文件匹配
     * @return 匹配的文件绝对路径列表
     */
    public suspend fun listFiles(pattern: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            require(pattern.isNotBlank()) { "Pattern cannot be blank" }
            val result = Shell.cmd("ls -d $pattern 2>/dev/null").exec()
            if (!result.isSuccess) {
                emptyList()
            } else {
                result.out.map { it.trim() }.filter { it.isNotBlank() }
            }
        }
    }

    /**
     * 检查目标二进制或文本文件中是否包含指定的字符串。
     *
     * @param path 目标文件绝对路径
     * @param token 待检索的字符串（例如 `"DexForgeRuntime"`）
     * @return true 表示文件中包含该字符串
     */
    public suspend fun fileContainsSymbol(path: String, token: String): Boolean = withContext(Dispatchers.IO) {
        if (path.isBlank() || token.isBlank()) return@withContext false
        Shell.cmd("grep -q '$token' '$path' 2>/dev/null").exec().isSuccess
    }

    /**
     * 以特权方式计算指定文件的 SHA-256（优先通过 RootService 的 NIO 文件流读取，回退 sha256sum）。
     *
     * @param path 目标文件绝对路径
     * @return 小写十六进制 SHA-256 字符串
     */
    public suspend fun sha256(path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(path.isNotBlank()) { "Path cannot be blank" }
            LocalServices.getFileSystemManager()?.let { fs ->
                runCatching {
                    val digest = MessageDigest.getInstance("SHA-256")
                    fs.getFile(path).newInputStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            digest.update(buffer, 0, count)
                        }
                    }
                    return@runCatching digest.digest().joinToString("") { byte ->
                        "%02x".format(byte.toInt() and 0xff)
                    }
                }.onSuccess { return@withContext Result.success(it) }
            }
            val result = Shell.cmd("sha256sum '$path' 2>/dev/null").exec()
            val hash = result.out.firstOrNull()?.trim()?.substringBefore(' ')?.lowercase()
            if (!result.isSuccess || hash.isNullOrBlank() || hash.length != 64) {
                throw IllegalStateException("Failed to compute sha256 for $path")
            }
            hash
        }
    }

    /**
     * 批量删除所有匹配通配符路径的文件或目录。
     *
     * @param patterns 通配符路径列表
     * @return 执行结果
     */
    public suspend fun deleteGlob(vararg patterns: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val joined = patterns.filter { it.isNotBlank() }.joinToString(" ")
            if (joined.isNotBlank()) {
                Shell.cmd("rm -rf $joined 2>/dev/null").exec()
            }
        }
    }
}
