# NUTSensor

## 紹介
スマートフォンの加速度・角速度・地磁気を取得し、TCP 経由でサーバーへ送信する Android アプリ。各センサーの値と GPS 位置情報を画面に表示する。

## アプリのイメージ

<img src="introduce_res/screen.jpeg" alt="NUTSensor の画面" width="300">

## ダウロード
https://github.com/jiashurui/NUT_Sensor/releases/tag/v1.0

## ビルド環境

| 項目                             | バージョン                                       |
|--------------------------------|---------------------------------------------|
| 対応 OS                          | Android 9 以降（minSdk 28）〜 Android 14（API 34） |
| Java ソース　JDK                   | Java 8 〜 Java 17                            |
| Gradle / Android Gradle Plugin | 8.7 / 8.6.0                                 |


```sh
./gradlew :app:assembleDebug
```

APK（インストールのpackage） 出力先：`app/build/outputs/apk/debug/app-debug.apk`

## 環境設定&使用

1. 設定ファイル[server_config.xml](app/src/main/res/values/server_config.xml) に送信先のサーバーの IP・ポートを設定する。
（送信先のサーバは、スマホと同じネット環境に想定する。）
2. 起動後に位置情報の権限を許可し、画面のサーバー IP・センサ情報を確認する。
3. 「送信開始」ボタンをクリックして情報送信を開始し、「送信終了」で送信停止。スマホがロックする場合も自動停止する。
4. データのサンプリングは100ms/1件 (10Hz)、送信間隔は 2 秒（2秒ごと20件ずつ送信）。

## コアソースコード構造

| ファイル | 用途          |
| --- |-------------|
| [MainActivity.java](app/src/main/java/nut/kmlab/sensor/MainActivity.java) | アプリ画面要素の制御  |
| [SensorDataQueue.java](app/src/main/java/nut/kmlab/sensor/utils/SensorDataQueue.java) | 送信ロジック処理    |
| [SocketClientTask.java](app/src/main/java/nut/kmlab/sensor/utils/SocketClientTask.java) | TCP 接続、送信機能 |
| [activity_main.xml](app/src/main/res/layout/activity_main.xml) | アプリ画面レイアウト描画 |
| [server_config.xml](app/src/main/res/values/server_config.xml) | 環境設定        |
