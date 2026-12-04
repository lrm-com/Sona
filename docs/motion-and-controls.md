# 动效与控件规范（M3 Expressive）

本文件是 Sona 的动效/控件约定：新增 UI 按此选参数，改动画先查此表。所有数值均已对照
material3 源码 token（`StandardMotionTokens` / `ExpressiveMotionTokens`，v0.14）与
m3.material.io/motion/patterns。

## 1. 页面转场（PageMotion.kt）

| 场景 | 模式 | 参数 |
|---|---|---|
| 顶层平级（首页 ↔ 我的） | **Fade-through**（先出后进，不交叉叠影） | 退出 90ms `emphasizedAccelerate` cubic-bezier(0.3,0,0.8,0.15)；进入延迟 90ms、210ms `emphasizedDecelerate` cubic-bezier(0.05,0.7,0.1,1)，附带 scale 0.92→1。总 300ms |
| 层级钻取（列表→详情等） | **Shared axis X**（同向等距） | 进入 300ms `emphasizedDecelerate`，退出 200ms `emphasizedAccelerate`，进 `+24dp→0`、出 `0→−24dp`（两页同方向、同距离） |

- 方向由 `navForwards` 决定前进/后退，禁止为单个页面另造第三套曲线。
- Fade-through 交接瞬间会露出根底色：顶层两页同底色，属规范行为；**详情页之间一律走
  shared axis**，不要把带阅读底色的页面放进 topLevel。
- `ReadingPaletteAndMotionTest` 固定三段相位（起点全覆盖 / 90ms 交接清空 / 300ms 到位）。

## 2. 弹簧 token（SonaUi）

| token | 值（damping / stiffness） | 用途 |
|---|---|---|
| `expressiveSpatialSpring` | 0.8 / 380 | 大位移、允许轻微生动感：折叠头部 fling、面板级运动 |
| `standardSpatialSpring` | 0.9 / 700 | 克制位移；需要「稳」的场合 |
| `fastSpatialSpring` | 0.6 / 800 | 小而快的部件：药丸展开、菜单 |
| `effectsSpring` | 1.0 / 1600 | 纯淡入淡出/缩放，无位移、不过冲 |

时长档：`motionShortMillis=160 / motionStandardMillis=240 / motionEmphasizedMillis=360`，
交错步长 `staggerStepMillis=28`。页面转场用 tween（规范按时长定义），部件动作用上表弹簧。
**不要在组件里再写裸 `spring(0.82f, 220f)` 之类的魔法数**；歌词的 AMLL 例外见 §4。

## 3. 已定动效落点

- **详情折叠头部 fling**（SharedDetailHeader）：`expressiveSpatialSpring`，目标距离 =
  方向上剩余空间与 `|velocity|`（≈旧 exponentialDecay friction 1 的停止距离）取小，
  保证轻甩只轻推、重甩到位，越界由 `coerce` 兜底。拖拽过程恒 1:1。
- **工具药丸**（PageToolsFab）：从 FAB 一侧 `scaleIn(0.6, origin=右中)` + 淡入
  （`fastSpatialSpring`+`effectsSpring`），**禁止**从屏幕边缘平移进来。
- **播放页**：settle 弹簧与共享封面飞行保持现状（既有约定，不随本表改动）。
- **状态栏着色**：搜索态与多选态同为「整块 `Box(background)` + 内容自 inset」，
  任何新的顶栏早退分支必须同样包背景再 return。

## 4. 歌词动效（AMLL 对齐 · 单次连续 glide）

- 参考 amll-dev/applemusic-like-lyrics `base/spring.ts`：位置弹簧 stiffness 170–220、
  damping = √k × 2.2 ⇒ 比值 ≈ 1.1（**略过阻尼、无过冲**）；seek/间奏用慢参。
- **交错波（自然推进 +1 且「交错滚动」开启时）**：列表先瞬间落位到新锚点，可见各行
  以 `translationY = delta` 保持在换行前的屏幕位置，再按 AMLL `index.ts` 的级联延迟
  依次起弹——**每行比上一行晚 50ms，焦点行之后每步 ×1/1.05 衰减**
  （`LyricMotion.lyricStaggerCascadeDelays`，附单测）；每行弹簧刚度按行距间隔策略取
  （`intervalSpringPolicy`：gap 100–800ms → stiffness 170–220、ratio 恒 1.1）。
  状态挂在父级（`waveActive/waveGeneration/waveDelays`），保证「列表落位」与「行保持」
  同帧发布；拖拽/seek/关页立即 `endWave()` 让各行归位（AMLL `disableStagger` 规则）。
- 其余情况（seek、冷启动、未开交错）保持**持续 glide**——新弹簧以被取消 glide 的
  实时速度为 `initialVelocity` 续接（`PlayerLyricsPage` 的 `glideVelocity`；交错开：
  200/1.1，关：180/0.95），跳转/冷启动直接落位（AMLL `scrollToIndex` 路径）。
- 保留 LazyColumn 作为布局/裁剪层（AMLL 的前缀和+视口裁剪是 DOM 缺虚拟化的补偿）；
  **未**移植其绝对定位整列——如需完全同构可作为后续项。

## 5. 层序与布局规则

- Scaffold 的 bottomBar **画在 content 之上**（androidx Scaffold 注释明确）。因此：
  - 任何要在迷你播放器之上可见的浮层（FAB）必须垫 `bottomBarHeightPx + 16dp`；
  - 详情页浮动按钮叠在 FAB 之上：`bottom = 82dp`（16+56+10）；
  - 中断迷你块（关闭时的触控盾）用 `zIndex` 控制：**关闭中在 Sheet 之上、重开拖拽中
    在 Sheet 之下**——打开时播放页必须永远在最上，杜绝「从迷你底下钻出再突然出现」。
- 页面内容经 `PlaybackInset` 垫高（= 迷你高度），新加页面必须包 `PlaybackInset`。

## 6. 控件规范

- 一律用 material3 组件：`TopAppBar`/`SearchBar`、`PullToRefreshBox`、`Slider`、`Switch`、
  `ModalBottomSheet`/`DropdownMenu`、`Snackbar`、`FloatingActionButton`；进度条统一走
  `SonaCircularProgressIndicator` / `SonaLinearProgressIndicator` 包装（保留波浪进度开关）。
- **分类 Tab 用普通 `TabRow` 是刻意例外**（P5 结论：pill 形态与详情阅读底色冲突），
  不要换成 `SecondaryTabRow`/SegmentedButton。
- 图标一律 `Icons.Rounded.*`；未在本仓出现过、无法在源码确认的图标名禁止直接使用
  （没有本地编译兜底，猜名=编译失败）。
- 颜色策略（Batch 4 起为 **M3 基线全量对齐**）见 `SonaTheme.m3ColorScheme` KDoc：
  完整主题角色 / 基线表面阶梯 / 封面上纯黑白 / error 家族恒为 M3 基线，不新增第五层。
  要点：**accent 容器保留种子彩度**（tonal 按钮/芯片本该有 tint，AMOLED 纯黑画布除外）；
  表面阶梯 = ColorLight/DarkTokens（亮 98/96/94/92/90、暗 6/10/12/17/22）；
  中性族 chroma≤3、outline 族≤16；primary 彩度上限 60；种子收敛为 m3e 的 7 个
  （Purple 默认 / Blue / Green / Coral / Amber / Teal / Mono，标签即英文名）。

## 7. 页面工具（PageToolsFab）契约

- 门禁：无选择上下文且无 `onSort`/`sortMenu`/`onRefresh`/`extraLabel` → 不渲染；
  选择激活时让位给多选顶栏。
- 药丸顺序：排序 → 多选 → 刷新 → **extra（页内专属，如我的页「导入歌单链接」）** → 加入歌单。
- 批量四件套（多选/排序/刷新/加入歌单）归药丸；顶栏 `⋮` 只留页面专属项。

## 8. 详情页内搜索（方案A · 全页态）

- 顶栏搜索图标只负责**进入**（`DetailTopBar(onSearch)`），不再 docked 到标题栏。
- 全页态 = `DetailSearchPage`：M3 `SearchBar`（返回箭头收起、×清词）+ 结果计数行 +
  同一份实时过滤列表；查询存在 overlay `page.filter`，收起后筛选保留、原列表滚动位置
  保留（复用同一 `LazyListState`）。`BackHandler` 先退出搜索态。
- 歌单页与收藏/专辑页均接入；`CompactDetailLayoutTest` 断言不变（标签/语义沿用）。

## 9. 设置列表（m3e list item）与圆角程度

- `SettingRow` = 独立圆角块：半径 `SonaUi.listItemRadius`（28dp × 圆角系数）、
  最小高 72dp、leading 套 40dp 圆形容器（secondaryContainer / onSecondaryContainer 图标色）。
- `SettingsCard` 只做 8dp 间距的透明容器，**分隔线全部移除**（`SettingsCardDivider` 置空）。
- 新设置「圆角程度」：方形 ×0.35 / 圆角 ×1 / 全圆 ×1.6（m3e `scaleR` 语义），
  作用于 `SonaUi` 共享半径（card/control/sheet/expressive/listItem）；
  `artworkShape` 与各组件显式半径（如 FAB r16、药丸 R_FULL）不参与缩放。
  因子由 `SonaTheme` 的 SideEffect 推入 `SonaUi.setShapeScale`。

## 10. FAB 与工具药丸（image-1）

- 间距 10→**12dp**（M3 间距刻度）；药丸圆角 24→**28dp**（R_FULL，与列表块一致）；
  FAB 维持 m3e/M3 规范 56×56 r16。
