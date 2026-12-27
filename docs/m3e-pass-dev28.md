# 1.0.0-dev.28：M3E 收口pass（列表边距 / 顶栏 / 播放页背景 / 涟漪 / Blob / 设置 / 许可）

本文件记录本轮改动的判断依据与**未完成项**，避免下次接手时重复推导。
不要把它当作"已完成"的清单——末尾的"仍未做"是刻意留下的。

## 1. 列表两侧边距：28dp → 20dp

**根因**：`SongRow` 外层 `padding(horizontal = 16.dp)` 叠加内层 12dp，净视觉边距 28dp；
行容器本身透明（靠 `groupedShape` 的圆角区分分组），所以 28dp 里没有任何视觉锚点。
`SongListColumnHeader` 为了对齐写死 28dp，骨架却用 12dp，三处基准各不相同。

**现在的基准**（`SonaUi`）：

| token | 值 | 用途 |
| --- | --- | --- |
| `listGutter` | 8dp | 分组容器到屏幕边 |
| `rowInset` | 12dp | 行内容相对分组容器 |
| `listContentInset` | 20dp | 行内容的实际左边缘，列头/骨架/空态必须用它 |

改任何一处前先确认这三者的关系；新增列表一律用 token，不要写字面量。

## 2. 播放页背景：上取封面色 → 下压黑

参考截图的结构是**顶部是封面主色的暗化版、向下连续掉进纯黑**，不是"底部保留一点封面色"。
旧实现用 `background` 色做遮罩、底部 0.88 alpha，结果整屏是"深灰 + 一点颜色"。

现在：

- 底：`Color.Black`
- 模糊封面：显式 4×5 饱和度矩阵（1.25×），补偿模糊造成的降饱和
- 黑色 scrim：`0.18 → 0.45(40%) → 0.78(72%) → 0.92`，再叠 22% 高度的纯黑收口
- 封面卡片：`shadowElevation = 0`、`SonaUi.shapeOf(SonaUi.radius(34.dp), coverSize)`（随圆角 dial 缩放并夹紧）
- 顶栏底衬：`PlayerHeaderScrim` = 黑 12%

**为什么用黑色而不是 `background`**：`background` 是带色相的深灰，铺到 0.88 会把封面色洗掉，
过渡读起来是"变灰"而不是"变黑"。

## 3. 顶栏 / 状态栏

三种旧写法（详情页渐变 / 播放页透明 / 其余 9 屏裸 `TopAppBar`）收敛为：

- `SonaTopBar`：透明容器 → 随滚动渐变到画布色；`statusBarsPadding` 在底衬**之外**，
  所以状态栏与顶栏是同一层颜色；可选发丝线（`divider`）与标题 morph
- 列表内作为首个 item 的顶栏传 `divider = false`：它会随内容滚走，留线只会留一条毛边
- 需要封面沉浸的屏幕（播放页 / 详情页）继续用自己的 scrim，不套 `SonaTopBar`

首页头部仍随内容滚动（M3E 的 large header 语义），没有改成吸顶。

## 4. 涟漪

- 全局 `LocalRippleConfiguration`：pressed 0.10 / focused 0.10 / hovered 0.08 / dragged 0.16，
  颜色留 `Unspecified`（跟随 `LocalContentColor`），否则画在容器上的组件会一律变 primary
- 列表行保留自绘扩散波（hybrid 方案）：0.12 alpha / 380ms

**两处 `indication = null` 是有意的，不是漏写**：`nameActions` 自绘扩散波，
`PlayerLyricsPage` 由同一个 interaction source 驱动整行按压底色。二者都是自定义 state layer。

## 5. Blob / Morphing

`organicBlobPath` 是唯一的几何来源；`OrganicBlobShape` 让它可以当 clip/Surface 的形状用。

| 位置 | 行为 |
| --- | --- |
| 列表浮动按钮、页面工具 FAB | `pressMorph`：按下圆 → 有机形，spring 回弹 |
| 空态插图（列表空态、页内搜索空态） | `rememberBreatheAmount` 约 4.2s 呼吸 |
| 骨架块 | `organicSkeletonShape` 静态有机圆角（十行占位零动画开销） |
| 歌曲行播放/选中徽标、多选勾选圈 | 状态切换时形变，不再硬切圆圈 |

**硬约束**：blob 只做原地形变，**不参与** MiniPlayer → 播放页的 shared element 转场。
`rememberBreatheAmount` 不用 `rememberInfiniteTransition`，因为后者在省电模式与
"移除动画"下仍会逐帧推进。

## 6. 设置

- 一级入口拆成 外观 / 播放 / 存储 / 歌词 / 显示（原先"播放与存储"一页混五件事）
- 根页加设置搜索：`settingsEntries` 索引（label + keywords + page），按词命中；
  索引在 `LazyColumn` **之前**计算，因为 `LazyListScope` 不是 `@Composable` 作用域
- 外观页加预览卡：五档 tone 角色 + 交替圆角，色板与圆角 dial 的效果不必退出设置才看得到
- 歌词翻译/音译补 subtitle

## 7. 许可

`GPL-3.0-or-later` 从"意图"变成"生效"：LICENSE 补声明段、153 个源文件补 SPDX、
`packaging` 改为 merge 而不是 exclude 依赖的 `META-INF/AL2.0`、
新增 `THIRD_PARTY_NOTICES.md` 与设置 → 关于 → 开源许可页。

`app/src/main/res/raw/license_gpl_3.txt` 与 `third_party_notices.txt` 是根目录文件的**镜像**，
改一个必须同步另一个（README 已注明）。

## 仍未做

1. **设置页二级页切换没有整页滑入转场**，只有顶栏标题 morph；列表内容是原地替换。
2. **每个取值的行内实时预览**只做了外观一张卡；歌词字号/字重仍是数字回显。
3. **圆形按钮尺寸仍有 48/56/64dp 三种**（MiniPlayer、浮动按钮、播放页传输区），未抽成统一 token。
4. **弹层形状**依赖 `sonaShapes.extraLarge`，与 `SonaUi.sheetShape` 是两条路径，未合并。
5. **首页头部**未改吸顶/收缩，仍是随内容滚动的 large header。
6. 本轮**没有编译验证**（沙箱无 Android SDK / Gradle 缓存）：
   `./gradlew :app:assembleDebug`、`:app:testDebugUnitTest` 与真机目视需要在本地跑。
   重点看：播放页背景三档封面（浅色/深色/无封面）、九屏顶栏滚动、列表边距与列头对齐、
   涟漪、blob 手感、设置搜索。
