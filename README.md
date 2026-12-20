# Revo UI

面向 Android 与桌面端的 Compose Multiplatform 组件库，设计源自 ReveriePaint

在「组件」页编辑山景明信片，到「外观」页调整主题，在「动画」页试用独立动效，到「光影」页组合玻璃导航与状态反馈，在「列表」页体验分组设置

- **组件**　修改标题、点选色块、展开时段菜单，或用标签开关日月、飞鸟和星光
- **快捷滑块**　横向拖动改变日月大小，纵向拖动调整高度，点按可逐格微调或切换预设，隐藏日月后两个滑块同时禁用
- **收藏**　点击预览里的加号保存当前组合，打开收藏夹可以按标题搜索和重新载入，按住清空按钮 600 毫秒可移除全部示例收藏
- **外观**　切换明暗、六种种子色、四种配色风格、三档对比度、圆角与动效，按压磨砂浮条体验形变和回弹
- **动画**　点击山景切换昼夜，点「全屏」从卡片揭开画面，选择滑入方向并重播，试试从 99 加到 100，切换加载状态观察呼吸圆点
- **光影**　点选三种时段，打开光晕与萤火，拖动亮度滑块，切换未知进度，点击「显示预览」并尝试撤销
- **列表**　搜索设置项，在目录中选中「明信片」，点按「日月」收起大小调节行，观察同组卡片圆角如何变化

明信片与收藏只用于演示，应用不写入作品文件，窗口宽度达到 780 dp 时使用双栏布局，支持中英文

<p align="center">
  <img src="docs/screenshots/settings-compact.png" width="24%" alt="窄屏分段列表" />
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
adb -s "$SERIAL" shell am start -n top.lanrhyme.revo.showcase/top.lanrhyme.revo.android.MainActivity
```

## 在界面中使用

在依赖 `:revo-ui` 的模块中导入 `top.reverienook.revo.ui` 下的组件，业务状态由调用方持有

```kotlin
@Composable
fun Preview(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    background: @Composable () -> Unit,
) {
    RevoTheme(RevoStyle(dark = dark, palette = RevoPalette.Morandi)) {
        RevoGlassHost(Modifier.fillMaxSize(), background = { background() }) {
            RevoGlassSurface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).liquidJelly(),
                glass = RevoGlass.Dock,
            ) {
                RevoSwitch(dark, onDarkChange, Modifier.padding(16.dp))
            }
        }
    }
}
```

- `RevoStyle.accent` 接收种子色，已有解析好的主色可传给 `primary`，Android 12 及以上可通过 `followWallpaper` 启用系统取色
- `RevoGlassHost` 只采样 `background` 中绘制的内容，表面可选 `Bar`、`Popup`、`Dock`，前景文字与控件保持清晰
- Android 12 及以上和桌面端支持背景模糊，低版本 Android、关闭模糊或缺少宿主时使用高不透明度面板底色
- 卡片、弹层与控件默认用底色、留白和柔光分层，需要额外轮廓时可显式使用 `Modifier.glassBorder(shape)`
- `RevoMotion.Off` 关闭过渡和回弹，点击、拖动与选中反馈仍可用

### 分段设置列表

![设置目录与双栏详情](docs/screenshots/settings.png)

`RevoSettingGroup` 按可见行自动处理圆角，默认外侧 18 dp、内侧 6 dp，行间距 3 dp
有条件显示的行放在 `if` 内，空组会连同标题一起隐藏，给可能移动的行传入稳定且唯一的 `key`

```kotlin
@Composable
fun DisplaySettings(
    title: String,
    blurLabel: String,
    styleLabel: String,
    blur: Boolean,
    onBlurChange: (Boolean) -> Unit,
    styles: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    RevoSettingGroup(title) {
        item(key = "blur") { RevoSettingSwitch(blurLabel, blur, onBlurChange) }
        if (blur) {
            item(key = "style") { RevoSettingDropdown(styleLabel, styles, selected, onSelect) }
        }
    }
}
```

- 目录用 `RevoSettingNavigation` 展示图标、摘要、角标和选中态，`RevoSettingValue` 可展示只读信息
- 详情用 `RevoSettingSwitch`、`RevoSettingCheckbox`、`RevoRadioRow`、`RevoSettingDropdown`、`RevoSettingSegment` 和 `RevoSettingSlider`
- 自定义控件可以放在 `RevoSettingItem` 的 `trailing` 或 `below` 插槽中，`RevoStepper` 支持指定整数范围和步长，到达边界后禁用对应按钮
- `RevoSettingsLayout` 根据 `twoPane` 和 `showDetail` 排列目录与详情，宿主管理返回操作和滚动状态，详见 [双端设置示例](showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/SettingsGallery.kt)

### 光影与通用组件

![玻璃导航与状态反馈](docs/screenshots/light.png)

| 用途 | 组件和约定 |
|---|---|
| 光照 | `Modifier.revoGlow` 在内容下方绘制柔光，`center` 使用归一化坐标，`intensity` 取 0 到 1 |
| 导航 | 在 `RevoGlassHost` 里放置 `RevoNavigationBar`，每个 `RevoNavigationBarItem` 由外部提供选中状态、图标与标签 |
| 选择 | `RevoCheckbox`、`RevoTriStateCheckbox`、`RevoRadioButton` 都支持独立点击，行负责交互时将子控件回调设为 `null` |
| 列表 | `RevoListItem` 提供标题、辅助文字与首尾插槽，`RevoDivider` 作为分隔线，间距由调用方控制 |
| 进度 | `RevoLinearProgressIndicator` 与 `RevoCircularProgressIndicator` 接收 0 到 1 的进度，省略进度或传 `null` 表示未知 |
| 加载 | `RevoSkeleton` 支持替换形状与尺寸，设置 `animate = false` 可单独停用扫光 |
| 反馈 | `RevoSnackbar` 支持自定义操作，`RevoSnackbarHost` 按顺序展示消息，响应读屏超时偏好和调用方协程取消 |

```kotlin
@Composable
fun SelectionRow(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    RevoListItem(
        headline = label,
        modifier = Modifier.toggleable(checked, role = Role.Checkbox, onValueChange = change),
        leadingContent = { RevoCheckbox(checked, onCheckedChange = null) },
    )
}
```

消息条使用 `remember { RevoSnackbarHostState() }` 持有队列，宿主与调用方共用同一个实例
在协程中调用 `state.showSnackbar(message, undoLabel)`，返回 `RevoSnackbarResult.ActionPerformed` 时由业务方执行撤销
详见 [光影页](showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/LightGallery.kt) 与 [宿主位置](showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/RevoShowcase.kt)

### 独立动画

五个动画都可以单独使用，速度读取当前 `RevoTheme`，关闭动效后直接显示目标状态，加载圆点保持静止

| 组件 | 用法 |
|---|---|
| `RevoWaveReveal` | `visible` 控制揭幕或收拢，`origin` 使用相对左上角的归一化坐标，传入 `sourceBounds` 时从指定卡片发出 |
| `RevoEdgeReveal` | 指定 `RevoEdge` 和 `delayMillis`，从边缘滑入并淡显，极速档将延迟减半 |
| `RevoExpand` | 用 `expanded` 控制内容沿纵向展开和收起 |
| `RevoAnimatedNumber` | 传入整数，变化的数位按增减方向滚动，读屏时作为一个完整数值 |
| `RevoLoadingDots` | 给加载中的操作显示三点指示，`animate = false` 可暂停循环 |

```kotlin
@Composable
fun Scene(night: Boolean, dayContent: @Composable () -> Unit, nightContent: @Composable () -> Unit) {
    RevoWaveReveal(
        visible = night,
        modifier = Modifier.fillMaxWidth().height(220.dp).clip(RevoTheme.current.cardShape),
        origin = Offset(0.67f, 0.32f),
        cornerRadius = RevoTheme.corners.card,
        background = { dayContent() },
    ) {
        nightContent()
    }
}
```

光波切换需要两幅铺满容器的不透明画面，默认仅保留当前画面，设置 `retainBackground = true` 可保留背景页的布局和状态，遮挡期间应暂停后台动效
转场期间只采集组件自身的 Compose 图层，Android 13 及以上的硬件画布和桌面端支持折射、双级模糊和色散，旧版 Android 使用 Canvas 光带与微粒

[动画页源码](showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/AnimationGallery.kt) 展示局部昼夜切换，[全屏示例](showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/WavePreview.kt) 用容器内的像素矩形 `sourceBounds` 定位卡片

![动画页实录](docs/screenshots/animations.gif)

### 表单与弹层

- `RevoSearchBar` 支持受控输入和清空，`RevoBadge` 支持图标与文字，收藏夹演示了按标题筛选
- 使用 `RevoSettingCard` 单独放置卡片，`RevoRadioRow` 提供整行单选，`RevoExpandableCard` 的标题行控制内容展开
- 通过 `RevoTextInput` 的 `value` 与 `onValueChange` 读写输入内容，键盘选项与尾部图标由宿主提供
- 将 `RevoDropdownMenu` 和触发按钮放在同一个 `Box` 内，菜单自动选择展开方向，使用 `expanded` 控制显隐
- `RevoDialogSurface` 提供自定义内容插槽，`RevoConfirmDialog` 接收宿主提供的标题、正文及按钮文案
- `RevoPanel` 保持在组合中，通过 `visible` 播放进退场动画
- [组件页源码](showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ComponentGallery.kt) 包含完整调用示例

### 快捷滑块与滚动

- `RevoQuickSlider` 接收 0 到 1 的 `fraction`，通过 `orientation` 选择横向或纵向，竖向由下向上递增，横向跟随文字方向
- `style` 可选 `Classic`、`PillKnob`、`PillFill` 和 `Capy`，Capy 模式下设 `tapered = true` 显示楔形轨道
- 默认点按直接设值，传入 `onClick` 后点按交给宿主，可配合 `RevoSliderFineTunePopup` 自定义步长和预设，详见 [日月调节示例](showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/SunControls.kt)
- 键盘方向键每次移动 5%，Home 和 End 跳至端点，Enter 和空格触发自定义点按操作
- `RevoSettingsScrollContainer` 可接收外部 `ScrollState`，也可在自己的垂直列表上单独使用 `Modifier.verticalFeatherEdge`

## 模块

| 模块 | 职责 |
|---|---|
| [revo-ui](revo-ui/src/commonMain/kotlin/top/reverienook/revo/ui) | 主题与动效、玻璃表面、液态反馈、通用控件、输入、弹层与滚动指示器 |
| [showcase](showcase/src/commonMain) | 共享展示界面、山景绘制与多语言资源 |
| [androidApp](androidApp/src/main) | Android 窗口、系统栏和应用入口 |
| [desktopApp](desktopApp/src/main) | JVM 桌面窗口与启动入口 |

两个应用只通过 `:showcase` 使用 `:revo-ui`，构建无需 ReveriePaint、Qt 或 Krita

## 开发验证

```sh
./gradlew :revo-ui:desktopTest :revo-ui:testAndroidHostTest
./gradlew :androidApp:lintDebug :androidApp:assembleDebug :desktopApp:classes
```

[依赖版本](gradle/libs.versions.toml) · [首版规划](docs/PLAN.md) · [迁移清单](docs/MIGRATION.md) · [GPL-3.0-or-later](LICENSE)

展示页沿用 ReveriePaint 的 [Tabler 图标](https://github.com/tabler/tabler-icons)，[MIT 许可文本](showcase/src/commonMain/composeResources/files/Tabler-LICENSE.txt) 随展示应用打包
