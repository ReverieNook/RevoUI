# 从 ReveriePaint 迁移设计与交互

参考 [ReveriePaint](https://github.com/LanRhyme/ReveriePaint) 本地版本 `37d26020c0d3`，下文路径相对 `app/src/main/java/com/reverie/paint/`

当前只记录设计来源，尚未迁入实现
后续迁移时按文件保留原有版权与 SPDX 声明，记录来源版本、原路径及适配内容，单独核对图标和第三方素材

## 优先级

按参考版本主源码中共享组件和主题目录以外的调用文件数估算，按钮、开关和滑块覆盖面广，液态分段栏最能检验交互风格

| 来源 | 覆盖文件数 | 迁移方式 |
|---|---:|---|
| ReTextButton | 79 | 保留胶囊外形、文字层次和按压反馈，图标改用内容插槽 |
| ReIconButton | 32 | 共用已有内容插槽，外层提供无障碍名称，资源 ID 重载留给 Android 宿主 |
| ReSlider | 31 | 先迁移普通滑块，覆盖最小值、最大值、零区间和释放事件 |
| ReSwitch | 28 | 保留轻点与拖动，分离触觉反馈，整行点击和开关点击只触发一次 |
| LiquidSegmentedBar | 22 | 保留原有弹性、阻尼和休眠逻辑，补单项、空列表与动态删项测试 |
| ReChip | 14 | 作为强调色和风格选择器，检查选中态与文字对比度 |

## 视觉与手感基线

| 来源 | 保留内容 | 需要拆开的部分 |
|---|---|---|
| `ui/theme/Theme.kt` | 明暗色板、四种风格、三档对比度、强调色计算 | 主题值按作用域提供，壁纸取色归 Android，画布底色与网格线归绘画应用 |
| `ui/theme/Motion.kt` | 标准、极速、关闭三档及弹簧曲线 | 将全局速度改为主题参数，动画关闭时直接设置终值 |
| `ui/theme/Glass.kt` | 栏与弹层 24 dp 模糊、悬浮底栏 26 dp 模糊、0.75 dp 渐变细边 | 将背景采样与表面分开，无来源、关闭模糊或能力不足时直接使用可读底色 |
| `ui/components/Liquid.kt` | 按压缩放、跟随偏移、触点高光与画刷缓存 | 让绘制节点读取当前主题，复用交互源，避免重复高光 |
| `ui/components/LiquidSegmentedBar.kt` | 跨项拖动、松手吸附、静止后停止逐帧更新 | Android 执行触觉反馈，桌面补齐悬停、键盘焦点和窗口失焦取消 |
| `ui/components/ReComponents.kt` | 按控件提取通用部分，沿用现有尺寸和字号 | 排除画笔预设、精调弹窗、面板避让和 PaintViewModel |
| `ui/home/HomeBottomBar.kt` | 磨砂底、外投影和细边作为视觉参考 | 不引入主页路由，另行验证 Android 原生阴影绘制在桌面的替代效果 |

### 配色与圆角

- 以现有预设色 `#879ED1` 作为首个演示种子，保留莫兰迪染色、中性、暖土色和鲜明四种风格对应的原始配色计算
- 区分手动种子与已解析主色，Android 壁纸主色直接使用，桌面和手动输入走相同的种子计算，避免重复调整色调
- 迁移 `MonetThemeTest` 的纯逻辑用例，覆盖灰色种子、明暗模式及四种风格与三档对比度的组合，检查测试色的强调色前景对比度至少为 4.5∶1
- 圆角按 4、8、12、16、18、20、24 dp 分级，缩放范围 0–1.6，缩放只计算一次，胶囊类单独处理

### 首轮技术验证

- 先验证原版本 [Haze 1.7.2 的平台构件](https://repo.maven.apache.org/maven2/dev/chrisbanes/haze/haze/1.7.2/haze-1.7.2.module)，本地 Android 构件声明 minSdk 23，[新版文档](https://chrisbanes.github.io/haze/latest/) 标注 Android 24+，升级前重新核对最低版本
- Android 23–30 沿用应用的无模糊路径，31 以上和桌面分别验证真实模糊与手动关闭，检查滚动中的边缘、文字清晰度与帧耗时
- 以现有 [MaterialKolor](https://github.com/jordond/MaterialKolor) 的 material-color-utilities 4.1.1 为起点，对照原始测试验证两端色值
- 用同一组内容分别记录 Android 与桌面截图，各端独立维护基线，触点高光与弹性用按下、拖动、释放、取消四个状态比较

## 应用侧接入边界

未来由 ReveriePaint 的 UI 适配层把外观偏好映射到 ReveTheme，保留原有偏好键、系统栏与画布背景处理
先让单个设置分组调用新组件，再逐步迁移其余调用方，旧接口只做参数转换，避免同时维护两套行为

库内不引入应用的 R、偏好存储、项目模型、遥测、绘画手势、JNI、Qt 或 Krita
