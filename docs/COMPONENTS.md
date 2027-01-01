# Revo UI 组件指南

[返回首页](../README.md) · [API 约定与接入示例](API.md) · [组件源码](../revo-ui/src/commonMain/kotlin/top/reverienook/revo/ui) · [展示应用的 Kotlin 示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ComponentCode.kt)

下文示例省略了导入语句，控件来自 `top.reverienook.revo.ui` 包，在 `RevoTheme` 中使用即可继承当前主题

| 主题 | 跳转 |
| --- | --- |
| 常用组件 | [操作、筛选与分页](#操作筛选与分页) |
| 视觉与触感 | [主题与磨砂背景](#主题与磨砂背景) · [磨砂卡片与按压反馈](#磨砂卡片与按压反馈) · [鼠标悬停](#鼠标悬停) · [微光边框与滚动条](#微光边框与滚动条) |
| 导航与浏览 | [液态分段栏与玻璃导航栏](#液态分段栏与玻璃导航栏) · [标签栏](#标签栏) · [轮播与区间选择](#轮播与区间选择) |
| 列表与输入 | [编辑与列表交互](#编辑与列表交互) · [数字输入器](#数字输入器) · [曲线调节](#曲线调节) · [HSV 取色器](#hsv-取色器) · [分段设置列表](#分段设置列表) · [表单与弹层](#表单与弹层) · [浮动面板](#浮动面板) · [快捷滑块与滚动](#快捷滑块与滚动) |
| 反馈与动画 | [动效曲线](#动效曲线) · [组件动效](#组件动效) · [面板缩放过渡](#面板缩放过渡) · [跨容器发送](#跨容器发送) · [跨容器交换](#跨容器交换) · [光影与通用组件](#光影与通用组件) · [独立动画](#独立动画) |

## 编辑与列表交互

[查看 7 个交互示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/CatalogEditorSamples.kt) · [查看组件示例代码](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ComponentCode.kt) · [查看编辑器参数如何生成代码](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/EditorSnippets.kt)

在演示应用中调整取色器、曲线或渐变后，点卡片右上角的代码图标。组件页签会把当前数据写进 Kotlin 示例的初始值，动效页签展示对应函数和参数。可搜索选择框的代码也会保留当前语言的选项、分组和选中下标

| 组件 | 使用方式 |
| --- | --- |
| `RevoColorGrid` | 默认 8 列，至少显示两行，每格高 16 dp。未提供颜色的补位格不响应点按。透明色显示棋盘底，`null` 和 `Color.Unspecified` 表示空槽。通过 `onEmptyClick` 添加颜色，`onLongPress` 处理长按，`description` 提供本地化名称 |
| `RevoSearchableSelect` | `groupLabel` 为相邻同组选项添加标题。菜单避开软键盘，高度不足时搜索框与结果并排显示。筛选时搜索框保持原位，回调返回原始下标。上下键滚到高亮项，Enter 确认，Esc 先清空再关闭 |
| `RevoSwipeAction` | 两侧可分别传入单个 `RevoSwipeOption` 或操作列表。传入 `icon` 后图标显示在文字上方，多操作抽屉默认每项宽 44 dp。滑动仅展开，点操作后收起并执行，点已移开的内容收起。列表可用一个条目 ID 控制同时只展开一行 |
| `RevoReorderable` | 每项提供唯一且稳定的键。单列为列表，多列为网格。长按后保持抓取点，靠近边缘自动滚动。松开时调用一次 `onMove`，从松手处滑入实际落点。若取消或未接受移动，则回到原位。键盘使用 Ctrl 加方向键 |
| `RevoGradientEditor` | `RevoGradientStop` 的位置严格递增，固定首尾为 0 和 1。点按 32 dp 渐变条插入色标，在下方独立的色标行拖动调整，双击或 Delete 移除中间色标。用 `selectedIndex` 联动调色器 |
| `RevoKeycap` | 一组组合键显示为一个胶囊，内容变化时胶囊随文字伸缩，空间不足时自动换行。用 `conflict` 标出冲突。应用负责捕获按键并设置 `recording`，空列表显示 `placeholder` |
| `RevoCompareSlider` | `before` 与 `after` 两层保持同样的完整尺寸。点按、拖动或使用左右键改变 `fraction`，0 到 1 表示从起始侧揭开的比例 |

### 组合渐变编辑器与色块网格

点击不同色标，选中外圈和指示线会一起移动。拖动中间色标可以直接改变渐变，色标中心和渐变条始终使用实际颜色

```kotlin
var stops by remember {
    mutableStateOf(listOf(
        RevoGradientStop(0f, Color.Black),
        RevoGradientStop(0.52f, Color.Gray),
        RevoGradientStop(1f, Color.White),
    ))
}
var selected by remember { mutableIntStateOf(1) }
val colors = listOf(Color.Black, Color.Gray, Color.White, Color.Transparent)
Column {
    RevoGradientEditor(stops, { stops = it }, selected, { selected = it })
    RevoColorGrid(
        colors, colors.indexOf(stops[selected].color),
        onSelect = { index ->
            stops = stops.toMutableList().also { it[selected] = it[selected].copy(color = colors[index]) }
        },
        columns = 4,
    )
}
```

## 操作、筛选与分页

![分裂按钮、星级评分、筛选标签、面包屑、分页、头像、头像组和横幅提示](screenshots/catalog-controls.png)

| 组件 | 使用方式 |
| --- | --- |
| `RevoTooltip` | 包裹工具栏按钮，悬停或长按显示提示。用 `RevoTooltipPlacement` 指定上方、下方、起始侧或末端侧，空间不足时自动换边。已有长按操作的按钮可设 `enabled = false` |
| `RevoTooltipPopup` | 和按钮放在同一个 `Box` 内，调用方控制显示时长。可传入 `onClick` 处理气泡点按，保留按钮自身的无障碍名称 |
| `RevoSelect` | 独立下拉选择框，传入选项列表和从 0 开始的 `selectedIndex`。下标无效时显示 `placeholder`，空列表自动禁用。收起时用上下键、Home 或 End 切换选项 |
| `RevoStepIndicator` | 用 `currentStep` 指定当前步骤，从 0 开始。传入 `onStepClick` 可跳到其他步骤，省略时只显示进度。宽度不足或字号较大时自动改成竖排 |
| `RevoSplitButton` | 主按钮执行当前操作，箭头打开菜单，将按钮和 `RevoDropdownMenu` 放在同一个 `Box` 内，两侧有独立的点击区域 |
| `RevoFilterChip` | 每项独立持有选中状态，勾号出现时标签宽度保持不变 |
| `RevoRatingBar` | 鼠标悬停预览星级，点按或横向拖动评分，再次点按当前星级清空，方向键逐级调整，Home 清空，End 选满，星数范围为 1 到 10 |
| `RevoBreadcrumbs` | 上下级切换时保留共同路径，展开或收起末尾层级。最后一项表示当前位置，路径过长时可从省略号菜单访问上级目录，回调返回原列表下标 |
| `RevoPagination` | `page` 和回调下标从 0 开始，屏幕页码从 1 开始，窗口按可用宽度和字号容纳最多 1、3 或 5 个页码 |
| `RevoAvatar` | 提供缩写和供读屏使用的 `description`，可通过 `image` 插槽显示图片 |
| `RevoAvatarGroup` | `maxVisible` 包含末尾计数，调整上限时计数和相邻头像的切口一起移动。空间不足时自动减少可见头像，`overflow` 插槽接收隐藏人数。交换成员可配合 [`flightItem`](#跨容器交换) |
| `RevoBanner` | 底色使用 `panelHi`，`accent` 提供首尾插槽的默认内容色，用 `RevoExpand` 控制显隐 |

筛选后将页码归零，列表和分页器共用一份状态

```kotlin
@Composable
fun GalleryFilter(totalPages: Int, favoritePages: Int) {
    var favorites by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RevoFilterChip("Favorites", favorites, {
            favorites = it
            page = 0
        })
        RevoPagination(
            page = page,
            pageCount = if (favorites) favoritePages else totalPages,
            onPageChange = { page = it },
            previousDescription = "Previous page",
            nextDescription = "Next page",
        )
    }
}
```

更多用法见 [交互示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/CatalogControlSamples.kt)

## 主题与磨砂背景

把要模糊的内容放在 `RevoGlassHost` 的 `background` 中，卡片与开关放在前景，明暗状态由调用方持有

```kotlin
@Composable
fun Preview(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    background: @Composable () -> Unit,
) {
    RevoTheme(RevoStyle(dark = dark, palette = RevoPalette.Morandi)) {
        RevoGlassHost(Modifier.fillMaxSize(), background = { background() }) {
            RevoGlassCard(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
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
- 浅色模式下，卡片和弹层使用 `RevoTheme.colors.panel`，内部的输入框、次按钮、标签与滑块底轨使用 `panelHi`，自定义控件可直接使用这个底色
- 玻璃表面、导航栏和对话框自带 0.75 dp 渐变微光边缘，关闭模糊后仍然保留
- 自定义表面可用 `Modifier.clip(shape).background(color).glassBorder(shape)`，玻璃组件无需重复添加
- `RevoMotion.Off` 关闭过渡和回弹，点击、拖动与选中反馈仍可用

## 磨砂卡片与按压反馈

![导航抬升、卡片跟手与按钮回弹实录](screenshots/elastic.gif)

- `RevoGlassCard` 与「主题 → 预览」使用同一实现，轻点中央会按下再弹回，按住边缘拖动可看到卡片偏移和挤压，默认 `maxOffset = 6.dp`
- `RevoGlassSurface` 轻微响应触点，使用 `RevoGlassCard(maxOffset = 0.dp)` 可保持静止
- 对话框、底部面板和下拉菜单的容器与内部控件保持原位，保留进出场、按压高光、点击缩放和滑块拖动。Android 上自定义 Compose Dialog 内的 RevoUI 控件也会关闭跟手偏移
- 弹层外的按钮、标签和长按确认仍会跟随触点偏移，手势交给列表滚动时收回
- 对话框、菜单、卡片和数字键盘的默认外轮廓使用连续圆角，直边平滑过渡到弧线。圆角大小跟随主题，半径为零时保持直角，传入自定义 `shape` 时使用指定轮廓
- 自定义控件可用 `RevoTheme.current.smoothCardShape` 或 `RevoSmoothCornerShape(RevoTheme.corners.md)`。贴边面板可用 `RevoSmoothCornerShape(topEnd = radius, bottomEnd = radius)`，未指定的角保持直角，起止侧跟随布局方向
- `RevoTheme.corners.smoothShape(10.dp)` 对基础尺寸应用一次主题缩放。已有的 `cardShape` 和 `shape(base)` 仍返回普通圆弧，保留对旧调用方的兼容
- 滑块轨道只沿垂直于滑动方向的轴偏移，数值始终根据原始触点计算，快捷滑块的数值气泡跟随滑钮
- 按钮、标签、菜单与设置行在高度受限时优先保留文字行高，缩小上下留白。`RevoMenuItem` 放不下上下排列的图标和文字时会切换为横排
- `RevoButton` 主按钮按压放大 3%，次按钮缩小 3%，两者高光半径为 40 dp，默认底色的次按钮带微光边缘
- `RevoTextButton` 浅色模式使用统一的控件底色，深色模式保留半透明效果，默认带微光边缘，按压缩小 6%，高光半径为 30 dp，主操作、禁用或指定底色时隐藏微光边缘
- `Modifier.revoBounce(trigger)` 在值变化时短暂缩放，首次显示时保持静止，不影响布局占位

## 鼠标悬停

在「组件 → 动效 → 鼠标悬停」调节光照强度，移动鼠标查看跟随高光，按下时切换为按压反馈

<p align="center">
  <img src="screenshots/hover.gif" width="48%" alt="浅色卡片上的白色高光跟随指针移动，按下后回弹" />
  <img src="screenshots/hover-dark.gif" width="48%" alt="深色卡片上的主题色光晕跟随指针移动，移出后淡去" />
</p>

按钮、菜单项和可点击的设置行已内置悬停反馈，分段栏和导航栏只提示鼠标位置，悬停不会切换选中项
给自定义控件添加 `Modifier.revoHover` 时，将它放在背景之后，点击行为和无障碍语义仍由 `clickable` 等修饰符提供

```kotlin
val shape = RevoTheme.current.smoothCardShape
Box(
    Modifier.clip(shape)
        .background(RevoTheme.colors.panelHi)
        .revoHover(enabled = enabled, intensity = 1f)
        .clickable(enabled = enabled, onClick = onClick)
        .padding(16.dp),
) {
    Text(label)
}
```

- `revoHover` 根据控件长边自适应。56 dp 以内整块均匀提亮，56 到 112 dp 逐步增强跟随，达到 112 dp 后高光中心跟随指针。自定义形状仍按轮廓裁剪
- 数字步进器仅放大指针所在的圆形加减键，点击区域保持 44 dp，到达上下限后对应按键停止响应
- 滑块悬停时轻微放大滑钮，区间滑块只放大离鼠标更近的一端，快捷滑块轻微加粗轨道
- 浅色控件在指针附近泛起白光，纯白面板上的透明行会衬一层浅底色
- 深色控件保留原有底色，主题色光晕从指针向外渐隐，导航栏和标签栏的悬停亮度低于选中项
- 实色按钮可用 `color = Color.White` 降低高光强度，也可指定自定义色，`shape` 可以单独限制高光范围
- `intensity` 取 0 到 2，设为 0 或 `enabled = false` 时同时关闭高光和手形指针
- 光效只响应鼠标，移出后淡出，窗口失焦时清除，`RevoMotion.Off` 下即时切换

## 微光边框与滚动条

在「组件 → 布局」调整边缘线宽和强度，切换普通容器、列表、网格，拖动右侧滑块或点击轨道跳转

![滚动条与微光边框操作演示](screenshots/scroll.gif)

```kotlin
val shape = RevoTheme.current.smoothCardShape
val scroll = rememberScrollState()
Box(
    Modifier.fillMaxWidth().height(180.dp)
        .clip(shape)
        .background(RevoTheme.colors.panelHi)
        .glassBorder(shape, width = 0.75.dp, intensity = 1f),
) {
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        repeat(24) { Text("Item " + (it + 1), Modifier.padding(10.dp)) }
    }
    RevoTopRightScrollIndicator(scroll, alwaysVisible = true)
}
```

- `Modifier.glassBorder` 默认跟随主题面板圆角，`intensity` 为 0–2 的强度系数，0 隐藏微光，1 对应原版
- `Modifier.liquidJelly(6.dp, shape)` 可单独给自定义容器添加跟手、触点高光和弹回，形状同时裁剪内容与高光
- `RevoScrollIndicator` 和 `RevoTopRightScrollIndicator` 支持 `ScrollState`、`LazyListState` 和 `LazyGridState`
- 抓住滑块时保留手指的落点，列表和网格每帧只处理最新位置，抬手前的最后一段位移也会生效
- 鼠标移入可见的滚动条时，轨道稍微加宽并保持显示，鼠标移出且停止滚动一秒后淡出，`alwaysVisible = true` 在有内容可滚动时保持显示，完整代码见 [滚动示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ScrollSamples.kt)

## 曲线调节

在「组件 → 输入 → 曲线调节」试用两种模式

```kotlin
var points by remember {
    mutableStateOf(listOf(
        Offset.Zero, Offset(0.3f, 0.15f), Offset(0.7f, 0.85f), Offset(1f, 1f),
    ))
}
var selected by remember { mutableIntStateOf(-1) }
RevoCurveEditor(
    points = points,
    onPointsChange = { points = it },
    modifier = Modifier.fillMaxWidth().height(188.dp),
    selectedIndex = selected,
    onSelectionChange = { selected = it },
)
```

- 使用 `androidx.compose.ui.geometry.Offset`，原点在左下角，两个坐标范围均为 0–1，按横坐标递增排列，首尾点只能上下拖动
- 默认 `RevoCurveStyle.Response` 最多 6 个点，可用 `maxPoints` 调整上限，双击中间点或拖出画布 30 dp 后松开删除
- `RevoCurveStyle.Tone` 显示对角参考线与渐变填充，可传入 `RevoCurveReference` 叠加其他通道，通过 `selectedIndex` 和 `onSelectionChange` 绑定读数和删除按钮，`-1` 清空选中
- 传入 `evaluate = { x -> ... }` 可按业务插值绘制曲线，输入和输出同样使用 0–1，组件只回传控制点，不修改外部模型
- 在已有控制点之间切换时，光圈沿绘制好的曲线移动，动效期间复用当前通道和参考通道的路径。拖动、插入或删除时，光圈直接跟随控制点

## HSV 取色器

在「组件 → 输入 → HSV 取色器」切换方形、三角形和圆形内区，外环控制色相，内区控制饱和度与明度

```kotlin
var hsv by remember { mutableStateOf(RevoHsv.fromColor(Color(0xFF5085E6))) }
var previous by remember { mutableStateOf(hsv.toColor()) }
RevoHsvPicker(
    value = hsv,
    onValueChange = { hsv = it },
    shape = RevoHsvShape.Triangle,
    previousColor = previous,
    onInteractionStart = { previous = hsv.toColor() },
)
```

- `RevoHsv` 使用角度表示色相，饱和度与明度范围为 0 到 1，调用 `toColor()` 得到不透明颜色
- 导入灰色时用 `RevoHsv.fromColor(color, fallbackHue = hsv.hue)` 保留上次色相，透明度由宿主单独管理
- 拖动期间保持起手区域，双击外环吸附到相邻的 60° 刻度，双击内区靠近白色、黑色或纯色的位置可吸附
- 传入 `previousColor` 后，拖动内区显示新旧色对比，松手或手势取消后触发 `onInteractionEnd`
- 聚焦后用左右键调饱和度，上下键调明度，按住 Shift 再按左右键调色相
- 切换预设时，外环按[最短弧](#最短弧转动)移动，内区光标跟随饱和度和明度。色域、读数和采样使用目标颜色，按下后光标立即跟手

## 动效曲线

以下新增接口适用于[当前源码](API.md#源码中的动效接口)。在「动画 → 基础曲线」拖动滑块，曲线与预览使用同一份 Compose 动画规格。点卡片标题或代码图标，可复制带当前参数的 Kotlin 示例

```kotlin
val motion = RevoTheme.motion
val position by animateFloatAsState(
    if (selected) 1f else 0f,
    motion.spatial(durationMillis = 300, bounce = 0f, visibilityThreshold = 0.001f),
    visibilityThreshold = 0.001f,
)
val opacity by animateFloatAsState(if (selected) 1f else 0.5f, motion.effects(140))
```

- `spatial` 控制位移、尺寸与形状，默认周期 300 ms。从静止出发且 `bounce = 0f` 时，约 186 ms 走完 90% 的距离。周期和到位时间不同，收尾还受初速度、距离和阈值影响
- 面板、文字与列表停靠用默认值。按钮或色块的局部反馈可提高 `bounce`，库内限制在 0 到 0.65，快速改向时让同一个动画接收新目标
- `effects` 用于透明度、颜色和高光，曲线始终在两个端点之间。极速档缩短周期和渐变时长，关闭动效或传入非正时长会直接到位

## 组件动效

使用[当前源码](API.md#源码中的动效接口)时，原有组件自动采用主题的动效速度，调用方无需另外套一层动画。在「动画 → 组件动效」可连续点击每张卡片，点标题或代码图标查看带当前状态的 Kotlin 示例。也可以在「组件」页的代码面板切换组件和动效函数，例如从开关进入 `RevoMotion.spatial` 查看滑块行程使用的周期和回弹

| 交互 | 组件中的行为 | 自定义时使用 |
| --- | --- | --- |
| 选择目标 | 标签下划线与分页胶囊连续滑动，途中可改选。数字的点击区域留在原位 | `rememberRevoTrail` |
| 拖动接管 | 滑块、范围滑块、对比条、滑动操作和评分在松手后从最后一次可见位置继续 | `rememberRevoPosition` |
| 跨行切换 | `RevoChoiceGroup` 按标签宽度换行，选中底色移动到新位置并适配新宽度 | `RevoSelectionTrack` |
| 色相切换 | 取色器的外环光标经过零点时走最短弧，按下后立即跟手 | `rememberRevoAngle` |
| 勾选反馈 | 筛选标签、菜单和步骤条从短边开始画勾，取消时沿原路退回 | `RevoCheckIcon` |
| 内容更新 | 选择框、设置值、头像缩写、徽标和面板标题交替滑入，旧内容不重复播报 | `RevoSwap` |
| 位置变化 | 色块网格移动选中轮廓，带键的设置项在组内重新排列。滚动和父容器移动保持同步 | `Modifier.revoPlacement` |
| 尺寸变化 | 横幅、列表说明、确认框和底部面板适应内容长度，标题和边缘可保持对齐 | `Modifier.revoResize` |
| 焦点和选中 | 输入框、搜索框、选择框、设置高亮和主题色选项沿轮廓内侧描边 | `Modifier.revoTraceBorder` |
| 操作被拒绝 | 快捷键冲突、数字键盘收到无效的回车确认时轻震，同时保留错误状态 | `Modifier.revoShake` |

### 跟手和松手

在「动画 → 组件动效 → 手势接管」点「滑向另一端」，在移动途中拖住手柄。示例把周期放慢到 520 ms，方便接住它。普通滑块和范围滑块用 220 ms，滑动操作用 240 ms，评分用 295 ms

用一个可空的拖动值表示手势是否接管。开始拖动时从 `position.value` 读取当前位置，按手指位移更新拖动值。松手时同时更新目标并清空拖动值，取消时只清空拖动值。这样即使旧动画还没结束，手柄也会从最后显示的位置继续

```kotlin
var stop by remember { mutableFloatStateOf(0f) }
var drag by remember { mutableStateOf<Float?>(null) }
val position = rememberRevoPosition(
    targetValue = drag ?: stop,
    tracking = drag != null,
)
val color = RevoTheme.colors.accent
val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
Box(
    Modifier.fillMaxWidth().height(48.dp).pointerInput(rtl) {
        detectHorizontalDragGestures(
            onDragStart = { drag = position.value },
            onDragCancel = { drag = null },
            onDragEnd = {
                stop = if ((drag ?: stop) >= 0.5f) 1f else 0f
                drag = null
            },
        ) { _, dx ->
            val travel = (size.width - 24.dp.toPx()).coerceAtLeast(1f)
            val delta = (if (rtl) -dx else dx) / travel
            drag = ((drag ?: position.value) + delta).coerceIn(0f, 1f)
        }
    }.drawBehind {
        val radius = minOf(12.dp.toPx(), size.minDimension / 2f)
        val fraction = if (rtl) 1f - position.value else position.value
        val x = radius + (size.width - 2f * radius) * fraction
        drawCircle(color, radius, Offset(x, center.y))
    },
)
```

### 最短弧转动

在「动画 → 组件动效」选择 350° 和 10°。指针会经过零点，只走 20°。中途改选 155° 时，方向由指针当前的位置决定。转盘示例用 440 ms 的弹簧周期方便观察，取色器用默认的 250 ms

```kotlin
val headings = listOf(350, 10, 155)
var index by remember { mutableIntStateOf(0) }
val angle by rememberRevoAngle(targetDegrees = headings[index].toFloat())
val ink = RevoTheme.colors.accent
Row(verticalAlignment = Alignment.CenterVertically) {
    Spacer(
        Modifier.size(64.dp).graphicsLayer { rotationZ = angle }.drawBehind {
            drawLine(ink, center, Offset(center.x, 6.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
            drawCircle(ink, 4.dp.toPx())
        },
    )
    RevoChoiceGroup(headings.map { "$it°" }, index, { index = it }, Modifier.weight(1f))
}
```

返回的 `State<Float>` 可以跨越多圈，例如从 350° 到 10° 会到达 370°。将这个读数用于绘制，业务数据继续保存原来的 10°。直接操控时传入 `tracking = true`，松手后传入目标角度和 `false`。`RevoMotion.Off` 或非正周期会立即到达目标

### 勾选和折叠

在「组件」页搜索 `RevoCheckIcon`。用它给自定义行增加可逆的勾选笔画。取消时图标保留尺寸，行负责接收输入并提供选中语义

```kotlin
var checked by remember { mutableStateOf(true) }
Row(
    Modifier.toggleable(checked, role = Role.Checkbox) { checked = it }.padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    RevoCheckIcon(checked, size = 20.dp)
    Spacer(Modifier.width(8.dp))
    Text("Lock transparency")
}
```

- `RevoFilterChip` 让勾选笔画和文字位移共享进度，标签宽度不变。`RevoDropdownMenuItem` 设置了 `trailingIcon` 时保留自定义内容
- `RevoStepIndicator` 的完成标记跟随连接线依次出现，点击和无障碍选中状态立即更新
- `RevoSettingColorSwatch` 的自定义选项在加号和勾之间变形。已经选中时，颜色编辑实时生效
- `RevoChevronIcon(expanded)` 与 `RevoExpand(expanded)` 共享一个状态，箭头经过水平位置再向另一侧折叠

### 换行单选组

在「组件 → 范围滑块」选择亮度预设，手柄和中间色带会一起移动。按住正在移动的手柄可以从当前位置开始拖动。两个手柄重合时，向数值变小的方向拖动下限，反向拖动上限。仅按住或竖向滚动不会更改数值。自定义范围没有对应的预设时，`indexOf` 返回 -1，选中底色随之隐藏

```kotlin
val presets = listOf(0f..35f, 20f..76f, 65f..100f)
var range by remember { mutableStateOf(presets[1]) }
Column {
    RevoChoiceGroup(
        labels = listOf("Shadows", "Midtones", "Highlights"),
        selectedIndex = presets.indexOf(range),
        onSelect = { range = presets[it] },
    )
    RevoRangeSlider(range, { range = it }, valueRange = 0f..100f)
}
```

自定义布局时，用 `RevoSelectionTrack(selectedKey)` 包住整组内容，在每一项外层加上 `Modifier.selectionTarget(key)`。同组键要唯一，列表可重排时优先用数据的稳定标识。用 `itemColor` 绘制各项底色，让移动高亮始终位于底色之上。点击、焦点和选中语义由各项保留。整组需要滚动时，把滚动容器放在高亮容器外层。完整的画幅示例见 [AdvancedMotionGallery.kt](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/AdvancedMotionGallery.kt)

### 选择与数值变化

开关按下后滑块会拉长，松开时向外轻弹。滑块行程使用 `motion.spatial(276, bounce = 0.32f)`，拖动时切到 `motion.spatial(115)`。滑块和轨道分别用 `motion.effects(125)` 和 `motion.effects(160)` 变色，让滑块先亮起来。松手时按最后一次采样对应的滑块位置判断是否越过中线。用整行响应点击时，把开关的 `onCheckedChange` 设为 `null` 即可

滑块、快捷滑块和图片对比条在直接拖动时跟随输入。进度条和进度环只平滑显示长度，读屏立即获得真实进度。评分星和步骤连线按顺序填充，滚动数字在进位或改变正负号时也会调整宽度

自绘选中标记时，可在绘制阶段读取头尾位置。增大两段周期的差距可以延长拖尾。将 `headMillis` 设为 0 可让前端直接跟随手势

```kotlin
@Composable
fun SelectionTrail(fraction: Float, dragging: Boolean) {
    val trail = rememberRevoTrail(
        targetValue = fraction.coerceIn(0f, 1f),
        headMillis = if (dragging) 0 else 210,
        tailMillis = 355,
    )
    val accent = RevoTheme.colors.accent
    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
        val r = minOf(size.width, size.height) / 2f
        fun point(value: Float): Offset {
            val t = if (layoutDirection == LayoutDirection.Rtl) 1f - value else value
            return Offset(r + (size.width - 2f * r) * t, center.y)
        }
        drawLine(accent, point(trail.head), point(trail.tail), 2f * r, StrokeCap.Round)
        drawCircle(accent, r, point(trail.head))
    }
}
```

### 重排与切换

下面的示例会把选中的项目移到最前。把 `revoPlacement` 放在 `clickable` 前面，点击区域就会跟着移动。首次布局直接落位，后续只处理同一父容器内的变化。惰性列表可以使用 `animateItem`，跨容器则使用[发送宿主](#跨容器发送)

```kotlin
var items by remember { mutableStateOf(listOf("A", "B", "C")) }
Column(Modifier.revoResize()) {
    Row {
        items.forEach { id ->
            key(id) {
                Text(
                    id,
                    Modifier.revoPlacement()
                        .clickable { items = listOf(id) + (items - id) }
                        .padding(14.dp),
                )
            }
        }
    }
    RevoSwap(items.first(), edge = RevoEdge.Bottom) { selected ->
        Text(selected)
    }
}
```

- `RevoSwap` 适用于短文字与图标，使用内容槽传入的值绘制。切换时新旧内容会短暂共存，焦点和点击处理放在父容器
- `revoResize` 放在背景之后、可变宽高之前。工具栏从中心展开时传入 `alignment = Alignment.Center`，直接拖拽改尺寸时关闭过渡
- `revoTraceBorder` 适用于单条闭合轮廓，和底板共用形状。描边不会挤占布局空间，焦点和选择状态仍需保留清晰的静态提示
- `revoShake` 首次组合不播放。每次失败增加计数，成功后传回 `null`，例如 `Modifier.revoShake(attempts.takeIf { it > 0 })`
- `RevoMotion.Off` 立即显示目标位置、尺寸和内容，焦点描边仍保留，抖动和回弹停止

## 面板缩放过渡

在「组件 → 动效 → 面板缩放过渡」点击预览图或旁边的按钮，试试在收拢途中再次展开

`RevoPanelTransition` 与 `RevoFloatingPanel` 共用缩放过渡

```kotlin
var compact by remember { mutableStateOf(false) }
Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.TopCenter) {
    RevoPanelTransition(
        collapsed = compact,
        modifier = Modifier.clickable { compact = !compact },
        collapsedContent = { Text("Aa", Modifier.padding(12.dp)) },
    ) {
        Text("Typography", Modifier.padding(24.dp))
    }
}
```

- 在父容器选择对齐位置，给两个内容插槽各自的自然尺寸，公共背景和裁剪传给 `modifier`
- 展开内容按原尺寸布局，绘制时跟随容器等比缩放，过渡结束后移除旧内容
- 将需保留的选项和输入状态放在组件外部，点击、拖动和位置记忆由调用方决定

要让同一枚色块在面板与色球之间连续移动，在两个插槽中各放一次相同的 `revoPanelElement`。共享键只在当前面板内配对，修饰符放在尺寸与背景之前。拖动面板时两个插槽一起移动，内部过渡只处理色块在面板内的位置与尺寸

```kotlin
val ink = RevoTheme.colors.accent
RevoPanelTransition(
    collapsed = compact,
    collapsedContent = {
        Box(Modifier.revoPanelElement("ink").size(34.dp).background(ink, CircleShape))
    },
) {
    Row(Modifier.padding(14.dp)) {
        Box(Modifier.revoPanelElement("ink").size(18.dp).background(ink, CircleShape))
        Text("Palette")
    }
}
```

## 跨容器交换

在「组件」中搜索 `flightItem`。点头像交换两个位置，移动途中再次点击可以折返。两个头像各自保留身份，位置和大小从当前画面接着变化

```kotlin
var first by remember { mutableIntStateOf(0) }
RevoFlightHost {
    Row(Modifier.fillMaxWidth().height(120.dp)) {
        repeat(2) { slot ->
            val id = if (slot == 0) first else 1 - first
            Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) {
                key(id) {
                    RevoAvatar(
                        if (id == 0) "A" else "B",
                        modifier = Modifier.flightItem(key = id, slot = slot, arcHeight = 24.dp)
                            .clickable { first = 1 - first },
                        size = if (slot == 0) 60.dp else 44.dp,
                    )
                }
            }
        }
    }
}
```

- 在同一窗口内用一个 `RevoFlightHost` 包住各容器。每次布局只在实际位置放一份内容，`key` 在宿主内唯一且稳定，`slot` 标记所在的容器或位置
- 将 `flightItem` 放在要移动的尺寸、裁剪与装饰之前。外层内边距和容器保持原样。途中在宿主上绘制，点击和无障碍焦点仍归目标位置。需要跨父级保留的业务状态由调用方持有
- 默认沿直线移动，弹簧周期为 320 ms。传入正的 `arcHeight` 时向右移动会向上弯，向左移动会向下弯。弧高最多为两点间距的四分之一
- 同一 `slot` 内的正常滚动不会触发交换。首次显示、关闭动效或周期为零时直接落位。若操作会新增一条内容并保留输入区，可用下方的发送接口

## 跨容器发送

在「动画 → 跨容器发送」点箭头或连发三条。一个 `RevoFlightHost` 包住同一 Compose 窗口中的发送区和接收区，支持一个起点和多个独立的在途条目。它在宿主层绘制目标内容，可以越过内部列表的裁剪边界

```kotlin
var notes by remember { mutableStateOf(emptyList<Int>()) }
RevoFlightHost {
    Column {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            notes.forEach { id ->
                key(id) { Text("Note " + id, Modifier.flightTarget(id)) }
            }
        }
        val next = (notes.lastOrNull() ?: 0) + 1
        Text("Note " + next, Modifier.flightSource().alpha(if (sourceClear) 1f else 0f))
        RevoTextButton({
            val id = (notes.lastOrNull() ?: 0) + 1
            launchFlight(id)
            notes = notes.takeLast(2) + id
        }) { Text("Send") }
    }
}
```

1. 用 `flightSource()` 标记发送内容，起点和目标按左上角对齐。保留发送按钮和真实输入的交互，用 `sourceClear` 控制下一条占位提示
2. 在插入数据前调用 `launchFlight(id)`，随即提交状态。给新条目稳定且唯一的键，列表可用 `items(..., key = { it.id })`
3. 把 `flightTarget(id)` 放在布局偏移之后、背景和内边距之前。移动中的旧条目会跟随列表让位，参见[连发示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/MotionPlayground.kt)
4. 起点不可见、目标没有及时进入布局、目标已移除或动效关闭时，数据更新照常完成。不同窗口的 Dialog 和 Popup 不能共享这个宿主

## 浮动面板

在「组件 → 布局 → 浮动面板」里换一组画面配色，拖动横条移动面板，轻点横条收成色球，色球也能拖动

![浮动调色板选色、调透明度、移动、缩放与收起实录](screenshots/floating-panel.gif)

```kotlin
val panel = rememberRevoFloatingPanelState(216.dp, 120.dp)
Box(Modifier.fillMaxWidth().height(256.dp)) {
    RevoFloatingPanel(
        gripDescription = if (panel.collapsed) "Expand" else "Move or collapse",
        state = panel,
        resizeDescription = "Resize",
        collapsedContent = { Text("Aa") },
    ) {
        Text("Typography", Modifier.padding(16.dp))
    }
}
```

- `modifier` 定义可移动的范围，初始宽高指玻璃面板本身，顶部把手单独占位
- 提供 `collapsedContent` 启用收起，提供 `resizeDescription` 显示右下角手柄，`minWidth` 和 `minHeight` 限制最小尺寸
- 空白区域的点击交给下层内容，面板显隐和操作按钮由宿主自行实现
- 放在 `RevoGlassHost` 里可模糊背景，`opacity` 只改变底色透明度，省略时沿用弹层默认值
- 拖动后记住最近两条边的距离，窗口变窄时临时缩小，恢复空间后回到原尺寸
- 把收起后仍需保留的数据放在面板外，完整用法见 [调色面板示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/FloatingPanelSample.kt)

## 液态分段栏与玻璃导航栏

![拖出控件后松手选择目标项](screenshots/bars.gif)

- 在 `RevoSegmentedBar`、`RevoIconSegmentedBar` 或 `RevoNavigationBar` 上按住横拖，手指离开控件上下边缘后仍可左右滑动选择
- 从静止开始时，分段栏和底部导航的中心位移分别对应 `motion.spatial(280)` 和 `motion.spatial(300)`。跨越多项时拉伸更明显，中途折返会保留速度，手指拖动时使用更短的 96 ms 周期
- 分段栏选中胶囊的内缘随按压提亮，松手后跟随回弹恢复至峰值亮度的 40%
- 松手按最后的横向位置吸附，保留按下时的抓取偏移，拖到禁用项或系统取消手势时保持原选择
- 从列表中纵向起滑仍可滚动，横向拖动过程中仅在松手后通知宿主切换
- `RevoNavigationBarItem` 接受 `Boolean` 或 `State<Boolean>`，用 `remember` 和 `derivedStateOf` 保留后者时，切页无需重组图标

### 图标分段栏

在「组件 → 导航 → 图标分段栏」试用与 ReveriePaint 快捷颜色面板相同的四项底栏

`labels` 为每项提供无障碍名称，图标按传入的 `tint` 绘制，选中块经过时沿边缘逐渐着色，图标无需单独处理点击

```kotlin
var tab by remember { mutableIntStateOf(0) }
val icons = listOf(Res.drawable.ic_sun, Res.drawable.ic_sunset, Res.drawable.ic_moon)
RevoIconSegmentedBar(
    labels = listOf("Day", "Dusk", "Night"),
    selectedIndex = tab,
    onSelect = { tab = it },
    modifier = Modifier.height(32.dp),
    iconSize = 17.dp,
) { index, tint ->
    Icon(painterResource(icons[index]), contentDescription = null, tint = tint)
}
```

## 标签栏

在「组件 → 导航 → 标签栏」切换选中项，指示线前端先伸向目标，后端随后收拢，切换距离越远，拉伸越明显

`RevoTabRow` 通过 `selectedIndex` 读取当前选择，通过 `onSelect` 通知调用方，快速反向时指示线从当前位置继续移动

![标签栏相邻切换、跨项切换和中途反向实录](screenshots/tab-row.gif)

## 轮播与区间选择

[场景示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/SceneGallery.kt) 使用双滑钮过滤亮度，点击星标后可通过标签栏只看已收藏的场景

```kotlin
@Composable
fun Scenes() {
    var range by remember { mutableStateOf(0f..100f) }
    val levels = listOf(28f, 61f, 96f).filter { it in range }
    val pager = rememberPagerState { levels.size }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevoRangeSlider(range, { range = it }, valueRange = 0f..100f)
        if (levels.isEmpty()) {
            RevoEmptyState("No results")
        } else {
            RevoTabRow(levels.map { it.toInt().toString() }, pager)
            RevoCarousel(pager, Modifier.height(180.dp), key = { levels[it] }) { page ->
                RevoMediaCard(levels[page].toString(), Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(RevoTheme.colors.accent.copy(alpha = levels[page] / 100f)))
                }
            }
            RevoPageIndicator(pager)
        }
    }
}
```

`RevoCarousel` 支持触摸、鼠标主键拖动及键盘方向键，动态增删页面时请传入稳定的 `key`，程序切页可使用 `pager.revoScrollToPage(index, motion)`

源码版的 `RevoTabRow(labels, pager)`、`RevoCarousel` 和 `RevoPageIndicator` 共用一份 `PagerState`。标签顺序与页面一一对应。横拖标签或内容时，下划线、文字颜色和分页标记跟随同一份进度。独立标签栏继续使用 `selectedIndex` 和 `onSelect`

在设置分组里按页面顺序使用 `page(index, pager)`，行高不同时也能跟随翻页。每行内容继续负责点击和选中语义。自定义缩略图可以直接在图层中读取 `pager.revoPageWeight(index)`。静止时当前页的权重为 1，滑到两页正中时各为 0.5，其他页面和越界下标的权重为 0

```kotlin
val motion = RevoTheme.motion
val scope = rememberCoroutineScope()
RevoSettingGroup(modifier = Modifier.selectableGroup()) {
    levels.forEachIndexed { index, level ->
        page(index, pager, key = level) {
            RevoRadioRow(
                title = level.toInt().toString(),
                selected = pager.currentPage == index,
                onClick = { scope.launch { pager.revoScrollToPage(index, motion) } },
                modifier = Modifier.graphicsLayer {
                    alpha = if (motion == RevoMotion.Off) 1f else 0.7f + 0.3f * pager.revoPageWeight(index)
                },
            )
        }
    }
}
```

![场景与亮度选择](screenshots/scenes.png)

## 分段设置列表

在同一个分组里用 `item(key, highlighted)` 切换单个高亮项时，底色沿各行移动。首次定位、清除定位或同时标记多项时，各项独立淡入淡出。行的顺序发生变化时，底色跟随带稳定键的卡片一起移动

<p align="center">
  <img src="screenshots/settings-compact.png" width="25%" alt="窄屏设置目录" />
  <img src="screenshots/settings.png" width="70%" alt="宽屏设置目录与详情" />
</p>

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
- `RevoSettingDropdown` 的当前值与普通数值行共用字号和次要文字色，展开时文字和箭头变为主题色，整行都可点击
- 详情用 `RevoSettingSwitch`、`RevoSettingCheckbox`、`RevoRadioRow`、`RevoSettingDropdown`、`RevoSettingSegment` 和 `RevoSettingSlider`
- 自定义控件可以放在 `RevoSettingItem` 的 `trailing` 或 `below` 插槽中，`RevoStepper` 支持指定整数范围和步长，到达边界后禁用对应按钮
- `RevoSettingsLayout` 根据 `twoPane` 和 `showDetail` 排列目录与详情，宿主管理返回操作和滚动状态，详见 [双端设置示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/SettingsGallery.kt)

## 光影与通用组件

![玻璃导航与状态反馈](screenshots/light.png)

| 用途 | 组件和约定 |
|---|---|
| 光照 | `Modifier.revoGlow` 按需绘制柔光，可在「组件 → 动效 → 局部柔光」单独调节，`center` 使用归一化坐标，`intensity` 取 0 到 1 |
| 导航 | `RevoNavigationBar` 支持轻点和横向拖动，胶囊抬起并跟随手指，松开后吸附到目标项，`RevoNavigationBarItem` 由外部提供选中状态、图标与标签 |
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
        modifier = Modifier.revoHover().toggleable(checked, role = Role.Checkbox, onValueChange = change),
        leadingContent = { RevoCheckbox(checked, onCheckedChange = null) },
    )
}
```

`RevoSnackbar` 和 `RevoBanner` 优先将操作按钮放在文字末端。宽度不足且高度允许时，按钮自动移到下一行，按文字方向靠末端对齐

消息条使用 `remember { RevoSnackbarHostState() }` 持有队列，宿主与调用方共用同一个实例
在协程中调用 `state.showSnackbar(message, undoLabel)`，返回 `RevoSnackbarResult.ActionPerformed` 时由业务方执行撤销
详见 [光影页](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/LightGallery.kt) 与 [宿主位置](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/RevoShowcase.kt)

## 独立动画

这些动画可以单独使用，速度读取当前 `RevoTheme`，关闭动效后直接显示目标状态，加载圆点保持静止

| 组件 | 用法 |
|---|---|
| `RevoWaveReveal` | `visible` 控制揭幕或收拢，`origin` 使用相对左上角的归一化坐标，传入 `sourceBounds` 时从指定卡片发出 |
| `RevoEdgeReveal` | 指定 `RevoEdge` 和 `delayMillis`，从边缘滑入并淡显，极速档将延迟减半 |
| `Modifier.revoEdgeEntrance` | 让常驻内容在页面激活或 `replayKey` 改变时重新入场，宿主负责隐藏和隔离输入 |
| `RevoExpand` | 用 `expanded` 控制内容沿纵向展开和收起 |
| `RevoPanelTransition` | 在完整面板和紧凑内容间等比缩放，支持中途反向，关闭动效后直接切换 |
| `RevoAnimatedNumber` | 传入整数，变化的数位按增减方向滚动，读屏时作为一个完整数值 |
| `RevoLoadingDots` | 给加载中的操作显示三点指示，`animate = false` 可暂停循环 |

```kotlin
@Composable
fun Scene(night: Boolean, dayContent: @Composable () -> Unit, nightContent: @Composable () -> Unit) {
    RevoWaveReveal(
        visible = night,
        modifier = Modifier.fillMaxWidth().height(220.dp).clip(RevoTheme.current.smoothCardShape),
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

[动画页源码](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/AnimationGallery.kt) 展示局部昼夜切换，[全屏示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/WavePreview.kt) 用容器内的像素矩形 `sourceBounds` 定位卡片

![动画页实录](screenshots/animations.gif)

## 表单与弹层

- `RevoSearchBar` 与文本输入框使用相同的悬停和聚焦描边，点击清空按钮后可直接继续输入
- `RevoBadge` 支持图标与文字，收藏夹演示了按标题筛选
- 使用 `RevoSettingCard` 单独放置卡片，`RevoRadioRow` 提供整行单选，`RevoExpandableCard` 的标题行控制内容展开
- 通过 `RevoTextInput` 的 `value` 与 `onValueChange` 读写输入内容，键盘选项与尾部图标由宿主提供。点按尾部按钮清空后可以继续输入
- 标签固定在框内，空间不足时移到输入区起始侧。单行文字垂直居中，多行从顶部开始输入，鼠标悬停和聚焦时显示不同强度的主题色描边
- 将 `RevoDropdownMenu` 和触发按钮放在同一个 `Box` 内，菜单自动选择展开方向，使用 `expanded` 控制显隐，设置 `glass = true` 启用磨砂底色和微光边缘
- `RevoDialogSurface` 提供自定义内容插槽，`RevoConfirmDialog` 接收宿主提供的标题、正文及按钮文案
- `RevoPanel` 保持在组合中，通过 `visible` 播放进退场动画
- [单个组件示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ComponentSamples.kt) 与 [明信片组合示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ComponentGallery.kt) 展示不同的接入方式

## 数字输入器

![浅色数字输入器](screenshots/number-input-light.png) ![深色数字输入器](screenshots/number-input-dark.png)

将 `RevoNumberInputPopup` 和数值按钮放在同一个 `Box` 中。输入器不会唤起系统键盘，首个数字替换原值，左右箭头可移动光标，移动后在光标处插入数字，退格删除光标左侧的一位。取消、返回或点按浮窗外部时，宿主只需关闭浮窗。

```kotlin
var opacity by remember { mutableIntStateOf(75) }
var open by remember { mutableStateOf(false) }
Box {
    RevoTextButton({ open = true }) { Text("$opacity%") }
    RevoNumberInputPopup(
        expanded = open,
        onDismissRequest = { open = false },
        initialText = opacity.toString(),
        onConfirm = {
            opacity = it.toInt()
            open = false
        },
        labels = RevoNumberInputLabels("退格", "清空", "取消", "确认", "光标左移", "光标右移"),
        range = 0.0..100.0,
        unit = "%",
    )
}
```

- `initialText` 使用不带单位的十进制文本，小数点用 `.`，最多输入 12 位数字。通过 `decimals` 指定允许的小数位数（默认 0，最多 11），范围下界为负时启用正负切换
- 空值和越界值无法确认，`preview` 仅接收有效草稿值，可在 28 dp 内预览笔刷大小。实际设置只在 `onConfirm` 中更新
- 打开时自动获取实体键盘焦点，支持主键区和数字小键盘。句点和逗号均输入小数点，允许负数时可先按减号
- 左右方向键移动光标，Home 和 End 跳到首尾。Backspace 向前删除，Delete 向后删除，C 清空，Enter 确认，Esc 取消
- 已有面板可直接嵌入 `RevoNumberInput`，使用 `onCancel` 处理取消。与浮窗版共用按键、范围检查和预览

## 快捷滑块与滚动

- `RevoQuickSlider` 接收 0 到 1 的 `fraction`，通过 `orientation` 选择横向或纵向，竖向由下向上递增，横向跟随文字方向
- `style` 可选 `Classic`、`PillKnob`、`PillFill` 和 `Capy`，Capy 模式下设 `tapered = true` 显示楔形轨道
- 传入 `tooltip` 和 `onInteractionEnd` 可在轨道旁显示自定义预览，结束回调提供最后一次输入的归一化值和取消状态，点按打开菜单时不会提交数值
- 默认点按直接设值，传入 `onClick` 后点按交给宿主，可配合 `RevoSliderFineTunePopup` 自定义步长和预设，详见 [日月调节示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/SunControls.kt)
- 键盘方向键每次移动 5%，Home 和 End 跳至端点，Enter 和空格触发自定义点按操作
- `RevoSettingsScrollContainer` 可接收外部 `ScrollState`，也可在自己的垂直列表上单独使用 `Modifier.verticalFeatherEdge`
