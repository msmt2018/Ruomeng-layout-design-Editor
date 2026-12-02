# designer-ui

独立的 Android Library Kotlin Gradle 模块，承载 Ruomeng Layout Designer 的 Android UI 核心。

## 边界

- UI、窗口、页面、面板、交互控件和自适应工作台全部放在本模块。
- 统一使用 Jetpack Compose 与 Material 3，不在 UI 层引入 XML View、Fragment 或传统自定义 View。
- `app` 仅负责 Activity、系统生命周期、权限与应用级入口，通过依赖本模块装配界面。
- 设计稿以 `docs/UI-pages` 为视觉基准，`docs/UI-pages/ui.md` 为功能与交互基准；不得以通用移动端设计替代设计稿。
- 图标从 `designer/artwork/resources` 选取，转换为 Android Vector Drawable 后存放于本模块的 `src/main/res/drawable`。

## 目标包结构

```
com.zerostudio.designer.ui
├── design          # Material 3 色彩、排版、形状与尺寸 tokens
├── adaptive        # Compact / Medium / Expanded 工作台骨架与折叠屏避让
├── editor          # 编辑器状态、命令、选择与撤销/重做 UI 契约
├── canvas          # Design / Blueprint / Split / 3D 画布与覆盖层
├── panels          # Palette、Component Tree、Attributes、Validation
├── windows         # 菜单、上下文菜单、弹窗、工具窗口
├── pages           # Motion、Navigation、9-Patch、Translations、Assets、Inspector
├── resources       # 图标、设备外壳、资源选择器
└── components      # 可复用的高密度 Compose Material 3 控件
```

## 视觉约束

- Dark IDE 基础色：`#181A1F`、`#1E2025`、`#282B33`。
- 分割线：`#343842`；主强调色：`#4C8DF6`。
- Blueprint 背景：`#122338`；Blueprint 线条：`#5BB2FF` / `#8CE0FF`。
- Warning / Error：`#F2B84B` / `#F25C54`。
- 面板标题 12sp、属性与树节点 11sp、辅助标注 10sp；代码与数值使用等宽字体。
- 紧凑视觉尺寸不得缩小实际触控热区；触控目标需扩展到 36–40dp，并兼容键鼠与 Stylus。

## 实施规则

页面按设计图逐页落地，保持控件层级、工具栏顺序、窗口尺寸关系、菜单项目和交互路径。设计图没有覆盖的 Android Studio Layout Editor 功能，按桌面版对应功能补齐，不擅自删减或合并。
