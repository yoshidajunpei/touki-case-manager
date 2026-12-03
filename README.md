# 登記案件・期限管理システム（touki-case-manager）

司法書士事務所向けの、登記案件の **進捗・申請期限・必要書類** をまとめて管理する Web アプリケーションです。

![ダッシュボード](docs/screenshots/dashboard.jpg)

## なぜ作ったか

2024年4月1日から **相続登記が義務化** され、相続の開始と所有権の取得を知った日から **3年以内** に申請することが必要になりました。
事務所にとっては、相続案件ごとに「いつまでに申請すべきか」と「どの書類がまだ揃っていないか」を確実に追う必要が出てきています。

一方で、案件管理を Excel の台帳で行っている事務所も多く、

- 期限が近い案件に気づくのが遅れる
- 書類の回収状況が担当者の頭の中にしかない
- 誰がいつステータスを進めたのかわからない

といった課題が起きがちです。作者自身が司法書士法人で登記業務の補助を担当していた経験から、これらを解決する仕組みとして作成しました。

## 主な機能

| 機能 | 内容 |
|---|---|
| ダッシュボード | 期限超過・14日以内の件数、ステータス別件数、30日以内に期限が来る案件の一覧 |
| 案件一覧・検索 | キーワード／種別／ステータス／担当者で絞り込み、期限順に表示、ページング |
| 申請期限の自動計算 | 相続登記は「相続を知った日 + 3年」を自動設定。決済日など任意の期限も入力可能 |
| 必要書類チェックリスト | 登記の種別（相続・売買・抵当権抹消・設定・会社設立・役員変更）ごとに必要書類を自動生成し、回収状況をワンクリックで管理 |
| ステータス管理と履歴 | 受任 → 書類収集中 → 申請準備中 → 申請済 → 完了。変更者と日時を履歴として保存 |
| 業務ルールのチェック | **必要書類がすべて揃うまで「申請済」には進められない** |
| 権限管理 | 司法書士・事務員の2ロール。案件の削除は司法書士のみ |
| CSV 出力 | 検索結果を Excel でそのまま開ける形式（UTF-8 BOM 付き）で出力 |

## 画面

| 案件一覧 | 案件詳細（書類チェックリスト・ステータス） |
|---|---|
| ![案件一覧](docs/screenshots/cases.jpg) | ![案件詳細](docs/screenshots/detail.jpg) |

## 設計で工夫した点

- **業務ルールをドメインモデルに集約**
  期限の計算、緊急度の判定、「書類が揃うまで申請済にできない」といったルールは、すべて `CaseFile` エンティティに持たせています。Controller や画面にルールが散らばらないので、ルールの変更が1か所で済み、単体テストもしやすくなっています。
- **日付を `Clock` 経由で扱う**
  「今日」に依存する処理（期限まであと何日か、など）はすべて注入した `Clock` から日付を取得しています。テストでは日付を固定できます。
- **N+1 問題への対策**
  一覧では `@EntityGraph` で担当者を一緒に取得し、書類の件数は `hibernate.default_batch_fetch_size` によって IN 句でまとめて読み込んでいます。
- **楽観ロック**
  `@Version` により、複数の担当者が同時に同じ案件を更新した場合の上書きを防いでいます。
- **DB は DDL / DML の SQL ファイルで管理**
  テーブル定義（DDL）と初期データ（DML）は [`docs/db`](docs/db) の SQL ファイルを正とし、アプリはテーブルを作りません（JPA は `validate` で定義の一致を確認するだけ）。
  DB の変更をアプリから切り離して管理する、業務システムの現場で一般的な運用に合わせています。ローカル環境とテストのどちらも、同じ DDL → DML で DB を初期化します。

## 技術構成

| 分類 | 使用技術 |
|---|---|
| 言語 | Java 21 |
| フレームワーク | Spring Boot 3.5（Spring MVC / Spring Data JPA / Spring Security / Validation） |
| 画面 | Thymeleaf、CSS（フレームワーク不使用） |
| DB | PostgreSQL 17（DDL / DML は `docs/db` で管理） |
| テスト | JUnit 5、AssertJ、Spring MockMvc、Spring Security Test、Testcontainers |
| インフラ | Docker / Docker Compose、GitHub Actions（CI） |

```
src/main/java/io/github/yoshidajunpei/touki
├── domain/       エンティティと業務ルール（CaseFile, CaseType, CaseStatus ...）
├── repository/   Spring Data JPA リポジトリ
├── service/      ユースケース（登録・更新・ステータス変更・検索・ダッシュボード集計）
├── web/          Controller、フォーム、CSV 出力
├── security/     認証・認可の設定
└── config/       Clock の設定

docs/db
├── ddl/touki-ddl.sql   テーブル定義
└── dml/touki-dml.sql   デモデータ（ユーザー2名・案件23件）
```

## 動かし方

必要なもの：Java 21、Maven、Docker（PostgreSQL をコンテナで起動します）

### ローカル起動

```bash
# 1. PostgreSQL 17 を起動（初回は docs/db の DDL → DML が自動で実行される）
docker compose up -d db

# 2. アプリを起動
mvn spring-boot:run
```

http://localhost:8080 を開き、以下のアカウントでログインしてください。

| 役割 | ユーザー名 | パスワード |
|---|---|---|
| 司法書士 | `shihoshoshi` | `password` |
| 事務員 | `jimuin` | `password` |

※ デモデータの人名・会社名はすべて架空のものです。データは PostgreSQL に保存されるため、アプリを再起動しても残ります。
初期状態に戻したいときは `docker compose down -v` で DB ごと削除し、もう一度 `docker compose up -d db` を実行してください（DDL・DML が再実行されます）。

### アプリも含めてすべて Docker で起動

```bash
docker compose up --build
```

### テスト

```bash
mvn test
```

テストは [Testcontainers](https://testcontainers.com/) で PostgreSQL 17 のコンテナを自動起動し、`docs/db` の DDL・DML で初期化した DB で実行します（Docker が起動している必要があります）。

## 今後の予定

- [ ] Excel の案件台帳からの一括取り込み（Apache POI、エラー行のレポート出力）
- [ ] 大量データ（100万件）での検索性能の検証と SQL チューニングのレポート
- [ ] 期限が近づいた案件のメール通知
- [ ] クラウドへのデプロイと公開デモ

## 作者

吉田 純平 — Java / Spring Boot・PHP を中心としたバックエンドエンジニア。
司法書士法人、法律出版社、会計システム会社、商工会での実務を経てエンジニアに転身しました。
