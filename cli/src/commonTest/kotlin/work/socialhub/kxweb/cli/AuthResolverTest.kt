package work.socialhub.kxweb.cli

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class FakeCredentialsRepository(
    private val files: MutableMap<String, Credentials> = mutableMapOf(),
) : CredentialsRepository {
    override fun exists(path: String): Boolean = path in files

    override fun load(path: String): Credentials? = files[path]

    override fun save(path: String, credentials: Credentials) {
        files[path] = credentials
    }

    override fun delete(path: String): Boolean = files.remove(path) != null
}

class AuthResolverTest {

    private fun env(vararg pairs: Pair<String, String>): (String) -> String? {
        val map = pairs.toMap()
        return { name -> map[name] }
    }

    @Test
    fun environmentCookieHasPrecedenceOverFile() {
        val repo = FakeCredentialsRepository().also {
            it.save("/tmp/cfg.json", Credentials(authToken = "file-token", csrfToken = "file-ct0"))
        }
        val resolver = AuthResolver(
            env = env(
                "XWEB_COOKIE" to "auth_token=env-token; ct0=env-ct0",
                "XWEB_CONFIG" to "/tmp/cfg.json",
            ),
            repository = repo,
        )
        val auth = resolver.resolve()
        assertEquals(AuthSource.ENVIRONMENT, auth.source)
        assertEquals("env-token", auth.credentials.authToken)
        assertEquals("env-ct0", auth.credentials.csrfToken)
        assertFalse(auth.isGuest)
    }

    @Test
    fun environmentTokensWorkWithoutCookie() {
        val resolver = AuthResolver(
            env = env(
                "XWEB_AUTH_TOKEN" to "env-token",
                "XWEB_CSRF_TOKEN" to "env-ct0",
                "XWEB_CLIENT_TRANSACTION_ID" to "txid",
            ),
            repository = FakeCredentialsRepository(),
        )
        val auth = resolver.resolve()
        assertEquals(AuthSource.ENVIRONMENT, auth.source)
        assertEquals("env-token", auth.credentials.authToken)
        assertEquals("env-ct0", auth.credentials.csrfToken)
        assertEquals("txid", auth.credentials.clientTransactionId)
    }

    @Test
    fun environmentCt0AliasIsSupported() {
        val resolver = AuthResolver(
            env = env(
                "XWEB_AUTH_TOKEN" to "env-token",
                "XWEB_CT0" to "env-ct0",
            ),
            repository = FakeCredentialsRepository(),
        )
        assertEquals("env-ct0", resolver.resolve().credentials.csrfToken)
    }

    @Test
    fun incompleteEnvironmentThrows() {
        val resolver = AuthResolver(
            env = env("XWEB_AUTH_TOKEN" to "env-token"),
            repository = FakeCredentialsRepository(),
        )
        assertFailsWith<IllegalArgumentException> {
            resolver.resolve()
        }
    }

    @Test
    fun fileCredentialsAreUsedWhenEnvironmentIsUnset() {
        val repo = FakeCredentialsRepository().also {
            it.save("/tmp/cfg.json", Credentials(authToken = "file-token", csrfToken = "file-ct0"))
        }
        val resolver = AuthResolver(
            env = env("XWEB_CONFIG" to "/tmp/cfg.json"),
            repository = repo,
        )
        val auth = resolver.resolve()
        assertEquals(AuthSource.CREDENTIALS_FILE, auth.source)
        assertEquals("file-token", auth.credentials.authToken)
        assertEquals("/tmp/cfg.json", auth.configPath)
        assertFalse(auth.isGuest)
    }

    @Test
    fun guestModeIsUsedWithoutCredentials() {
        val resolver = AuthResolver(env = env(), repository = FakeCredentialsRepository())
        val auth = resolver.resolve()
        assertEquals(AuthSource.GUEST, auth.source)
        assertTrue(auth.isGuest)
        assertTrue(auth.credentials.guest)
    }

    @Test
    fun forceGuestSkipsEnvironmentAndFile() {
        val repo = FakeCredentialsRepository().also {
            it.save("/tmp/cfg.json", Credentials(authToken = "file-token", csrfToken = "file-ct0"))
        }
        val resolver = AuthResolver(
            env = env(
                "XWEB_COOKIE" to "auth_token=env-token; ct0=env-ct0",
                "XWEB_CONFIG" to "/tmp/cfg.json",
            ),
            repository = repo,
        )
        val auth = resolver.resolve(forceGuest = true)
        assertEquals(AuthSource.CLI_GUEST, auth.source)
        assertTrue(auth.isGuest)
    }

    @Test
    fun xwebGuestEnvironmentEnablesGuestMode() {
        val resolver = AuthResolver(
            env = env("XWEB_GUEST" to "true"),
            repository = FakeCredentialsRepository(),
        )
        val auth = resolver.resolve()
        assertEquals(AuthSource.ENVIRONMENT, auth.source)
        assertTrue(auth.isGuest)
    }

    @Test
    fun xwebGuestEnvironmentOverridesEnvironmentCredentials() {
        val resolver = AuthResolver(
            env = env(
                "XWEB_GUEST" to "1",
                "XWEB_COOKIE" to "auth_token=env-token; ct0=env-ct0",
            ),
            repository = FakeCredentialsRepository(),
        )
        val auth = resolver.resolve()
        assertEquals(AuthSource.ENVIRONMENT, auth.source)
        assertTrue(auth.isGuest)
        assertTrue(auth.credentials.guest)
    }

    @Test
    fun invalidCredentialsFileThrows() {
        val repo = FakeCredentialsRepository().also {
            it.save("/tmp/cfg.json", Credentials(authToken = "only-token"))
        }
        val resolver = AuthResolver(
            env = env("XWEB_CONFIG" to "/tmp/cfg.json"),
            repository = repo,
        )
        assertFailsWith<IllegalArgumentException> {
            resolver.resolve()
        }
    }

    @Test
    fun savedCookieStringIsNormalizedOnLoad() {
        val repo = FakeCredentialsRepository().also {
            it.save(
                "/tmp/cfg.json",
                Credentials(cookieString = "Cookie: foo=bar; auth_token=file-token; ct0=file-ct0"),
            )
        }
        val resolver = AuthResolver(
            env = env("XWEB_CONFIG" to "/tmp/cfg.json"),
            repository = repo,
        )
        val auth = resolver.resolve()
        assertEquals(AuthSource.CREDENTIALS_FILE, auth.source)
        assertFalse(auth.isGuest)
        assertEquals("file-token", auth.credentials.authToken)
        assertEquals("file-ct0", auth.credentials.csrfToken)
        assertEquals("foo=bar; auth_token=file-token; ct0=file-ct0", auth.credentials.cookieString)
    }

    @Test
    fun savedCookieStringGetsMissingTokenFromFields() {
        val repo = FakeCredentialsRepository().also {
            it.save(
                "/tmp/cfg.json",
                Credentials(cookieString = "foo=bar; ct0=file-ct0", authToken = "file-token"),
            )
        }
        val resolver = AuthResolver(
            env = env("XWEB_CONFIG" to "/tmp/cfg.json"),
            repository = repo,
        )
        val auth = resolver.resolve()
        assertEquals("foo=bar; ct0=file-ct0; auth_token=file-token", auth.credentials.cookieString)
        assertEquals("file-token", auth.credentials.authToken)
        assertEquals("file-ct0", auth.credentials.csrfToken)
        assertFalse(auth.isGuest)
    }

    @Test
    fun configPathResolution() {
        fun normalize(path: String) = path.replace('\\', '/')
        assertEquals("/custom/path.json", resolveConfigPath("/custom/path.json") { null })
        assertEquals(
            "/env/path.json",
            resolveConfigPath(null) { if (it == "XWEB_CONFIG") "/env/path.json" else null },
        )
        assertEquals(
            "/xdg/xweb/credentials.json",
            normalize(
                resolveConfigPath(null) { name ->
                    when (name) {
                        "XDG_CONFIG_HOME" -> "/xdg"
                        else -> null
                    }
                }
            ),
        )
        assertEquals(
            "/home/user/.config/xweb/credentials.json",
            normalize(
                resolveConfigPath(null) { name ->
                    when (name) {
                        "HOME" -> "/home/user"
                        else -> null
                    }
                }
            ),
        )
    }
}
