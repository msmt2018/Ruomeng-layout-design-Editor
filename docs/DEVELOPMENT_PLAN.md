# Ruomeng Layout Design Editor — 完整开发计划

> 文档状态：项目基线计划（2026-12-01）  
> 项目仓库：https://github.com/msmt2018/Ruomeng-layout-design-Editor  
> Android Studio 上游参考：https://android.googlesource.com/platform/tools/adt/idea/+/refs/heads/mirror-goog-studio-main  
> 核心源码镜像：本仓库 `source/`  
> 目标包名：`com.zerostudio.idea.designer.*`

---

## 1. 项目目标与验收原则

本项目的目标是在 Android 手机、平板和折叠屏设备上实现 Android Studio Layout Editor 的移动端版本。目标不是制作一个仅能展示 XML 截图的简化预览器，而是尽可能复刻 Android Studio Designer 的核心渲染、XML 编辑模型、Scene、交互、组件处理器、属性检查器、资源解析、多设备预览和编辑工作流。

### 1.1 必须达到的能力

1. **Layoutlib 渲染能力**：加载 Android Framework、AndroidX、Material、ConstraintLayout、自定义 View 等目标依赖，执行布局 inflation、measure/layout/draw，并取得可供编辑器使用的渲染图像和 ViewInfo/几何信息。
2. **XML 源码能力**：具备完整的 XML 语言编辑与结构处理能力，不能只使用简单 DOM 或 Android XmlPullParser 作为最终实现。需要达到 Android Studio XML 编辑器与 Designer 所依赖的语法、结构、语义、增量更新、格式化、补全、导航、诊断、重构和事务能力。
3. **Designer Model 能力**：XML 源码与 NlModel/NlComponent 等设计模型双向同步，外部源码修改后能够 reconciliation，画布操作也能可靠写回 XML。
4. **Scene 与几何能力**：把 Layoutlib 渲染结果中的 ViewInfo 层级映射到 SceneComponent 几何边界，提供选中、悬停、辅助线、锚点、尺寸标记和操作手柄。
5. **交互能力**：支持拖动、缩放、平移、框选、调整尺寸、约束连接、自动连接、推断、组件拖放、键盘/触控操作等。
6. **Compose 原生 UI**：应用所有界面和交互控件使用 Jetpack Compose + Material 3；不以 Android View/XML 布局构建应用 UI。Layoutlib 的被预览目标仍可包含传统 Android View XML。
7. **移动端自适应**：使用 Compose canonical/adaptive/responsive layouts，适配手机、平板、折叠屏及不同窗口尺寸。
8. **工程兼容性**：Android Gradle 项目，JDK 21；Gradle、AGP、Kotlin、Compose 及 AndroidX 依赖使用开发启动时确认的最新稳定兼容组合。
9. **可验证性**：以真实 Android 项目、真实 XML、真实 SDK/依赖和真机/模拟器执行结果验收；不能只用 mock 或静态 UI 截图宣布完成。

### 1.2 “一模一样”的工程定义

以 Android Studio 对应功能作为行为基准，按功能、输入输出、视觉结果、编辑结果、错误处理和性能建立逐项 parity matrix。目标是可观察行为与工作流尽可能一致。

若某个 IntelliJ 平台能力无法在 Android ART 上直接运行，则允许用 Android 原生实现替代，但必须：
- 保持 Designer 所需的语义和行为；
- 保持稳定的接口/适配层，避免上层 Designer 被迫重写；
- 覆盖相同的正常、边界、错误、取消和恢复场景；
- 通过同一套一致性测试和真实项目验收。

不得把“接口名称相似”或“能解析简单 XML”视为功能等价。若某项能力暂时不等价，必须在 parity matrix 中标记缺口，不得宣称完成。

---

## 2. 项目基线与已准备资料

### 2.1 仓库结构检查结果

截至 2026-12-01，项目 GitHub 仓库已存在 `source/`，不是空仓库。当前可见递归 Git tree 包含约 10,988 个 `source/` 路径项，其中 `source/xml/` 约 5,044 个路径项。该目录包含 Android Studio/IntelliJ XML 相关源码模块。

已识别的主要源码目录：
- `source/designer/`
- `source/layoutlib/`
- `source/layoutlib-loader/`
- `source/layout-ui/`
- `source/preview-designer/`
- `source/preview-elements/`
- `source/preview-fast-compile/`
- `source/sdk-common/`
- `source/sdklib/`
- `source/design-plugin/`
- `source/designer-perf-tests/`
- `source/wear-designer/`、`source/wear-preview-elements/`、`source/wear-dwf/` 等
- `source/xml/`

XML 源码树已识别的子模块包括：
`dom-impl`、`dom-openapi`、`dom-tests`、`emmet`、`impl`、`langInjection`、`plugin`、`relaxng`、`testFramework`、`tests`、`vcs`、`xml-analysis-api`、`xml-analysis-impl`、`xml-parser`、`xml-psi-api`、`xml-psi-impl`、`xml-structure-view-api`、`xml-structure-view-impl`、`xml-syntax`、`xml-ui-common`、`xmlbeans`。

以上是源码目录清单，不代表这些模块全部适合直接移植到 Android。每个模块都必须经过依赖、许可证、平台 API、线程、内存和实际功能审计。

### 2.2 已提供的架构资料

项目已提供两份 Designer 资料：
- **Layout Editor Architecture**：说明 NlDesignSurface 的 ScreenView / Scene / GlassLayer 分层；NlModel 与 Scene 分离；LayoutlibSceneManager 将 RenderResult/ViewInfo 几何映射到 Scene；InteractionHandler 把原始输入转换为语义交互；EDT 与 Render Thread 分离；ViewHandler 扩展模型。
- **Designer Agent Guide**：说明结构变更必须通过 NlWriteCommandAction 原子执行；简单属性变更使用 NlComponent.setAttribute；批量属性使用 AttributesTransaction；重大 XML 修改后调用 backend.reformatAndRearrange；同时记录 UI Tools 的跨 ClassLoader、RenderTask/RenderResult/Graphics2D 释放、慢资源查询线程约束、Compose 可访问性和回归测试要求。

这两份资料作为架构指导。具体类、依赖和 API 以仓库 `source/` 中当前源码为准；开发时应按需打开实际源码，不以文档摘要替代源码审计。

### 2.3 官方 Maven 仓库

Google Maven 仓库：https://maven.google.com/web/index.html

允许按需使用 Google Maven 中任何适合的 SDK/AndroidX/Android Tools 依赖，但必须先检查：
- 该 artifact 是否真实发布、版本是否稳定；
- 是否支持 Android runtime（而非仅支持桌面 JVM/IDE）；
- minSdk、compileSdk、Kotlin、AGP、JDK 兼容性；
- 传递依赖中是否引入 AWT、Swing、IntelliJ Platform、桌面 native library 或不可用的 JVM API；
- 是否与项目自行移植的源码重复、冲突或存在 ABI 不兼容；
- 许可证和再分发条件。

Maven 依赖是按需使用的工具，不意味着所有 Android Studio 源码都可以通过 Maven artifact 直接获得或在 ART 上运行。

---

## 3. 核心技术决策：Layoutlib 与 XML 必须双线攻克

本项目存在两个同等重要的底层攻坚方向：

- **A 线：Layoutlib / Android Framework 渲染运行时**
- **B 线：XML Language / PSI / DOM / Android XML 编辑模型**

两条线都必须完成 Android runtime 可行性验证，不能先假设其中任一条可以直接运行。

### 3.1 A 线：Layoutlib 完整移植或高兼容运行时

重点研究和迁移：
- Bridge、LayoutLibrary、RenderTask、RenderSession、RenderResult；
- SessionParams、LayoutlibCallback、ResourceResolver、AssetRepository；
- LayoutlibClassLoader、LayoutlibProvider、ModuleClassLoader 隔离；
- ViewInfo 层级、渲染错误、资源引用和设备配置；
- Android Framework API、主题、资源限定符、density、font scale、locale、night mode；
- AndroidX、Material、ConstraintLayout、自定义 View 的 class loading；
- 多设备尺寸、圆角、刘海、圆形屏幕、折叠屏配置；
- RenderTask、RenderResult、Bitmap/图像缓存和资源生命周期。

必须先完成最小真机 POC：从真实 Android XML 项目读取资源和依赖，在 Android ART 上加载目标 View，执行 inflation/measure/layout/draw，返回图像及可映射的 ViewInfo。POC 未通过前，不得把完整 UI 作为主要开发重点。

### 3.2 B 线：XML 源码编辑与结构能力必须达到 Designer 级别

XML 不是 Layoutlib 的附属功能。Android Studio Designer 的 NlModel 以 XML PSI 为数据基础，NlComponent 包装 XmlTag；Model Reconciliation、事务式写入、格式化和撤销都依赖 XML 结构层。因此 XML 必须作为独立核心子系统攻克。

#### 3.2.1 XML 必须实现的功能范围

| 子系统 | 目标能力 |
|---|---|
| Lexer / Parser | XML 1.0/1.1 适用语法、标签/属性/命名空间、注释、CDATA、DOCTYPE、实体、处理指令、错误恢复、未闭合标签和不完整编辑态解析 |
| PSI / AST | 稳定节点树、父子关系、节点范围、属性/值节点、注释和空白保留、节点访问器、增量更新 |
| XML DOM | 类型化 DOM、属性映射、命名空间解析、描述符、Schema/DTD 支持、DOM 与 PSI 同步 |
| Android XML 语义 | Android namespace、资源引用、主题属性、style/theme、layout params、manifest、menu、navigation、drawable、values 等 Android XML 语义 |
| Syntax Highlighting | token 分类、语法高亮、错误标记、编辑态容错、主题色 |
| Code Completion | 标签、属性、命名空间、资源名、枚举值、布尔值、尺寸、颜色、主题属性、引用值补全 |
| Navigation / Resolve | 跳转到资源定义、声明、类、属性来源、include/引用目标；引用解析和索引 |
| Inspection / Quick Fix | XML 语法与结构错误、无效资源引用、未知属性、缺少必需属性、命名空间问题、可执行修复 |
| Formatting | 缩进、换行、属性排序策略、空格、引号、空标签风格；保留用户格式选项 |
| Refactoring | 标签/属性/资源引用重命名，移动/删除/提取等可支持操作；跨文件引用更新 |
| Structure View | XML 树、节点定位、折叠、排序、搜索、与画布选中状态联动 |
| Incremental Editing | 文本修改后仅更新受影响 PSI/Model 分支，保留选择状态、光标和展开状态 |
| Transactions / Undo | 多项结构修改原子提交；失败回滚；单次用户操作对应单个 Undo/Redo 单元 |
| Large File | 大文件解析、索引、增量更新、取消、内存上限和避免全量字符串/树反复复制 |

#### 3.2.2 XML 实现路线：源码移植优先，Android 原生替代作为等价实现

不能预先决定“全部复制 IntelliJ XML PSI”或“全部重写 XML parser”。按层评估：

**路线 1：直接复用/移植源码**
- 优先研究 `xml-psi-api`、`xml-psi-impl`、`xml-parser`、`xml-syntax`、`xml-analysis-api`、`xml-analysis-impl`、`dom-openapi`、`dom-impl`、`xml-structure-view-api`、`xml-structure-view-impl`。
- 对 IntelliJ Platform 依赖、Project/VirtualFile/Document/AST/Stub/Index/Disposable/ReadAction/WriteAction 依赖逐项做隔离。
- 可以在 Android 上运行且许可证允许的代码优先复用；无法运行的部分必须有明确替代设计。
- 不得把依赖桌面 IntelliJ UI 的 formatter/structure view 直接引入 Android 应用。

**路线 2：Android 原生 XML 引擎 + PSI 兼容门面**
若 IntelliJ PSI 依赖无法在 ART 上运行，构建独立的 Android XML Engine，但提供稳定的 Designer XML API/兼容门面：
- Parser：使用经过验证的 XML tokenizer/parser 实现，并针对编辑态容错扩展；不能只依赖严格的 SAX/DOM 一次性解析。
- Document Model：持久化/增量 AST，保留源码范围、空白、注释、属性顺序和原始文本。
- PSI-like Facade：提供 XmlFile、XmlDocument、XmlTag、XmlAttribute、XmlAttributeValue、XmlText、XmlComment 等等价接口语义。
- Resource Resolver：连接 Android Resource Index、namespace、资源类型、配置限定符和引用。
- DOM Descriptor：基于 Android schema/资源元数据生成类型化属性与校验。
- Incremental Engine：编辑操作以局部 patch 形式更新节点和范围，避免每次全文件重建。
- Transaction Engine：支持 write transaction、冲突检测、回滚、Undo/Redo 和 reconciliation。
- Editor Services：补全、格式化、检查、导航、结构树等通过平台无关接口暴露。

**重要限制**：Android `XmlPullParser`、`XmlSerializer`、标准 DOM、SAX 可以作为解析/序列化基础组件，但单独使用它们不能达到 Android Studio 编辑器级能力；它们缺少编辑态容错、精确源码范围、增量 AST、PSI 语义、引用解析、结构化重构和事务同步。必须在其上实现完整编辑引擎。

#### 3.2.3 XML 与 Designer 的接口契约

建立平台无关的接口契约，使 Designer 不直接依赖 IntelliJ PSI：
- `XmlSourceFile`
- `XmlDocumentNode`
- `XmlTagNode`
- `XmlAttributeNode`
- `XmlTextNode`
- `XmlReference`
- `XmlResourceResolver`
- `XmlEditTransaction`
- `XmlModelChangeSet`
- `XmlFormatter`
- `XmlInspection`
- `XmlCompletionProvider`
- `XmlStructureProvider`

若后续证明 IntelliJ PSI 可在目标运行时运行，可提供 PSI Backend；若不能，则提供 Android Native Backend。上层 NlModel/NlComponent 仅依赖契约，不直接绑定某种后端。

### 3.3 两条底层路线的集成验收

必须通过以下链路：
1. 打开真实 Android layout XML；
2. XML 引擎构建结构模型；
3. NlModel/NlComponent 建立模型；
4. Layoutlib 使用同一文件的资源与配置完成真实渲染；
5. Layoutlib ViewInfo 映射到 SceneComponent；
6. 用户在画布拖动/调整组件；
7. Designer 通过 XML transaction 修改源文件；
8. XML 引擎增量更新并 reconciliation；
9. Layoutlib 重新渲染；
10. Undo/Redo 恢复准确的 XML、模型、Scene 和视觉状态。

该端到端链路是本项目最重要的系统验收，不允许只分别演示 XML parser 和 Layoutlib demo。

---

## 4. 总体分层架构

建议按以下层次隔离平台依赖：

1. **Platform Compatibility**：Android 文件、线程、生命周期、ClassLoader、图形、资源和任务执行适配。
2. **XML Engine**：XML Parser、AST/PSI Facade、DOM、Resource Resolve、Formatter、Inspection、Completion、Navigation、Transaction。
3. **Layoutlib Runtime**：Android Framework bridge、classloader、resource resolver、render task/session/result。
4. **Rendering**：渲染调度、设备配置、图像缓存、错误模型、渲染结果生命周期。
5. **Core Model**：NlModel/NlComponent 等设计模型，和 XML 后端解耦。
6. **Geometry / Scene**：Scene、SceneComponent、ViewInfo 几何映射、viewport transform。
7. **Interaction**：触摸/鼠标/键盘事件语义化、InteractionHandler、Controller、Selection。
8. **Handlers**：ViewHandler、ConstraintLayoutHandler、通用容器和组件处理器。
9. **Designer Services**：Palette、Inspector、Structure、Preview、MultiRepresentation。
10. **Presentation**：Jetpack Compose Material 3 UI、导航、面板、动画和自适应布局。

每一层通过稳定 API 交互；禁止把 Android View、Swing/AWT、IntelliJ Project/PSI 等平台类型泄漏到跨层公共 API。

---

## 5. 主要功能清单

### 5.1 Design Surface
- Design / Blueprint / Split 表示模式；
- 多设备预览和设备配置切换；
- 画布缩放、平移、适配屏幕；
- 单选、多选、框选、悬停；
- 边界框、尺寸、约束锚点、辅助线、吸附；
- Resize handles、constraint handles、拖动预览；
- 画布坐标与屏幕坐标统一映射；
- 旋转/圆形/折叠屏等设备裁剪和安全区域。

### 5.2 Component Tree
- XML 层级与树形面板双向同步；
- 选中、展开、折叠、搜索、隐藏/显示；
- 添加、删除、复制、移动、重新排序；
- 画布与树面板同步高亮；
- 错误节点、不可见节点、include/merge 等特殊结构处理。

### 5.3 Attributes Inspector
- 按 View 类型显示属性；
- 类型化编辑：string、boolean、enum、dimension、color、reference、integer、float、fraction；
- Android namespace 和自定义 namespace；
- 属性搜索、分类、默认值、错误提示；
- 资源/主题引用解析；
- 多选属性编辑；
- 属性变更事务、Undo/Redo 和实时渲染。

### 5.4 Palette / ViewHandler
- 组件分类、搜索、图标、依赖声明、默认属性；
- 拖放到画布并生成合法 XML；
- 通过 ViewHandler 定义布局、吸附、移动、调整尺寸和专属交互；
- 支持 Android Framework、AndroidX、Material、ConstraintLayout 和自定义 View；
- 处理器插件化，避免将所有组件逻辑写入单一类。

### 5.5 ConstraintLayout
- 约束锚点显示与连接；
- 自动连接、约束推断；
- Chain、Guideline、Barrier；
- Bias、Ratio、Margin、GoneMargin；
- 约束拖动、约束清除和错误状态；
- 画布交互与 XML 属性事务一致。

### 5.6 XML / Design 双向同步
- XML 源码修改实时更新 Model；
- Designer 操作以事务方式写回 XML；
- reconciliation 使用 tree diff，尽量只更新变化分支；
- 保留 selection、hover、展开状态和滚动位置；
- 多项修改单次 Undo；
- 格式化与重排不破坏注释、命名空间、属性和用户格式；
- 处理并发外部修改、解析失败和渲染失败。

### 5.7 Multi-Representation / Compose Preview
- 预览表示抽象可扩展；
- XML Layout、Compose Preview、Wear Preview 等可复用通用 Surface/Scene/Interaction；
- 不把传统 XML 逻辑硬编码到所有 Preview；
- Compose Preview 相关功能按上游模块逐项评估是否属于本项目范围。

### 5.8 Adaptive UI
- 手机：单画布为主，属性/组件面板采用底部抽屉或可折叠面板；
- 平板：画布 + 左侧组件树/Palette + 右侧 Inspector；
- 折叠屏：按 WindowSizeClass、铰链/折叠状态调整布局；
- 大屏面板可调整宽度、隐藏和恢复；
- 所有 UI 使用 Compose Material 3；
- 使用官方 canonical layouts、adaptive navigation、window size classes 和 responsive layout 方案；
- 动画服务于状态变化与操作反馈，避免影响画布帧率。

---

## 6. Gradle 工程与模块规划

工程基线：
- Android Gradle 项目；
- JDK 21；
- Gradle / AGP / Kotlin / Compose 使用开发启动时核实的最新稳定兼容版本；
- Version Catalog 固定版本，不使用动态版本；
- Compose BOM 管理 Compose 依赖；
- 所有应用 UI 使用 Compose Material 3；
- 包名统一为 `com.zerostudio.idea.designer.*`。

建议初期模块边界如下，实际拆分以源码依赖图和构建验证为准：

```text
app/

core/
  core-common/
  core-geometry/
  core-model/
  core-transaction/
  core-history/
  core-resources/

xml/
  xml-api/
  xml-parser/
  xml-ast/
  xml-psi-compat/
  xml-dom/
  xml-resource-resolver/
  xml-analysis/
  xml-format/
  xml-completion/
  xml-navigation/
  xml-structure/
  xml-transaction/

layoutlib/
  layoutlib-api/
  layoutlib-bridge/
  layoutlib-loader/
  layoutlib-android-runtime/
  layoutlib-rendering/
  layoutlib-resources/

designer/
  designer-core/
  designer-model/
  designer-scene/
  designer-surface/
  designer-interaction/
  designer-handlers/
  designer-constraints/
  designer-palette/
  designer-inspector/
  designer-preview/

editor/
  editor-xml/
  editor-code/
  editor-split/
  editor-sync/

platform/
  platform-android/
  platform-graphics/
  platform-classloader/
  platform-storage/
  platform-concurrency/

ui/
  ui-theme/
  ui-components/
  ui-layouts/
  ui-animation/
  ui-editor/
  ui-panels/
  ui-navigation/

integrations/
  integration-android-framework/
  integration-androidx/
  integration-material/
  integration-constraintlayout/
  integration-custom-view/

testing/
  testing-core/
  testing-xml/
  testing-layoutlib/
  testing-scene/
  testing-interaction/
  testing-ui/
  testing-integration/
```

说明：
- `xml-psi-compat` 是 PSI 兼容接口/门面，不预设必须依赖 IntelliJ PSI。
- 若源码依赖审计证明某些模块无法拆分，可先放入隔离模块，后续逐步抽取。
- 不把完整 IntelliJ Platform 或桌面 IDE 作为 Android App 的默认运行时依赖。
- Google Maven SDK 按需使用，优先选择明确支持 Android runtime 的库。

---

## 7. 分阶段开发路线与退出标准

### P0 — 源码、依赖和许可证审计
- 遍历 `source/designer`、`source/layoutlib`、`source/layoutlib-loader`、`source/preview-designer`、`source/rendering` 相关源码（若实际目录存在则按仓库 tree 核实）、`source/xml`、`source/sdk-common`、`source/sdklib`。
- 建立类级依赖图：Android API、JDK、AWT/Swing、IntelliJ、Bazel、native、Kotlin、协程。
- 标注可直接复用、可移植、需适配、必须替代、暂不需要的代码。
- 审计所有源文件许可证、第三方依赖许可证和资源文件许可。
- 识别上游测试、测试数据和功能入口。
- **退出标准**：Layoutlib 和 XML 两条线均有依赖矩阵、许可证矩阵、可运行性风险清单及 POC 设计。

### P1 — 双底层 POC（最高优先级）
**Layoutlib POC**
- 在 Android ART 运行最小 Bridge/渲染链路；
- 真实加载目标项目资源与 View；
- 输出真实渲染图像和 ViewInfo；
- 验证 classloader、线程、资源释放。

**XML POC**
- 在 Android 上解析真实 layout XML；
- 保留注释、空白、属性顺序和源码范围；
- 支持不完整 XML 编辑态；
- 修改单个属性后做局部增量更新；
- 生成结构化 ChangeSet，并正确 Undo/Redo；
- 验证资源引用与 Android namespace 语义。

- **退出标准**：两个 POC 均在 Android 设备/模拟器上运行；明确选择 PSI 复用路线或 Android Native XML Backend 路线。若某路线失败，必须记录失败原因和替代方案。

### P2 — Gradle 工程与基础架构
- 创建 Android app 和基础模块；
- JDK 21、AGP、Gradle、Kotlin、Compose 稳定版本组合；
- 包名、Version Catalog、Compose BOM、Material 3；
- CI 基础构建和依赖报告；
- **退出标准**：干净 checkout 可构建，设备可安装启动。

### P3 — XML Engine 核心
- Parser/AST、源码范围、编辑态错误恢复；
- XML API / PSI-compatible facade；
- 节点访问、父子关系、属性操作；
- 增量更新、事务、回滚、Undo/Redo；
- XML round-trip 测试；
- **退出标准**：真实 Android layout XML 可稳定打开、编辑、增量更新并无损保存。

### P4 — Android XML 语义服务
- Android namespace、资源引用和资源索引；
- DOM/Descriptor、类型化属性；
- 资源导航、补全、Inspection/Quick Fix；
- 格式化、Structure View；
- Manifest、layout、values、drawable、menu 等重点 XML 类型；
- **退出标准**：覆盖常见 Android XML 文件类型的语义操作和一致性测试。

### P5 — Layoutlib Runtime 与 Rendering
- Bridge/Loader/Resource Resolver；
- RenderTask/RenderSession/RenderResult；
- classloader 隔离、设备配置和主题；
- 错误收集、缓存和生命周期；
- **退出标准**：真实项目 XML 能渲染 Android Framework、AndroidX、Material 和常见自定义 View。

### P6 — NlModel 与 XML Reconciliation
- NlModel/NlComponent 等价模型；
- XML tree diff 与局部更新；
- AttributesTransaction；
- NlWriteCommandAction 等价原子写入；
- **退出标准**：外部 XML 编辑和 Designer 修改双向同步，且不丢失模型状态。

### P7 — Geometry / Scene
- Scene / SceneComponent；
- ViewInfo 到 Scene 边界映射；
- 坐标变换、viewport、selection bounds；
- overlay、handles、guides、尺寸标记；
- **退出标准**：渲染图像与 Scene 几何严格对齐，支持不同密度和缩放。

### P8 — Interaction / Controller
- InteractionHandler；
- ScaleController、PanController、MarqueeSelection；
- 点击、长按、拖动、缩放、平移、多选；
- 取消、触摸冲突、边界自动滚动；
- **退出标准**：核心交互在触摸屏上稳定运行，手势不丢失、不抖动。

### P9 — ViewHandler / Palette / Constraint
- 通用 ViewHandler；
- Palette 元数据和拖放；
- ConstraintLayout Handler；
- 自动连接、推断、Chain、Guideline、Barrier 等；
- **退出标准**：常用组件可从 Palette 放置、移动、调整并生成有效 XML。

### P10 — Compose Design Surface
- 使用 Compose Canvas/GraphicsLayer/Pointer Input；
- 分层实现 Screen Image、Scene Overlay、Interaction；
- 统一 viewport 坐标系统；
- 大画布性能和手势冲突优化；
- **退出标准**：无传统 Android View UI，渲染画布、Scene overlay 和交互链路完整。

### P11 — 编辑器工作区 UI
- Compose Material 3 工具栏、导航、面板、属性 Inspector；
- Component Tree、Palette、设备选择器；
- XML Code / Design / Split；
- 手机/平板/折叠屏自适应；
- **退出标准**：主要 Designer 工作流可从移动端 UI 完成。

### P12 — 高级能力与兼容性
- 多设备并发预览；
- 主题/夜间模式/语言/密度；
- 自定义 View、AndroidX、Material；
- Wear OS / TV / Desktop 设备形态；
- Preview 多表示扩展；
- **退出标准**：目标功能矩阵中约定的高级场景完成并通过验收。

### P13 — 性能、稳定性与发布
- 大 XML、复杂布局、深层层级和大量资源；
- 首次渲染、增量渲染和交互延迟；
- 内存、缓存、取消、后台/前台生命周期；
- 崩溃、ANR、线程和 ClassLoader 泄漏；
- CI、回归测试、许可证和发布文档；
- **退出标准**：关键性能预算达标，回归套件通过，未完成能力有明确记录。

---

## 8. XML 与 Layoutlib 专项测试矩阵

### 8.1 XML 测试
- 完整 XML、空 XML、格式错误 XML、不完整编辑态 XML；
- namespace、prefix、默认 namespace；
- 注释、CDATA、DOCTYPE、实体、处理指令；
- 属性增删改、标签增删移动、嵌套层级；
- 格式化前后语义一致；
- 资源引用、主题引用和无效引用；
- 增量更新与全量解析结果一致；
- Undo/Redo 后源码、AST、NlModel 完全一致；
- 大文件、深层树、取消和内存压力；
- 保存后重新打开 round-trip 一致。

### 8.2 Layoutlib 测试
- TextView、ImageView、Button、各种容器；
- ConstraintLayout、Material Components、AndroidX；
- 自定义 View 和缺失依赖；
- theme、style、夜间模式、locale、density、font scale；
- drawable、font、dimension、color、string、style 资源；
- 多设备规格、圆形屏幕、折叠屏状态；
- RenderTask/RenderResult 释放、取消和异常路径；
- 首次渲染、重复渲染、增量渲染图像和 ViewInfo 一致性。

### 8.3 端到端测试
- XML 编辑器修改 → Model 更新 → Layoutlib 渲染；
- 画布拖动 → XML transaction → AST 增量更新 → Layoutlib 重渲染；
- 外部文件变化 → reconciliation → 保留 selection；
- Undo/Redo → XML、Model、Scene、像素状态一致；
- 渲染失败 → 显示诊断 → 编辑继续可用；
- 设备配置切换 → 资源限定符更新 → 重新渲染。

---

## 9. 线程、ClassLoader 与资源生命周期约束

从上游 Designer Agent Guide 提取并作为项目工程约束：

1. **Host / Guest ClassLoader 隔离**：跨 ClassLoader 不直接强转用户/预览类；使用反射、ASM 或 JDK/primitive bridge contract。清理 render thread 的 ThreadLocal，避免旧 ClassLoader 被引用。
2. **Render 生命周期**：每个 RenderTask、RenderResult、Graphics2D/图像缓冲区必须有明确 owner，并在成功、失败、超时、取消、替换路径释放。Android 实现需对 Bitmap/native buffer 建立同等级所有权规则。
3. **线程约束**：慢资源查询、模型构建和渲染不得阻塞 UI 主线程。跨线程等待后回到 UI 线程必须重新验证文件、项目和会话有效性。
4. **避免死锁**：渲染线程不能同步等待一个又需要渲染线程/主线程执行的 coroutine；明确 dispatcher 和执行器边界。
5. **Compose 可访问性**：所有交互按钮/图标具备唯一语义标签、正确 Role 和可访问状态。
6. **抗脆弱测试**：修复行为 bug 应增加确定性回归测试；优先真实 XML/Compose fixture 和虚拟协程时间，不依赖任意 sleep 或脆弱深层 mock。

---

## 10. 版本与依赖管理规则

- JDK 固定为 21。
- Gradle、AGP、Kotlin、Compose Compiler/Plugin、Compose BOM 需在正式建工程时重新核对官方稳定版本和兼容矩阵；不可仅凭单个搜索摘要锁定版本。
- 所有版本通过 Version Catalog 管理并固定，不使用 `+`、动态版本或未经验证的快照。
- AndroidX、Material 3、ConstraintLayout、Android SDK 工具和 Google Maven 依赖按需选择。
- 不允许把桌面版 IntelliJ/Android Studio IDE 插件依赖直接带入 Android App。
- 每次新增依赖必须记录用途、版本、运行平台、许可证、传递依赖和替代方案。
- 对无法在 ART 运行的桌面代码，优先抽象平台接口后提供 Android 实现，而不是堆叠兼容 hack。

---

## 11. 许可证与上游源码治理

- 对 `source/` 每个被复制、修改或链接的模块追踪其 LICENSE、版权声明、第三方依赖和资源授权。
- 不根据仓库根许可证推断所有上游文件都使用同一许可证。
- 保留原作者版权声明和必要 NOTICE。
- 对不同许可证的代码进行隔离，遵守再分发、修改和源码提供义务。
- 维护 `THIRD_PARTY_NOTICES`、许可证清单和来源 commit。
- 不复制与目标功能无关的上游 IDE 功能，减少无效依赖和维护负担。

---

## 12. 功能 Parity Matrix（持续维护）

为每项能力维护以下字段：
- Android Studio 功能名称/入口；
- 上游源码模块、关键类和测试；
- 本项目模块/API；
- 实现方式：直接移植 / Android 适配 / 原生等价替代；
- 当前状态：未审计 / 已审计 / POC / 开发中 / 已实现 / 已测试 / 已验收；
- 功能差异；
- 测试用例和证据；
- 性能/内存预算；
- 许可证状态。

验收状态只有在行为测试通过后才能标记为“已验收”。文档、类名或 UI 外观相似不构成验收证据。

---

## 13. 关键风险与应对

| 风险 | 影响 | 应对 |
|---|---|---|
| Layoutlib 依赖桌面 JVM/AWT | ART 无法直接运行 | POC、平台适配、Android Graphics backend |
| XML PSI 深度依赖 IntelliJ Platform | XML 编辑能力无法直接移植 | PSI facade + Android Native XML Engine，保持语义兼容 |
| XML 只做简单 DOM | 编辑态、增量、格式和重构能力不足 | 持久 AST、源码范围、增量 parser、事务 |
| ModuleClassLoader 隔离不足 | ClassCastException、泄漏、崩溃 | bridge contract、反射/字节码隔离和泄漏测试 |
| 渲染资源释放不完整 | Bitmap/native memory 泄漏 | 显式 ownership、统一 finally/close 生命周期 |
| Compose 大画布重组过多 | 拖动/缩放掉帧 | 分层绘制、状态局部化、缓存和帧时间 profiling |
| XML/Model/Scene 不一致 | 设计操作破坏源码 | 事务、reconciliation、端到端 Undo/Redo 测试 |
| 上游依赖和许可证复杂 | 构建、合规风险 | 模块级审计、依赖白名单和许可证追踪 |

---

## 14. 开发执行顺序

优先顺序明确如下：

1. 先审计 `source/` 中 Layoutlib、Designer、XML 和依赖源码；
2. 同步执行 Layoutlib Runtime POC 与 XML Engine POC；
3. 确定 ART 可运行的 Layoutlib 方案和 XML PSI/Native Backend 方案；
4. 建立 Gradle 多模块工程与平台适配层；
5. 完成 XML Engine、Layoutlib Runtime 两个底层；
6. 完成 NlModel / XML transaction / reconciliation；
7. 完成 Geometry / Scene / Interaction / ViewHandler；
8. 再完成 Compose Material 3 Surface 和编辑器工作区；
9. 最后完善高级能力、性能、兼容性和发布。

**禁止事项**：
- 不先制作一套静态 Compose UI，再把底层问题推迟；
- 不将简单 XmlPullParser/DOM 当作 Android Studio XML 编辑能力的完整替代；
- 不将 Layoutlib 截图渲染当作完整 Designer；
- 不将桌面 IntelliJ/Swing/AWT 依赖未经审计地放入 Android App；
- 不以 mock 测试替代真实 Android 项目验收；
- 不对未完成的功能宣称“一模一样”或“全部完成”。

---

## 15. 参考资料

- Android Studio 上游源码： https://android.googlesource.com/platform/tools/adt/idea/+/refs/heads/mirror-goog-studio-main
- 本项目源码镜像： https://github.com/msmt2018/Ruomeng-layout-design-Editor/tree/main/source
- 本项目 Designer 源码： https://github.com/msmt2018/Ruomeng-layout-design-Editor/tree/main/source/designer
- 本项目 Layoutlib 源码： https://github.com/msmt2018/Ruomeng-layout-design-Editor/tree/main/source/layoutlib
- 本项目 XML 源码： https://github.com/msmt2018/Ruomeng-layout-design-Editor/tree/main/source/xml
- Google Maven： https://maven.google.com/web/index.html
- Compose Adaptive Layouts： https://developer.android.com/develop/ui/compose/layouts/adaptive
- Material 3： https://m3.material.io/

> 本计划是项目的整体技术路线与验收框架。具体迁移文件、类、API 和依赖版本必须以实际源码审计、官方兼容矩阵、真机 POC 和功能 parity 测试为准。


---

## 16. Google Maven / Android SDK 依赖复用审计（2026-12-01）

项目采用“优先复用官方实现，只有在 ART 不兼容或功能缺失时才开发适配/替代实现”。**能下载不等于能在 Android ART 运行**。每个 artifact 必须检查字节码目标、JDK 桌面 API、JNI/native ABI、资源、传递依赖和许可证。

### 16.1 Layoutlib 核心 artifacts

| Artifact | 上游用途 | 本项目结论 |
|---|---|---|
| `com.android.tools.layoutlib:layoutlib-api` | Layoutlib API/协议类型，由 tools/base/layoutlib-api 发布 | 优先复用 API 类型和协议，避免重复定义；不能替代 Bridge、Loader、Renderer |
| `com.android.tools.layoutlib:layoutlib` | Layoutlib 核心实现 JAR，官方描述为在非 Android 平台渲染 Android 资源 | 核心复用候选。必须先检查 AWT/JDK API、JNI、类加载和 DEX/ART，再做真实布局渲染 POC；若能运行，可省去大量渲染内核重写 |
| `com.android.tools.layoutlib:layoutlib-resources` | framework_res.jar，Layoutlib 使用的 Android framework 资源 | 直接复用，按目标 Android API/资源版本锁定；仍需接入资源解析、主题和设备配置 |
| `com.android.tools.layoutlib:layoutlib-runtime` | Layoutlib native runtime、字体、ICU、键盘、hyphen 数据等 | 不可直接视为 Android runtime。Google 发布脚本声明的 native 变体是 Linux x86_64、Windows x86_64、macOS x86_64、macOS ARM64，没有 Android ABI。可复用平台无关数据，native 部分必须单独适配/验证 |

**版本不能简单统一。** `layoutlib-api` 的版本序列与 Layoutlib runtime/resources/core 的版本序列不同。示例中的 `layoutlib-api:32.6.0-alpha07` 与其他三个 `17.0.4` 不能仅因均可下载就认定兼容。必须根据本仓库上游源码的 `BASE_VERSION`、Layoutlib prebuilts revision、POM 和 Gradle Module Metadata 锁定同一套上游实际使用的组合。

### 16.2 从本仓库上游 BUILD 文件核实的依赖关系

- `source/layoutlib/BUILD` 的非 IDE 核心目标依赖 Layoutlib 预编译核心、`layoutlib-loader`、`environment-services`、`layoutlib-api`、Guava、ASM/ASM Commons。
- `source/layoutlib-loader/BUILD` 的核心目标依赖 `common`、`environment-services`、`layoutlib-api`、`sdk-common`、`sdklib`、Guava。
- IDE 版 Layoutlib 额外依赖 IntelliJ SDK、Java 插件和 IDE Library；这些依赖必须与 Android runtime 模块隔离。
- `source/designer/BUILD` 明确依赖 IntelliJ XML PSI（`intellij.xml.psi`、`intellij.xml.parser`、`intellij.xml.psi.impl`）、Java/Kotlin PSI 和 IDE Platform。
- `source/xml` 是 IntelliJ XML 平台源码树，包含 `xml-parser`、`xml-psi-api`、`xml-psi-impl`、DOM、Structure View 等模块，不是一个 Google Maven XML parser artifact 就能整体替代的 SDK。

### 16.3 其它 Android Tools / Google Maven 候选

| Artifact | 用途 | 复用策略及限制 |
|---|---|---|
| `com.android.tools:common` | Android Tools 通用基础类型/工具 | 高优先级审计；选择纯逻辑类复用，不默认整个 JAR 可在 ART 运行 |
| `com.android.tools:sdk-common` | Android SDK 资源、属性、项目/Manifest 公共模型 | 高优先级复用候选；依赖 sdklib、layoutlib-api、protobuf、Gson、Guava、KXML 等，需裁剪 IDE/文件系统边界 |
| `com.android.tools:sdklib` | SDK/平台/Build Tools 模型与解析 | 复用版本、平台和包元数据；SDK 下载、进程、HTTP、JAXB、AVD CLI 不直接搬进 App |
| `com.android.tools:repository` | SDK Repository XML、包索引 | 复用必要模型/解析代码；Jimfs、压缩、JAXB、HTTP 等需检查 |
| `com.android.tools:dvlib` | Device/AVD 模型 | 按需复用设备元数据；不等于 Android 设备运行时 |
| `com.android.tools.ddms:ddmlib` | ADB/DDMS 设备通信 | 仅在需要外部设备/ADB 能力时评估，不是渲染引擎 |
| `com.android.tools.build:manifest-merger` | Android Manifest 合并 | 优先复用合并算法/模型，ART POC 通过后接入 XML 语义层 |
| `com.android.tools.build:aapt2-proto` | AAPT2 protobuf 模型 | 可复用协议数据类型；它不是 AAPT2 编译器 |
| `com.android.tools.build:aapt2` | AAPT2 编译器 | 宿主 native 工具，不作为普通 Java 依赖；目标 ABI/执行方式未验证前排除 |
| `com.android.tools.build:apksig` | APK 签名/验证 | 与 Designer 主链路无关，有 APK 分析需求时再评估 |
| `com.android.tools.lint:lint-api` / `lint-checks` | Android 静态检查 | 可作为 Inspection 规则候选；Lint client、UAST、PSI、IDE 集成不能默认 ART 兼容 |
| ASM、Guava、KXML、Gson、protobuf、Kotlin stdlib/coroutines | 基础依赖 | 优先使用兼容版本并统一锁定，检查反射/JDK API/重复类/体积 |

### 16.4 XML 编辑模块的复用边界

Google Maven 的 Layoutlib API、sdk-common 等能提供 Android 属性、资源和布局语义数据，但不包含完整 IntelliJ XML PSI 编辑平台。对 `source/xml` 必须逐模块拆分：
- 纯 parser/AST/tokenizer：优先源码复用或移植；
- IntelliJ PSI/AST/Document/VirtualFile/Project/ReadAction/WriteAction/Index 服务：先审计其平台耦合，不能将完整 IntelliJ Platform 作为 Android App 运行依赖；
- Android 资源/namespace/属性语义：优先复用 sdk-common 等官方模型；
- 无法在 ART 运行的 PSI/IDE 服务：通过 PSI-compatible facade 提供等价 Android Native Backend。

Android XmlPullParser、SAX、DOM 可以作为基础解析组件，但单独使用它们不具备编辑态错误恢复、增量 AST、源码格式保留、补全、导航、Inspection、重构、事务和 Undo/Redo 的 Designer 级能力。

### 16.5 依赖采用流程（强制）

1. 核对 Google Maven POM、Gradle Module Metadata、JAR/AAR 实际内容、NOTICE/LICENSE。
2. 检查 class major version、`java.awt`/Swing/JNA/JAXB 等桌面 API、JNI/native ABI、反射和资源路径。
3. 检查完整传递依赖、重复类、DEX 兼容性、方法数、体积和 R8。
4. 在 Android ART 真机/模拟器执行最小调用；JVM 单测不能代替。
5. Layoutlib 必须验证真实 XML → Bridge → RenderResult/Bitmap → ViewInfo，并覆盖 native 初始化、字体/ICU、framework resources、自定义 View/ClassLoader。
6. 每个包标注为直接依赖、源码裁剪、Android adapter、等价替代或排除，并记录版本组合与回归测试。

**当前决策：** 直接采用官方 Layoutlib API 和 framework resources；优先复用通过 ART 验证的 Android Tools 纯逻辑模块，不重写已有的 Android 资源、SDK、Manifest 算法。Layoutlib 核心是否可原样运行、IntelliJ XML PSI 是否可移植，分别由 ART POC 决定。桌面 native runtime 不能直接当 Android .so 使用。


---

## 17. `source/xml/` 全量 Android Runtime 迁移要求（强制范围）

### 17.1 范围定义：整个源码树，不允许选择性迁移

`source/xml/` 是必须完整迁移、重构并兼容 Android 的核心工程范围。迁移对象不是少数 XML Parser/PSI API 模块，而是该目录下**全部上游 XML 源码模块及其源码、资源、测试、配置和必要构建逻辑**。当前源码树已识别的模块包括：

- `dom-impl`
- `dom-openapi`
- `dom-tests`
- `emmet`
- `impl`
- `langInjection`
- `plugin`
- `relaxng`
- `testFramework`
- `tests`
- `vcs`
- `xml-analysis-api`
- `xml-analysis-impl`
- `xml-parser`
- `xml-psi-api`
- `xml-psi-impl`
- `xml-structure-view-api`
- `xml-structure-view-impl`
- `xml-syntax`
- `xml-ui-common`
- `xmlbeans`

以上清单是模块级入口，不是允许只迁移这些目录中的部分文件。必须递归枚举 `source/xml/` 的完整文件树，建立文件级迁移台账；任何源码文件都必须有明确处理结论，不允许无记录地遗漏。对于上游模块依赖的 IntelliJ Platform、Java/Kotlin PSI、VFS、Document、AST/Stub/Index、ReadAction/WriteAction、消息总线、扩展点、服务容器、Swing/AWT UI、插件系统和桌面文件系统能力，均需逐项替换为 Android 可运行实现或 Android 适配接口。

### 17.2 目标不是保留桌面运行方式，而是完整 Android 化

- 最终 XML 子系统必须在 Android ART 中运行，不得要求安装 IntelliJ IDEA/Android Studio，不得依赖桌面 IDE 进程、Swing/AWT、桌面 EDT 或桌面插件容器。
- 不能将原始 IntelliJ Platform 依赖作为 Android App 的运行时前提；可以在开发/迁移阶段使用上游源码、工具和桌面测试环境辅助对照，但交付的 Android 运行时必须自包含其所需能力。
- 保留上游 XML 模块的外部可观察行为、语言语义、扩展能力和用户工作流。内部实现允许改为 Android Native，但必须维持稳定的兼容 API/Facade，使 Designer、NlModel、XML Editor 和后续工具不需要绑定具体后端。
- 不能以“该功能属于 IDE”“该模块不是核心”或“Android 没有对应桌面 API”为理由删除功能。若某能力与移动端交互不匹配，应重新设计 Android UX，但保留其语义和可达能力。
- 不得将 XmlPullParser、SAX、普通 DOM 或单次全量解析作为完整替代方案；它们只能作为底层解析工具。

### 17.3 全量功能域

文件级迁移必须覆盖上游源码实际包含的全部功能域，至少逐项核对：

1. XML Lexer、Token、Parser、语法树、错误恢复、编辑态不完整文档解析、实体、命名空间、DTD、Schema。
2. XML PSI/AST、节点访问、父子关系、源码范围、注释/空白/属性顺序保留、节点替换和增量重建。
3. XML DOM、描述符、类型化属性、DOM 与 PSI 同步、动态描述符和扩展机制。
4. XML 语言服务：语法高亮、代码折叠、配对/结构编辑、格式化、缩进、注释、输入处理、Completion、Resolve、Reference、Find Usages、Rename、Navigation。
5. XML 分析：Inspection、错误/警告、Quick Fix、Annotator、Validation、Schema/DTD/Relax NG 支持。
6. XML Structure View、节点树、定位、过滤、搜索、折叠、与编辑器/Designer 选择状态同步。
7. Emmet、语言注入、XMLBeans 相关功能、VCS/差异或历史集成中上游实际提供的 XML 能力；逐项确认其上游入口和依赖，不得静默忽略。
8. XML 插件注册、扩展点、服务、配置、持久化、索引和缓存机制：重构为 Android 可用的模块注册、依赖注入、存储、索引与缓存机制。
9. XML 文件系统抽象、Document 生命周期、并发读写、事务、撤销/重做、监听器和事件传播。
10. 所有上游测试与测试数据：迁移可复用测试；桌面平台专属测试重写为 Android/JVM 可执行测试；补充 ART 真机/模拟器集成测试。

以上为最低审计清单。若源码中还存在其他模块、扩展、测试或语言能力，必须纳入台账，不得以本清单作为裁剪边界。

### 17.4 Android 目标架构

将桌面平台能力按职责拆分为平台无关核心和 Android 平台适配层，至少建立：

- **XML Core**：Lexer、Parser、Token、AST、错误恢复、增量解析。
- **XML Document**：可编辑文档、文本缓冲区、行列映射、源码范围、局部 patch、版本与快照。
- **XML PSI-Compatible Model**：XmlFile、XmlDocument、XmlTag、XmlAttribute、XmlAttributeValue、XmlText、XmlComment、XmlDoctype 等稳定节点 API。
- **XML DOM / Descriptor**：类型化 DOM、描述符、Schema/DTD/Relax NG、命名空间和语义验证。
- **XML Language Services**：Highlight、Completion、Reference、Resolve、Navigation、Inspection、Quick Fix、Formatter、Refactoring。
- **XML Structure / Presentation API**：平台无关结构树模型，由 Jetpack Compose Material 3 实现 Android 展示和交互。
- **XML Android Integration**：Android SDK、sdk-common、资源索引、Manifest、布局属性和资源引用集成。
- **XML Runtime / Platform**：ART 线程与协程调度、文件访问、存储、生命周期、缓存、持久化、并发和取消机制。
- **XML Transaction / History**：原子写入、回滚、Undo/Redo、批处理、冲突检测及与 Designer Model 的双向同步。
- **XML Compatibility / Extension**：迁移上游扩展点和插件能力，形成 Android 可用的注册与扩展机制。

### 17.5 迁移约束与验收

1. **完整盘点**：递归生成 `source/xml/` 文件清单；每个文件记录上游路径、模块、用途、依赖、许可证、目标模块、迁移状态和测试证据。
2. **依赖闭包**：不能只审计 XML 目录内部依赖。所有被引用的 IntelliJ Platform/其他源码模块都必须继续追踪，直到替代实现或可运行依赖形成闭包。
3. **逐文件处置**：每个文件必须标记为直接移植、Android 化重构、合并迁移、由已验证依赖替代、测试/资源迁移或经证明确实不进入运行时的构建/开发资料。最后一种也必须说明理由和对应替代，不得简单丢弃。
4. **许可证**：保留每个上游文件的版权、许可证和 NOTICE；按模块维护第三方许可证与来源 commit。
5. **API 稳定性**：先建立平台无关 API，再迁移实现；禁止把 Android View、Activity、Compose 类型渗透到 XML Core/AST/Document 的底层接口。
6. **性能**：支持大 XML 文件、局部编辑、增量 AST 更新、取消、并发读取、低分配和受控缓存；避免每次键入都全量解析/复制整个文档。
7. **一致性**：编辑器文本、AST/PSI façade、DOM、Android Resource Model、NlModel 和 Designer Scene 必须有明确同步及事务规则。
8. **测试等价**：将上游 XML 测试按行为迁移，覆盖合法/非法/不完整 XML、命名空间、实体、DTD/Schema、DOM、补全、Resolve、格式化、重构、Inspection、Quick Fix、结构树、增量更新、撤销重做和并发。
9. **Android 验收**：核心测试之外，必须在 Android ART 真机/模拟器验证启动、文件读写、输入编辑、生命周期恢复、内存回收、后台任务取消和大型文件性能。
10. **完成定义**：只有文件台账无未处置项、功能 parity matrix 无未说明缺口、目标测试通过、ART 集成验证通过，才允许声明 XML 全量迁移完成。

**最终要求：** `source/xml/` 全部源码都必须完成迁移重构并兼容 Android 运行时及应用上下文。可以更换底层技术和架构，但不能缩减功能范围；任何不能直接移植的 IntelliJ/桌面能力，都必须有 Android 端等价实现和测试证据。


---

## 18. 自动构建、APK 交付与端到端使用工作流

### 18.1 Git 提交触发规则

- 每次向任意分支 push 都触发 Android CI；向 Pull Request 提交/更新也触发。
- 支持手动 workflow_dispatch，用于重新验证指定提交。
- 同一分支的新提交可取消旧的、尚未完成的重复构建；不同分支构建互不覆盖。
- CI 必须检出触发构建的精确 commit SHA，所有报告和 APK 均关联该 SHA。
- 构建失败必须使 workflow 失败，不允许使用 continue-on-error、忽略失败或上传旧 APK 伪装成功。

### 18.2 每次提交的基础流水线

1. Checkout 精确提交。
2. 安装并固定 JDK 21（Temurin）。
3. 使用仓库 Gradle Wrapper；不在 CI 中自行猜测或下载浮动 Gradle 版本。
4. Gradle 缓存与依赖校验；依赖版本必须由 Version Catalog/锁定策略固定。
5. 执行 clean、Android 单元测试、Lint 和 Debug APK 构建。
6. 检查 APK 文件确实生成且非空。
7. 上传 APK、测试报告、Lint 报告和构建日志作为当前 commit 的 Actions Artifacts；保留期限明确。
8. 失败时保留可诊断日志，并在 Actions Summary 中列出失败阶段和报告位置。

正式工程建立后，流水线还必须加入 Android Emulator 集成阶段：安装本次构建的 APK、启动主 Activity、执行真实 XML 打开/编辑/渲染的 smoke test。不能把“Gradle assemble 成功”视为整个应用工作流通过。

### 18.3 APK 交付与版本策略

- 每个 push 至少产出可安装的 Debug APK，文件名包含 variant、版本和短 commit SHA。
- main 分支通过完整验证后，可额外构建 Release APK；签名密钥只能通过 GitHub Actions Secrets 注入，禁止提交 keystore、密码或签名材料。
- 未配置签名时不得伪称产出了可发布的签名 APK；应明确区分 Debug APK、未签名 Release APK 和签名 Release APK。
- 只有验证成功的本次构建产物才允许上传；不从历史 workflow 下载或复用旧产物。
- 后续可增加 Git Tag/Release 发布，但 Tag 发布不得替代每次 push 的 CI。

### 18.4 Designer Surface：上游源码结构与行为基准

Designer Surface 是本项目的核心，不得用简化 Compose Canvas、静态图片、伪造 View 树或 mock 渲染替代。

必须对照 source/designer/ 中真实上游实现逐类迁移和核验，至少覆盖：
- NlDesignSurface 及其 Surface/Viewport/Representation 管理；
- ScreenView 对真实 Layoutlib RenderResult 图像的显示；
- Scene、SceneComponent、选中/悬停/框选/边界框/尺寸标记/约束锚点/辅助线/操作手柄；
- GlassLayer 对应的 Android 触摸输入层，以及 InteractionHandler 的语义事件分发；
- Pan、Zoom、Scale、Marquee、Selection、Resize、Constraint 等 Controller；
- LayoutlibSceneManager 将真实 RenderResult、ViewInfo 层级与几何边界映射到 Scene；
- ViewHandler、ConstraintLayout 专属交互、Palette 拖放和多 PreviewRepresentation；
- Design / Blueprint / Split 等模式及 Surface 生命周期、状态恢复。

Android 端允许因 ART/Compose 平台差异重写 Swing/AWT/EDT/Graphics2D 等宿主实现，但必须保留上游职责边界、数据流、交互语义和可观察行为。不得把“类名相同”当成迁移完成，也不得把 Compose Canvas 本身误当成 Layoutlib 渲染器。

### 18.5 真实渲染与实时性验收

画布内容必须来自目标 Android 布局的实际渲染执行：
1. 读取真实 XML、资源、主题、SDK 配置和依赖；
2. 通过 Layoutlib/已验证的 Android 兼容渲染运行时执行布局加载、inflate、measure、layout、draw；
3. 获取真实渲染图像、ViewInfo/节点层级、尺寸和坐标；
4. 将图像显示在 Surface 的 ScreenView 区域；
5. 将 ViewInfo 几何映射到 Scene overlay；
6. 将用户画布操作转换为 XML/Model transaction；
7. XML/Model 更新后调度新一轮真实渲染，并更新图像和 Scene。

实时性必须测量并记录：
- 首次打开至首帧真实渲染的耗时；
- XML 输入停止至新渲染结果提交画布的耗时；
- 属性修改、组件增删/移动、资源变化后的重新渲染耗时；
- 连续快速编辑时任务取消、合并/去抖和过期结果丢弃情况；
- 渲染失败/超时的可见错误状态与恢复行为；
- RenderTask、RenderResult、Bitmap、图形资源和缓存的释放情况。

必须保证结果版本单调：旧版本渲染结果不得覆盖较新的 XML/Model 状态。渲染线程不得阻塞 Compose 主线程；耗时资源查询不得放在 UI 线程。实时预览不能仅靠重绘静态 Bitmap，也不能只更新 overlay 而不重新执行布局渲染。

### 18.6 Surface 与真实 Android 项目的端到端验收

至少准备真实 XML fixture 项目，覆盖：
- FrameLayout、LinearLayout、ConstraintLayout、常见 AndroidX/Material 组件；
- include/merge、styles/themes、资源引用、drawable、字体、不同 density/夜间模式；
- 自定义 View 和缺失依赖/错误资源；
- 不完整 XML、语法错误、无效属性和渲染异常；
- 不同设备尺寸、density、字体缩放和方向。

每次合并到 main 的完整验证应覆盖：打开 XML → 构建 XML Model → Layoutlib 真实渲染 → Surface 显示 → 选择/拖动/缩放/约束操作 → XML 原子写回 → 增量 Model 更新 → 再次真实渲染 → Undo/Redo。通过真机或 Android Emulator 验证触摸、帧率、内存、生命周期和渲染时序。

### 18.7 当前仓库状态约束

截至本节加入时，仓库已有上游源码镜像和开发计划，但根目录尚未建立 Android Gradle Wrapper、settings.gradle(.kts)、app 模块及可构建 Android 工程。因此，自动化工作流文件可以先建立触发和构建契约，但在 Gradle 工程骨架提交前，不可能真实产出 APK。不得通过空壳 APK、预置旧 APK、伪造成功状态或跳过构建步骤掩盖这一前置条件。第一阶段应先建立最小可运行 Android Compose 应用与 Gradle Wrapper，再让每次 push 的 APK CI 进入真实绿色状态。


---

## 19. Android Gradle 工程骨架与首批源码

### 19.1 已建立的工程基础

- 根工程：`settings.gradle.kts`、根 `build.gradle.kts`、`gradle.properties`。
- 版本目录：`gradle/libs.versions.toml`，固定 AGP、Kotlin、Compose BOM、Activity Compose、测试和协程依赖。
- Gradle Wrapper：Gradle 9.7.0；CI 固定 JDK 21。
- Android 编译环境：compile SDK 37.1、target SDK 36、min SDK 26；Android 字节码目标固定 Java 17。
- Android Gradle Plugin 9.3.1 使用 AGP 内置 Kotlin，不再给 Android 模块重复应用旧的 `org.jetbrains.kotlin.android` 插件；Compose Compiler Plugin 与 Kotlin 版本保持一致。
- 纯 Kotlin 核心模块使用 JDK 21 toolchain，但 Java/Kotlin 输出字节码均固定为 17；Android Library 和 App 由根 Gradle DSL 统一配置。
- GitHub Actions 已适配本仓库 SHA-256 Git object format，并通过稀疏检出只获取构建所需路径。

### 19.2 首批已落地源码

- `core:common`：文档版本号。
- `core:geometry`：Viewport 坐标转换、平移、围绕锚点缩放及单元测试。
- `core:xml:document`：不可变 XML 文档快照和范围替换。
- `core:xml:parser`：平台无关解析器、语法节点和诊断 API 契约；完整增量解析器仍待实现。
- `core:xml:model`：稳定 ID、元素、属性和子节点模型。
- `core:transaction`：带文档版本检查的文本编辑事务。
- `layoutlib:api`：RenderRequest、RenderFrame、ViewInfo 和 LayoutRenderEngine 契约。
- `layoutlib:runtime`：防抖调度、串行渲染、取消旧任务、版本单调检查、丢弃过期帧及失败状态的 LayoutRenderCoordinator；配套协程测试。
- `designer:scene` / `designer:interaction`：Scene 数据结构和平台无关触摸事件语义。
- `designer:surface`：仅显示真实 RenderFrame；像素转 Bitmap 在后台 Dispatcher 执行，未得到真实帧时不生成假画布。
- `ui:theme` / `ui:editor`：Material 3 初始应用工作区。

### 19.3 当前构建验证

GitHub Actions 已成功执行 JDK 21、Gradle 9.7.0、单元测试、Lint 和 Debug APK 构建，且验证了 APK 非空并上传了当前 commit 对应的产物。该验证证明工程骨架可构建，不代表 Layoutlib Bridge 已在 ART 上完成运行，也不代表 Designer Surface 功能已达到上游 parity。

### 19.4 下一步实现顺序

1. 完成 Layoutlib Bridge / Loader / Resources 的 Google Maven 依赖闭包和 ART 可运行性 POC。
2. 在 Android 真机/模拟器完成真实 XML inflate、measure、layout、draw，产出真实像素与 ViewInfo。
3. 迁移上游 NlDesignSurface、ScreenView、Scene、GlassLayer、InteractionHandler 和 LayoutlibSceneManager 的职责与行为。
4. 接入 XML Document/Parser/PSI-Compatible Model 的增量更新和原子事务。
5. 完成 Surface 的选择、框选、Pan/Zoom、尺寸标记、约束锚点、辅助线、拖放和多 Preview。
6. 将 Emulator 真实 XML 编辑—重新渲染—Undo/Redo 流程纳入每次 main 分支 CI。
