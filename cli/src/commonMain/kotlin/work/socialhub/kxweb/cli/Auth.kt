package work.socialhub.kxweb.cli

import work.socialhub.kxweb.XWeb
import work.socialhub.kxweb.XWebConfig
import work.socialhub.kxweb.XWebFactory

enum class AuthSource {
    CLI_GUEST,
    ENVIRONMENT,
    CREDENTIALS_FILE,
    GUEST,
}

data class ResolvedAuth(
    val credentials: Credentials,
    val source: AuthSource,
    val description: String,
    val configPath: String,
) {
    val isGuest: Boolean
        get() = !credentials.hasUserCredentials()

    fun createXWeb(): XWeb {
        val config = XWebConfig().also { cfg ->
            cfg.guestMode = isGuest
            cfg.authToken = credentials.authToken
            cfg.csrfToken = credentials.csrfToken
            cfg.cookieString = credentials.cookieString
            cfg.oauthToken = credentials.oauthToken
            cfg.oauthSecret = credentials.oauthSecret
            cfg.clientTransactionId = credentials.clientTransactionId
        }
        return XWebFactory.instance(config)
    }
}

class AuthResolver(
    private val env: (String) -> String? = ::getEnvVar,
    private val repository: CredentialsRepository = FileCredentialsRepository(),
) {
    fun resolve(explicitConfigPath: String? = null, forceGuest: Boolean = false): ResolvedAuth {
        val configPath = resolveConfigPath(explicitConfigPath, env)

        if (forceGuest) {
            return ResolvedAuth(
                credentials = Credentials(
                    guest = true,
                    clientTransactionId = envVar("XWEB_CLIENT_TRANSACTION_ID"),
                ),
                source = AuthSource.CLI_GUEST,
                description = "guest mode (--guest)",
                configPath = configPath,
            )
        }

        if (isTruthy(envVar("XWEB_GUEST"))) {
            return ResolvedAuth(
                credentials = Credentials(
                    guest = true,
                    clientTransactionId = envVar("XWEB_CLIENT_TRANSACTION_ID"),
                ),
                source = AuthSource.ENVIRONMENT,
                description = "guest mode (XWEB_GUEST)",
                configPath = configPath,
            )
        }

        credentialsFromEnvironment()?.let { credentials ->
            return ResolvedAuth(
                credentials = credentials,
                source = AuthSource.ENVIRONMENT,
                description = "environment variables",
                configPath = configPath,
            )
        }

        repository.load(configPath)?.let { stored ->
            val normalized = normalizeCredentials(stored, "credentials file ($configPath)")
            if (normalized.hasUserCredentials() || normalized.guest) {
                val credentials = if (normalized.clientTransactionId.isNullOrBlank()) {
                    normalized.copy(clientTransactionId = envVar("XWEB_CLIENT_TRANSACTION_ID"))
                } else {
                    normalized
                }
                return ResolvedAuth(
                    credentials = credentials,
                    source = if (credentials.hasUserCredentials()) {
                        AuthSource.CREDENTIALS_FILE
                    } else {
                        AuthSource.GUEST
                    },
                    description = if (credentials.hasUserCredentials()) {
                        "credentials file ($configPath)"
                    } else {
                        "guest mode (credentials file)"
                    },
                    configPath = configPath,
                )
            }
        }

        return ResolvedAuth(
            credentials = Credentials(
                guest = true,
                clientTransactionId = envVar("XWEB_CLIENT_TRANSACTION_ID"),
            ),
            source = AuthSource.GUEST,
            description = "guest mode (no credentials)",
            configPath = configPath,
        )
    }

    private fun envVar(name: String): String? {
        return env(name)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun credentialsFromEnvironment(): Credentials? {
        val cookie = envVar("XWEB_COOKIE")
        val authToken = envVar("XWEB_AUTH_TOKEN")
        val csrfToken = envVar("XWEB_CSRF_TOKEN") ?: envVar("XWEB_CT0")
        val oauthToken = envVar("XWEB_OAUTH_TOKEN")
        val oauthSecret = envVar("XWEB_OAUTH_SECRET")
        val clientTransactionId = envVar("XWEB_CLIENT_TRANSACTION_ID")

        val hasAnyCredential = listOf(
            cookie,
            authToken,
            csrfToken,
            oauthToken,
            oauthSecret,
        ).any { it != null }
        if (!hasAnyCredential) return null

        if (oauthToken != null || oauthSecret != null) {
            if (oauthToken == null || oauthSecret == null) {
                throw IllegalArgumentException(
                    "Both XWEB_OAUTH_TOKEN and XWEB_OAUTH_SECRET are required when using OAuth."
                )
            }
            return normalizeCredentials(
                Credentials(
                    oauthToken = oauthToken,
                    oauthSecret = oauthSecret,
                    clientTransactionId = clientTransactionId,
                ),
                "environment variables",
            )
        }

        if (cookie != null) {
            val credentials = try {
                credentialsFromCookie(
                    cookieInput = cookie,
                    authTokenOverride = authToken,
                    csrfTokenOverride = csrfToken,
                )
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException("${e.message} (XWEB_COOKIE)")
            }
            return credentials.copy(clientTransactionId = clientTransactionId)
        }

        if (authToken != null || csrfToken != null) {
            if (authToken == null || csrfToken == null) {
                throw IllegalArgumentException(
                    "Both XWEB_AUTH_TOKEN and XWEB_CSRF_TOKEN (or XWEB_CT0) are required."
                )
            }
            return Credentials(
                authToken = authToken,
                csrfToken = csrfToken,
                clientTransactionId = clientTransactionId,
            )
        }

        return null
    }
}

/**
 * Validate and normalize credentials so cookie-based credentials always expose
 * the auth_token and ct0 fields used for request headers.
 */
fun normalizeCredentials(credentials: Credentials, sourceLabel: String = "credentials"): Credentials {
    if (!credentials.oauthToken.isNullOrBlank() || !credentials.oauthSecret.isNullOrBlank()) {
        if (credentials.oauthToken.isNullOrBlank() || credentials.oauthSecret.isNullOrBlank()) {
            throw IllegalArgumentException("$sourceLabel: both OAuth token and secret are required.")
        }
        if (!isOAuthSupported) {
            throw IllegalArgumentException(
                "$sourceLabel: OAuth1 authentication is not supported on native builds. " +
                    "Use cookie credentials (run `xweb login` or set XWEB_COOKIE)."
            )
        }
        if (
            !credentials.cookieString.isNullOrBlank() ||
            !credentials.authToken.isNullOrBlank() ||
            !credentials.csrfToken.isNullOrBlank()
        ) {
            throw IllegalArgumentException(
                "$sourceLabel: OAuth credentials cannot be combined with cookie credentials."
            )
        }
        return credentials.copy(guest = false)
    }

    if (!credentials.cookieString.isNullOrBlank()) {
        var cookie = normalizeCookieString(credentials.cookieString)
        val values = parseCookieString(cookie)
        val authToken = values["auth_token"]?.takeIf { it.isNotBlank() }
            ?: credentials.authToken?.trim()?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException(
                "$sourceLabel: auth_token is missing. Run `xweb login` again."
            )
        val csrfToken = values["ct0"]?.takeIf { it.isNotBlank() }
            ?: credentials.csrfToken?.trim()?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException(
                "$sourceLabel: ct0 (CSRF token) is missing. Run `xweb login` again."
            )
        if (values["auth_token"].isNullOrBlank()) {
            cookie = appendCookieValue(cookie, "auth_token", authToken)
        }
        if (values["ct0"].isNullOrBlank()) {
            cookie = appendCookieValue(cookie, "ct0", csrfToken)
        }
        return credentials.copy(
            authToken = authToken,
            csrfToken = csrfToken,
            cookieString = cookie,
            guest = false,
        )
    }

    if (!credentials.authToken.isNullOrBlank() || !credentials.csrfToken.isNullOrBlank()) {
        if (credentials.authToken.isNullOrBlank() || credentials.csrfToken.isNullOrBlank()) {
            throw IllegalArgumentException(
                "$sourceLabel: both auth_token and ct0 (CSRF token) are required. Run `xweb login` again."
            )
        }
        return credentials.copy(
            authToken = credentials.authToken.trim(),
            csrfToken = credentials.csrfToken.trim(),
            guest = false,
        )
    }

    if (credentials.guest) return credentials

    throw IllegalArgumentException("$sourceLabel: no credentials configured. Run `xweb login`.")
}

fun validateCredentials(credentials: Credentials, sourceLabel: String = "credentials") {
    normalizeCredentials(credentials, sourceLabel)
}
