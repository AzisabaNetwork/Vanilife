# 資源ワールドの季節リセット

資源ワールド（`vanilife:resource`）は、季節が変わったあとの **最初のサーバー起動時** に作り直されます。
PR #6 は稼働中にワールドを差し替える方式でしたが、Folia はワールドのアンロードに対応していないため、
ワールドを読み込む前の起動処理で行う方式にしています。

稼働中に季節が変わると、新しい季節の初日の 5 時（サーバーのタイムゾーン。コンテナイメージの既定は `TZ=Asia/Tokyo`）に、チャットで 10 分前からカウントダウンしたうえで
サーバーが自動で停止します。停止後は Docker の restart ポリシーや Kubernetes などでサーバーが自動で起動し直される前提です
（`docker/compose.test.yaml` は `restart: unless-stopped`、Kubernetes の Deployment は常に再起動されます）。
5 時より後にサーバーが動いていた場合（初日を過ぎていた場合を含む）は、季節の変化に気づいた時点で同じ流れで再起動します。

## 仕組み

1. 起動時、ワールドを読み込む前に `world/dimensions/vanilife/resource.season` を確認する
   （中身はワールドを生成した季節。例: `2026/fall`。冬は始まった年に属する: 2027年1月は `2026/winter`）
2. 記録された季節と今の季節が違えば、`world/dimensions/vanilife/resource` をバックアップへ移す
3. Paper が空のディメンションを検出し、新しい資源ワールドを生成する
4. 古い世代の資源ワールドでログアウトしていたプレイヤーは、次のログイン時に自分の島へ戻される
   （プレイヤーに記録した資源ワールドの UID で判定）

以前の季節別キー（`vanilife:2026/spring` など）のフォルダー `world/dimensions/vanilife/<年>/` も、
もう読み込まれないため同じくバックアップへ移します。

## 設定（JVM のシステムプロパティ）

| プロパティ | 既定値 | 内容 |
| --- | --- | --- |
| `vanilife.resourceWorld.reset` | `true` | `false` でリセットを無効化 |
| `vanilife.resourceWorld.backups` | `1` | 残すバックアップの数。`0` なら削除する |
| `vanilife.resourceWorld.restartHour` | `5` | 季節の初日に自動再起動する時刻（0〜23）。`-1` で自動再起動を無効化 |
| `vanilife.resourceWorld.restartCountdown` | `600` | 再起動前にチャットで告知する秒数 |

バックアップは `world/vanilife_resource_backups/<季節>_<日時>` に置かれます。

例: `java -Dvanilife.resourceWorld.backups=2 -jar server.jar`
