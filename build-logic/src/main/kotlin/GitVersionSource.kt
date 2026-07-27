import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.internal.cc.base.logger
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import javax.inject.Inject

/**
 * Create by Baimsg on 2025/11/18
 *
 */
interface GitVersionParameters : ValueSourceParameters

abstract class GitVersionSource @Inject constructor(private val execOperations: ExecOperations) :
    ValueSource<Int, GitVersionParameters> {

    override fun obtain(): Int = runCatching {
        val stdout = ByteArrayOutputStream()
        val result = execOperations.exec {
            commandLine("git", "rev-list", "HEAD", "--count")
            standardOutput = stdout
            isIgnoreExitValue = true
            errorOutput = ByteArrayOutputStream()
        }
        if (result.exitValue == 0) {
            stdout.toString().trim().toInt()
        } else {
            logger.error("Warning: Could not get git rev-list. (Exit code: ${result.exitValue})")
            1
        }
    }.onFailure {
        logger.error("Warning: Failed to execute git command: ${it.message}")
    }.getOrDefault(1)
}