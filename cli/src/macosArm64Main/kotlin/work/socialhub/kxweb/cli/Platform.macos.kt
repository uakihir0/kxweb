package work.socialhub.kxweb.cli

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import platform.posix.ECHO
import platform.posix.O_CREAT
import platform.posix.O_EXCL
import platform.posix.O_WRONLY
import platform.posix.STDIN_FILENO
import platform.posix.TCSANOW
import platform.posix.close
import platform.posix.fflush
import platform.posix.fsync
import platform.posix.isatty
import platform.posix.open
import platform.posix.rename
import platform.posix.stdout
import platform.posix.tcgetattr
import platform.posix.tcsetattr
import platform.posix.termios
import platform.posix.unlink
import platform.posix.write
import kotlin.random.Random

@OptIn(ExperimentalForeignApi::class)
actual fun readSecretLine(prompt: String): String? = memScoped {
    val original = alloc<termios>()
    val modified = alloc<termios>()
    val isTty = isatty(STDIN_FILENO) != 0 && tcgetattr(STDIN_FILENO, original.ptr) == 0
    if (isTty) {
        tcgetattr(STDIN_FILENO, modified.ptr)
        modified.c_lflag = modified.c_lflag and ECHO.toULong().inv()
        tcsetattr(STDIN_FILENO, TCSANOW, modified.ptr)
    }
    try {
        print(prompt)
        fflush(stdout)
        readlnOrNull()?.trim()
    } finally {
        if (isTty) {
            tcsetattr(STDIN_FILENO, TCSANOW, original.ptr)
        }
        println()
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun writePrivateFileAtomically(path: String, content: String) {
    val bytes = content.encodeToByteArray()
    val directory = path.substringBeforeLast('/', ".")
    val fileName = path.substringAfterLast('/')
    var tempPath = ""
    var fd = -1
    var attempts = 0
    while (fd < 0 && attempts < 10) {
        attempts++
        tempPath = "$directory/.$fileName.tmp.${Random.nextInt(1, Int.MAX_VALUE)}"
        fd = open(tempPath, O_WRONLY or O_CREAT or O_EXCL, 0x180u)
    }
    if (fd < 0) {
        throw IllegalStateException("Failed to create temporary credentials file in $directory")
    }
    try {
        bytes.usePinned { pinned ->
            var offset = 0
            while (offset < bytes.size) {
                val written = write(
                    fd,
                    pinned.addressOf(offset),
                    (bytes.size - offset).convert(),
                )
                if (written < 0) {
                    throw IllegalStateException("Failed to write credentials file")
                }
                offset += written.toInt()
            }
        }
        if (fsync(fd) != 0) {
            throw IllegalStateException("Failed to sync credentials file")
        }
        val closeResult = close(fd)
        fd = -1
        if (closeResult != 0) {
            throw IllegalStateException("Failed to close credentials file")
        }
        if (rename(tempPath, path) != 0) {
            throw IllegalStateException("Failed to replace credentials file")
        }
    } catch (e: Exception) {
        if (fd >= 0) {
            close(fd)
        }
        unlink(tempPath)
        throw e
    }
}
