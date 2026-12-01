智能手表（Wear OS）、平板（Tablet）、折叠屏等设备的模拟与布局设计在 Android Studio 源码中并非由独立的编辑器实现，而是复用了同一个 Layout Editor（designer 模块），并通过设备配置定义（Device Definitions）和专有预览/控件库来适配不同屏幕形态。
以下是控制多设备形态模拟、布局预览及专有控件的核心源码位置（均位于 platform/tools/adt/idea 仓库及关联 SDK 仓库中）：

1. 布局设计器中的“设备形态切换与模拟”（Screen/Device Picker）

你在 Layout Editor 顶部工具栏切换 Phone、Foldable、Tablet、Wear OS（圆形/方形表盘）、TV 或 Desktop 时，背后的设备尺寸、DPI、异形屏（圆角/刘海/圆形裁剪）配置由以下代码控制：
• 设备配置管理器与下拉菜单：designer/src/com/android/tools/idea/uibuilder/actions/（如 SwitchDeviceAction）及 .../surface/ 下的配置模型 Configuration。
• 预置设备硬件参数定义（XML）：
	• 核心配置库（tools/base 仓库）：在 platform/tools/base 仓库的 sdklib/src/main/java/com/android/dvlib/ 目录下，存放着所有内置虚拟设备（AVD）和布局预览设备的原始定义文件，包括 devices.xml（手机、平板、桌面设备）和 wear.xml（智能手表圆形、方形表盘规格）。
	• 动态渲染裁剪（LayoutLib）：当选择 Wear OS 圆形设备时，rendering/ 模块会读取设备定义中的 ScreenRound.ROUND 属性，通知底层的 layoutlib 渲染引擎将画布裁剪为圆形并注入 isScreenRound 环境变量，从而触发对应的 -round / -notround 资源限定符加载。

2. 平板与大屏设备的自适应布局检测（Layout Validation / UI Check）

针对平板、折叠屏等大屏设备的并发多尺寸预览与自适应问题检查（如组件拉伸、遮挡检测）：
• 多尺寸同步预览（Layout Validation）：designer/src/com/android/tools/idea/uibuilder/visual/（负责同时渲染手机、平板、折叠屏展开/折叠态的对比视图）。
• 大屏与无障碍视觉检查（Visual Lint）：designer/src/com/android/tools/idea/uibuilder/visual/visuallint/（内置针对平板大屏的规则分析器，例如检测文本框在平板宽屏下是否过长、按钮是否超出可视边界等）。

3. 智能手表（Wear OS）专属控件与预览源码

Wear OS 除了使用常规 Android View，还拥有一套专有控件（如 BoxInsetLayout、WearableRecyclerView、表盘并发症 ComplicationDrawable）和独立的模拟器支持：
• Wear 专属面板与扩展：在 designer/src/com/android/tools/idea/uibuilder/palette/layout_palette.xml 的 Wear 分类下，定义了拖拽导入 androidx.wear.widget 依赖的规则；对应的交互逻辑在 .../uibuilder/handlers/wear/（部分版本合并在 androidx 通用处理器中）。
• Compose for Wear OS 实时预览：现代 Wear OS 开发主要使用 Jetpack Compose，其在 AS 中的圆形表盘预览框与交互模拟位于 compose-designer/src/com/android/tools/idea/compose/preview/（同属 platform/tools/adt/idea 仓库）。
• 完整系统级模拟器（AVD Emulator）：如果你指的是运行完整 Wear OS 或平板系统镜像的独立模拟器窗口（而非静态布局预览），其源码位于另一个独立的 C++ 仓库 platform/external/qemu（Android Emulator 引擎）以及 platform/tools/adt/idea/emulator/（负责将模拟器画面嵌入 AS 的 Running Devices 面板，并模拟手表旋转表冠 Rotary Input、心率传感器、折叠屏铰链角度等硬件事件）。
