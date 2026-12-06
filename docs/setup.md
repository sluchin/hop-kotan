# セットアップ

## Docker で開発する

1. Docker をインストールする。
2. ホストのユーザー ID を環境変数にエクスポートする (生成物が root 所有にならないように):

   ```bash
   export UID GID=$(id -g)
   ```

3. サービスを実行する (必ず `--rm` を付ける):

   | コマンド | 内容 |
   | :--- | :--- |
   | `docker compose run --rm build` | 全てのモジュールのビルド (APK: `app/build/outputs/apk/debug/hop-kotan-<版>-debug.apk`)。`private/kotan-mark.svg` (サブモジュール) があれば、アイコンを忽布古丹醸造のマークにする (その APK は配布しない) |
   | `docker compose run --rm test` | 単体テスト |
   | `docker compose run --rm coverage` | `core` の行と分岐が 100% か |
   | `docker compose run --rm format` / `format-fix` | 整形の確認 / 整形して書き換える |
   | `docker compose run --rm analyze` | 静的解析 (detekt と Android Lint) |
   | `docker compose run --rm docs` | ドキュメント (`core/build/dokka/html/index.html`) |
   | `docker compose run --rm scrape-taplist` | `data/taplist.json` と、履歴 `data/taplist/<日付>.json` と `data/taplist/index.json` を更新 |
   | `docker compose run --rm scrape-beers` | `data/beers.json` を更新 |
   | `docker compose run --rm clean` | 生成物を消す |
   | `docker compose run --rm dev` | 開発シェル |

## 実機へのインストール (ホストの adb)

```bash
adb install -r app/build/outputs/apk/debug/hop-kotan-*-debug.apk
```

ホストに `adb` を入れて、スマートフォンの「USB デバッグ」を有効にして、USB でつなぐ。

## ホストでビルドする (Docker を使わない)

JDK 17 と Android SDK をホストに入れると、Gradle で直接ビルドして、実機に入れられる。

### Android SDK (cmdline-tools) のインストール

SDK は `~/Android/Sdk` に入れる。

1. JDK 17 を入れる (例: `sudo apt install openjdk-17-jdk`)。JRE だけでは `javac` がなく、ビルドできない。
2. [Android Studio のダウンロードページ](https://developer.android.com/studio#command-line-tools-only) の「Command line tools only」から、Linux 用の `commandlinetools-linux-<版>_latest.zip` をダウンロードする。
3. `cmdline-tools/latest/` の配置になるように展開する:

   ```bash
   mkdir -p ~/Android/Sdk/cmdline-tools
   cd ~/Android/Sdk/cmdline-tools
   unzip ~/Downloads/commandlinetools-linux-*_latest.zip
   mv cmdline-tools latest
   ```

   `~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager` ができればよい。

4. ライセンスに同意して、必要なパッケージを入れる。版は `app/build.gradle.kts` の `compileSdk` と `buildToolsVersion` に合わせる:

   ```bash
   export ANDROID_HOME=~/Android/Sdk
   $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --licenses
   $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager "platforms;android-37" "build-tools;37.0.0" "platform-tools"
   ```

   パッケージ名が見つからないときは `sdkmanager --list` で確認する。

5. プロジェクトに SDK の場所を教える (`local.properties` は `.gitignore` の対象):

   ```bash
   echo "sdk.dir=$HOME/Android/Sdk" > local.properties
   ```

### ビルドと実機へのインストール

```bash
./gradlew -Dorg.gradle.java.home=/usr/lib/jvm/java-17-openjdk-amd64 :app:installDebug
```

- 既定の JDK が 17 でないときだけ、`-Dorg.gradle.java.home` が要る。
- 署名が違う同じパッケージ (`jp.hopkotan.app`) が端末にあると、`INSTALL_FAILED_UPDATE_INCOMPATIBLE` で失敗する。この場合はアンインストールして入れ直す。
- アンインストールすると、アプリのデータが消える。端末の旧版が debuggable なら、データを退避して戻せる:

  ```bash
  # 退避 (アンインストールの前)
  adb exec-out run-as jp.hopkotan.app tar cf - databases files shared_prefs app_webview > data.tar
  adb uninstall jp.hopkotan.app
  # 入れ直したあとに戻す
  adb shell "run-as jp.hopkotan.app tar xf -" < data.tar
  ```

## アイコンの素材 (private のサブモジュール)

公式のマークから作るアイコンを使うときは private のリポジトリ `hop-kotan-assets` (自分だけが、読める) をサブモジュール `private/` として取り込む。取り込まなくても、オリジナルのアイコンでビルドできる。

```bash
git submodule update --init private      # 取り込む (SSH で private のリポジトリを読める鍵が要る)
git submodule update --remote private    # 最新にする
```

CI (GitHub Actions) はサブモジュールを取り込まない。マークを入れたビルドは手元だけで使い、配布しない。

## GitHub Actions

| ワークフロー | 内容 |
| :--- | :--- |
| `build.yml` (CI) | push と PR で `build` `test` `coverage` `format` `analyze` `docs` を実行する |
| `update-data.yml` | 毎日 12:30 と 17:30 (JST) にタップリストを取得する (土日祝日は 12 時、平日は 17 時から開くため)。同じ回にビール (ORIGINALS と FREEDOMS と、タップに出たもの) の新しいものを探して、あれば保存する。タップリストとビールは別のファイルに保存する。手動 (Run workflow) でも実行できる。変わったときだけ、GitHub の Contents API で `data/*.json` をコミットする (API で作ったコミットは GitHub が署名する) |

`update-data.yml` は `permissions: contents: write` を宣言しているので、`data/*.json` をコミットできる。コミットできないときはリポジトリ (または組織) の Settings > Actions > General > Workflow permissions が書き込みを禁止していないか確認する。

## ツールの版 (実際に使うもの)

| 項目 | 版 |
| :--- | :--- |
| JDK | 17 (Docker のイメージ) |
| Android Gradle Plugin / compileSdk / minSdk | 9.4.1 / 37 / 33 |
| Material Components / AppCompat | 1.14.0 / 1.7.1 |
| Gradle | 9.8.1 (ラッパー) |
| Kotlin | 2.4.21 |
| jsoup | 1.23.2 |
| kotlinx-serialization-json | 1.11.0 |
| ktlint (プラグイン) / detekt / Dokka / JaCoCo | 14.2.0 / 1.23.8 / 2.2.0 / 0.8.15 |

## ログを見る

アプリのログは、Android の logcat に出ます (`app/src/main/kotlin/jp/hopkotan/app/AppLog.kt`)。タグは機能ごとです (`Data`、`NewBeers`、`Images`)。

```bash
# エミュレータ (Docker) のログを, タグで絞って見る (D はデバッグ以上)
docker compose exec emulator adb logcat -s Data:D NewBeers:D AndroidRuntime:E
# 実機 (USB でつなぐ) なら
adb logcat -s Data:D NewBeers:D AndroidRuntime:E
```

- デバッグのログ (`AppLog.d`) は、デバッグ版 (`assembleDebug`) だけで出ます。リリース版では情報 (`AppLog.i`)、警告 (`AppLog.w`)、エラー (`AppLog.e`) だけが出ます。
- アプリが落ちたときの例外は、`AndroidRuntime` のタグで出ます。
- Google Play で公開したら、落ちたときの例外と ANR (応答なし) は、Play Console の「Android Vitals」に集まります (アプリのコードは要りません。利用者が、使用状況と診断情報の送信を許可している端末から、集まります)。リリース版で R8 の難読化を有効にしたら、Play Console に、対応表 (`mapping.txt`) を上げると、例外の場所が読めます。
