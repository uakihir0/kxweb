package work.socialhub.kxweb.cli

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.getenv

@OptIn(ExperimentalForeignApi::class)
actual fun getEnvVar(name: String): String? {
    return getenv(name)?.toKString()
}

actual val isOAuthSupported: Boolean = false
