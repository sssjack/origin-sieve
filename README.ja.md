# OriginSieve

**値が変わらなくても、Spring Boot の設定をどのソースが上書きしたかを検出します。**

[English](README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) | [デモを開く](https://sssjack.github.io/origin-sieve/?lang=ja) · [v0.1.0 をダウンロード](https://github.com/sssjack/origin-sieve/releases/tag/v0.1.0) · [他のツールとの比較](docs/comparison.md) · [MIT ライセンス](LICENSE)

昨日まで `demo.mode` は `application-prod.properties` から読み込まれていました。今日のデプロイでは環境変数に同じ値が設定されました。値を比較しても差はありませんが、次にファイルだけを編集しても変更は反映されません。OriginSieve はアプリ本体を起動せずに二つの起動条件を比較し、採用された設定と、それによって上書きされた設定の出所を示します。「このキーはこのファイルから読むこと」を CI の通過条件にもできます。

![OriginSieve のレポート画面で二つの起動条件を比較](https://sssjack.github.io/origin-sieve/preview.ja.png)

[公式サイトで元画像を開く](https://sssjack.github.io/origin-sieve/preview.ja.png)

## まず、失敗する例を試す

**JDK 21 と Maven 3.9** を用意し、ソースツリーのルートで実行します。

```sh
mvn clean verify
java -jar target/origin-sieve.jar compare examples/before.json examples/after.json
java -jar target/origin-sieve.jar compare examples/before.json examples/drift.json
```

最後のコマンドは**失敗するのが正しい結果**です。`demo.mode` の値は同じでも、環境変数がファイルより優先されています。比較先のルールが指定ファイルを要求するため、終了コードは非ゼロになります。比較した設定値は出力しません。サンプルでは `SOURCE_CHANGED`、`valueChanged: false`、`file:application-prod.properties`（2 行目）→ `env` と表示されます。コマンドの `drift.json` を `missing.json` に置き換えると、必須ファイルが見つからず `UNKNOWN` と `MISSING_REQUIRED_FILE` が返ります。

**ビルドせずに使うには**、[リリースページ](https://github.com/sssjack/origin-sieve/releases/tag/v0.1.0)で[単体 JAR](https://github.com/sssjack/origin-sieve/releases/download/v0.1.0/origin-sieve-0.1.0.jar)（Java は別途必要）、または Java ランタイム同梱のインストーラーを選んでください。Linux x64 は `.deb`、Windows x64 は `.msi`、macOS は CPU に合った arm64 または x64 の `.pkg` を使います。サンプルは[サンプル ZIP](https://github.com/sssjack/origin-sieve/releases/download/v0.1.0/origin-sieve-0.1.0-examples.zip) に入っています。展開後、現在のディレクトリから `examples/before.json` が見えることを確認してください。ダウンロードしたファイルの SHA-256 を `SHA256SUMS` と照合します（macOS: `shasum -a 256 ファイル名`、PowerShell: `Get-FileHash ファイル名 -Algorithm SHA256`）。インストーラーは未署名で、macOS パッケージは未公証です。署名が必須の端末では保護を無効にせず、承認済みの手順でソースからビルドしてください。

Linux/macOS にインストールした場合、上記の `java -jar target/origin-sieve.jar` を `origin-sieve` に置き換えます。Windows PowerShell の例：`& "$env:LOCALAPPDATA\OriginSieve\origin-sieve.exe" compare examples/before.json examples/after.json`。単体 JAR を使う場合は、ダウンロードした実際のファイル名を指定します。

## 起動条件を書く

このマニフェストを設定ファイルの隣に置きます。相対パスの起点はコマンドを実行した場所ではなく、**マニフェストがあるディレクトリ**です。比較用の一組は[サンプル](examples/)にあります。

```json
{
  "files": ["application.properties"],
  "profiles": ["prod"],
  "env": {},
  "cli": {},
  "watch": ["demo.mode"],
  "expect": {"demo.mode": "file:application-prod.properties"}
}
```

- **`files`**：ローカルの `.properties`、`.yaml`、`.yml` ファイルを順番に指定します。ここに列挙したファイルは必須です。`optional:` を付けると省略できます。プロファイル名から自動的に探す派生ファイルは必須ではありません。なければデプロイを止めたいファイルは明示してください。
- **`profiles`、`env`、`cli`**：有効なプロファイル、模擬環境変数、模擬コマンドライン設定です。例えば `env` に `DEMO_MODE`、`cli` に `demo.mode` を指定できます。実行マシンの環境変数や JVM のシステムプロパティを起動条件としては使いません。
- **`watch`**：監視するスカラー値のキーを正規形式で一つ以上指定します。両方のマニフェストに同じリストを指定してください。**`expect`**：比較先（第 2 引数）だけに適用する任意のルールです。設定元には `file:相対パス`、`env`、`cli` を指定できます。ルールに違反しない差分だけでは失敗になりません。

## 終了コードと CI

| コード | 意味 | 次に確認すること |
|---:|---|---|
| 0 | 比較完了。比較先のルールを満たした、またはルールがない。 | 必要に応じて差分を確認する。 |
| 1 | 比較は完了したが、期待したソースが使われていない。 | 採用されたソースと上書きされたソースを確認し、起動設定かルールを見直す。 |
| 2 | 必須ファイルの欠落、無効なマニフェスト、未対応の入力などで判定できない。 | 入力を修正して再試行する。「差分なし」ではない。 |

CI では比較コマンドを**独立したステップ**にし、パイプ先の整形コマンドで終了コードを上書きしないようにします。末尾に `> report.json` を付けると結果を保存できます。`python3 -m http.server 8000 --bind 127.0.0.1 --directory site` で[ローカルのレポート画面](http://127.0.0.1:8000/)を開き、レポートを選択してください。ブラウザーは渡された JSON を表示するだけで、Java エンジンの代わりに設定を解決しません。静的ホストには **`site/` だけ**を配置し、リポジトリのルート、マニフェスト、実際のレポートは公開しないでください。


### テストを再現する

v0.1.0 は Linux / JDK 21 のクリーンビルドで Maven テスト 26 件（入力・エンジン 23 件、参照起動 3 件）に合格しました。`mvn test` は最小構成の Spring アプリを三つの独立した JVM で起動し、各シナリオで 3 キーの実効値とソースの優先順位を照合します。配布用 JAR をブラックボックスとして検証するには、JDK 21 と Python 3.8+ を PATH に設定して `python3 qa/verify_cli.py target/origin-sieve.jar` を実行してください。[パッケージの作成とリリース](scripts/README.md) · [受け入れテストの範囲](qa/README.md) · [ネイティブパッケージのビルド・インストール検証](.github/workflows/build.yml)。

### GitHub Actions の例

以下では、このリポジトリのチェックアウトと Java のセットアップが済んでいるものとします。二つのサンプルパスは自分のテスト用マニフェストに置き換えてください。終了コードはそのまま CI に渡します。単体テストのみを実行するには `mvn test`、JAR の作成まで行うには `mvn clean verify` を使います。初回ビルドでは依存関係をダウンロードしますが、設定の比較はオフラインで実行できます。

```yaml
# .github/workflows/preflight.yml (steps, after checkout and Java setup)
- name: Build and test OriginSieve
  run: mvn --batch-mode clean verify
- name: Check candidate configuration
  run: java -jar target/origin-sieve.jar compare examples/before.json examples/after.json > report.json
```

Windows PowerShell 5.1 のリダイレクトで UTF-16 になる場合は、`cmd /d /c "java -jar target/origin-sieve.jar compare examples/before.json examples/after.json > report.json"` を使ってください。ビューアーは UTF-8 のレポートを読み込みます。

フォークしたリポジトリでは **Settings → Pages → Build and deployment → Source** で **GitHub Actions** を選択します。[Pages ワークフロー](.github/workflows/pages.yml)が公開するのは静的ビューアーだけで、Java エンジンをウェブサービスとして公開するわけではありません。

## 対応範囲

- 対応しているローカル入力は **Spring Boot 4.2.1 の ConfigData** で評価します。プロファイル別ファイルや単純な相対パスのインポートに対応します。アプリの起動、Bean の生成、アプリ独自の拡張のロードはしません。本番で別の Boot バージョンを使う場合、結果が一致するとは限りません。
- プレースホルダー、SpEL、独自ローダー、リモートからのインポート、Config Server、グループ化したロケーション、プロファイルグループなどは対象外です。完全な起動シミュレーターでも、`@ConfigurationProperties` の型バインダーでもありません。実行時にしか決まらない設定にはアプリの結合テストや Actuator を使ってください。
- ソースの識別子は相対ファイル名とドキュメント番号、または `env`・`cli` の区分です。同じドキュメント内で行番号だけ変わってもソース変更とはみなしません。同じ `env` 内の別名どうしは区別しません。チェックアウト先が別でも、相対パスとドキュメント番号が同じなら同一の論理ソースとみなします。
- 設定値、値のハッシュ、絶対パスはレポートに含めません。ただしキー名、相対ファイル名、行番号、設定元、値が一致したかどうかも機密情報になり得ます。公開例には架空の値を使い、本物のマニフェストとレポートは非公開にしてください。設定ファイルのスナップショットは処理中にローカルの一時ディレクトリに保存されます。

## 他のツールとの使い分け

**稼働中のアプリ**が実際に参照する設定を調べるなら [Actuator](https://docs.spring.io/spring-boot/api/rest/actuator/env.html)、IDE でプロファイルを並べて編集するなら [Spring Profile Editor](https://github.com/cinari4/spring-profile-editor-docs)、Config Server のラベルやプロファイル別の応答を比べるなら [Intuit Config Inspector](https://github.com/intuit/intuit-spring-cloud-config-inspector) が適しています。ローカルの入力だけを使い、**起動前にどのソースが優先されるか**を CI で検証したい場合が OriginSieve の出番です。

[用途別の比較と出典](docs/comparison.md)では、Actuator、Spring Profile Editor、Intuit Config Inspector との使い分けと [Spring Boot #53249](https://github.com/spring-projects/spring-boot/issues/53249) の背景を説明しています。OriginSieve は独立したツールで、Spring 公式のパッチではありません。
