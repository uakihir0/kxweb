> [日本語](./docs/README_ja.md)

# kxweb

![Maven metadata URL](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Frepo.repsy.io%2Fmvn%2Fuakihir0%2Fpublic%2Fwork%2Fsocialhub%2Fkxweb%2Fcore%2Fmaven-metadata.xml)

![badge][badge-jvm]
![badge][badge-js]
![badge][badge-ios]
![badge][badge-mac]

**This library is an X (Twitter) web client library compatible with [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html).**
It depends on [khttpclient] and internally uses Ktor Client.
Therefore, this library is available on Kotlin Multiplatform and platforms supported by Ktor Client.
The behavior on each platform depends on [khttpclient].

This project is strongly inspired by [Nitter](https://github.com/zedeus/nitter) and [bird](https://github.com/steipete/bird), which provide valuable insights into Twitter/X web API interactions.

**Note:** This library uses X (Twitter)'s unofficial/undocumented web APIs, which may change without notice. The API stability cannot be guaranteed, and functionality may break due to platform updates.

## Usage

Below is how to use it in Kotlin with Gradle on supported platforms.
**If you want to use it on Apple platforms, please refer to kxweb-spm or kxweb-cocoapods (coming soon).**
**Also, for usage in JavaScript, please refer to kxweb.js (coming soon).**
Please refer to the test code for how to use each API once available.

### Stable (Maven Central)

Once the library is published to Maven Central, you can use it as follows:

```kotlin:build.gradle.kts
repositories {
    mavenCentral()
}

dependencies {
    implementation("work.socialhub.kxweb:core:[VERSION]")
}
```

### Snapshot

```kotlin:build.gradle.kts
repositories {
    maven { url = uri("https://repo.repsy.io/mvn/uakihir0/public") }
}

dependencies {
    implementation("work.socialhub.kxweb:core:0.1.0-SNAPSHOT")
}
```

### Using as part of a regular Java project

All of the above can be added to and used in regular Java projects, too. All you have to do is to use the suffix `-jvm` when listing the dependency.

Here is a sample Maven configuration:

```xml
<dependency>
    <groupId>work.socialhub.kxweb</groupId>
    <artifactId>core-jvm</artifactId>
    <version>[VERSION]</version>
</dependency>
```

### Features

- **Authentication**: Cookie (`auth_token`/`ct0`), OAuth1, and guest-token modes, plus a multi-session pool with per-endpoint rate-limit tracking
- **Timeline Operations**: Home timeline, user tweets, list timelines, likes, and bookmarks
- **Tweet Operations**: Fetch single tweets, conversation threads, and replies; create and delete tweets
- **Engagement**: Like/unlike and retweet/unretweet
- **Search**: Tweet search, topic search, and user search (`SearchTimeline`)
- **User Operations**: Profiles, followers/following, and account info
- **Trends**: Location-based trending topics (`getTrendLocations`/`getTrends`)
- **Articles**: Read embedded X Article content on tweets
- **Explore & Media**: News timeline and chunked media upload

Detailed API usage examples are available through the test code under `core/src/jvmTest`.

#### Authentication

An X account is not strictly required for read-only access: `XWebFactory.instanceGuest()`
acquires a guest token automatically and can read public profiles, single tweets,
and trends. Search and conversation threads require a logged-in session — use
`XWebFactory.instance(authToken, csrfToken)` with cookies from a browser session,
or `XWebFactory.instanceOAuth(...)`.

## Native CLI (`xweb`)

A standalone native CLI is available for Linux x64, macOS ARM64, and Windows x64.
The CLI version is managed separately from the library version in `cli/version.txt`;
tagged `cli-v*` builds are published to [GitHub Releases](https://github.com/uakihir0/kxweb/releases)
automatically (library releases use `v*` tags). Linux and macOS binaries are distributed as
`.tar.gz` archives (`tar -xzf xweb-linux-x64.tar.gz` or `xweb-macos-arm64.tar.gz`; the included
`xweb` file is executable), and Windows is distributed as `xweb-windows-x64.exe`. Binaries are also
available from the artifacts of the **Build Native CLI** GitHub Actions workflow. Run
`./gradlew :cli:printCliVersion` to print the CLI version. To build locally:

```shell
# macOS ARM64
./gradlew :cli:linkReleaseExecutableMacosArm64
# Linux x64
./gradlew :cli:linkReleaseExecutableLinuxX64
# Windows x64
./gradlew :cli:linkReleaseExecutableMingwX64
```

The binary is generated under `cli/build/bin/<target>/releaseExecutable/`.

### Login and authentication

Run `xweb login` to start the interactive cookie input screen. Paste the full
`Cookie` string from `x.com` (containing `auth_token` and `ct0`), or leave it blank
to enter `auth_token` and `ct0` separately. Credentials are saved to
`~/.config/xweb/credentials.json` (`%APPDATA%\xweb\credentials.json` on Windows) with
user-only permissions on Unix. Use `xweb logout` to remove them and `xweb status` to
check the active credentials.

Credentials can also be provided through environment variables (these take precedence
over the saved credentials file):

- `XWEB_COOKIE` — full `x.com` cookie string containing `auth_token` and `ct0`
- `XWEB_AUTH_TOKEN` and `XWEB_CSRF_TOKEN` (or `XWEB_CT0`) — cookie values separately
- `XWEB_OAUTH_TOKEN` and `XWEB_OAUTH_SECRET` — OAuth1 credentials (JVM target only; OAuth1 signing is not supported on native builds, use cookie credentials)
- `XWEB_GUEST=1` — force guest mode
- `XWEB_CONFIG` — path to the credentials file
- `XWEB_CLIENT_TRANSACTION_ID` — explicit `x-client-transaction-id` header value

With no credentials the CLI falls back to read-only guest mode; pass `--guest` to force it.
All API commands print normalized JSON (`--compact`, `--raw`, and `-o FILE` are supported).
Normalized tweets include `inReplyToStatusId`, `quotedTweet` (nested ID/text/user),
`isAd` for promoted entries, `noteText` plus full `text` for `note_tweet` long posts,
and `urls` with destination `expandedUrl` values.

```shell
xweb login
xweb status
xweb account

xweb search tweets "Kotlin Multiplatform" --count 5 --type latest
xweb search topics "Claude リリース" --count 5
xweb search users "JetBrains"
xweb tweet get 1234567890123456789
xweb tweet detail 1234567890123456789
xweb tweet replies 1234567890123456789
xweb tweet thread 1234567890123456789
xweb home timeline --count 10
xweb user get uakihir0
xweb user tweets 123456789
xweb user followers 123456789
xweb timeline likes 123456789
xweb trend locations
xweb trend list --woeid 1
xweb explore news --tab trending
xweb bookmark list
xweb list timeline 1234567890

# Non-interactive login examples
XWEB_COOKIE='auth_token=...; ct0=...' xweb search tweets kotlin
xweb login --cookie 'auth_token=...; ct0=...'
xweb login --auth-token ... --csrf-token ...
```

Run `xweb --help` or `xweb <group> <command> --help` for the full command list.
`xweb search topics <query>` searches tweets about a topic and defaults to Top
results (`--type latest|top|media|photos|videos` is available). `xweb tweet replies`
and `xweb tweet thread` parse the conversation modules returned by `TweetDetail`.

### Important Notes

- **API Stability**: As this library relies on unofficial/undocumented X (Twitter) APIs, breaking changes may occur without prior notice
- **Rate Limiting**: Be mindful of X (Twitter)'s rate limiting policies when making requests
- **Privacy**: The design is influenced by privacy-focused approaches, handling requests server-side where possible

## License

MIT License

## Author

[Akihiro Urushihara](https://github.com/uakihir0)

[khttpclient]: https://github.com/uakihir0/khttpclient
[badge-android]: http://img.shields.io/badge/-android-6EDB8D.svg
[badge-android-native]: http://img.shields.io/badge/support-[AndroidNative]-6EDB8D.svg
[badge-wearos]: http://img.shields.io/badge/-wearos-8ECDA0.svg
[badge-jvm]: http://img.shields.io/badge/-jvm-DB413D.svg
[badge-js]: http://img.shields.io/badge/-js-F8DB5D.svg
[badge-js-ir]: https://img.shields.io/badge/support-[IR]-AAC4E0.svg
[badge-nodejs]: https://img.shields.io/badge/-nodejs-68a063.svg
[badge-linux]: http://img.shields.io/badge/-linux-2D3F6C.svg
[badge-windows]: http://img.shields.io/badge/-windows-4D76CD.svg
[badge-wasm]: https://img.shields.io/badge/-wasm-624FE8.svg
[badge-apple-silicon]: http://img.shields.io/badge/support-[AppleSilicon]-43BBFF.svg
[badge-ios]: http://img.shields.io/badge/-ios-CDCDCD.svg
[badge-mac]: http://img.shields.io/badge/-macos-111111.svg
[badge-watchos]: http://img.shields.io/badge/-watchos-C0C0C0.svg
[badge-tvos]: http://img.shields.io/badge/-tvos-808080.svg
