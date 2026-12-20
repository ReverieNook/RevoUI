# Reve UI 首版规划

已确定项目名 Reve UI，采用独立仓库和 GPL-3.0-or-later，优先迁移 ReveriePaint 已有实现，首版面向 Android 与 Desktop JVM

当前工程已采用下方四模块结构，首屏先验证主题变化和窗口适配，动效档位控制强调色和分段指示器过渡

下文描述目标体验，真实背景模糊、分段拖拽与完整液态交互待后续迁移，当前接口见 [组件源码](../reve-ui/src/commonMain/kotlin/top/lanrhyme/reve/ui)

## 第一屏 · 外观设置

让使用者打开应用就能试出四件事，颜色怎么变，玻璃怎么透，控件怎么跟手，关掉动效后是否依然清晰

| 操作 | 能直接观察到的效果 |
|---|---|
| 选取强调色与明暗模式 | 按钮、文字、图标和面板一起更新，能并排比较两个独立主题 |
| 在分段栏上按住、跨项拖动再松手 | 滑块随手指或鼠标移动，松手后停在选中项，取消手势恢复原状态 |
| 拖动圆角滑块 | 卡片、按钮和面板按比例变化，胶囊形控件维持全圆角 |
| 滚动玻璃浮条后方的色块 | 可以切换真实模糊与高不透明度底色，两种模式都保留细边和文字层次 |
| 切换标准、极速、关闭 | 回弹与高光响应档位，关闭时立即到位，选中和焦点仍清晰可见 |

手机使用单列和悬浮预览条，桌面宽窗口左侧调参、右侧预览，收窄后回到单列
展示页共用同一组状态与组件，设置变更只作用于展示应用，保留一键复原

## 首批组件

| 对外名称草案 | 首版负责的行为 |
|---|---|
| `ReveTheme` | 提供语义色、圆角、文字样式、动效档位和默认按压反馈 |
| `ReveGlassSurface` | 提供栏、弹层、悬浮底栏三种表面，处理描边与模糊降级 |
| `ReveButton`、`ReveIconButton` | 主次操作、图标插槽、禁用、焦点和按压高光 |
| `ReveChip` | 单项选择与选中反馈 |
| `ReveSwitch`、`ReveSlider` | 可控值、点击、拖动、键盘调整与结束回调 |
| `ReveSegmentedBar` | 液态滑块、跨项预览、键盘选择和内容插槽 |

第二批再评估对话框、下拉菜单、文本输入、滚动指示器和设置分组，按实际接入需要排序

### 当前调用方式

```kotlin
ReveTheme(ReveStyle(dark = dark, accent = accent, motion = motion)) {
    Column {
        ReveSwitch(checked = dark, onCheckedChange = onDarkChange)
        ReveButton(onClick = onReset) {
            Text(resetLabel)
        }
    }
}
```

宿主持有业务状态和文案，组件只维护按压、拖拽等临时状态
颜色、圆角与动效通过 CompositionLocal 按界面提供，允许同一进程同时显示不同主题
绘制节点与手势回调读取当前作用域的值，切换主题时不重建正在进行的手势

## 工程边界

建议只发布一个 `:reve-ui` 库，展示应用独立依赖它

```text
:androidApp ─┐
             ├──> :showcase ──> :reve-ui
:desktopApp ─┘
```

- `:reve-ui` 的 commonMain 存放主题计算、动效、手势逻辑与通用控件，androidMain 和 desktopMain 仅处理平台差异
- `:showcase` 共用展示场景、演示数据和中英文文案，两个入口只负责窗口、系统能力和启动
- 共享接口使用 Compose 类型、内容插槽和回调，隐藏 Android 资源 ID、Context、View 与 Haze 实现类型
- Android 运行入口与共享库分开配置，参考 [Android KMP 插件](https://developer.android.com/kotlin/multiplatform/plugin)
- 多平台文案与通用图标按 [Compose Resources 指南](https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-setup.html) 打包，验收时从安装包实际读取

## 里程碑与验收

1. **打通双端（已验证）**　Android 16 模拟器与 Linux 桌面共用展示页，APK 声明 minSdk 23，桌面缩放时保留状态，构建无需绘画引擎或原仓库
2. **还原风格**　对照 [迁移清单](MIGRATION.md) 验证配色、圆角、动效和玻璃降级，桌面两个窗口的主题互不影响
3. **完成交互**　首批控件能通过触摸、鼠标与键盘操作，禁用时无回调，拖动取消和窗口失焦后没有残留高光，关闭动效后无持续动画
4. **验证独立引用**　按 [Kotlin 多平台发布指南](https://kotlinlang.org/docs/multiplatform/multiplatform-publish-lib-setup.html) 发布到本地测试仓库，用独立 Android 和 JVM 工程验证同一依赖坐标、资源及平台构件
5. **试接入**　双端验证通过后，另行安排 ReveriePaint 外观设置页试点，比较切换前后的截图与操作，保留旧接口作为过渡

先在展示应用里验证公开接口的易用性，再确定 Maven 坐标、发行渠道与首个公开版本
