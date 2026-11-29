# コンテナイメージ

`ver/26.3` に push すると、Release ワークフロー（`.github/workflows/release.yml`）が GitHub Release と同じ中身で
コンテナイメージを作り、GitHub Container Registry に push します。

| タグ | 中身 |
| --- | --- |
| `ghcr.io/azisabanetwork/vanilife:26.3-b<ビルド番号>` | そのビルド。上書きされないので、ロールバックするときはこれを指定する |
| `ghcr.io/azisabanetwork/vanilife:26.3` | Minecraft 26.3 向けの最新ビルド |
| `ghcr.io/azisabanetwork/vanilife:latest` | 最新ビルド |

イメージは `itzg/minecraft-server:java25` をベースにしているので、`MEMORY` や `JVM_OPTS`、`ENV_VARIABLE_PREFIX` など
itzg の環境変数はそのまま使えます。中に入っているのは Paperclip の jar とプラグインだけで、バニラのサーバーは
初回起動時に Mojang からダウンロードして `/data` でパッチします（Mojang のコードは再配布しない）。

## 起動時の動き

1. `/data/plugins/Vanilife-*.jar` を削除する（前のバージョンの jar が残らないように）
2. イメージ内の `/opt/vanilife/plugins`（Vanilife のプラグイン）と `/opt/vanilife/configs`（`plugin-configs/` の
   BetterHud・BetterModel などの設定）を `/data/plugins` に同期する。
   イメージのビルドより後にサーバー側で編集したファイルは上書きしない
3. `/data` を作業ディレクトリにして Paperclip の jar を起動する

BetterHud・BetterModel・packetevents・CoreProtect などのサードパーティプラグインはイメージに含まれないので、
これまでどおり `/data/plugins` に置いてください（必要なバージョンは Release の `release.json` にある）。

## 設定できる環境変数

| 変数 | 既定値 | 説明 |
| --- | --- | --- |
| `COPY_PLUGINS_SRC` | `/opt/vanilife/plugins,/opt/vanilife/configs` | `/opt/vanilife/plugins` だけにすると設定ファイルを同期しない |
| `REMOVE_OLD_MODS` | `TRUE` | `FALSE` にすると古い Vanilife の jar を削除しない |
| `VANILIFE_VERSION` | ビルドのバージョン | 参照用（変更しても中身は変わらない） |

## 更新

`imagePullPolicy: Always` で `:26.3` などを指定しておけば、Pod を作り直すだけで最新ビルドになります。

```sh
kubectl rollout restart deployment/server-chovanilife
```

## ローカルでビルドする

```sh
./gradlew applyAllPatches
./gradlew :folia-server:createPaperclipJar :plugins:distPlugins :plugins:distConfigs
# release.yml の "Prepare container build context" と同じ手順で build/docker を用意してから
docker build --build-arg MC_VERSION=26.3 -t vanilife:local build/docker
```
