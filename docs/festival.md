# 島まつり（サーバーへの応援）

サーバーへの寄付（応援）は、サーバー全体で 1 本の「まつりの提灯」ゲージに貯まります。
ゲージが満タンになるたびに、全員が一定時間「島まつり」を楽しめます。寄付した人だけが得をする特典はありません
（Minecraft の EULA / 利用ガイドラインで、個人を有利にする特典は販売できないため）。

## 島まつりの効果

| 効果 | 既定値 | 設定 |
| --- | --- | --- |
| 期間（1 回満タンになるごと） | 24 時間 | `durationHours` |
| 島スコア（すべての入手元） | 1.5 倍 | `scoreMultiplier` |
| 漂着物が流れ着く間隔 | 0.5 倍（2 倍の頻度） | `wrackIntervalMultiplier` |
| 夜、島にいるプレイヤーの上空に花火 | オン | `fireworks` |

- 開催中に再び満タンになると、そのぶん期間が延びます。1 回の寄付で何周分も貯まった場合も、その回数ぶん延びます。
- 開始時に全員へタイトルと告知を出し、開催中は残り時間をボスバーに表示します。
- ゲージと寄付の記録はデータベース（`festival_state`, `festival_donations`）に保存されるので、再起動しても続きます。

## 名誉

- 寄付が届くと、名前を出してよい人は「○○ さんからサーバーへの応援が届きました！」と全体に告知されます。
  名前がない寄付は名前なしで告知されます。金額は表示しません。
- `/festival`（`/matsuri`）で、ゲージ、開催中なら残り時間、これまでの開催回数、最近応援してくれた人の名前、
  応援ページへのリンク（`supportUrl`）を見られます。

## 設定（島プラグインの `config.yml` の `festival`）

| 項目 | 既定値 | 内容 |
| --- | --- | --- |
| `goal` | `3000` | ゲージ 1 本ぶんの金額（寄付の単位。日本円なら円） |
| `supportUrl` | 空 | `/festival` に出す応援ページ（Tebex のストアや Stripe の Payment Link） |
| `recentSupporters` | `10` | `/festival` に出す最近の応援者の数 |
| `stripe.*` | 下記 | Stripe の受け取り |

## 寄付の受け取り

どの方法で届いた寄付も同じゲージに貯まります。

### Tebex

Tebex のパッケージに、購入時にコンソールで実行するコマンドを登録します。金額はパッケージごとに書きます。

```
festival donate 500 {username}
```

- 「プレイヤーがオンラインのときだけ実行する」はオフにしてください。
- 名前を出したくない人向けのパッケージには、名前の代わりに `-` を書くと名前なしになります。
- 3 つ目の引数に ID を渡すと、同じ ID は 1 回だけ数えます（`festival donate 500 {username} <ID>`）。
  Tebex はコマンドを 1 回だけ実行するので、通常は不要です。
- 同じコマンドはサーバーのコンソールや RCON からも使えます（権限 `vanilife.festival.donate`、既定は OP のみ）。

### Stripe

Stripe の Webhook を受け取る HTTP サーバーを島プラグインが立てます。

1. Stripe ダッシュボードで Payment Link（金額を顧客が決める、など）を作る。
   名前を出したい人のために、カスタムフィールド（テキスト、任意）を追加する
2. Webhook エンドポイントを追加する。URL は `https://<公開ホスト>/stripe`、
   イベントは `checkout.session.completed` と `checkout.session.async_payment_succeeded`
3. エンドポイントの署名シークレット（`whsec_...`）を、サーバーの環境変数 `STRIPE_WEBHOOK_SECRET` に設定する
4. コンテナのポート `8086` を外部に公開する（Kubernetes なら Service / Ingress）

- 署名シークレットが設定されていないときは Webhook サーバーを起動しません。
- 署名が正しくないリクエストは拒否します。同じ Checkout セッションは 1 回だけ数えます。
  記録に失敗したときは 500 を返すので、Stripe があとで送り直します。
- 数えるのは一回払い（`mode = payment`）で支払い済みのものだけです。サブスクリプションは数えません。
- 表示する名前はカスタムフィールド `stripe.nameField`（既定 `name`）の値だけを使います。
  請求先の氏名（本名）は使いません。フィールドのキーは、ダッシュボードのイベントログで
  `custom_fields[].key` を見て合わせてください。
- `stripe.currency`（既定 `jpy`）以外の通貨の支払いは数えず、ログに警告を出します。
  円以外で受け取るときは `currency` と `amountDivisor`（USD なら `100`）を変えます。

| 項目 | 既定値 | 内容 |
| --- | --- | --- |
| `stripe.port` | `8086` | Webhook サーバーのポート |
| `stripe.path` | `/stripe` | Webhook のパス |
| `stripe.secretEnv` | `STRIPE_WEBHOOK_SECRET` | 署名シークレットを入れる環境変数の名前 |
| `stripe.currency` | `jpy` | 数える通貨 |
| `stripe.amountDivisor` | `1` | Stripe の金額（最小単位）をゲージの単位にするときの割る数 |
| `stripe.nameField` | `name` | 表示名を入れるカスタムフィールドのキー。空なら全員名前なし |
| `stripe.toleranceSeconds` | `300` | 署名の有効期間（秒） |
