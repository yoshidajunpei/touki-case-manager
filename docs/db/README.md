# DB（PostgreSQL）

このシステムのテーブル定義と初期データは、このフォルダの SQL ファイルで管理しています。
アプリケーションはテーブルを作成しません（JPA は `ddl-auto: validate` で、エンティティとテーブル定義が一致しているかを起動時に確認するだけです）。

## ファイル構成

| ファイル | 内容 |
|---|---|
| [`ddl/touki-ddl.sql`](ddl/touki-ddl.sql) | テーブル・インデックスの定義 |
| [`dml/touki-dml.sql`](dml/touki-dml.sql) | デモデータ（ユーザー2名、案件23件、必要書類、ステータス履歴） |

実行順は **DDL → DML** です。

## テーブル一覧

| テーブル | 内容 |
|---|---|
| `app_user` | 利用者（`role`: `SCRIVENER`=司法書士 / `CLERK`=事務員） |
| `case_file` | 登記案件 |
| `document_item` | 案件ごとの必要書類チェックリスト（案件削除時に連動して削除） |
| `status_history` | ステータス変更履歴（案件削除時に連動して削除） |

## DB の作り方

### ローカル（Docker Compose）

```bash
docker compose up -d db
```

`compose.yaml` で DDL・DML を PostgreSQL の初期化フォルダ（`/docker-entrypoint-initdb.d`）にマウントしているため、
**DB が空のとき（初回起動時）だけ** DDL → DML の順に自動で実行されます。

作り直したいとき（SQL を変更したときも同様）：

```bash
docker compose down -v   # DB のデータ（ボリューム）ごと削除
docker compose up -d db  # DDL・DML が再実行される
```

### 手動で実行する場合

```bash
psql -h localhost -U touki -d touki -f docs/db/ddl/touki-ddl.sql
psql -h localhost -U touki -d touki -f docs/db/dml/touki-dml.sql
```

### テスト

テスト（Testcontainers）でも、同じ DDL・DML でコンテナの PostgreSQL を初期化しています（`TestcontainersConfiguration`）。

## DML の日付について

DML の日付は `CURRENT_DATE - 40` のように**実行日からの相対値**で登録しています。
いつ実行しても「期限超過」「期限まであと◯日」の案件が揃うようにするためです。
コンテナのタイムゾーンは `Asia/Tokyo` に設定しているので、`CURRENT_DATE` は日本時間の日付になります。

## 変更するとき

1. `ddl/touki-ddl.sql` を修正する（あわせて `domain` パッケージのエンティティも修正する）
2. 必要に応じて `dml/touki-dml.sql` を修正する
3. `docker compose down -v && docker compose up -d db` でローカル DB を作り直す
4. `mvn test` で、テストが新しい定義で通ることを確認する
