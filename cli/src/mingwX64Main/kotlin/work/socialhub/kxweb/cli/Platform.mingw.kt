package work.socialhub.kxweb.cli

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString
import platform.posix.fflush
import platform.windows.DWORDVar
import platform.windows.ENABLE_ECHO_INPUT
import platform.windows.GetConsoleMode
import platform.windows.GetStdHandle
import platform.windows.STD_INPUT_HANDLE
import platform.windows.SetConsoleMode
import kotlin.random.Random

@OptIn(ExperimentalForeignApi::class)
actual fun readSecretLine(prompt: String): String? {
    val handle = GetStdHandle(STD_INPUT_HANDLE)
    var originalMode = 0u
    val isConsole = memScoped {
        val mode = alloc<DWORDVar>()
        if (handle == null) return@memScoped false
        if (GetConsoleMode(handle, mode.ptr) == 0) return@memScoped false
        originalMode = mode.value
        true
    }
    if (isConsole) {
        SetConsoleMode(handle, originalMode and ENABLE_ECHO_INPUT.toUInt().inv())
    }
    try {
        print(prompt)
        fflush(null)
        return readlnOrNull()?.trim()
    } finally {
        if (isConsole) {
            SetConsoleMode(handle, originalMode)
        }
        println()
    }
}

actual fun writePrivateFileAtomically(path: String, content: String) {
    val target = Path(path)
    val directory = target.parent?.toString() ?: "."
    var tempPath = Path(path)
    var attempts = 0
    while (true) {
        attempts++
        tempPath = Path(directory, ".${target.name}.tmp.${Random.nextInt(1, Int.MAX_VALUE)}")
        if (!SystemFileSystem.exists(tempPath)) break
        if (attempts > 10) {
            throw IllegalStateException("Failed to create temporary credentials file")
        }
    }
    try {
        SystemFileSystem.sink(tempPath).buffered().use { it.writeString(content) }
        SystemFileSystem.atomicMove(tempPath, target)
    } catch (e: Exception) {
        try {
            if (SystemFileSystem.exists(tempPath)) {
                SystemFileSystem.delete(tempPath, mustExist = false)
            }
        } catch (_: Exception) {
            // Best effort cleanup.
        }
        throw e
    }
}
