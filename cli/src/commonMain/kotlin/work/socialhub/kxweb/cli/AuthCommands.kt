package work.socialhub.kxweb.cli

import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import work.socialhub.kxweb.entity.account.GetCurrentUserResponse

class LoginCommand : BaseCliCommand(
    name = "login",
    summary = "Save X (Twitter) cookie credentials for the CLI (interactive when no options are given)",
) {
    private val cookie by option(
        "--cookie",
        metavar = "COOKIE",
        help = "Full x.com Cookie header or cookie string containing auth_token and ct0",
    )

    private val authToken by option(
        "--auth-token",
        metavar = "TOKEN",
        help = "Cookie value for auth_token",
    )

    private val csrfToken by option(
        "--csrf-token",
        "--ct0",
        metavar = "TOKEN",
        help = "Cookie value for ct0 (CSRF token)",
    )

    private val oauthToken by option(
        "--oauth-token",
        metavar = "TOKEN",
        help = "OAuth1 access token (JVM target only; native builds use cookie credentials)",
    )

    private val oauthSecret by option(
        "--oauth-secret",
        metavar = "SECRET",
        help = "OAuth1 access token secret (JVM target only; native builds use cookie credentials)",
    )

    private val guest by option(
        "--guest",
        help = "Save guest mode instead of user credentials",
    ).flag()

    private val verify by option(
        "--verify",
        help = "Verify the saved credentials by calling the account endpoint",
    ).flag()

    private val config by option(
        "--config",
        metavar = "PATH",
        help = "Path to the credentials file (defaults to XWEB_CONFIG or ~/.config/xweb/credentials.json)",
    )

    override fun run() {
        val credentials = try {
            normalizeCredentials(buildCredentials(), "credentials")
        } catch (e: Exception) {
            fail(e.message ?: "Failed to read credentials")
        }

        val path = resolveConfigPath(config, ::getEnvVar)
        try {
            FileCredentialsRepository().save(path, credentials)
        } catch (e: Exception) {
            fail("Failed to save credentials to $path: ${e.message ?: "I/O error"}")
        }

        echo("Saved credentials to $path")
        if (credentials.hasUserCredentials()) {
            echo("Run `xweb status` to check the active credentials, or `xweb account` to test the login.")
        } else {
            echo("Guest mode is enabled.")
        }

        val hasEnvCredentials = listOf(
            "XWEB_COOKIE",
            "XWEB_AUTH_TOKEN",
            "XWEB_CSRF_TOKEN",
            "XWEB_CT0",
            "XWEB_OAUTH_TOKEN",
        ).any { !getEnvVar(it).isNullOrBlank() }
        if (hasEnvCredentials) {
            echo(
                "Note: XWEB_* environment variables take precedence over the saved credentials.",
                err = true,
            )
        }

        if (verify) {
            verifyCredentials(credentials, path)
        }
    }

    private fun buildCredentials(): Credentials {
        if (guest) {
            val hasOtherOptions = !cookie.isNullOrBlank() ||
                !authToken.isNullOrBlank() ||
                !csrfToken.isNullOrBlank() ||
                !oauthToken.isNullOrBlank() ||
                !oauthSecret.isNullOrBlank()
            if (hasOtherOptions) {
                throw IllegalArgumentException("--guest cannot be combined with other credential options.")
            }
            return Credentials(guest = true)
        }

        if (!oauthToken.isNullOrBlank() || !oauthSecret.isNullOrBlank()) {
            if (oauthToken.isNullOrBlank() || oauthSecret.isNullOrBlank()) {
                throw IllegalArgumentException("Both --oauth-token and --oauth-secret are required.")
            }
            return Credentials(
                oauthToken = oauthToken,
                oauthSecret = oauthSecret,
            ).also { validateCredentials(it, "command line options") }
        }

        if (!cookie.isNullOrBlank()) {
            return credentialsFromCookie(
                cookieInput = cookie!!,
                authTokenOverride = authToken,
                csrfTokenOverride = csrfToken,
            )
        }

        if (!authToken.isNullOrBlank() || !csrfToken.isNullOrBlank()) {
            if (authToken.isNullOrBlank() || csrfToken.isNullOrBlank()) {
                throw IllegalArgumentException(
                    "Both --auth-token and --csrf-token (or --ct0) are required."
                )
            }
            return Credentials(
                authToken = authToken,
                csrfToken = csrfToken,
            )
        }

        return promptForCredentials()
    }

    private fun promptForCredentials(): Credentials {
        echo("X (Twitter) の認証情報を設定します。")
        echo("ブラウザで https://x.com にログインし、開発者ツールの Application > Cookies > x.com から")
        echo("auth_token と ct0 をコピーしてください。")
        echo("Cookie 文字列 (auth_token=...; ct0=...) を貼り付けるか、空欄で個別入力します。")

        val first = promptLine("Cookie: ")
            ?: throw IllegalArgumentException("Input cancelled.")
        val trimmed = first.trim()

        if (trimmed.isEmpty()) {
            val token = promptLine("auth_token: ")?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("auth_token is required.")
            val csrf = promptLine("ct0 (CSRF token): ")?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("ct0 (CSRF token) is required.")
            return Credentials(
                authToken = token,
                csrfToken = csrf,
            )
        }

        if (!trimmed.contains('=')) {
            // A single raw token was pasted; treat it as auth_token and ask for ct0.
            val csrf = promptLine("ct0 (CSRF token): ")?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("ct0 (CSRF token) is required.")
            return Credentials(
                authToken = trimmed,
                csrfToken = csrf,
            )
        }

        var cookieString = normalizeCookieString(trimmed)
        val parsed = parseCookieString(cookieString)
        val token = parsed["auth_token"]?.takeIf { it.isNotBlank() } ?: run {
            val entered = promptLine("auth_token が見つかりませんでした。auth_token: ")
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("auth_token is required.")
            cookieString = appendCookieValue(cookieString, "auth_token", entered)
            entered
        }
        val csrf = parsed["ct0"]?.takeIf { it.isNotBlank() } ?: run {
            val entered = promptLine("ct0 (CSRF token) が見つかりませんでした。ct0: ")
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("ct0 (CSRF token) is required.")
            cookieString = appendCookieValue(cookieString, "ct0", entered)
            entered
        }

        return Credentials(
            authToken = token,
            csrfToken = csrf,
            cookieString = cookieString,
        )
    }

    private fun promptLine(prompt: String): String? {
        return readSecretLine(prompt)
    }

    private fun verifyCredentials(credentials: Credentials, path: String) {
        try {
            val envClientTransactionId = getEnvVar("XWEB_CLIENT_TRANSACTION_ID")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val effectiveCredentials = if (credentials.clientTransactionId.isNullOrBlank()) {
                credentials.copy(clientTransactionId = envClientTransactionId)
            } else {
                credentials
            }
            val auth = ResolvedAuth(
                credentials = effectiveCredentials,
                source = AuthSource.CREDENTIALS_FILE,
                description = "credentials file ($path)",
                configPath = path,
            )
            val response = auth.createXWeb().account().getCurrentUserBlocking()
            val screenName = response.data.screenName
            if (screenName != null) {
                echo("Verified login as @$screenName")
            } else {
                echo("Verified login.")
            }
        } catch (e: Exception) {
            echo(
                "Warning: credentials were saved, but verification failed: ${e.message ?: "Unknown error"}",
                err = true,
            )
            throw ProgramResult(1)
        }
    }
}

class LogoutCommand : BaseCliCommand(
    name = "logout",
    summary = "Delete saved credentials",
) {
    private val config by option(
        "--config",
        metavar = "PATH",
        help = "Path to the credentials file (defaults to XWEB_CONFIG or ~/.config/xweb/credentials.json)",
    )

    override fun run() {
        val path = resolveConfigPath(config, ::getEnvVar)
        try {
            val deleted = FileCredentialsRepository().delete(path)
            if (deleted) {
                echo("Removed saved credentials: $path")
            } else {
                echo("No saved credentials found at $path")
            }
        } catch (e: Exception) {
            fail("Failed to remove credentials at $path: ${e.message ?: "I/O error"}")
        }
    }
}

class StatusCommand : BaseCliCommand(
    name = "status",
    summary = "Show which credentials the CLI will use",
) {
    private val config by option(
        "--config",
        metavar = "PATH",
        help = "Path to the credentials file (defaults to XWEB_CONFIG or ~/.config/xweb/credentials.json)",
    )

    private val guest by option(
        "--guest",
        help = "Show guest mode as if --guest were passed",
    ).flag()

    override fun run() {
        val auth = try {
            AuthResolver().resolve(
                explicitConfigPath = config,
                forceGuest = guest,
            )
        } catch (e: Exception) {
            fail(e.message ?: "Failed to resolve credentials")
        }

        val credentials = auth.credentials
        echo("Auth source: ${auth.description}")
        echo("Config path: ${auth.configPath}")
        echo(
            "Mode: ${
                when {
                    auth.isGuest -> "guest"
                    credentials.isOAuth() -> "oauth1"
                    else -> "cookie"
                }
            }"
        )
        if (!auth.isGuest) {
            if (credentials.isOAuth()) {
                echo("oauth_token: ${mask(credentials.oauthToken)}")
                echo("oauth_secret: ${mask(credentials.oauthSecret)}")
            } else {
                echo("auth_token: ${mask(credentials.authToken)}")
                echo("ct0: ${mask(credentials.csrfToken)}")
                echo(
                    "cookie header: ${
                        if (credentials.cookieString.isNullOrBlank()) {
                            "(generated from auth_token and ct0)"
                        } else {
                            "set (${credentials.cookieString.length} chars)"
                        }
                    }"
                )
            }
        }
        if (!credentials.clientTransactionId.isNullOrBlank()) {
            echo("client transaction ID: set")
        }
        if (auth.isGuest) {
            echo("Hint: run `xweb login` or set XWEB_COOKIE (or XWEB_AUTH_TOKEN and XWEB_CSRF_TOKEN) for authenticated endpoints.")
        }
    }

    private fun mask(value: String?): String {
        if (value.isNullOrBlank()) return "(not set)"
        if (value.length <= 8) return "*".repeat(value.length)
        return value.take(4) + "..." + value.takeLast(4)
    }
}

class AccountCommand : ApiCommand(
    name = "account",
    summary = "Get the currently authenticated account (Viewer)",
) {
    override fun run() = runApi { xweb ->
        val response = xweb.account().getCurrentUserBlocking()
        emit(response, GetCurrentUserResponse.serializer())
    }
}
