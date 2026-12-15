package work.socialhub.kxweb.cli

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Credentials(
    val authToken: String? = null,
    val csrfToken: String? = null,
    val cookieString: String? = null,
    val oauthToken: String? = null,
    val oauthSecret: String? = null,
    val guest: Boolean = false,
    val clientTransactionId: String? = null,
) {
    fun hasCookieCredentials(): Boolean {
        return (!authToken.isNullOrBlank() && !csrfToken.isNullOrBlank()) ||
            (!cookieString.isNullOrBlank() && !csrfToken.isNullOrBlank())
    }

    fun hasOAuthCredentials(): Boolean {
        return !oauthToken.isNullOrBlank() && !oauthSecret.isNullOrBlank()
    }

    fun hasUserCredentials(): Boolean = hasCookieCredentials() || hasOAuthCredentials()

    fun isOAuth(): Boolean = hasOAuthCredentials()
}

fun normalizeCookieString(input: String): String {
    var value = input.trim()
    if (value.startsWith("cookie:", ignoreCase = true)) {
        value = value.substringAfter(':').trim()
    }
    return value
}

fun parseCookieString(input: String): Map<String, String> {
    val cookie = normalizeCookieString(input)
    val result = linkedMapOf<String, String>()
    for (part in cookie.split(';')) {
        val item = part.trim()
        if (item.isEmpty()) continue
        val separator = item.indexOf('=')
        if (separator <= 0) continue
        val name = item.substring(0, separator).trim()
        if (name.isEmpty()) continue
        result[name] = item.substring(separator + 1).trim()
    }
    return result
}

fun extractCookieValue(input: String, name: String): String? {
    return parseCookieString(input)[name]?.takeIf { it.isNotBlank() }
}

fun appendCookieValue(cookie: String, name: String, value: String): String {
    return if (cookie.isBlank()) "$name=$value" else "$cookie; $name=$value"
}

fun credentialsFromCookie(
    cookieInput: String,
    authTokenOverride: String? = null,
    csrfTokenOverride: String? = null,
): Credentials {
    var cookie = normalizeCookieString(cookieInput)
    val parsed = parseCookieString(cookie)
    val authToken = parsed["auth_token"]?.takeIf { it.isNotBlank() }
        ?: authTokenOverride?.trim()?.takeIf { it.isNotBlank() }
        ?: throw IllegalArgumentException(
            "Cookie does not contain auth_token. Paste the full x.com cookie string or pass auth_token separately."
        )
    val csrfToken = parsed["ct0"]?.takeIf { it.isNotBlank() }
        ?: csrfTokenOverride?.trim()?.takeIf { it.isNotBlank() }
        ?: throw IllegalArgumentException(
            "Cookie does not contain ct0 (CSRF token). Paste the full x.com cookie string or pass ct0 separately."
        )

    if (parsed["auth_token"].isNullOrBlank()) {
        cookie = appendCookieValue(cookie, "auth_token", authToken)
    }
    if (parsed["ct0"].isNullOrBlank()) {
        cookie = appendCookieValue(cookie, "ct0", csrfToken)
    }

    return Credentials(
        authToken = authToken,
        csrfToken = csrfToken,
        cookieString = cookie,
    )
}

fun isTruthy(value: String?): Boolean {
    return when (value?.trim()?.lowercase()) {
        "1", "true", "yes", "on" -> true
        else -> false
    }
}

interface CredentialsRepository {
    fun exists(path: String): Boolean
    fun load(path: String): Credentials?
    fun save(path: String, credentials: Credentials)
    fun delete(path: String): Boolean
}

class FileCredentialsRepository : CredentialsRepository {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
        prettyPrint = true
        prettyPrintIndent = "  "
        exceptionsWithDebugInfo = false
    }

    override fun exists(path: String): Boolean {
        return runCatching { SystemFileSystem.exists(Path(path)) }.getOrDefault(false)
    }

    override fun load(path: String): Credentials? {
        val filePath = Path(path)
        if (!SystemFileSystem.exists(filePath)) return null
        val text = SystemFileSystem.source(filePath).buffered().use { it.readString() }
        if (text.isBlank()) return null
        return json.decodeFromString(Credentials.serializer(), text)
    }

    override fun save(path: String, credentials: Credentials) {
        val filePath = Path(path)
        filePath.parent?.let { SystemFileSystem.createDirectories(it) }
        val text = json.encodeToString(Credentials.serializer(), credentials)
        writePrivateFileAtomically(path, text)
    }

    override fun delete(path: String): Boolean {
        val filePath = Path(path)
        val metadata = SystemFileSystem.metadataOrNull(filePath) ?: return false
        if (metadata.isDirectory) {
            throw IllegalArgumentException("Refusing to delete directory: $path")
        }
        SystemFileSystem.delete(filePath, mustExist = false)
        return true
    }
}

fun resolveConfigPath(
    explicitPath: String?,
    env: (String) -> String? = ::getEnvVar,
): String {
    explicitPath?.takeIf { it.isNotBlank() }?.let { return it }
    env("XWEB_CONFIG")?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    env("APPDATA")?.trim()?.takeIf { it.isNotEmpty() }?.let {
        return Path(it, "xweb", "credentials.json").toString()
    }
    env("XDG_CONFIG_HOME")?.trim()?.takeIf { it.isNotEmpty() }?.let {
        return Path(it, "xweb", "credentials.json").toString()
    }
    val home = env("HOME")?.trim()?.takeIf { it.isNotEmpty() }
        ?: env("USERPROFILE")?.trim()?.takeIf { it.isNotEmpty() }
        ?: run {
            val drive = env("HOMEDRIVE")?.trim()?.takeIf { it.isNotEmpty() }
            val path = env("HOMEPATH")?.trim()?.takeIf { it.isNotEmpty() }
            if (drive != null && path != null) drive + path else null
        }
    if (home != null) {
        return Path(home, ".config", "xweb", "credentials.json").toString()
    }
    return "xweb-credentials.json"
}
