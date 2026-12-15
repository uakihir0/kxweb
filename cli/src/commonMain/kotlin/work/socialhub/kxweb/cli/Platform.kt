package work.socialhub.kxweb.cli

expect fun getEnvVar(name: String): String?

/**
 * Whether OAuth1 request signing is implemented for the current target.
 */
expect val isOAuthSupported: Boolean

/**
 * Read a line from standard input without echoing the typed characters on a terminal.
 */
expect fun readSecretLine(prompt: String): String?

/**
 * Atomically replace [path] with [content], creating the new file with owner-only
 * permissions where the platform supports it.
 */
expect fun writePrivateFileAtomically(path: String, content: String)
