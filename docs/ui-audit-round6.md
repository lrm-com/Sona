# 第六轮诊断：以 m3e-canvas 为基准逐项比对

> 基准：<https://lnkiai.github.io/m3e-canvas/>（MIT，源码 `lnkiai/m3e-canvas`，
> 用 TypeScript 按 Material 3 Expressive 规范逐部件实现，含 `lib/tokens.ts` 的完整规格表）。
> 下面每条都标了**对方出处**与**我们的位置**，可直接核对。

---

## 0. 先说结论

「还是不像 M3E」不是缺润色，是**三件结构性的事**：

1. **上一轮我按 YunX/Auxio 把两处规格改反了**（分组圆角、设置行图标底）。canvas 的规范是
   分组圆角 **28/8 + 缝 3dp**、列表项图标 **40dp 圆底 + 22dp 图标**。我改成了 16/2 和裸 24dp 图标。
2. **缺 M3E 的「尺寸体系」**：M3E 的按钮是 **56dp 高、24dp 图标、16sp 标签**（五档 32/40/56/96/136），
   我们全量是 M3 古典的 40dp 默认按钮 + 手写 48/52。这一条最直观地决定「像不像 M3E」。
3. **缺 M3E 的签名动效**：7 形状 morph 的 loading indicator（我们 42 处是标准圆环）、
   `cubic-bezier(0.2,0,0,1)` / `(0.32,0.72,0,1)` 曲线族与 120/160/240/340ms 节奏（我们页面用弹簧）。

---

## 1. 自我修正：上一轮改错的两处

### 1.1 分组圆角：16/2 ❌ → 28/8 ✅

`lib/tokens.ts:116-118`

```ts
export const GAP = 3;        // connected group spacing
export const R_FULL = 28;    // outer corner of a connected run
export const R_INNER = 8;    // inner corner when connected (M3 small)
```

`listItem` 的 `connect` 明确写着 `{ axis: "y", outer: R_FULL, inner: R_INNER }`（`tokens.ts:1178`）。

| | canvas | 我们（第五轮后） | 我们（第五轮前） |
|---|---|---|---|
| 组外侧 | **28dp** | 16dp ❌ | 28dp ✅ |
| 组内侧 | **8dp** | 2dp ❌ | 8dp ✅ |
| 行缝 | **3dp** | 2dp | 2dp |
| Card 圆角 | **20dp**（`tokens.ts:1140`） | 16dp ❌ | 20dp ✅ |

第五轮我引用 YunX（16/2）与 Auxio（`m3_shape_corners_large`=16）把值改小了，并写了
「28dp 属 sheet 档」的注释 —— 那条注释是错的：**连接组的外圈就是 28dp**，28dp 同时也是
sheet / dialog / FAB / search bar(pill) 的值，两者并不冲突。

### 1.2 设置行图标：裸图标 ❌ → 40dp 色底圆 ✅

`components/M3Node.tsx:1057-1080`（listItem 渲染，`iconFill` 默认 `primaryContainer`）：

```tsx
<div style={{ display:"flex", alignItems:"center", gap:16, padding:"0 16px", height:"100%" }}>
  <div style={{ width:40, height:40, borderRadius:20, background:p.primaryContainer, ... }}>
    <Icon name={item.icon} size={22} />
  </div>
  <div style={{ flex:1 }}>
    <div style={{ fontSize:16 }}>label</div>
    <div style={{ fontSize:13, color:p.onSurfaceVariant }}>supporting</div>
  </div>
  {item.icon2 && <Icon name={item.icon2} size={22} color={p.onSurfaceVariant} />}
</div>
```

也就是说：**40dp 圆形 `primaryContainer` 底、22dp 图标、图标-文字 16dp、标题 16sp、副标题 13sp、
尾随图标 22dp**。这正是我们第五轮之前的样子（40dp 圆底 + `onPrimaryContainer`），
我按「M3 设置列表从不给图标加容器」把它删了 —— 那句话对 Material 3 的基础列表成立，
但对 **M3E 带图标的列表项**是错的，canvas 默认就是色底圆。

---

## 2. 尺寸体系对照（这是我们最大的缺口）

### 2.1 按钮

`tokens.ts:12-18`

| 档 | 高 | 横向内边距 | 图标 | 标签字号 |
|---|---|---|---|---|
| XS | 32 | 12 | 20 | 14 |
| S | 40 | 16 | 20 | 14 |
| **M（默认）** | **56** | **24** | **24** | **16** |
| L | 96 | 48 | 32 | 24 |
| XL | 136 | 64 | 40 | 32 |

我们：`FilledTonalButton` / `Button` / `TextButton` 全量走 Compose M3 默认（**40dp 高**），
另有 7 处 `FilledTonalButton` + 手写高度（`OnboardingScreen.kt:230` 52dp、
`PlaylistDetailScreen.kt:170/220` 48dp、`SongActionSheet.kt:110` 48dp …）。

→ 全 App 的主行动按钮**比 M3E 矮 16dp**，且高度有 40/48/52 三种。这就是"看起来更古典"的主因。

### 2.2 其它部件（canvas vs 我们）

| 部件 | canvas | 我们 | 结论 |
|---|---|---|---|
| Icon Button | 48×48，r=24 | Compose 默认 40dp | 偏小 |
| Chip | 32/40/56 | Compose 默认 32 | 无高档位（我们几乎没用 chip） |
| FAB | 40/56/96（扩展 56/80/96） | `SmallFloatingActionButton`+默认 FAB | 分散 |
| List Item | **h=72**、padding `0 16`、gap 16 | 歌曲行 72 ✅ / 设置行 ≈68（我改的 12dp 垂直内边距） | 设置行矮了 |
| Card | r=20 | 16 ❌ | 见 1.1 |
| Dialog | r=28，padding 24，标题 24 | M3 默认（28/24） ✅ | — |
| Bottom Sheet | r=28（仅上两角） | `sheetShape` 28 ✅ | — |
| Search Bar | h=56，r=28（pill） | M3 `SearchBar`（56 + full） ✅ | — |
| Top App Bar | **64 / 112 / 152**，标题 22/24/28 | 只有 64 一档 | 缺 medium/large |
| 内容边距 | `PHONE_MARGIN = 16` | `listContentInset = 16` ✅ | 对了 |

---

## 3. 动效对照

### 3.1 canvas 的曲线与时长

| 用途 | 值 | 出处 |
|---|---|---|
| 标准曲线（状态、淡入淡出） | `cubic-bezier(0.2, 0, 0, 1)` | `tokens.ts:129` |
| Expressive 空间曲线（位置/尺寸/圆角） | `cubic-bezier(0.32, 0.72, 0, 1)` | `globals.css:188-195` |
| 尺寸变化（settle） | **340ms** | `tokens.ts:128` |
| 位置/几何 | **240ms** | `globals.css:188` |
| 圆角 | 220ms | `globals.css:117` |
| 反馈（按压/hover） | 120 / 140 / 160ms | `globals.css:70/80/613` |
| 长入场 | 420 / 700ms | `globals.css:288` |

### 3.2 我们

`PageMotion.kt` 走 `MotionScheme.expressive()` 弹簧（第五轮从 YunX 搬来），
`SonaUi` 有时长刻度 100–360ms；**没有 expressive 空间曲线**，也没有 240/340ms 这两个
"几何专档"。弹簧与曲线在观感上差别明显：曲线是匀速收尾的"贴合"，弹簧有回弹"甩"。

两者都是合法的 M3E（Compose 官方用 spring），但**你选的基准是 canvas**，那里是曲线族。

### 3.3 M3E 签名动效：loading indicator（我们完全没有）

`lib/shapes.ts:1-24` + `components/Loading.tsx:210-217`：

- 7 个形状按序 morph：`SOFT_BURST → COOKIE_9 → PENTAGON → PILL → SUNNY → COOKIE_4 → OVAL`
- 旋转 `1332ms`/圈，`5` 圈一个循环；基准角 `286°`，每次跳变 `290°`
- 线性条变体：波长 40、振幅 3、40px/s、周期 1800ms

我们：**42 处** `CircularProgressIndicator`（含 `SonaCircularProgressIndicator` 封装），
即 M3 古典圆环。这一条是「M3E 感」最容易被感知的缺失：M3E 的加载是**会变形的块**。

---

## 4. 还缺的 M3E 语言（可选/后续）

1. **Shape morph on press**：canvas 的按钮/瓦片按压是 `scale(0.94)` + 120ms（`globals.css:69-76`）；
   M3E 规范里按钮还有"按下时圆角收小"的形状变化。我们现在只有涟漪。
2. **Split button / FAB menu / Toolbar**（`tokens.ts:73-83`、`1539`）：M3E 新增的容器类组件，
   我们一个都没有（加入歌单/排序其实很适合 split button）。
3. **Expressive slider**：粗轨道 + 端点把手 + 值气泡；我们的滑块仍是 M3 基础款。
4. **Button group / connected run（横向）**：`connect: { axis: "x", outer: 28, inner: 8 }`
   用于分段按钮 —— 我们的 `PillChoiceRow` 是自己写的胶囊。

---

## 5. 改造方案（R6，按收益/风险排序）

| 编号 | 内容 | 风险 | 收益 |
|---|---|---|---|
| **R6-1** | 形状回归：分组 **28/8 + 缝 3**、`cardRadius` **20**、`listItemRadius` **28**；补 dialog 28 / iconButton 24 常量 | 低（纯 token） | 高（直接纠正上轮的反向改动） |
| **R6-2** | 列表/设置行回到 canvas 规格：**行高 72**、**40dp 圆底 + 22dp 图标**、图标-文字 16、标题 16sp、副标题 13sp、尾随 22dp | 低 | 高 |
| **R6-3** | 按钮尺寸体系：新增 `SonaButton`（默认 h56/padX24/gap8/icon24/label16）与 `SonaIconButton`(48)；主行动按钮迁移，删掉手写 48/52 | 中（90 处调用需分批） | 最高 |
| **R6-4** | M3E loading indicator：实现 morph（先做 4 形态精简版：soft burst ↔ cookie ↔ pill ↔ oval），替换高频 10 处加载位 | 中高（新组件 + 自绘路径） | 高（最像 M3E 的细节） |
| **R6-5** | 动效曲线族：加 `standard`/`expressiveSpatial` 两条曲线与 120/160/220/240/340 刻度；页面转场从弹簧改回曲线（与 canvas 一致），弹簧只留给手势 | 中 | 中高 |
| **R6-6** | Top App Bar 三档：首页用 large(152)/折叠到 small(64)，详情页保持 small | 中 | 中 |
| **R6-7** | 按压反馈：列表行/卡片 `scale 0.98` + 120ms；按钮 shape morph（28→12 按下） | 中 | 中（但你可能不接受形变，见待定） |

---

## 6. 已定稿（2026-12-26 用户拍板）与落地情况

| 决策 | 结论 | 状态 |
|---|---|---|
| 形状 | 分组 **28/8/缝 3**、Card **20**、ListItem 28 | ✅ R6-1 |
| 列表行图标 | 恢复 **40dp 圆形 `primaryContainer` 底+22dp 图标**，行高 72 | ✅ R6-2 |
| 按钮 | 主行动 **全部 56dp**（M3E medium），新增 `SonaButton`/`SonaIconButton` | ✅ R6-3（主行动已迁，其余紧凑处仍用 M3 默认 40，见下） |
| 曲线族 | 页面/组件动效回到 canvas 曲线（120/160/220/240/340ms） | ✅ R6-5 |
| 按压手感 | 行/瓦片 `scale 0.96`、按钮 `scale 0.94`，120ms | ✅ R6-7 |
| Loading | M3E「会变形的块」简化版（blob 0.08↔1 + 1332ms 自转） | ✅ R6-4（简化版） |
| 顶栏三档 | **64 / 112 / 152**（`SonaTopBarSize`），首页 LARGE 随滚动折叠 | ✅ R6-6 |
| 7 形状 loading | SOFT_BURST→…→OVAL 逐点插值 + 1332ms×5 自转 | ✅ R6-4 完整版 |
| blob 动画 | 播放中轮廓 0.86↔1 呼吸（5.2s），不再定住 | ✅ |

### 第十次补做（"一次性完成"）

| 项 | 实现 | 位置 |
|---|---|---|
| Top App Bar 三档 | `SonaTopBarSize.SMALL/MEDIUM/LARGE` = 64/112/152，标题 22/24/28；非 SMALL 档在图标行下方多一条大标题，随 `scrollProgress` 收拢到 0；首页用 LARGE（滚动 88dp 折叠） | `components/SonaTopBar.kt`、`screens/HomeScreen.kt` |
| 7 形状 morph loading | 参数化生成 7 形状（星形/多边形/超椭圆/胶囊），共享 120 个角度采样点做逐点插值；1332ms×5 自转 | `components/SonaLoadingIndicator.kt` |
| Split button | 主段 + 2dp 发丝缝 + 箭头段（52dp）；歌单详情的「播放」用它，箭头展开排序 | `components/SonaButtons.kt`、`screens/PlaylistDetailScreen.kt` |
| Expressive slider | 12dp 粗轨道 + 4×28dp 竖条把手，走 `Slider(thumb=,track=)` 槽位（保住手势与无障碍） | `components/SonaSlider.kt`；用于倍速与缓存上限 |
| Button group | 横向连接组（外 28 / 内 8 / 缝 3）替换 `PillChoiceRow` 的独立胶囊 | `components/SonaButtons.kt`、`screens/SettingsScreen.kt` |
| FAB menu 反馈 | 展开时 FAB 图标 0→45°、240ms 空间曲线 | `components/SongSelectionToolbar.kt` |

### 仍未做

1. **完整官方 path 的 loading**：现在 7 形状是参数化重建（视觉与节拍对，但不是官方那 7 条
   SVG path 的逐点轨迹）。要 1:1 还原，把 `shapes.ts` 的 path 采样成 180 点数组替换
   `shapePointAt` 即可，绘制与动画不用动。
2. **按钮档位只迁了主行动**：内联的紧凑按钮仍是 M3 默认 40dp。
3. 本轮仍未编译验证（沙箱无 Android SDK）。真机重点：大标题折叠的手感、
   7 形状 loading 在 32dp 下是否可辨、split button 的 2dp 缝在浅色封面上的对比度、
   连接组在窄屏下的文字换行。

---

## 7. 已知限制

- canvas 是 Web 实现，像素值以 CSS px 表达；Android 上按 dp 1:1 对应（该站作者也是这么标的：
  手机画布按 Pixel 类机型 412×892dp）。
- 它的动效用 CSS transition/animation，Compose 侧要么照抄 cubic-bezier（`CubicBezierEasing`），
  要么用等效弹簧 —— 需要你选一种，混用会不一致。
- 沙箱无 Android SDK / Gradle，本轮仍是**只分析不改码**。
