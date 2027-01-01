<h1 align="center">
  <img src="docs/assets/revo-ui.svg" width="100%" alt="Revo UI · Compose Multiplatform" />
</h1>

<p align="center">
  <strong>Android 与桌面端的 Compose 组件库</strong><br />
  源自 ReveriePaint 的光影与液态交互
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.reverienook/revo-ui">
    <img src="https://img.shields.io/maven-central/v/io.github.reverienook/revo-ui?label=Maven%20Central&amp;color=496398" alt="Revo UI 在 Maven Central 的最新版本" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/license-GPL--3.0--or--later-5b709e" alt="GPL-3.0-or-later" />
  </a>
</p>

<p align="center">
  <a href="#接入组件">接入组件</a> ·
  <a href="#快速启动">运行展示应用</a> ·
  <a href="docs/COMPONENTS.md">组件指南</a> ·
  <a href="docs/API.md">API 与兼容性</a> ·
  <a href="docs/MIGRATION.md">迁移记录</a>
</p>

<p align="center">
  <img src="docs/screenshots/catalog-compact.png" width="25%" alt="窄屏浅色组件目录，单栏显示控件和分类菜单" />
  <img src="docs/screenshots/desktop.png" width="70%" alt="桌面端深色组件目录，双栏并排展示按钮、开关、滑块和玻璃卡片" />
</p>

## 接入组件

[Revo UI 0.1.3](https://central.sonatype.com/artifact/io.github.reverienook/revo-ui/0.1.3) 通过 Maven Central 接入，Android 最低支持 API 23，桌面端需要 JVM 17 或更高版本

在 Compose Multiplatform 项目的 `settings.gradle.kts` 中确认已配置以下仓库

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

在共享模块的 `build.gradle.kts` 中添加依赖，Gradle 会根据目标平台选择 Android AAR 或桌面 JAR

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.reverienook:revo-ui:0.1.3")
        }
    }
}
```

从[本地源码](#源码接入)切换到发布版时，移除 RevoUI 的 `includeBuild` 配置，保留 `top.reverienook.revo.ui` 下的所有导入

`0.1.3` 为常用控件更新了按压、回弹和切换动效，支持跨容器移动元素、拖动接管和翻页联动。已有项目只需更新依赖版本，详见 [动效接口与升级说明](docs/API.md#动效接口)

### 第一个标签栏

把下面的代码放入 `commonMain`，在界面中调用 `TimeTabs()`，试着从白昼直接切到夜晚，指示线会随切换距离拉长，再收回原来的宽度

```kotlin
import androidx.compose.runtime.*
import top.reverienook.revo.ui.RevoTabRow
import top.reverienook.revo.ui.RevoTheme

@Composable
fun TimeTabs() {
    var selected by remember { mutableIntStateOf(0) }
    RevoTheme {
        RevoTabRow(
            labels = listOf("白昼", "黄昏", "夜晚"),
            selectedIndex = selected,
            onSelect = { selected = it },
        )
    }
}
```

<p align="center">
  <img src="docs/screenshots/tab-row.gif" width="488" alt="标签栏在白昼、黄昏和夜晚之间切换，指示线随距离伸展与收拢" />
</p>

## 快速启动

使用 **JDK 17** 和仓库自带的 Gradle Wrapper，首次构建需要联网下载依赖，无需安装 ReveriePaint、Qt 或 Krita

```sh
git clone https://github.com/ReverieNook/RevoUI.git
cd RevoUI
./gradlew :desktopApp:run
```

<details>
<summary><strong>在 Android 上运行</strong> · 最低 API 23，编译 SDK 36</summary>

安装 Android SDK Platform 36，设置 `ANDROID_HOME` 或在本地 `local.properties` 中指定 `sdk.dir`

可在 Android Studio 中选择 `androidApp` 运行，也可用命令行构建调试包

```sh
./gradlew :androidApp:assembleDebug
```

将 `SERIAL` 设为 `adb devices -l` 列出的设备序列号，再安装并启动

```sh
adb -s "$SERIAL" install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb -s "$SERIAL" shell am start -n top.lanrhyme.revo.showcase/top.lanrhyme.revo.android.MainActivity
```

</details>

## 组件导览

展示应用提供 **106 个组件示例**，涵盖操作、选择、输入、导航、布局、反馈和动效七类

- **编辑与列表**　[渐变编辑、色块网格、图片对比、可搜索选择框、滑动操作、拖拽排序与键帽](docs/COMPONENTS.md#编辑与列表交互)
- **浏览示例**　[分裂按钮、评分、筛选标签、面包屑、分页、头像与横幅提示](docs/COMPONENTS.md#操作筛选与分页)
- **查找组件**　按名称或 API 搜索，例如 `工具提示`、`下拉选择框` 或 `RevoStepIndicator`
- **复制代码**　点卡片标题或代码图标查看高亮的 Kotlin 调用，支持换行、选择和复制
- **带走当前设置**　先选颜色、调整曲线或移动渐变色标，再复制代码。示例会保留当前形状、控制点、色标和选中项，点「重置示例」可恢复初始值
- **复现操作结果**　交换头像、更改显示人数、拖动排序、切页或进入子目录后打开代码，示例会保留当前顺序和选择
- **对照函数**　在同一面板中切换组件和动效函数，复制按钮保持在顶部。窗口较矮时，函数列表随代码滚动
- **调试动效**　在「动画」页调整周期、回弹与渐变时长，点重播对照曲线，复制代码会带上当前参数
- **查看组件动效**　在「组件」页搜索 `trail` 可以找到游标和使用它的分页器、标签栏。打开分页器代码面板，切换到 `rememberRevoTrail` 或 `RevoSwap` 可单独查看和复制调用
- **适配窗口**　界面支持中英文，窗口宽度达到 780 dp 时组件目录切换为双栏，放不下的分类收进菜单

在「主题」页切换明暗、种子色、对比度、圆角、磨砂和动效速度，再回到「组件」或「示例」查看变化

| 组件 | 体验方式 | 查看用法 |
| --- | --- | --- |
| 磨砂玻璃 | 在主题预览中按住卡片边缘拖动，松手看它回弹 | [玻璃卡片与按压反馈](docs/COMPONENTS.md#磨砂卡片与按压反馈) |
| 液态导航 | 横拖分段栏，手指离开控件后继续滑向目标项 | [分段栏与导航栏](docs/COMPONENTS.md#液态分段栏与玻璃导航栏) |
| 鼠标悬停 | 在动效分类调整悬停光效强度，移入评分条预览星级 | [悬停反馈](docs/COMPONENTS.md#鼠标悬停) |
| 微光与滚动 | 在布局分类里调节微光强度，拖动列表或网格的滚动条 | [修饰符与滚动容器](docs/COMPONENTS.md#微光边框与滚动条) |
| 浮动面板 | 在布局分类拖动调色面板，点横条收成色球，拖右下角调整大小 | [浮动面板](docs/COMPONENTS.md#浮动面板) |
| 连续衔接 | 在动画页收起调色板并拖动色球，点发送或连发三条，分别切换衔接与液态反馈 | [共享元素](docs/COMPONENTS.md#面板缩放过渡) · [跨容器发送](docs/COMPONENTS.md#跨容器发送) |
| 跨容器交换 | 搜索 `flightItem`，点两个磨砂圆框中的任意一个，途中再点一次让它们折返 | [跨容器交换](docs/COMPONENTS.md#跨容器交换) |
| 轮播联动 | 搜索 `revoPageWeight`，慢拖轮播或标签栏，观察缩略图、下划线和页码 | [轮播与区间选择](docs/COMPONENTS.md#轮播与区间选择) |
| 基础曲线 | 搜索 `spatial` 或 `effects`，比较位移和光色的响应 | [动效曲线](docs/COMPONENTS.md#动效曲线) |
| 组件动效 | 让游标中途折返、重排色块、切换内容、展开磨砂工具栏、描边或重复触发校验反馈 | [组件动效](docs/COMPONENTS.md#组件动效) |
| 手势接管 | 点「滑向另一端」，在途中拖住手柄，再松手让它吸附到最近的位置 | [跟手和松手](docs/COMPONENTS.md#跟手和松手) |
| 色轮与转盘 | 搜索 `rememberRevoAngle`，在 350° 和 10° 之间来回切换，也可以在转动途中直接取色 | [最短弧转动](docs/COMPONENTS.md#最短弧转动) |
| 勾选与折叠 | 搜索 `RevoCheckIcon`，试试中途取消、切换自定义色块和跳转步骤 | [勾选和折叠](docs/COMPONENTS.md#勾选和折叠) |
| 跨行高亮 | 在不同画幅间切换，或在代码面板切换长短不同的函数名 | [换行单选组](docs/COMPONENTS.md#换行单选组) |
| 曲线调节 | 在输入分类拖动控制点，切换响应和色调两种模式 | [曲线调节](docs/COMPONENTS.md#曲线调节) |
| 分段设置 | 在示例中切换设置页，调整窗口宽度查看单双栏布局 | [分组与详情页](docs/COMPONENTS.md#分段设置列表) |
| 场景轮播 | 拖动两个滑钮筛选亮度，点星标收藏画面 | [轮播与区间选择](docs/COMPONENTS.md#轮播与区间选择) |
| 光波揭幕 | 在动画页切换昼夜，或从卡片展开全屏画面 | [独立动画](docs/COMPONENTS.md#独立动画) |

<p align="center">
  <img src="docs/screenshots/bars.gif" width="43%" alt="横向拖动分段栏和玻璃导航栏，松手后吸附到目标项" />
  <img src="docs/screenshots/elastic.gif" width="52%" alt="按钮按压、玻璃卡片跟手与回弹实录" />
</p>

Android 12 及以上和桌面 JVM 支持背景模糊，旧版 Android 会提高面板底色的不透明度，保留微光边缘与触点反馈

## 开发与验证

[组件库](revo-ui/src/commonMain/kotlin/top/reverienook/revo/ui) 提供公共 API，[展示模块](showcase/src/commonMain) 负责共享界面、山景绘制与双语资源，[Android](androidApp/src/main) 和 [桌面端](desktopApp/src/main) 各自提供窗口与启动入口

```sh
./gradlew :revo-ui:checkKotlinAbi :revo-ui:desktopTest :revo-ui:testAndroidHostTest :showcase:desktopTest
./gradlew :androidApp:lintDebug :androidApp:assembleDebug :desktopApp:classes
```

### 源码接入

联调本地修改时，保留[上面的依赖声明](#接入组件)，将 RevoUI 克隆到项目的同级目录，在项目的 `settings.gradle.kts` 中加入以下配置

```kotlin
includeBuild("../RevoUI") {
    dependencySubstitution {
        substitute(module("io.github.reverienook:revo-ui")).using(project(":revo-ui"))
    }
}
```

Gradle 会用本地源码替换 Maven Central 的构件，移除这段配置即可切回发布版

在 RevoUI 仓库内开发时，直接使用 `implementation(project(":revo-ui"))`，见 [展示模块的构建配置](showcase/build.gradle.kts)

[依赖版本](gradle/libs.versions.toml) · [首版规划](docs/PLAN.md) · [迁移清单](docs/MIGRATION.md) · [发布到 Maven Central](docs/PUBLISHING.md)

## 许可

Revo UI 沿用 [GPL-3.0-or-later](LICENSE)，展示应用使用 [Tabler 图标](https://github.com/tabler/tabler-icons)，[MIT 许可文本](showcase/src/commonMain/composeResources/files/Tabler-LICENSE.txt) 随应用打包
