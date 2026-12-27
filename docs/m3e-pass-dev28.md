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

---

# 第二轮收口（dev.28 之后，同分支）

这一轮针对四条实测反馈：**播放按钮变形、播放页偏色、"正在播放"发黄、背景不像参考图**，
外加"设置项散开""列表还是一叠灰盒子""顶栏只换了底色"。所有改动都在原生 Compose 内完成。

## 1. 有机形状的正确用法（blob）

- 之前的错误：把 `organicBlobPath` 做成 `Modifier.pressMorph` 挂在 FAB / 播放按钮上，
  按下时圆 → 不规则。**方向错了**：M3E 的有机形状是**插画语言**，不是控件形变。
- 现在 `OrganicBlob.kt` 提供 `blobPath(size, variant, morph)` 与
  `BlobVariant { LOBED, SOFT, ANGULAR, PEBBLE }`（瓣数/幅度/相位不同，靠 72 段折线逼近，
  28–152dp 上无肉眼折角）。一幅插画里每块轮廓都不同，避免"复制粘贴感"。
- `EmptyState.kt` 新增 `BlobIllustration`（固定构图：1 大 + 2 中 + 2 小）与
  `SonaEmptyState`。7 处空态原先 4 种实现、6 处只有一行灰字，现已全部统一。
- **纪律**：一屏只有一处插画；主操作按钮（播放/暂停）、FAB、列表行、头像一律规整形状。
  `pressMorph` 已从仓库删除。

## 2. 播放页

- 播放/暂停按钮回到**正圆** 88dp（显式 `shape = CircleShape`），只保留图形切换动画。
- 顶栏不再平涂 12% 黑：那层与背景的竖向渐变交出一条硬边，就是"顶部色差带"。
  现在背景只有**一层**连续遮罩，顶栏透明，文字用纯白 + 极轻投影
  （`onSurfaceVariant` 在白 0.72 叠暖色封面上会泛黄，这是"正在播放"偏色的来源）。
- 遮罩曲线：0.34（状态栏）→ 0.26（标题区露出封面色）→ 0.34 → 0.60 → 0.84 → 0.97，
  底部 26% 再收口纯黑。模糊源 96px → **160px**（96px 放全屏只剩色块，没有结构），
  饱和度补偿 1.25 → 1.20（补太多会让暖色封面整体发黄）。
- 背景做成设置项 `PlayerBackdropStyle { ORGANIC, CLASSIC }`，**默认 ORGANIC（新版）**，
  CLASSIC 是"封面主色平铺 + 底部渐黑"的旧观感。

## 3. 列表去容器

内容列表（我的页歌单/历史、专辑列表）不再用圆角矩形容器：透明底 + `ListRowDivider()`
缩进分隔线，封面保留自身形状。设置页里**携带选中状态**的选项组不走这条，
那里的容器是选中反馈的一部分。

## 4. 顶栏结构

`Home / Mine / Charts / ChartDetail / Recommend / History` 原来把 `SonaTopBar` 放在
`LazyColumn` 的第一个 item 里 —— 列表一滚就钻进状态栏下面。现在统一为
`Column { SonaTopBar(...); LazyColumn(Modifier.weight(1f)) }`（About/Cache/Login/Licenses
早就是这个结构）。首页的自绘大标题 Row 也换成 `SonaTopBar(title, subtitle, actions)`。

## 5. 设置

- 一级入口：**外观 / 播放 / 歌词 / 存储**（原"显示"三项其实都是播放项，已并入播放）。
- 播放页分三组：**播放体验**（背景/倍速/播放模式/沉浸式/波浪进度条/保持亮屏）、
  **音质与音效**、**会员**。
- 倍速从 7 行 `ChoiceRow` 压成**一行 + 离散滑块**（`PlaybackSpeedSlider`，播放页 sheet 与
  设置页共用）。原先它自带一个"倍速"标题，与 `SectionHeader("播放")` 重复。
- 外观预览卡：中文色名、等高色块、圆角跟随当前档位，并摆一组真实控件（按钮/标签/开关）。
- 设置搜索改用 M3 `SearchBar`，并**固定在顶栏下**（不再作为列表首个 item）。

## 6. 弹层

12 处 `ModalBottomSheet` 的 `skipPartiallyExpanded` 混用（3 开 9 关）已统一为 `true`：
这些弹层都是短列表，半展开只会多一次拖动。

## 7. 第三轮：把上一轮的"仍未做"做掉（dev.29）

1. **`DropdownMenu` 全部下线**（全仓 0 处）。新增 `SonaActionSheet` + `SonaActionRow`：
   统一标题、可选副标题、整行 56dp、与设置页共用分组形状。转换点：设置页的播放模式与
   主题色来源、多选工具条的批量操作、页面工具条的排序、详情页 ⋮、以及自写排序弹层。
   理由：手机上下拉菜单贴着图标按钮弹出，被屏幕边缘挤成窄条，一行只有光秃秃的文字。
2. **`AlertDialog` 长内容**：协议 / 隐私政策（整篇法律文本）从对话框改为底部弹层，
   正文区 460dp 可滚动。`FullName`（显示完整名称）保留对话框——它是短内容 + 复制操作，
   属于 dialog 的正常用法。
3. **图标尺寸刻度**：`SonaUi.iconSizeInline/Default/Large/Transport/Hero`（18/24/28/36/52）。
   已应用：播放页传输图标、播放/暂停主图标、播放页次级控制。
4. **时长刻度**：`SonaUi.motionInstant/Micro/Subtle/Short/Quick/Settle/Standard/Emphasized`
   （100/120/140/160/180/220/240/360）。全仓 `tween(字面量)` 已换成 token，**数值不变**，
   只是集中到一处；剩一个 `tween(90)` 属于一次性微调。
5. **顶栏高度**：详情页顶栏与多选工具条原来是 `expandedHeight = 56.dp`，而 `SonaTopBar`
   与播放页顶栏是 M3 默认 64dp —— 进出详情页、进入多选时内容会跳一档。现已统一 64dp。
   （详情页顶栏仍是"封面沉浸"覆盖层，不并入 `Column + weight` 结构：那是这一屏的刻意设计。）

## 仍未做

1. 详情页顶栏与 `SonaTopBar` 仍是两个实现（沉浸覆盖 vs 固定栏），只是高度/字号/颜色策略已对齐。
2. `SegmentedButton` 未用于任何"四选一"（播放模式仍是弹层里的 `ChoiceRow`）。
3. 图标 token 只应用到播放页。其余站点大多本来就在刻度上（18/24/28），少数 20/22/26
   落在两档之间。**试过脚本化全量替换并已回滚**：按「Icon( 括号内 4dp 就近归一」的规则
   扫了 17 个文件，把 MusicComponents 里 140dp 的骨架块也当成图标改成了 52dp —— 没有编译
   与真机，这种尺寸迁移的风险大于收益。下一轮请按行人工改，别写批量正则。
4. 本轮仍未编译验证（沙箱无 Android SDK / Gradle）；真机重点看：播放页三种封面下的
   顶栏可读性、切换背景风格、空态插画构图、我的页列表分隔线、设置页分组与搜索框、
   各弹层的标题与行高、多选工具条与详情页 ⋮ 的弹层。
