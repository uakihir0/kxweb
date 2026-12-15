package work.socialhub.kxweb.cli

import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions

actual fun getEnvVar(name: String): String? = System.getenv(name)

actual val isOAuthSupported: Boolean = true

actual fun readSecretLine(prompt: String): String? {
    val console = System.console()
    if (console != null) {
        val chars = console.readPassword("%s", prompt)
        println()
        return chars?.concatToString()?.trim()
    }
    print(prompt)
    System.out.flush()
    val line = readlnOrNull()
    println()
    return line?.trim()
}

actual fun writePrivateFileAtomically(path: String, content: String) {
    val target = Paths.get(path)
    val parent = target.toAbsolutePath().parent ?: Paths.get(".").toAbsolutePath()
    val prefix = "." + target.fileName.toString() + "."
    val temp = try {
        val permissions = PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("rw-------"),
        )
        Files.createTempFile(parent, prefix, ".tmp", permissions)
    } catch (_: UnsupportedOperationException) {
        Files.createTempFile(parent, prefix, ".tmp")
    }
    try {
        Files.writeString(temp, content)
        try {
            Files.move(
                temp,
                target,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
        }
    } catch (e: Exception) {
        try {
            Files.deleteIfExists(temp)
        } catch (_: Exception) {
            // Best effort cleanup.
        }
        throw e
    }
}
