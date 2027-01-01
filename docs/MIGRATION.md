# 从 ReveriePaint 迁移设计与交互

主题与液态交互以 [ReveriePaint 888328dd1eaf](https://github.com/LanRhyme/ReveriePaint/tree/888328dd1eaf) 为基准，原文件路径相对 `app/src/main/java/com/reverie/paint/`

[共享源码](../revo-ui/src/commonMain/kotlin/top/reverienook/revo/ui) 沿用 GPL-3.0-or-later，移植文件保留 SPDX 标记和来源路径，应用专有的插件例外未引入

## 已迁移的实现

| ReveriePaint 来源 | Revo UI 实现 | 适配内容 |
|---|---|---|
| `ui/theme/Theme.kt` | `RevoTheme.kt`、`RevoColors.kt` | 保留 14 个通用语义色与 7 档圆角，改用 CompositionLocal 隔离不同界面的主题 |
| `ui/theme/Motion.kt` | `RevoMotion.kt` | 标准、极速、关闭三档控制按压、回弹、控件过渡与弹层进退场 |
| `ui/theme/Glass.kt` | `RevoGlass.kt` | 分开背景采样与前景绘制，玻璃底板共用 `Modifier.glassBorder`，保留模糊、染色与噪点 |
| `ui/components/Liquid.kt` | `Liquid.kt` | 缩放、倾斜、触点高光、容器形变与扫光，默认点击反馈读取局部主题 |
| `ui/components/LiquidSegmentedBar.kt` | `RevoSegmentedBar.kt`、`SegmentedLensPhysics.kt` | 保留拖拽阻尼、速度形变与回弹，一条圆角路径裁切两层文字，补充键盘选择与失焦归位 |
| `ui/painting/brush/BrushDynamicCurveEditor.kt`、`ui/painting/layers/LayerCurvesGraph.kt` | `RevoCurveEditor`、`RevoCurveStyle`、`RevoCurveReference` | 复用控制点手势和曲线绘制，笔刷样条、通道、滤镜预览与撤销由应用管理 |
| `ui/painting/panels/ColorWheelPage.kt`、`ColorComponents.kt` | `RevoHsvPicker`、`RevoHsv`、`RevoHsvShape` | 独立的 HSV 色轮，支持三种内区、双击吸附和新旧颜色对比，绘画应用保留原取色器 |
| `ui/painting/FloatingPanelTransition.kt`、`ui/painting/quickcolor/QuickColorWindow.kt` | `RevoPanelTransition` | 浮动面板和独立的缩放过渡共用尺寸弹簧，内容等比缩放，支持中途反向 |
| `ui/painting/panels/ColorPanel.kt`、`quickcolor/QuickColorWindow.kt` | `RevoIconSegmentedBar` | 复用分段栏的拖动与回弹，保留半透明选中底色，展示应用沿用快捷颜色面板的四枚图标 |
| `ui/components/ReComponents.kt` | `RevoControls.kt`、`RevoSlider.kt` | 提取文字按钮、开关与普通滑块，按压时滑钮放大，拖动时轨道轻微增厚，取消圆形光晕 |

## 第二批通用组件

以 [ReveriePaint d2156d5fb859](https://github.com/LanRhyme/ReveriePaint/tree/d2156d5fb859) 为基准，展示应用的 [明信片示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ComponentGallery.kt) 使用以下接口

| 原实现 | Revo UI 接口 | 迁移要点 |
|---|---|---|
| `ReComponents.kt` | `RevoIconButton`、`RevoFab`、`RevoMenuItem` | 图标使用内容插槽，保留按压缩放、触点偏移与高光 |
| `ReComponents.kt` | `RevoChip`、`RevoColorDot` | 选中标签用主题色浅底和文字高亮，状态变化时扫光，色点保留选中缩放和高亮 |
| `ReComponents.kt` | `RevoSectionTitle`、`RevoSettingRow`、`RevoTextInput` | 语义文字色、键盘选项、尾部插槽与外部受控输入 |
| `ReComponents.kt` | `RevoHoldToConfirmButton` | 按住 600 毫秒确认，松手或失焦取消，支持空格与回车，填充前后分别绘制文字 |
| `ReDialogs.kt`、`ReComponents.kt` | `RevoDialogSurface`、`RevoConfirmDialog`、`RevoPanel` | 柔和阴影、缩放淡入、危险操作色和底部滑入，文案与关闭行为由调用方提供 |
| `ReDropdown.kt` | `RevoDropdownMenu`、`RevoDropdownMenuItem`、`RevoChevronIcon` | 保留锚点弹簧、圆角变化、边缘羽化与选中对勾，按窗口空间及文字方向定位 |
| `ReScrollIndicator.kt`、`model/ScrollIndicatorMath.kt` | `RevoScrollIndicator`、`RevoTopRightScrollIndicator` | 普通、列表、网格共享进度映射，Android 沿用原版阴影，桌面端通过 Skia 模糊胶囊 |

原有 `RevoButton` 增加自定义背景与内容色，供确认对话框复用
展示图标从原应用的 `res/drawable` 移入 Compose Resources，库内不引用 Android 资源 ID
主页路由、画笔预设、画布手势与浮窗避让仍归应用侧

## 第三批快捷滑块与滚动容器

对照 [ReveriePaint 8f0ceb7d7bf5](https://github.com/LanRhyme/ReveriePaint/tree/8f0ceb7d7bf5) 的 `ui/components/ReComponents.kt`，双端共用 [日月调节示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/SunControls.kt)

| 原实现 | Revo UI 接口 | 迁移要点 |
|---|---|---|
| `ReHorizontalSlider`、`ReVerticalSlider` | `RevoQuickSlider` | 用同一套归一化数值、速度拉伸和阻尼处理两条轴，拖动命中按静止滑钮尺寸计算 |
| `QuickSliderStyleSelector` | `RevoQuickSliderStyle`、`RevoSegmentedBar` | 保留经典线条、胶囊圆钮、填充胶囊和 Capy，后者可选渐变或楔形轨道 |
| `SliderDragTooltipPopup` | `RevoQuickSlider` 内置气泡 | 用宿主的 `valueText` 显示数值，跟随水平或垂直滑钮，靠近窗口边缘时换侧，不接管输入焦点，绘画应用通过 `tooltip` 插槽保留左右手布局和笔刷半径预览 |
| `SliderFineTunePopup` | `RevoSliderFineTunePopup` | 复用锚点菜单定位、玻璃背景和普通滑块，宿主通过回调控制步长和预设插槽 |
| `verticalFeatherEdge`、`ReSettingsScrollContainer` | `Modifier.verticalFeatherEdge`、`RevoSettingsScrollContainer` | 渐隐只作用于可滚动内容，背景和指示器独立绘制，支持外部滚动状态 |

展示应用保存日月大小与高度，轨道样式属于界面偏好，切换页面和调整窗口宽度时保留
画笔半径预览、笔刷预设读写与画布浮窗避让继续由应用处理

## 第四批独立动画与设置控件

参考 [ReveriePaint 701ee18e7209](https://github.com/LanRhyme/ReveriePaint/tree/701ee18e7209)，通过 [动画页](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/AnimationGallery.kt) 和收藏夹验证

| 来源 | Revo UI 接口 | 迁移要点 |
|---|---|---|
| `model/DistortionWaveMath.kt`、`ui/components/transition/DistortionWaveHost.kt`、`DistortionWaveShaders.kt` | `RevoWaveReveal` | 共用原作的波前运动、圆角矩形距离场、透镜折射、五点色散、OKLab 流光与微粒 |
| `ui/components/transition/PaintingChromeMotion.kt` | `RevoEdgeReveal` | 保留 26 dp 位移和 0.94 初始缩放，按逻辑方向滑入，反向切换时取消待执行的入场 |
| `ui/theme/Motion.kt` | `RevoExpand` | 提供可复用的展开和收起容器，周围内容随高度移动 |
| `ui/home/GalleryHeader.kt` | `RevoBadge`、`RevoLoadingDots` | 提取可带图标的角标，用文件夹提示的呼吸节奏制作三点动画，失焦或关闭动效时停止循环 |
| `ui/home/SettingsWidgets.kt` | `RevoSettingCard`、`RevoRadioRow`、`RevoExpandableCard` | 提取分组圆角、单选圆环和说明文字，使用折叠箭头和展开容器组合可交互卡片 |
| `ui/home/SettingsSearch.kt` | `RevoSearchBar` | 仅聚焦时显示轮廓并改变底色，提供清空操作、搜索回调和 Escape 快捷键 |

新增的 `RevoAnimatedNumber` 从个位向左标识数位，通过动画方向区分增加和减少，支持负数与跨位变化

### 光波揭幕

- `background` 和 `content` 分别提供两幅画面，支持局部切换和从卡片进入全屏，原应用的工程加载与画布就绪信号留在业务侧
- 普通档蓄力 220 毫秒，释放后 1260 毫秒内余光消退，回收 500 毫秒，极速档依次为 100、610、260 毫秒
- 只在切换时截取组件图层，两级模糊在后台计算，分别采样清晰、近模糊、远模糊三张图，切换结束释放图层与着色器引用
- Android 13 及以上的硬件画布使用 RuntimeShader，桌面端通过 Skia RuntimeEffect 运行相同的着色器，低版本、软件画布或编译失败时使用原有 Canvas 降级绘制
- 关闭动效时直接切换内容，未得到旧画面时也直接切换，避免遮挡新画面

## 第五批光影与通用组件

[光影页](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/LightGallery.kt) 在双端使用同一套场景与交互，除单选圆环外，本批为基于现有主题的新组件

- 复用 `RevoGlassHost` 的背景采样与降级逻辑，展示应用默认使用主题底色和山景，`Modifier.revoGlow` 用于局部柔光和光影示例
- 从 `RevoRadioRow` 抽出 `RevoRadioButton`，保留原环宽、颜色与弹簧参数，复选框和三态复选框采用圆角实底与圆头笔画，半选显示短横线，支持整行接管点击
- 列表项与分隔线沿用设置分组间距和语义色，进度指示器、骨架屏在关闭动效或窗口失焦时停用循环动画
- 消息队列支持超时、取消、手动关闭与操作结果，过期操作只作用于原来的消息
- [状态测试](../revo-ui/src/commonTest/kotlin/top/reverienook/revo/ui/RevoLightTest.kt) 覆盖归一化数值和坐标，[队列测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/SnackbarQueueTest.kt) 覆盖排队、重复操作与取消

## 第六批分段设置列表

[设置页示例](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/SettingsGallery.kt) 复用外观页和明信片的状态，图标、文案、选择与返回行为留给宿主

| ReveriePaint | Revo UI | 保留与调整 |
|---|---|---|
| `SettingGroup`、`settingGroupShape` | `RevoSettingGroup`、`RevoSettingCategoryTitle` | 按实际声明的行自动计算首尾，间隙 3 dp，内外圆角跟随主题缩放 |
| `SettingNavGroupItem`、`SettingValueGroupItem` | `RevoSettingNavigation`、`RevoSettingValue` | 保留选中色、图标、摘要和尾部角标，方向箭头跟随布局方向 |
| `SettingSwitchGroupItem`、`SettingRadioGroupItem` | `RevoSettingSwitch`、`RevoRadioRow` | 整行可操作，开关保留拖动，单选组使用 `Modifier.selectableGroup()` |
| `ThemeSettingsSubPage.kt` 的调色板 | `RevoSettingColorSwatch` | 38 dp 圆形色块，选中时显示 2.5 dp 主色描边和对勾，自定义入口显示加号，宿主负责取色弹窗 |
| 下拉、分段和滑块设置项 | `RevoSettingDropdown`、`RevoSettingSegment`、`RevoSettingSlider` | 复用原有弹层、液态分段栏和滑块，下拉按索引区分重名选项 |
| `SettingInfoCard`、`SettingSubPageHeader` | `RevoSettingInfoCard`、`RevoSettingHeader` | 保留强调色短线与分级标题，导航按钮由宿主提供 |
| 设置目录和子页面 | `RevoSettingsLayout` | 支持双栏与单栏，目录和各详情独立记录滚动位置 |

新增 `RevoSettingCheckbox` 和独立的 `RevoStepper`，通过 `RevoSettingItem` 可继续组合自定义控件
原有 `RevoSettingCard(first, last)` 仍可独立使用，在 `RevoSettingGroup` 中只需声明 `item { ... }`

## 第七批玻璃卡片、按钮与轮播

按 [ReveriePaint 701ee18e7209](https://github.com/LanRhyme/ReveriePaint/tree/701ee18e7209) 的 `ReComponents.kt` 区分主次操作，默认底色的次按钮、可用的次级文字按钮和长按确认按钮带微光，主按钮保持实色

| 原实现或用途 | Revo UI 接口 | 交互 |
|---|---|---|
| `ReButton` | `RevoButton` | 主按钮按压至 1.03 倍，次按钮至 0.97 倍，按压高光半径 40 dp |
| `ReTextButton` | `RevoTextButton` | 文字按钮按压至 0.94 倍，高光半径 30 dp，可传入图标或自定义前景色 |
| `liquidHighlight` | `Modifier.liquidHighlight` | 标准档亮起 110 ms、淡出 220 ms，快速点击依然完成亮起过程，取消手势时直接淡出 |
| 主题预览卡片 | `RevoGlassCard` | 以 `liquidJelly(6.dp)` 跟踪触点，中央按压也有缩放，松手后低阻尼回正，子控件仍可操作 |
| `HomeBottomBar.kt` | `RevoNavigationBar` | 48 dp 玻璃栏，按压时胶囊抬升至 1.24 倍，横拖时随速度形变，文字高亮按胶囊边界连续裁切，支持键盘切换 |
| 状态变化 | `Modifier.revoBounce` | 用于开关滑钮、单选、勾选、步进器、角标与标签，首帧和关闭动效时不弹动 |
| 标签栏 | `RevoTabRow` | 指示线两端用不同速度的弹簧追随选中项，切换距离越长，拉伸越明显，连续切换沿用当前速度 |
| 轮播 | `RevoCarousel`、`RevoPageIndicator` | 切页和分页指示器共用 `PagerState`，支持鼠标拖动和键盘切页。从 `0.1.3` 起可用 [`RevoTabRow(labels, pager)`、`page(index, pager)` 和 `revoPageWeight`](COMPONENTS.md#轮播与区间选择) 同步标签栏、设置分组与缩略图 |
| 媒体与筛选 | `RevoMediaCard`、`RevoIconToggleButton`、`RevoRangeSlider`、`RevoEmptyState` | 磨砂说明栏支持星标，亮度区间与收藏可组合筛选 |

[组件目录](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ComponentCatalog.kt) 把单控件预览与业务场景分开，演示用画面、收藏状态与 [Kotlin 片段](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ComponentCode.kt) 都留在展示模块

## 第八批通用控件

这些组件沿用现有主题与触点反馈，在 Revo UI 中独立实现，详见 [组件指南](COMPONENTS.md#操作筛选与分页)

- 操作与选择增加 `RevoSplitButton`、`RevoFilterChip` 和 `RevoRatingBar`
- 导航增加 `RevoBreadcrumbs` 与 `RevoPagination`，收窄窗口时保留上级目录入口与当前页
- 布局与反馈增加 `RevoAvatar`、`RevoAvatarGroup` 与 `RevoBanner`

## 浮动面板

对照 [ReveriePaint 94a98d1ec607](https://github.com/LanRhyme/ReveriePaint/tree/94a98d1ec607) 的 `ui/painting/` 和 `model/FloatingWindowClamp.kt`

| 原实现 | Revo UI 实现 | 适配内容 |
|---|---|---|
| `FloatingPillHandle.kt`、`FloatingResizeHandle.kt` | `FloatingPanelHandles.kt` | 外置把手宽度为面板的 26%，按下缩放至 92%，右下角双斜线扩大命中范围 |
| `FloatingPanelTransition.kt`、`MixingPaletteWindow.kt` | `RevoFloatingPanel` | 以顶部中心为缩放原点，收起为可拖动的 46 dp 色球或自定义内容，支持关闭动效 |
| `FloatingWindowClamp.kt` | `RevoFloatingPanelState` | 保留最近边距，按宿主可用范围约束整个面板，位置与尺寸通过 `rememberSaveable` 保存 |

[展示应用](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/FloatingPanelSample.kt) 在面板内组合色块与滑块，显隐、操作按钮、画布避让和绘画工具状态由宿主处理

`0.1.3` 为浮窗与独立过渡增加可选的 [`revoPanelElement`](COMPONENTS.md#面板缩放过渡)。原来的内容插槽继续工作。迁移时把拖动偏移留在过渡容器外，给两个插槽中的色块设置同一个键。需要从输入区发送至列表时使用独立的 [`RevoFlightHost`](COMPONENTS.md#跨容器发送)，业务层继续持有条目和标识

已有元素在容器之间交换时，在同一宿主中使用 [`Modifier.flightItem(key, slot)`](COMPONENTS.md#跨容器交换)，保留元素键并更新位置标识。已有发送逻辑继续使用 `flightSource` 和 `flightTarget`

## 配色与圆角

- 以现有预设色 `#879ED1` 作为首个演示种子，保留莫兰迪染色、中性、暖土色和鲜明四种风格对应的原始配色计算
- 浅色模式沿用紧凑下拉按钮的混色比例，主题将原始控件色以 55% 不透明度叠加到面板色，结果直接用作 `panelHi`，深色模式保留原值
- 区分手动种子与已解析主色，Android 壁纸主色直接使用，桌面和手动输入走相同的种子计算，避免重复调整色调
- 复用 `MonetThemeTest` 的测试思路，覆盖灰色种子、明暗模式及四种风格与三档对比度的组合，检查测试色的强调色前景对比度至少为 4.5∶1
- 圆角按 4、8、12、16、18、20、24 dp 分级，缩放范围 0–1.6，缩放只计算一次，胶囊类单独处理
- 自定义 `primary` 若与原始前景色对比度不足，前景改用黑色或白色，避免中间亮度的颜色导致文字难辨

## 玻璃与平台能力

| 样式 | 模糊半径 | 噪点 | 面板染色不透明度 |
|---|---|---|---|
| `Bar` 工具栏 | 24 dp | 0.02 | 90% |
| `Popup` 弹层 | 24 dp | 0.02 | 88% |
| `Dock` 悬浮栏 | 26 dp | 0.03 | 浅色 68%，深色 60% |

- 保留 Haze 1.7.2 和 MaterialKolor 的 material-color-utilities 4.1.1，依赖版本见 [版本目录](../gradle/libs.versions.toml)
- Android API 31 及以上和桌面端由 `RevoGlassHost` 采样背景，关闭模糊、缺少宿主或 API 23–30 时使用 94% 不透明度底色
- 微光沿裁剪后的轮廓绘制，线宽 0.75 dp，最少 1 px，深色面板从 20% 白渐变到 5% 白，浅色从 72% 白渐变到 8% 黑
- 导航栏只给玻璃底板添加微光，分段栏在选中胶囊内绘制 0.6 dp 白色细边，深浅色峰值不透明度分别为 20% 和 32%，静止时降至峰值的 40%
- 浮动按钮、玻璃菜单、对话框和滑块提示使用渐变微光边缘，设置列表和页面背景保持原样
- 仅 Android 提供触觉反馈，API 31 及以上还可读取系统主色，桌面端沿用种子色

## 触点反馈与滚动条

- [触点弹簧](../revo-ui/src/commonMain/kotlin/top/reverienook/revo/ui/TouchSpring.kt) 使用预览卡片的触点距离曲线和主题弹簧，移动时只更新目标，绘制层读取偏移和形变，静止后停止逐帧更新
- 按钮保留原来的按压比例和高光半径，导航栏、分段栏、开关和滑块从现有手势读取触点，选中和数值计算使用未偏移的坐标
- [滚动条](../revo-ui/src/commonMain/kotlin/top/reverienook/revo/ui/RevoScrollIndicator.kt) 保留 7 dp 轨道、32 dp 滑块、24 dp 触控区和一秒延时淡出，操作时轨道放大至 1.2 倍
- 拖动保留手指在滑块上的抓取点，每帧只处理最新位置，抬手前的最后一段位移也会生效
- 列表和网格通常按像素滚动，跨视口或触及两端时直接定位，不等高条目按可见行高估算进度并逐帧校正
- Android 复用原版 `setShadowLayer`，桌面使用 Skia `MaskFilter`，常态和拖动的阴影半径分别为 8 dp 和 14 dp
- 目录中的独立演示默认常显，可切回自动隐藏，库中 `alwaysVisible` 默认为 `false`

## 展示应用切页

[展示页容器](../showcase/src/commonMain/kotlin/top/lanrhyme/revo/showcase/ShowcasePages.kt) 在首屏绘制后分帧准备其余三个主页，切换时保留四个页面的布局和绘制层，以额外常驻内存换取切换响应速度

- 隐藏页保留坐标，裁掉画面和触控区域，阻止焦点进入，同时暂停加载动画并停用该页的返回处理
- 只有四个顶层页面保留布局，示例内部的列表、明信片、光影和场景按需显示
- [展示页回归测试](../showcase/src/desktopTest/kotlin/top/lanrhyme/revo/showcase/ShowcasePagesTest.kt) 覆盖预加载前选页、反复切换、空白处点击、页面测量次数及入场动画重播

## 迁移核对

在本地桌面 JVM 测试中临时编译上述版本的原始配色函数、分段栏与导航栏物理模型、滑块计算函数，逐项比较移植前后的输出，常规构建和测试无需原仓库

- 配色使用六个展示种子色和黑、灰、白，遍历明暗、四种风格、三档对比度，216 组的 14 个语义色全部一致
- 分段栏在 30、60、90、120、144 Hz 下分别运行三档动效，每组模拟 180 帧的切换、按住、跨项拖动和释放，位置、视觉速度、横纵缩放、抬升幅度与停止标志逐帧一致
- 导航栏以相同的五种帧率和三档动效模拟切换、按压、跨项拖动和释放，共 3,600 帧，位置、速度、拖动偏移、横纵缩放、抬升与停止标志逐帧一致
- 快捷滑块覆盖 4 种样式、4 档密度、3 种轨道粗细、3 种长度与正反向，共 34,848 组拖动输入，每组再比较 4 种滑钮宽度，拖动与填充比例的绝对误差均不超过 0.000001
- [常规测试](../revo-ui/src/commonTest/kotlin/top/reverienook/revo/ui) 覆盖颜色对比度、灰阶、圆角边界、玻璃参数、拖动取消、吸附与停止更新
- [桌面渲染测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/WaveRenderingTest.kt) 使用 Skia 离屏绘制，检查两级模糊宽度、画面切换和余光清除
- [波前测试](../revo-ui/src/commonTest/kotlin/top/reverienook/revo/ui/DistortionWaveMathTest.kt) 复用原作的蓄力连续性、波前覆盖、回收贴合、调色与退化尺寸检查
- [液态反馈测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/LiquidFeedbackTest.kt) 检查按钮尺寸与短按亮度、滚动网格中快速轻点的回弹、玻璃底色、跟手和子元素点击
- [跟手测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/TouchSpringTest.kt) 检查按住横移、越过原点回弹、单次点击、禁用与关闭动效
- [滚动条测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/ScrollIndicatorTest.kt) 检查滑块外的模糊、轨道点按与中断、偏心抓取、连续拖动、抬手位置、常显和短内容隐藏
- [目录测试](../showcase/src/desktopTest/kotlin/top/lanrhyme/revo/showcase/ComponentCatalogTest.kt) 逐个渲染窄屏预览，检查示例名称和代码片段
- [微光渲染测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/GlassBorderTest.kt) 检查深浅色边缘、按钮例外、关闭模糊时的玻璃底板、对话框开关与分段栏按压亮度
- [横拖测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/LiquidBarDragTest.kt) 覆盖横拖后上下越界、抬手坐标更新、纵向滚动及拖过槽位时的图标重组和测量次数
- [渐隐测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/FeatherEdgeTest.kt) 对比纯色背景的边缘渐变与离屏遮罩的渲染结果
- [浮动面板测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/RevoFloatingPanelTest.kt) 覆盖鼠标与触摸拖动、缩放、收起、贴边展开和父列表滚动冲突
- [面板过渡测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/RevoPanelTransitionTest.kt) 逐帧核对过渡反向和拖动时的共享元素位置
- [跨容器发送测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/RevoFlightTest.kt) 覆盖列表裁剪、连续发送、目标移动与移除以及中途关闭动效
- [跨容器交换](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/FlightItemTest.kt) 覆盖大小变化、不同内边距、反向接管和目标移除
- [轮播联动](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/PagerMotionTest.kt) 和 [设置高亮](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/SettingHighlightTest.kt) 覆盖双向拖动、分段权重和不同行高
- [动效曲线测试](../revo-ui/src/commonTest/kotlin/top/reverienook/revo/ui/RevoMotionTest.kt) 检查响应时间、回弹、光色边界与关闭动效
- [导航栏测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/NavigationBarTest.kt) 逐帧检查轻点当前项时胶囊的抬升与复位，覆盖双向布局的点击、拖动、禁用项和纵向滚动取消
- [状态回弹测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/RevoBounceTest.kt) 覆盖压缩、越过原尺寸、归位与关闭动效
- [标签栏测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/TabRowTest.kt) 对比相邻和跨项切换的拉伸幅度，检查中途反向、左右布局、关闭动效与标签数量变化
- [场景控件测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/SceneControlsTest.kt) 覆盖双滑钮、左右布局方向、鼠标翻页与过滤后页码
- [控件渲染测试](../revo-ui/src/desktopTest/kotlin/top/reverienook/revo/ui/ControlRenderingTest.kt) 覆盖复选框状态、禁用点击与普通滑块拖动时的绘制范围
- [动画测试](../revo-ui/src/commonTest/kotlin/top/reverienook/revo/ui/RevoAnimationsTest.kt) 覆盖波前边界、动效档位、错峰延迟、整数进位与圆点循环
- 设置布局见 [窄屏](screenshots/settings-compact.png) 和 [双栏](screenshots/settings.png)，已在一加平板 2 Pro 验证列表切换、条件行、步进器、全屏光波与返回，低版本 Android 降级路径仍需实机补测

## 应用侧接入边界

未来由 ReveriePaint 的 UI 适配层把外观偏好映射到 RevoTheme，保留原有偏好键、系统栏与画布背景处理
先让单个设置分组调用新组件，再逐步迁移其余调用方，旧接口只做参数转换，避免同时维护两套行为

库内不引入应用的 R、偏好存储、项目模型、遥测、绘画手势、JNI、Qt 或 Krita
