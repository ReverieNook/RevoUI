# Reve UI

面向 Android 与桌面端的 Compose Multiplatform 组件库，设计源自 ReveriePaint

展示应用共用一套外观设置页，支持明暗模式、六种种子色、四种配色风格、三档对比度、圆角调节和一键重置
按住山景上的磨砂浮条可体验形变与回弹，横向拖动分段栏可预览选项，松手确认，动效可切换标准、极速或关闭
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

## 在界面中使用

在依赖 `:reve-ui` 的模块中导入 `top.lanrhyme.reve.ui` 下的组件，业务状态由调用方持有

```kotlin
@Composable
fun Preview(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    background: @Composable () -> Unit,
) {
    ReveTheme(ReveStyle(dark = dark, palette = RevePalette.Morandi)) {
        ReveGlassHost(Modifier.fillMaxSize(), background = { background() }) {
            ReveGlassSurface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).liquidJelly(),
                glass = ReveGlass.Dock,
            ) {
                ReveSwitch(dark, onDarkChange, Modifier.padding(16.dp))
            }
        }
    }
}
```

- `ReveStyle.accent` 接收种子色，已有解析好的主色可传给 `primary`，Android 12 及以上可通过 `followWallpaper` 启用系统取色
- `ReveGlassHost` 只采样 `background` 中绘制的内容，表面可选 `Bar`、`Popup`、`Dock`，前景文字与控件保持清晰
- Android 12 及以上和桌面端支持背景模糊，低版本 Android、关闭模糊或缺少宿主时使用高不透明度面板底色
- `ReveMotion.Off` 关闭过渡和回弹，点击、拖动与选中反馈仍可用

## 模块

| 模块 | 职责 |
|---|---|
| [reve-ui](reve-ui/src/commonMain/kotlin/top/lanrhyme/reve/ui) | 主题与动效、玻璃表面、液态反馈、按钮、开关、滑块和分段栏 |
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
