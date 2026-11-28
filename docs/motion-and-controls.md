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

## 4. 歌词动效（AMLL 对齐，两阶段）

- 参考 amll-dev/applemusic-like-lyrics `base/spring.ts`：位置弹簧 stiffness 170–220、
  damping = √k × 2.2 ⇒ 比值 ≈ 1.1（**略过阻尼、无过冲**）；seek/间奏用慢参。
- 已落地（第一步）：跟随/尺寸弹簧 = 1.1/200，行波回弹 = 1.1/220；**交错波只在自然推进
  （activeIndex +1）时触发**，seek/跳转直接 snap（对应 AMLL `disableStagger` 规则）。
- 第二步（待验收后）：整列单一连续位置弹簧 + 交错只作用于行内位移。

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
- 颜色四层策略见 `SonaTheme.m3ColorScheme` KDoc：完整主题角色 / 低彩度表面 /
  封面上纯黑白 / error 家族恒为 M3 基线（保证可识别性），不新增第五层。

## 7. 页面工具（PageToolsFab）契约

- 门禁：无选择上下文且无 `onSort`/`sortMenu`/`onRefresh`/`extraLabel` → 不渲染；
  选择激活时让位给多选顶栏。
- 药丸顺序：排序 → 多选 → 刷新 → **extra（页内专属，如我的页「导入歌单链接」）** → 加入歌单。
- 批量四件套（多选/排序/刷新/加入歌单）归药丸；顶栏 `⋮` 只留页面专属项。
