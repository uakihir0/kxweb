package work.socialhub.kxweb.cli

expect fun getEnvVar(name: String): String?

/**
 * Best-effort restriction of a file to the current user (0600 on Unix).
 */
expect fun restrictFilePermissions(path: String)
