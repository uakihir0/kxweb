# kxweb

![Maven metadata URL](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Frepo.repsy.io%2Fmvn%2Fuakihir0%2Fpublic%2Fwork%2Fsocialhub%2Fkxweb%2Fcore%2Fmaven-metadata.xml)

![badge][badge-jvm]
![badge][badge-ios]
![badge][badge-mac]
![badge][badge-windows]
![badge][badge-linux]

**このライブラリは [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) に対応した X (Twitter) web クライアントライブラリです。**
[khttpclient] を依存関係に持っており、 内部で Ktor Client を使用しています。
そのため、本ライブラリは、Kotlin Multiplatform かつ Ktor Client がサポートしているプラットフォームであれば利用可能です。
各プラットフォームでどのような挙動をするのかについては、[khttpclient] に依存します。

このプロジェクトは [Nitter](https://github.com/zedeus/nitter) と [bird](https://github.com/steipete/bird) から強い影響を受けており、Twitter/X web API との連携に関する貴重な知見を提供しています。

**注意:** このライブラリは X (Twitter) の非公式/非公開の web API を使用しています。API は予告なく変更される可能性があり、安定性は保証されません。プラットフォームの更新により機能が動作しなくなる可能性があります。

## 使い方

以下は対応するプラットフォームにおいて Gradle を用いて Kotlin で使用する際の使い方になります。
**Apple プラットフォームで使用する場合は、kxweb-spm または kxweb-cocoapods を参照してください（準備中）。**
**また、JavaScript で使用する場合は、kxweb.js を参照してください（準備中）。**
各 API の使用方法については、実装が進むにつれてテストコードを参照してください。

### Stable (Maven Central)

ライブラリが Maven Central に公開された際は、以下のように使用できます。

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

### 通常の Java プロジェクトの一部として使用する

上記のすべては、通常の Java プロジェクトにも追加して使用できます。依存関係をリストする際に、サフィックス `-jvm` を使用するだけです。

Maven の設定例は以下の通りです。

```xml
<dependency>
    <groupId>work.socialhub.kxweb</groupId>
    <artifactId>core-jvm</artifactId>
    <version>[VERSION]</version>
</dependency>
```

### 機能

- **認証**: Cookie (`auth_token`/`ct0`)、OAuth1、ゲストトークンの各方式に加え、エンドポイント単位でレート制限を追跡するマルチセッションプール
- **タイムライン操作**: ホームタイムライン、ユーザーのツイート、リストタイムライン、いいね、ブックマーク
- **ツイート操作**: 単一ツイート・会話スレッド・返信の取得、ツイートの作成と削除
- **エンゲージメント**: いいね／いいね解除、リツイート／リツイート解除
- **検索**: ツイート検索、話題の検索、ユーザー検索 (`SearchTimeline`)
- **ユーザー操作**: プロフィール、フォロー／フォロワー、アカウント情報
- **トレンド**: 地域別のトレンド (`getTrendLocations`/`getTrends`)
- **記事**: ツイートに埋め込まれた X の記事 (Article) の読み取り
- **Explore・メディア**: ニュースタイムライン、チャンク方式のメディアアップロード

詳細な API 使用例は `core/src/jvmTest` のテストコードを参照してください。

#### 認証について

読み取り専用のアクセスには X アカウントは必須ではありません。`XWebFactory.instanceGuest()`
はゲストトークンを自動取得し、公開プロフィール・単一ツイート・トレンドを読み取れます。
検索と会話スレッドはログイン済みセッションが必要で、ブラウザの Cookie を使う
`XWebFactory.instance(authToken, csrfToken)` または `XWebFactory.instanceOAuth(...)` を利用してください。

## ネイティブ CLI (`xweb`)

Linux x64、macOS ARM64、Windows x64 向けのネイティブ CLI を提供しています。
CLI のバージョンは本体ライブラリとは切り離して `cli/version.txt` で管理しています。
`cli-v*` タグのビルドは自動で [GitHub Releases](https://github.com/uakihir0/kxweb/releases) に
添付されます（ライブラリのリリースは従来どおり `v*` タグです）。
Linux と macOS 向けバイナリは `.tar.gz` アーカイブで配布されます
（`tar -xzf xweb-linux-x64.tar.gz` または `xweb-macos-arm64.tar.gz` で展開すると実行可能な
`xweb` が取り出せます）。Windows 向けは `xweb-windows-x64.exe` です。
GitHub Actions の **Build Native CLI** ワークフローの Artifacts からもダウンロードできます。
CLI のバージョンは `./gradlew :cli:printCliVersion` で確認できます。
ローカルでビルドする場合は以下を実行します。

```shell
# macOS ARM64
./gradlew :cli:linkReleaseExecutableMacosArm64
# Linux x64
./gradlew :cli:linkReleaseExecutableLinuxX64
# Windows x64
./gradlew :cli:linkReleaseExecutableMingwX64
```

バイナリは `cli/build/bin/<target>/releaseExecutable/` に生成されます。

### ログインと認証

`xweb login` を実行するとクッキーの入力画面に入ります。`x.com` の `Cookie` 文字列
（`auth_token` と `ct0` を含むもの）を貼り付けるか、空欄で `auth_token` と `ct0` を
個別に入力してください。認証情報は `~/.config/xweb/credentials.json`
（Windows では `%APPDATA%\xweb\credentials.json`）に保存され、Unix では本人のみ読み書き可能な
権限に設定されます。削除は `xweb logout`、現在の認証状態の確認は `xweb status` で行えます。

環境変数からも認証情報を受け取れます（保存済みの認証情報より優先されます）。

- `XWEB_COOKIE` — `auth_token` と `ct0` を含む `x.com` の Cookie 文字列
- `XWEB_AUTH_TOKEN` と `XWEB_CSRF_TOKEN`（または `XWEB_CT0`） — Cookie の値を個別に指定
- `XWEB_OAUTH_TOKEN` と `XWEB_OAUTH_SECRET` — OAuth1 認証情報（JVM ターゲットのみ。ネイティブでは OAuth1 署名に未対応のため Cookie 認証を使用してください）
- `XWEB_GUEST=1` — ゲストモードを強制
- `XWEB_CONFIG` — 認証情報ファイルのパス
- `XWEB_CLIENT_TRANSACTION_ID` — `x-client-transaction-id` ヘッダー値

認証情報がない場合は読み取り専用のゲストモードにフォールバックします（`--guest` で強制可能）。
各 API コマンドは正規化された JSON を出力します（`--compact`、`--raw`、`-o FILE` に対応）。
正規化されたツイートには、返信先 `inReplyToStatusId`、引用元 `quotedTweet`（ID・本文・ユーザーを含む）、
広告判定の `isAd`、`note_tweet` の全文を示す `noteText`（`text` も全文）、
リンク先 URL `expandedUrl` を含む `urls` が含まれます。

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

# 非対話でのログイン例
XWEB_COOKIE='auth_token=...; ct0=...' xweb search tweets kotlin
xweb login --cookie 'auth_token=...; ct0=...'
xweb login --auth-token ... --csrf-token ...
```

コマンドの一覧は `xweb --help`、各コマンドの詳細は `xweb <group> <command> --help` で確認できます。
`xweb search topics <query>` は話題に関するツイートを検索し、既定では Top の結果を返します
（`--type latest|top|media|photos|videos` を指定可能）。`xweb tweet replies` と
`xweb tweet thread` は `TweetDetail` が返す会話モジュール（返信・スレッド）を解析します。

### 重要な注意事項

- **API の安定性**: このライブラリは非公式/非公開の X (Twitter) API に依存しているため、予告なく破壊的な変更が発生する可能性があります
- **レート制限**: リクエストを行う際は、X (Twitter) のレート制限ポリシーに注意してください
- **プライバシー**: 設計はプライバシーに配慮したアプローチの影響を受けており、可能な限りサーバーサイドでリクエストを処理します

## ライセンス

MIT License

## 作者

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
