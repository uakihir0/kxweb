package work.socialhub.kxweb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.parameters.types.int
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import work.socialhub.kxweb.XWeb
import work.socialhub.kxweb.XWebException
import work.socialhub.kxweb.entity.share.Response
import work.socialhub.kxweb.model.MutationResult
import work.socialhub.kxweb.model.UploadMediaResult

abstract class BaseCliCommand(
    name: String,
    private val summary: String,
) : CliktCommand(name = name) {

    override fun help(context: Context): String = summary

    protected fun fail(message: String): Nothing {
        echo("Error: $message", err = true)
        throw ProgramResult(1)
    }

    protected fun failWithException(error: Exception, hint: String? = null): Nothing {
        val message = error.message?.takeIf { it.isNotBlank() } ?: "Unknown error"
        echo("Error: $message", err = true)
        if (error is XWebException) {
            error.status?.let { echo("HTTP status: $it", err = true) }
        }
        if (hint != null) {
            echo(hint, err = true)
        }
        throw ProgramResult(1)
    }
}

abstract class ApiCommand(
    name: String,
    summary: String,
) : BaseCliCommand(name, summary) {

    protected val configPath by option(
        "--config",
        metavar = "PATH",
        help = "Path to the credentials file (defaults to XWEB_CONFIG or ~/.config/xweb/credentials.json)",
    )

    protected val guest by option(
        "--guest",
        help = "Use guest authentication (read-only)",
    ).flag()

    protected val raw by option(
        "--raw",
        help = "Print the raw API response JSON instead of the normalized model",
    ).flag()

    protected val compact by option(
        "--compact",
        help = "Print compact JSON instead of pretty-printed JSON",
    ).flag()

    protected val outputFile by option(
        "-o",
        "--output",
        metavar = "FILE",
        help = "Write output to FILE instead of stdout",
    )

    protected fun runApi(block: (XWeb) -> Unit) {
        val auth = try {
            AuthResolver().resolve(
                explicitConfigPath = configPath,
                forceGuest = guest,
            )
        } catch (e: Exception) {
            failWithException(e)
        }

        val xweb = try {
            auth.createXWeb()
        } catch (e: Exception) {
            failWithException(e)
        }

        try {
            block(xweb)
        } catch (e: CliktError) {
            throw e
        } catch (e: Exception) {
            val hint = if (
                auth.isGuest &&
                ((e is XWebException && (e.status == 401 || e.status == 403)) ||
                    e.message?.contains("guest", ignoreCase = true) == true)
            ) {
                "Hint: This endpoint requires authentication. Run `xweb login` or set " +
                    "XWEB_COOKIE, or XWEB_AUTH_TOKEN and XWEB_CSRF_TOKEN."
            } else {
                null
            }
            failWithException(e, hint)
        }
    }

    protected fun <T> emit(response: Response<T>, serializer: KSerializer<T>) {
        val text = if (raw && response.json.isNotBlank()) {
            response.json
        } else {
            val json = if (compact) compactJson else prettyJson
            json.encodeToString(serializer, response.data)
        }
        writeOutput(text)
    }

    protected fun emitMutationResult(response: Response<MutationResult>) {
        emit(response, MutationResult.serializer())
        if (!response.data.success) {
            echo("Error: ${response.data.error ?: "Mutation failed"}", err = true)
            throw ProgramResult(1)
        }
    }

    protected fun emitUploadResult(response: Response<UploadMediaResult>) {
        emit(response, UploadMediaResult.serializer())
        if (!response.data.success) {
            echo("Error: ${response.data.error ?: "Media upload failed"}", err = true)
            throw ProgramResult(1)
        }
    }

    private fun writeOutput(text: String) {
        val path = outputFile
        if (path == null) {
            println(text)
            return
        }

        try {
            val target = Path(path)
            target.parent?.let { SystemFileSystem.createDirectories(it) }
            SystemFileSystem.sink(target).buffered().use { it.writeString(text) }
        } catch (e: Exception) {
            fail("Failed to write output file '$path': ${e.message ?: "I/O error"}")
        }
    }

    protected fun XWeb.currentUserId(): String {
        val response = account().getCurrentUserBlocking()
        return response.data.userId
            ?: response.data.user?.id
            ?: throw IllegalStateException(
                "Could not determine the current user ID. Pass the user ID explicitly."
            )
    }

    companion object {
        private val compactJson = Json {
            encodeDefaults = true
            explicitNulls = false
        }

        private val prettyJson = Json {
            encodeDefaults = true
            explicitNulls = false
            prettyPrint = true
            prettyPrintIndent = "  "
        }
    }
}

abstract class PagedApiCommand(
    name: String,
    summary: String,
) : ApiCommand(name, summary) {

    protected val count by option(
        "--count",
        metavar = "N",
        help = "Number of items to request (default: 20)",
    ).int().default(20).validate {
        require(it > 0) { "--count must be greater than 0" }
    }

    protected val cursor by option(
        "--cursor",
        metavar = "CURSOR",
        help = "Pagination cursor from a previous response",
    )
}
