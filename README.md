# Reve UI

面向 Android 与桌面端的 Compose Multiplatform 组件库，设计源自 ReveriePaint

展示应用共用一套外观设置页，支持明暗模式、六种强调色、圆角调节、动效档位和一键重置
山景预览会随主题变化，窄窗口上下排列，宽窗口左右并排，界面文案跟随系统语言切换中英文

<p align="center">
  <img src="docs/screenshots/android.png" width="21%" alt="Android 浅色模式" />
  <img src="docs/screenshots/desktop.png" width="69%" alt="桌面端深色模式" />
</p>

## 快速启动

使用 JDK 17 和仓库自带的 Gradle Wrapper，首次构建需要联网下载依赖

### 桌面端

```sh
./gradlew :desktopApp:run
```

### Android

安装 Android SDK Platform 36，将 SDK 位置写入本地 `local.properties` 的 `sdk.dir` 或设置 `ANDROID_HOME`

```sh
./gradlew :androidApp:assembleDebug
```

Debug APK 位于 `androidApp/build/outputs/apk/debug/androidApp-debug.apk`，最低支持 API 23
可直接在 Android Studio 中选择 `androidApp` 运行，或先将 `SERIAL` 设为 `adb devices -l` 列出的设备序列号

```sh
adb -s "$SERIAL" install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb -s "$SERIAL" shell am start -n top.lanrhyme.reve.showcase/top.lanrhyme.reve.android.MainActivity
```

## 模块

| 模块 | 职责 |
|---|---|
| [reve-ui](reve-ui/src/commonMain/kotlin/top/lanrhyme/reve/ui) | 通用主题、按钮、开关、滑块和分段选择 |
| [showcase](showcase/src/commonMain) | 共享展示界面、山景绘制与多语言资源 |
| [androidApp](androidApp/src/main) | Android 窗口、系统栏和应用入口 |
| [desktopApp](desktopApp/src/main) | JVM 桌面窗口与启动入口 |

两个应用只通过 `:showcase` 使用 `:reve-ui`，构建无需 ReveriePaint、Qt 或 Krita

## 开发验证

```sh
./gradlew :reve-ui:desktopTest :reve-ui:testAndroidHostTest
./gradlew :androidApp:lintDebug :androidApp:assembleDebug :desktopApp:classes
```

[依赖版本](gradle/libs.versions.toml) · [首版规划](docs/PLAN.md) · [迁移清单](docs/MIGRATION.md) · [GPL-3.0-or-later](LICENSE)
