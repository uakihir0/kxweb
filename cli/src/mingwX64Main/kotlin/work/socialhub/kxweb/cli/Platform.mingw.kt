package work.socialhub.kxweb.cli

actual fun restrictFilePermissions(path: String) {
    // Windows uses ACLs; the credentials file inherits the user profile permissions.
}
