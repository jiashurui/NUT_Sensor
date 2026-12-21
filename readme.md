<img src="introduce_res/screen.jpeg" alt="NUTSensor の画面" width="300">

# NUTSensor

加速度・角速度・地磁気を取得し、TCP 経由でサーバーへ送信する Android アプリ。各センサーの値と GPS 位置情報を画面に表示する。

## ビルド環境

| 項目 | バージョン |
| --- | --- |
| 対応 OS | Android 9 以降（minSdk 28） |
| コンパイル／ターゲット SDK | Android 14（API 34） |
| ビルド JDK | Java 17（確認環境：17.0.11） |
| Java ソース／バイトコード互換性 | Java 8 |
| Gradle / Android Gradle Plugin | 8.7 / 8.6.0 |

Android Studio の Gradle JDK を Java 17 に設定し、以下を実行する。

```sh
./gradlew :app:assembleDebug
```

APK 出力先：`app/build/outputs/apk/debug/app-debug.apk`

## 使用方法

1. [server_config.xml](app/src/main/res/values/server_config.xml) に接続先 IP・ポートを設定し、ビルドした APK を端末にインストールする。
2. 起動後に位置情報の権限を許可し、画面のサーバー IP を確認する。IP は送信開始前に変更可能。
3. 「送信開始」で接続・送信を開始し、「送信終了」で送信停止・接続切断・バッファ消去を行う。画面を離れた場合も自動停止する。

送信単位はセンサーデータ 20 件、最小送信間隔は 2 秒。GPS 情報は画面表示のみ。
