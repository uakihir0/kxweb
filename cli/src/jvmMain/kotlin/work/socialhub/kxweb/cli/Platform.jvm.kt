package work.socialhub.kxweb.cli

actual fun getEnvVar(name: String): String? = System.getenv(name)

actual val isOAuthSupported: Boolean = true

actual fun restrictFilePermissions(path: String) {
    try {
        val file = java.io.File(path)
        file.setReadable(true, true)
        file.setWritable(true, true)
        file.setExecutable(false, false)
    } catch (_: Exception) {
        // Best effort only.
    }
}
