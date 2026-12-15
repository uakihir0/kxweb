package work.socialhub.kxweb.cli

import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.chmod

@OptIn(ExperimentalForeignApi::class)
actual fun restrictFilePermissions(path: String) {
    try {
        chmod(path, 0x180u)
    } catch (_: Throwable) {
        // Best effort only.
    }
}
