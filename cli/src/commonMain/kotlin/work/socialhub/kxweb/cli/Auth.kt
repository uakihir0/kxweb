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

        credentialsFromEnvironment()?.let { credentials ->
            return ResolvedAuth(
                credentials = credentials,
                source = AuthSource.ENVIRONMENT,
                description = "environment variables",
                configPath = configPath,
            )
        }

        repository.load(configPath)?.let { stored ->
            validateCredentials(stored, "credentials file ($configPath)")
            if (stored.hasUserCredentials() || stored.guest) {
                val credentials = if (stored.clientTransactionId.isNullOrBlank()) {
                    stored.copy(clientTransactionId = envVar("XWEB_CLIENT_TRANSACTION_ID"))
                } else {
                    stored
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
        val guest = isTruthy(envVar("XWEB_GUEST"))
        val clientTransactionId = envVar("XWEB_CLIENT_TRANSACTION_ID")

        val hasAnyCredential = listOf(
            cookie,
            authToken,
            csrfToken,
            oauthToken,
            oauthSecret,
        ).any { it != null }
        if (!hasAnyCredential) {
            return if (guest) {
                Credentials(guest = true, clientTransactionId = clientTransactionId)
            } else {
                null
            }
        }

        if (oauthToken != null || oauthSecret != null) {
            if (oauthToken == null || oauthSecret == null) {
                throw IllegalArgumentException(
                    "Both XWEB_OAUTH_TOKEN and XWEB_OAUTH_SECRET are required when using OAuth."
                )
            }
            return Credentials(
                oauthToken = oauthToken,
                oauthSecret = oauthSecret,
                clientTransactionId = clientTransactionId,
            ).also { validateCredentials(it, "environment variables") }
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

        return Credentials(guest = true, clientTransactionId = clientTransactionId)
    }
}

fun validateCredentials(credentials: Credentials, sourceLabel: String = "credentials") {
    if (credentials.guest && !credentials.hasUserCredentials()) return

    if (!credentials.oauthToken.isNullOrBlank() || !credentials.oauthSecret.isNullOrBlank()) {
        if (credentials.oauthToken.isNullOrBlank() || credentials.oauthSecret.isNullOrBlank()) {
            throw IllegalArgumentException("$sourceLabel: both OAuth token and secret are required.")
        }
        return
    }

    if (!credentials.cookieString.isNullOrBlank()) {
        val values = parseCookieString(credentials.cookieString)
        if (credentials.csrfToken.isNullOrBlank() && values["ct0"].isNullOrBlank()) {
            throw IllegalArgumentException(
                "$sourceLabel: ct0 (CSRF token) is missing. Run `xweb login` again."
            )
        }
        if (credentials.authToken.isNullOrBlank() && values["auth_token"].isNullOrBlank()) {
            throw IllegalArgumentException(
                "$sourceLabel: auth_token is missing. Run `xweb login` again."
            )
        }
        return
    }

    if (!credentials.authToken.isNullOrBlank() || !credentials.csrfToken.isNullOrBlank()) {
        if (credentials.authToken.isNullOrBlank() || credentials.csrfToken.isNullOrBlank()) {
            throw IllegalArgumentException(
                "$sourceLabel: both auth_token and ct0 (CSRF token) are required. Run `xweb login` again."
            )
        }
        return
    }

    if (!credentials.guest) {
        throw IllegalArgumentException("$sourceLabel: no credentials configured. Run `xweb login`.")
    }
}
