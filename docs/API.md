# Revo UI 公共 API

[接入依赖](../README.md#接入组件) · [组件指南](COMPONENTS.md) · [发布检查](PUBLISHING.md#无密钥检查)

## 从 0.1.2 升级到 0.1.3

将共享依赖改为 `io.github.reverienook:revo-ui:0.1.3`。开关、滑块、标签栏和列表会自动使用新的动效，已有调用保持兼容。自定义过渡可以用 `spatial` 控制位置和形状，用 `effects` 控制透明度和颜色

### 动效接口

以下接口从 `0.1.3` 起可用。在展示应用的「动画」页点函数名，可查看并复制带当前参数的 Kotlin 调用

| 用途 | 入口 | 关键参数 |
| --- | --- | --- |
| 位置、大小和形状 | [`RevoTheme.motion.spatial<T>()`](COMPONENTS.md#动效曲线) | `durationMillis` 表示弹簧周期，`bounce` 默认 0，`visibilityThreshold` 决定收尾精度 |
| 透明度与光色 | [`RevoTheme.motion.effects<T>()`](COMPONENTS.md#动效曲线) | `durationMillis` 表示渐变时长，默认 140 ms |
| 手势接管 | [`rememberRevoPosition(targetValue, tracking)`](COMPONENTS.md#跟手和松手) | 拖动时直接显示输入，松手时从最后显示的位置起步。默认周期 220 ms，返回的 `State<Float>` 可在手势处理中读取 |
| 最短弧转动 | [`rememberRevoAngle(targetDegrees, tracking)`](COMPONENTS.md#最短弧转动) | 以屏幕上的角度为起点，返回连续的角度值。默认周期 250 ms，`tracking` 默认为 `false` |
| 勾选笔画 | [`RevoCheckIcon(checked)`](COMPONENTS.md#勾选和折叠) | 从短边起笔，取消时从当前位置退回。默认 16 dp，`tint` 和 `size` 可调，外层控件负责交互 |
| 跨行高亮 | [`RevoSelectionTrack(selectedKey)`](COMPONENTS.md#换行单选组) | 用 `Modifier.selectionTarget(key)` 标记各项，按实际边界移动和改变尺寸。默认周期 300 ms |
| 自适应单选 | [`RevoChoiceGroup(labels, selectedIndex, onSelect)`](COMPONENTS.md#换行单选组) | 根据标签宽度换行，`selectedIndex = -1` 可表示未匹配预设 |
| 弹性游标 | [`rememberRevoTrail(targetValue)`](COMPONENTS.md#组件动效) | `RevoTrail.head`、`tail` 与 `center` 沿用目标值的单位，两个端点的默认周期为 210 和 355 ms |
| 内容切换 | [`RevoSwap(targetState)`](COMPONENTS.md#组件动效) | 用 `edge`、`distance`、`contentAlignment` 控制文字或图标的进场方向、距离和对齐方式 |
| 同一父容器内重排 | [`Modifier.revoPlacement()`](COMPONENTS.md#组件动效) | 子项使用稳定的 `key`，默认周期 300 ms |
| 尺寸过渡 | [`Modifier.revoResize()`](COMPONENTS.md#组件动效) | 以 `alignment` 为锚点，默认周期 280 ms。拖拽改尺寸时传 `enabled = false` |
| 流光描边 | [`Modifier.revoTraceBorder(visible)`](COMPONENTS.md#组件动效) | 与底板共用 `shape`，默认使用强调色和 1.5 dp 线宽 |
| 校验反馈 | [`Modifier.revoShake(trigger)`](COMPONENTS.md#组件动效) | 每次失败改变 `trigger`，传 `null` 清除反馈，默认位移上限为 5 dp |
| 面板两种形态间的同一元素 | [`Modifier.revoPanelElement(key)`](COMPONENTS.md#面板缩放过渡) | 两个插槽使用相同的局部键 |
| 同一窗口内发送到另一个容器 | [`RevoFlightHost`](COMPONENTS.md#跨容器发送) | `RevoFlightScope` 提供 `flightSource`、`launchFlight`、`flightTarget` 和 `sourceClear` |
| 已有元素在容器之间移动 | [`Modifier.flightItem(key, slot)`](COMPONENTS.md#跨容器交换) | 在 `RevoFlightHost` 内保留元素的 `key`，移动时改变 `slot`。默认周期 320 ms，`arcHeight` 默认 0 dp |
| 标签和缩略图随翻页变化 | [`RevoTabRow(labels, pager)`、`pager.revoPageWeight(page)`](COMPONENTS.md#轮播与区间选择) | 两个相邻页面共享 0 到 1 的选中权重，可在 `graphicsLayer` 内读取 |
| 翻页时移动列表高亮 | [`RevoSettingGroupScope.page(index, state)`](COMPONENTS.md#轮播与区间选择) | 按页序声明相邻行。行内容负责点击与选中语义，动态增删时提供稳定的 `key` |

## 从 0.1.1 升级到 0.1.2

将共享依赖改为 `io.github.reverienook:revo-ui:0.1.2`，修复滚动容器内设置项和提示条测量时可能发生的崩溃，公开接口及自适应换行规则不变

## 从 0.1.0 升级到 0.1.1

将共享依赖改为 `io.github.reverienook:revo-ui:0.1.1`，已有导入和调用方式继续有效

- 数字输入可选用 `RevoNumberInput` 或 `RevoNumberInputPopup`，支持光标编辑和实体键盘
- 工具栏可选用 `RevoTooltip` 或手动控制的 `RevoTooltipPopup`，自定义容器可用 `RevoSmoothCornerShape` 匹配主题圆角
- 新增下拉选择框、步骤指示器与[编辑和列表组件](COMPONENTS.md#编辑与列表交互)
- 控件圆角、文字对齐和悬停反馈有调整，对话框取消按压跟随，HSV 取色区改用直角。使用截图测试的项目请复核这些外观变化

`0.1.x` 优先提供兼容修复，后续需要调用方调整的变化会在升级说明中列出，1.0 前请固定依赖版本

## 选择参数与回调

| 需要 | 调用方式 |
| --- | --- |
| 跟随应用配色 | `RevoStyle(accent = seed)` 传种子色，已有主色用 `primary`，显式主色优先于壁纸取色 |
| 接管状态 | 将当前值传给 `value`、`checked` 或 `selectedIndex`，在对应回调中更新同一份状态 |
| 连续调节 | `RevoSlider` 用 `valueRange` 表达业务范围，`onValueChange` 更新预览，结束后通过 `onValueChangeFinished` 提交 |
| 自定义滑块预览 | `RevoQuickSlider` 用 0 到 1 的 `fraction`，提供 `tooltip` 和 `onInteractionEnd` 时检查 `cancelled`，取回调中的最终值 |
| 切换页面 | `RevoTabRow` 和 `RevoSegmentedBar` 使用从 0 开始的 `selectedIndex` 和 `onSelect`，导航项用 `selected` 与 `onClick`。标签栏也可以直接传入轮播的 `PagerState` |
| 搜索 | `RevoSearchBar` 用 `onQueryChange` 处理输入与清空，用 `onSearch` 处理键盘提交 |
| 拖动浮窗 | 在条件显示块外创建 `rememberRevoFloatingPanelState()`，让面板隐藏后仍保留位置和大小 |
| 展示提示 | 每个 `RevoSnackbarHostState` 绑定一个 `RevoSnackbarHost`，在协程中调用 `showSnackbar` 并检查返回的 `RevoSnackbarResult` |

## 用一份状态控制设置组

关闭自定义大小时隐藏滑块，重新打开时保留上次的数值
把状态放在设置组外，动态增减的行使用稳定的 `key`，整行开关只绑定一次事件

```kotlin
import androidx.compose.runtime.*
import top.reverienook.revo.ui.*

@Composable
fun BrushPreferences() {
    var custom by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(12f) }

    RevoTheme {
        BrushSettings(
            enabled = custom,
            onEnabledChange = { custom = it },
            size = size,
            onSizeChange = { size = it },
        )
    }
}

@Composable
private fun BrushSettings(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    size: Float,
    onSizeChange: (Float) -> Unit,
) {
    RevoSettingGroup(title = "Brush") {
        item(key = "custom") {
            RevoSettingSwitch(title = "Custom size", checked = enabled, onCheckedChange = onEnabledChange)
        }
        if (enabled) {
            item(key = "size") {
                RevoSettingSlider(
                    title = "Size",
                    value = size,
                    valueText = "${size.toInt()} px",
                    onValueChange = onSizeChange,
                    valueRange = 1f..64f,
                )
            }
        }
    }
}
```

[展示模块中的示例测试](../showcase/src/desktopTest/kotlin/top/lanrhyme/revo/showcase/PublicApiExampleTest.kt) 从组件库外部调用这组接口，检查展开后高度增加、收起后恢复

## 维护公开接口

- 组件用 `Revo` 前缀，可组合函数用 PascalCase，修饰符用 lowerCamelCase，工具函数和平台实现保持 `internal` 或 `private`
- 新组件按同类控件选择参数名，必填参数在前，`modifier: Modifier = Modifier` 放在可选参数开头，主内容插槽放在末尾
- 保留既有修饰符和已发布的命名参数，调整重载时保留原调用路径，核对省略参数、尾随 lambda 和命名调用
- 行为变更同时检查交互、视觉和无障碍语义，在 [组件指南](COMPONENTS.md) 给出示例，在公开声明补充 KDoc

[Kotlin ABI 检查](https://kotlinlang.org/docs/gradle-binary-compatibility-validation.html) 分别比较 [Android](../revo-ui/api/android/revo-ui.api) 与 [桌面 JVM](../revo-ui/api/desktop/revo-ui.api) 的公开二进制签名，排除 Compose 编译器生成的 ComposableSingletons 类

```sh
./gradlew :revo-ui:checkKotlinAbi :showcase:desktopTest
```

如果检查报告差异，先确认是否误删方法、改变参数类型或移动顶层函数所在文件
参数改名、默认值语义和交互变化需要另行审查源码和调用示例

仅在确认有意变更并处理兼容性后执行以下命令，一并提交源码、两端基线、测试与迁移说明

```sh
./gradlew :revo-ui:updateKotlinAbi
git diff -- revo-ui/api
./gradlew :revo-ui:checkKotlinAbi
```
