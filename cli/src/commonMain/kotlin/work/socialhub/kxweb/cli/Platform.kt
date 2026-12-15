package work.socialhub.kxweb.cli

expect fun getEnvVar(name: String): String?

/**
 * Whether OAuth1 request signing is implemented for the current target.
 */
expect val isOAuthSupported: Boolean

/**
 * Best-effort restriction of a file to the current user (0600 on Unix).
 */
expect fun restrictFilePermissions(path: String)
