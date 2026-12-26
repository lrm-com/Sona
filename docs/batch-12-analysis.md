# 第 12 批 12 项：根因分析与实施方案（先分析、未改代码）

本文只做分析：每项给出**现象 → 根因（文件:行）→ 方案 → 风险 → 验证**。
基线：`arena/286ee85e-sona` @ `64b7e4a`（= PR #9），M3 `1.4.0-alpha17`，
`versionCode 25 / 1.0.0-dev.25`。本地无 JVM/Android SDK，验证只能靠 CI 注释回读。

参考实现已在本地核对（只读、不入库）：
- Auxio `SelectionFragment` / `ListFragment` / `SelectionIndicatorAdapter` / `CoverView`
  / `toolbar_selection.xml` / `selection.xml` / `sel_item_activated_bg.xml`
- m3e-canvas `components/ColorPanel.tsx`（模板/自定义两段式配色页）

---

## 1. 逐字歌词：下行被上行压过 / 重叠（image-10）

### 现象
截图里三行文字（日语原句、下一句日语、以及中文翻译）在纵向互相叠死，
行距被压到小于字高，模糊层也跟着叠。

### 根因（三条叠加，都在 `PlayerLyricsPage.kt`）
1. **交错波用纯 transform 位移，不占布局空间**（L330–L390）。
   每行的视觉位置 = `layoutOffset + (hold - liveOffset) * (1 - waveAnim)`。
   `graphicsLayer.translationY` 只改绘制，**不 reserve** 任何高度，所以"行被钉住"
   期间，它在列表里的布局位已经被下一帧的滚动挪走，而行又被画回原位 ——
   同一屏上相邻两行的**绘制矩形可以重叠**，LazyColumn 不会阻止。
2. **`waveHolds` 只覆盖捕获那一刻可见的 index**（L259–L268 的 `before` map）。
   滚动过程中**新挂载**的行（从视口底部涌入、或本来在屏外）没有 hold 条目，
   `translation = 0` → 它们立刻落到**新**布局位（更靠上），而它们下面的行还在
   hold 的**旧**位（更靠下）。于是新行"穿进"被抓住的行里 —— 这就是"下行被上行压过"。
3. **`animateContentSize` 挂在最外层**（L393–L400）。上一批为修"被原位置裁切"把它
   从内层挪到了外层，代价是：行在 hold 期间尺寸仍在动画（译文/音译
   `AnimatedVisibility` 的 `expandVertically` 也在同一帧改高度），
   视觉行高与布局行高每一步都不一致，重叠被放大。
   同时 `itemsIndexed` 用 `spacedBy(4.dp)` + `heightIn(min = 48.dp)`，
   48dp 在 40sp 歌词下本来就小于一行字高，hold 一旦错位就是硬重叠。

### 方案
**A（本轮要做，低风险）在波次里保证"单调不重叠"**
- `waveHolds` 改成按**可见 index 连续区间**捕获：捕获时若 `before` 的 key 不连续，
  用 `listState.layoutInfo.visibleItemsInfo` 的 `index to offset` 全量补齐（它本来就是全量），
  并对捕获后**新出现**的 index 做"补 hold"：首次进入 layout 且 `waveActive` 时，
  令 `hold = liveOffset + (已释放行累计位移)`，即与它上方最近被 hold 行的相对位置保持一致，
  而不是 0。
- 在 `graphicsLayer` 里对 translation 做**夹紧**：设本行布局 top 为 `liveOffset`、
  上方行为的绘制 bottom 为 `prevBottomDraw`，则
  `translation = translation.coerceAtMost(prevBottomDraw - liveOffset - gapPx - minGap)`；
  下方同理。这一条是"无论如何都重叠不了"的兜底（O(visible) 每帧，只需 2 次查表）。
- `animateContentSize` 的 spring 在 `waveActive` 时降级为 `snap()`（波次期间不跑尺寸动画），
  波次结束再恢复 —— 让布局高度在波次内**恒定**，位移计算才可信。
- `spacedBy(4.dp)` 保持；把 `heightIn(min = 48.dp)` 的最小值改为
  `(lyricFontSize * 1.2).sp` 换算的 dp，避免大字号下行高小于字高。

**B（下一步评估，AMLL 同构，彻底消除）** 放弃 LazyColumn 的"布局即位置"，
用 `Layout` 自绘：全部行测量一次，每行一个 `Animatable<Float>` 的 y 位置，
`place()` 时 `y = monotonic(y[i-1] + h[i-1] + gap)`；滚动只是一个整体 offset。
这样位置是显式的、可夹紧的，重叠在构造上不可能。代价：自己做裁剪/复用/无障碍/
点击命中，`player-lyrics` 的 5 个测试（PlayerLayoutTest、VisualRefinementTest、
PlayerDeviceTest）要逐个复核。**本轮先 A，A 的 CI 通过后再单独立项做 B。**

### 风险
- 夹紧逻辑引入"某行被卡住不再动"（若 `prevBottomDraw` 取到过期值）。
  → 夹紧量只在 `waveActive` 时生效，且以"布局顺序"为唯一依据，不读 draw 缓存。
- 波次期间 `snap()` 尺寸会让"当前行出现译文"时突跳一格。
  → 只对**非活跃行** snap，活跃行保留 spring。

### 验证
- 单测（Robolectric，确定性）：构造 30 行歌词 + 手动推进 `mainClock`，
  逐帧断言任意相邻两行的 `boundsInRoot` 不相交（`prev.bottom <= next.top + 1f`），
  分别在 `lyricStaggeredScroll = true / false`、字号 24 / 40 下各跑一遍。
  这是首次给"交错波"建可回归的几何断言，比截图可靠。
- 设备测试 `PlayerDeviceTest` 只看不回归（API 36 的既有失败与本项无关）。

---

## 2. 设置分页

### 现状
`SettingsScreen.kt` 是**一个** 1109 行的 `LazyColumn`，四段：外观（163）/播放与存储（374）/
歌词与媒体显示（454）/关于（579）。四段各自一个 `SettingsCard`。

### 方案（Auxio 的 root → 子页模型）
- 新建枚举 `SettingsPage { ROOT, APPEARANCE, PLAYBACK, LYRICS, ABOUT_ENTRY? }`，
  作为 `SonaApp` 覆盖层栈里的一层：`OverlayScreen.SETTINGS` 保留为 root，
  新增 `OverlayScreen.SETTINGS_APPEARANCE / SETTINGS_PLAYBACK / SETTINGS_LYRICS`。
  代价最小，复用现成的 `navigateTo/navigateBack` 与页面转场。
- `SettingsPage`（root）只留四行导航 + 「关于 Sona」入口（保持现状的 About 独立页）：
  每行 48–72dp、右侧 `ChevronRight` + 一句"当前值"摘要
  （如"系统 · 圆角"、"24 sp · 逐字高亮"），与 Auxio `preferences_root.xml` 一致。
- 四个子页共用一个新的 `SettingsScaffold(title, onBack) { ... }`，
  各自仍然是 `SettingsCard` 分组（本项只做拆分，不做第 5 项的形状修复）。
- root 页的 `testTag("settings-list")` **保留**（`AppNavigationSeekTest.aboutIsASeparatePage…`
  依赖它 + 依赖能滚到"版本、项目与组件信息"）。

### 风险
- `AppNavigationSeekTest` 里"设置 → 滚到关于行 → 点进关于"的路径要改：
  关于行仍在 root 页最末，滚动仍可用 → 期望**不改测试**，但要实测能滚到。
- 子页返回：`navigateBack` 要回到 SETTINGS 而不是 MINE；
  现有栈是 `PageEntry` 列表，新增层级需确认 `pop` 语义（应为栈式，返回一层即可）。
- 状态：音质/音效 `ModalBottomSheet` 的状态在子页内 `remember`，切页会重建 →
  把 `showQualitySheet/showEffectSheet` 提到子页顶层（本来就在），无跨页状态。

### 验证
- 新单测：root 页点"外观"→ 出现"显示模式与圆角"→ 返回 → 回到 root；
  四个子页各有一条 assert 关键行存在。`About` 路径保持绿。

---

## 3. 手动配色 → m3e-canvas 式向下展开的配色页

### 现状
"色彩方案"行右侧用 `Popup` 锚在该行**宽度内**（`anchorWidth` + `IntOffset(0, seedAnchorHeight)`，
L300–L368），内容 `SeedThemeSheet`：`heightIn(max = 360.dp)` 的滚动列表 +
预设行 + "自定义"行（展开后是 HEX 输入 + 8 色点）+ 取消/确定。
问题：弹层被行宽夹死、右侧色带被压、深色下 `surfaceContainerHighest` 与行同层、
"确定"在小屏 + 大字号下会被挤出（注释里自己也写了）。

### 方案（对照 `m3e-canvas/components/ColorPanel.tsx`）
- 换成 `ModalBottomSheet`（`skipPartiallyExpanded = false`，约 55% 起步、可上拉全屏），
  即"向下展开"的调色板页，而不是锚定气泡。
- 结构（自上而下）：
  1. 标题 + 说明；2. `SegmentedButton`（`Segmented` 的 M3 对应物）两段：
     **模板 / 自定义**，与 m3e 的 `templates | custom` 完全对应；
  3. 模板段：每行 48–56dp —— 左侧 34dp 双色对角圆 + 名称，右侧**叠压 5 档色阶带**
     （18dp 圆、-6dp 叠压，与 m3e `Swatches` 的 20dp/-7px 同构），
     选中行铺 `secondaryContainer` + 勾；
  4. 自定义段：种子色圆（点开取色器/HEX）+ 8 个快捷色点（26dp，选中外描边 2dp）
     + 一句说明 + 可折叠"细调"（可选：primary / primaryContainer / secondaryContainer /
     tertiaryContainer / surfaceContainerHigh 五个角色，本轮**不做**，避免超范围）；
  5. 底部只留一个"完成"（点外部也可关）。
- **即时生效**：m3e 是实时改主题。现在的 draft（`draftSeed`/`draftCustomSeed`）+ 确定
  要撤掉 —— 那套 draft 还带来一个隐性 bug：`onCustomSeed` 在输入每个合法 HEX 时
  就写回 `settings.customSeedArgb`（L822），所谓"草稿"根本不存在，取消也不会回滚。
  改成直接 `onUpdate`，与设置里其它开关一致。

### 风险
- 即时生效意味着主题色会在用户滑动/输入时反复重算 `m3ColorScheme`。
  现有 `SonaTheme` 用 `remember(palette…)` + `animateColorScheme(350ms)`，
  连续输入 HEX 会连续打断动画 —— 对策：HEX 只在 `onBlur` / 输入合法且 300ms 内无新输入时提交
  （`snapshotFlow` + `debounce`），色点与模板行点击立即提交。
- 去掉取消后，误触无法回退 → 顶栏放一个"重置"文本按钮（回到默认紫）。

### 验证
- 单测：打开配色 sheet → 切"自定义" → 输入 `#0B57D0` → `settings.customSeedArgb` 变化、
  `themeColorSource` 变 MANUAL；切回"模板"→ 选一行 → `customSeedArgb` 变 null。

---

## 4. 主题色预览圆点在非手动来源下显示"过期的手动色"

### 根因
两处同样的写法，都只看手动种子，不看 `themeColorSource`：
- 设置页"主题色"行，22dp 圆点：`Color(settings.customSeedArgb ?: settings.seedTheme.argb)`
  （`SettingsScreen.kt` L203–L212）；
- "色彩方案"行，同样 22dp 圆点（L269–L281）。

只要用户选过手动色，之后切到"跟随封面 / 跟随系统"，圆点仍然显示手动那个颜色 ——
与真实生效的 scheme 不一致。而 `SonaTheme`（L47–L55）的真实取值顺序是
MONET → 动态色；COVER 且抽到了封面种子 → 封面色；否则 → `customSeedArgb ?: seedTheme`。

### 方案
- 预览色**永远取真实生效的 primary**：`MaterialTheme.colorScheme.primary`。
  因为 `SonaTheme` 已经把 source 解析完并套了 `globalSurfaceScheme`，
  primary 就是用户看到的强调色；MANUAL 时它正好等于种子派生色，不会退化。
- 副标题同步（已有 `when (activeColorSource)`，保留）+ 在 COVER 未抽到色时
  显示"等待当前歌曲封面"。需要把"是否已抽到封面种子"下传：
  最小改动是 `SonaTheme` 已经把 `LocalCoverThemeSeed` 提供出来（L88–L90），
  在设置页读 `LocalCoverThemeSeed.current != null` 即可，**不必**改 SonaApp 签名。
- 第 3 项的配色页顶部也放一个"当前生效色"三联（primary / primaryContainer / tertiary），
  避免"我改了但看不出改了哪"。

### 风险
- `LocalCoverThemeSeed` 是 `internal staticCompositionLocalOf`，设置页同 module 可用；
  没有 UI 上的额外重组成本（它只在 `SonaApp` 层提供）。
- 若某天 `globalSurfaceScheme` 改了 primary 的推导，圆点会自动跟随 —— 这是想要的行为。

### 验证
- 单测：`themeColorSource = MANUAL, customSeedArgb = 0xFF0B57D0` 时圆点语义值等于该色；
  切到 `COVER` 且无封面种子时圆点等于预设种子派生色（不再是 `#0B57D0`）。
  用 `hasAnyAncestor`/`SemanticsProperties` 取不到颜色时，改为把颜色写进
  `contentDescription`（"当前主题色 #RRGGBB"，也顺带补了无障碍）。

---

## 5. 设置列表"双层圆角矩形"（image-11）+ 大字号胶囊溢出

### 根因
`SettingsCard`（L735–L751）做了三件事叠在一起：
1. `clip(SonaUi.shapeOf(SonaUi.radius(30.dp)))` + `background(surfaceContainerLow)` → 第一层圆角矩形；
2. `padding(horizontal = 4.dp, vertical = 6.dp)` 之后的行**自己又是**
   `clip(SonaUi.groupedShape(position))` + `background(surfaceContainerHigh)` → 第二层圆角矩形；
3. `SonaUi.groupedShape` 的外圈半径是 `28dp * scale`，与底板的 `30dp * scale` 只差 2dp，
   两层的圆角在四角几乎重合但不相等，于是读起来就是"一个圆角框套另一个圆角框"。

image-11 里还能看到：`PillChoiceRow` 的胶囊在 1.8× 字号下右侧越界/被裁 ——
`heightIn(min = 36.dp)` + `maxLines = 1` + `weight(1f)` 等分，
字体放大后 `labelLarge` 撑破 36dp 且文字水平溢出。

### 方案
- **去掉底板这一层**：`SettingsCard` 改成纯排版容器 ——
  `Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)`
  + `CompositionLocalProvider(LocalGroupRowInset provides 0.dp)`，
  **不再** clip / background / 内 padding(4,6)。
  组的层次交给"画布 `background` → 行 `surfaceContainerHigh`"两级 tonal 差，
  这也正是 m3e 与 Auxio 的做法（一层圆角，靠间距分组）。
- 行与行之间保留 `SonaUi.groupedItemGap / 2`（2dp 视觉缝）——
  `SettingRow` 已经自带，不用改。
- 组与组之间靠 `SectionHeader` + `vertical = 6.dp` 的呼吸，不需要额外分隔线。
- **大字号**：
  - `PillChoiceRow`：`heightIn(min = 48.dp)`（M3 最小可点高度），
    `maxLines = 2`，`overflow = Ellipsis`，`padding(horizontal = 12.dp, vertical = 8.dp)`；
    并给外层 `FlowRow`（2 项/行）在 `fontScale >= 1.5` 时退化为"每行 1 个"，
    彻底避免 3 个胶囊在一行里被压成省略号。
  - `SeedOptionRow` / `ChoiceRow` 的行高已是 `heightIn(min=56.dp)` 且两行文本，无需改。
- 顺带修 `SettingRow` 的注释与实现不一致（注释写"底板相对行外扩 4dp"，
  改动后该注释要删掉，避免下一个人又加回来）。

### 风险
- 去掉底板后，`LocalGroupRowInset = 0.dp` 的语义由谁提供？
  → 仍由 `SettingsCard` 提供（只是不再画背景），`SongRow` 等裸列表不受影响。
- 深色 + AMOLED 下"画布 `background` 与行 `surfaceContainerHigh`"的对比是否够：
  AMOLED 时 background = 纯黑、High ≈ 17 tone，对比足够（现有 `OnboardingScreen`
  用的就是这套组合）。
- 视觉回归只能靠截图：需要一台 1.0× 与 1.8× 字号的对照截图，本轮至少保证
  1.8× 下无越界（单测断言胶囊 `boundsInRoot.right <= 屏宽`）。

### 验证
- 单测：`SonaUi.setShapeScale(1.6f)` + `Density(density, 1.8f)` 渲染外观组，
  断言 (a) 不存在"底板圆角"节点（用一个 `testTag("settings-group-plate")` 显式否定断言，
  或者直接断言 `SettingsCard` 不再有 background —— 用截图无关的语义 tag）；
  (b) 四个胶囊的右边界都在父容器内。

---

## 6. 封面"收藏歌单"按钮：回到两周前的 Apple Music 样式

### 根因
`CollectionGlassButton`（L227–L277）是 `2243316`（12-05）引入的：
半透明白底 `White.copy(alpha = 0.16/0.26)` + 收藏态 1dp 白色描边 + 药丸裁剪。
在封面渐变上它就是"再加一层玻璃"，读起来像按钮叠按钮。

### 两周前的实现（可还原）
`8900806` / `7d8340c`（11-28）在同一个 `FlowRow` 里是：

```kotlin
if (collectionVisible) TextButton(onClick = onCollection, enabled = !collectionBusy) {
    Icon(if (collected) Icons.Rounded.Star else Icons.Rounded.StarBorder, contentDescription = null)
    Text(collectionLabel)
}
```

即**无底色、无描边、无裁剪**的 `TextButton`，与白色"播放"按钮并排，
靠"白色文字 + 星标"表达，收藏态只换图标（实心星）。

### 方案
- 删除 `CollectionGlassButton` 整个 Composable 与其 import（`border`、`RoundedCornerShape`、
  `graphicsLayer`、`collectIsPressedAsState` 若不再使用）。
- 换回 `TextButton`，但必须显式给白色（`TextButton` 默认 `contentColor = primary`，
  在封面渐变上会看不见）：
  `TextButton(colors = ButtonDefaults.textButtonColors(contentColor = Color.White, disabledContentColor = Color.White.copy(alpha = 0.5f)))`。
- 按钮组间距回到 `Arrangement.spacedBy(12.dp)`（现在被 `10.dp` + `FlowRow` 换行改过）。
- 忙碌态：`enabled = !collectionBusy` + label 用现成的 `collectionLabel`
  （"正在同步收藏…/检查收藏状态/已收藏/收藏歌单"），不再需要 alpha 动画。

### 风险
- 白色 `TextButton` 无底色，在极亮封面上可读性差 → `ImmersiveCoverHeader` 已有
  底部渐变 scrim（`DetailChrome`/`SharedDetailHeader`），且在 0.4 折叠进度内渐变最强；
  本轮不额外加 scrim 正好符合"去掉 scrim"的要求。
- 语义节点数量：第 7 项删掉顶栏星标后，本页只剩这一处"收藏歌单"，
  `9be02fc` 修的"重复语义"问题不会再出现。

### 验证
- 单测：`PlaylistDetailScreen` 渲染后 `onAllNodesWithContentDescription("收藏歌单")` 数量 == 1；
  点击后回调触发 1 次；`enabled = false` 时不触发。

---

## 7. 只留封面收藏按钮，删掉搜索旁的顶栏星标

### 现状
`PlaylistDetailScreen.kt` L186–L203：`DetailTopBar(... actions = { if (collectionVisible && progress > 0.4f) IconButton(Star/StarBorder) })`；
封面按钮则被 `if (collectionVisible && progress < 0.4f)` 反向门控（`9be02fc` 的互斥方案）。

### 方案
- 删除 `topBar` 的整个 `actions` 块（顶栏只剩 返回 / 搜索）。
- 封面按钮去掉 `progress < 0.4f` 门控，改为 `if (collectionVisible)`：
  封面滚出屏幕后它自然不可见，但**始终在组合里**（不会因为进度阈值抖动而闪烁）。
  这也让"折叠后没有入口"的问题由右下角 `PageToolsFab` 的"更多"承担
  （自建歌单的删除已在那里；可考虑给外来歌单在 FAB 里补一个"收藏/取消收藏"extra，
  但现在 FAB 的 extra 位被"删除歌单/导入/相册视图"占用，本轮**不加**，
  保持"封面是唯一收藏入口"的清晰语义）。
- `SonaApp` 的 `collectionVisible` 语义不变（`playlist.source == 1 && 非自建`）。
- 清理注释：L190–192 那段解释"互斥"的注释要改成"封面是唯一收藏入口"。

### 风险
- 深折叠后用户找不到收藏：可接受（与微信/QQ 音乐的概念版一致），
  且 `PageToolsFab` 上有"刷新/排序/多选/加入歌单"，不会误以为页面只有返回。
- `4e07358`/`0e2aab3` 引入的相关单测（如果有断言顶栏星标）要一起删。
  已核对：目前没有断言顶栏星标的测试，只有 `SelectionAndArtistSheetTest` 不涉及。

### 验证
- 同第 6 项的单测（数量 == 1）+ 折叠到 `progress > 0.4` 后仍能点（不再移除）。

---

## 8. 多页面在数据到达前先显示"无结果"，而不是 loading

### 根因（两类，逐页列出）
**a) 上游 loading 标志的初值是 `false`，而列表初值是空 → 首帧必然先画空态。**
- `SonaApp.kt:300` `var userLibraryLoading by remember { mutableStateOf(false) }`：
  真正赋值在 L514（读完本地缓存之后）、L546（网络返回后）。
  在 `LaunchedEffect` 的第一次挂起前后，`MineScreen`/`HistoryScreen` 收到
  `isLoading = false` + `playlists/songs = empty` →
  分别渲染"此账号还没有歌单 / 还没有播放历史"（`MineScreen.kt:266`、`HistoryScreen.kt:71`）。
- `recommendLoading = songLoad.initialLoading && loggedIn`（L1212）：
  未登录时恒 false，而 `RecommendScreen` 的空态文案是"暂无内容"→ 应先给"登录后可查看"，
  但这属于文案层，不是 loading 层（见方案 c）。

**b) `DetailListView` 的骨架与空态判定互相依赖调用方。**
`DetailListView` 的默认是 `showSkeleton = isLoading && songs.isEmpty()`（L95），
`empty = songs.isEmpty()`（L94），`when { showSkeleton -> 骨架; empty -> 空态 }`（L131）。
只要调用方把 `isLoading` 算错（上面 a 类），就落到"空态"分支；
`SongCollectionScreen` 因为要区分"歌曲/专辑两个 tab"，显式传了
`empty = !showAlbums && songs.isEmpty()` / `showSkeleton = !showAlbums && isLoading && songs.isEmpty()`（L120–121），
**是目前唯一算对的调用点**。`PlaylistDetailScreen`（两处 L138/L209）只传 `isLoading`，
依赖 `songLoad.initialLoading` 正确 —— 这条链路本身是准的
（`RetainedLoad.initialLoading = data == null && status in {IDLE, LOADING, CANCELLED}`）。

**c) 完全不走 `DetailListView` 的页面，各自手写 `if (isLoading) … else if (isEmpty) …`。**
`ChartsScreen.kt:64`、`ChartDetailScreen.kt:106`、`RecommendScreen.kt:126`、
`HistoryScreen.kt:65`、`MineScreen.kt:260` —— 写法都对，但**依赖 a 类标志**；
`HomeScreen` 则**完全没有**任何 loading 占位（`homeLoading` 只喂给 `PullToRefreshBox`），
首帧在首页看到的是"精选歌单/为你推荐"两个空 `SectionHeader`。

### 方案
- **统一三态**：在 `ui/state` 新增
  ```kotlin
  enum class LoadPhase { Loading, Content, Empty, Error }
  fun loadPhase(isLoading: Boolean, isEmpty: Boolean, error: String?): LoadPhase
  ```
  所有列表页（含 `DetailListView`）只从 `loadPhase` 分支，禁止再手写 `if (isLoading) … else if (isEmpty)`。
  `RetainedLoad.snapshot.phase` 直接给出（`IDLE/LOADING/CANCELLED→Loading`，
  `READY+空→Empty`，`FAILED→Error`）。
- **修 a 类的初值**：
  - `userLibraryLoading` 初值改为 `loggedIn`（登录态已知时的第一帧就该是 loading）；
    `LaunchedEffect` 里"读缓存"这一步**不重置**它，只有网络请求结束才置 false。
  - `homeLoading` 已是 `true`（L306），保留；但 `HomeScreen` 要在
    `isLoading && songs.isEmpty()` 时画 3 行 `SongRowSkeleton()` + 歌单骨架，
    而不是两个空标题。
  - `recommendLoading` 去掉 `&& loggedIn`，改为 `songLoad.initialLoading`；
    未登录由 `RecommendScreen` 的 `isLoggedIn` 分支给"去登录"引导（已有 `onLogin` 参数）。
- **`DetailListView` 去掉 `empty` / `showSkeleton` 两个外部开关**，
  只接收 `isLoading` 并内部按 `loadPhase` 决定（`SongCollectionScreen` 的专辑 tab
  用 `showAlbumTab` 参数表达"内容由 content 槽提供"）。这一步会改 6 个调用点，
  但能永久消灭"某页忘了传 showSkeleton"这一整类 bug。
- 空态文案统一走 `ListEmptyState(message, subtitle)`，`subtitle` 区分
  "还没有内容" / "换个关键词" / "网络不可用"，不再各页自造。

### 风险
- 骨架在"已有缓存 + 后台刷新"时会闪一下：`initialLoading` 已排除这种情况
  （data != null 时不为 initial），只要不用 `loadPhase` 直接判 `loading` 就安全。
- `MineScreen`/`HistoryScreen` 的 loading→空态切换会多一次重组，可接受。
- 未登录 + 收藏夹：`MineScreen` 的 `loggedIn` 分支要保证 `loggedIn == false` 时
  不显示 spinner（否则未登录用户看到永久转圈）→ `userLibraryLoading` 初值用
  `loggedIn` 正是为此。

### 验证
- 单测（关键，可离线）：
  1. `DetailListView(isLoading = true, songs = emptyList())` → 断言 `SongRowSkeleton` 存在、
     `ListEmptyState` 文案不存在；
  2. `MineScreen(isLoading = true, playlists = empty)` → 转圈存在、"此账号还没有歌单"不存在；
  3. `HistoryScreen(isLoading = true)` 同上；
  4. `HomeScreen(isLoading = true, songs = empty)` → 骨架存在、`SectionHeader` 不出现空组。
- 手工：飞行模式冷启动（无缓存）逐页看一遍，确保没有一帧"无结果"。

---

## 9. 彻底移除开屏动画

### 现状
- `SonaApp.kt:220` 参数 `showSplash = true`；`:226` `splashDone`；`:1109–1114`
  `if (!splashDone) { SonaTheme { SonaSplashScreen(...) }; return }`；
- `components/LaunchMotion.kt:74–140` `SonaSplashScreen`（1.25s，品牌标 + 光晕 + 进度弧 + 淡出）；
- `themes.xml` 的 `windowSplashScreenBackground/AnimatedIcon/IconBackgroundColor`（系统 splash）。

### 方案
- 删掉 `SonaApp` 的 `showSplash` / `splashDone` / 那段 early-return / 相关 import。
- 删掉 `LaunchMotion.SonaSplashScreen` 与 `LaunchMotion.splashMillis`；
  **保留** `rememberStaggeredEntry` / `emphasizedDecelerate|accelerate`（引导页在用）。
- 系统 splash（Android 12+）**不能也不该删**：它是平台的启动占位，
  只保留品牌图标 + 与 `background` 同色的底，保证"冷启动第一帧不白闪"。
  `SonaApp` 挂载后直接进首页/引导页，不再有任何 1.25s 的品牌动画。
- 测试连带清理：
  - `SplashAndOnboardingTest` 的两个 splash 用例删除（文件重命名为 `OnboardingTest`，
    保留 onboarding 用例）；
  - `AppNavigationSeekTest.kt:47` 与 `MiniPlayerReopenDeviceTest.kt:47` 的
    `showSplash = false` 参数删除。

### 风险
- 冷启动首帧从"品牌动画"变成"首页半空（数据还没回来）"——这是第 8 项要解决的事，
  两项必须一起做，否则观感更差（这也是要一起提交的原因）。
- 系统 splash 的图标/底色若与首页背景不一致会有一次闪色：`themes.xml` 的
  `windowSplashScreenBackground` 用 `@color/sona_background` 兜底，且首页 `background`
  就是同一个 colorScheme 的背景 → 冷启动无闪。

### 验证
- `OnboardingTest`（剩余用例）绿；`AppNavigationSeekTest` 20 个用例绿
  （它们本来就是为了绕开开屏才传 `showSplash=false`，删掉参数后应直接通过）。

---

## 10. 引导页不可滑动 + 中国大陆合规的《用户协议》

### 现状
- `OnboardingScreen.kt:78` `rememberPagerState(pageCount = { 4 })`；
  `:122–131` `HorizontalPager`（**没有** `userScrollEnabled`，即默认可滑）；
  `:193` 按钮 `enabled = agreed || currentPage > 0` —— 门槛只加在按钮上。
  ⇒ 未勾选也能从第 0 页**滑**到第 1/2/3 页，并在最后一页点"开始使用"
  （因为那时 `currentPage > 0` 恒真）。这是条款同意的实质性漏洞。
- 条款正文只有两句（L283–L296），"全文在设置·关于"但关于页**并没有**条款全文。
- 没有"不同意"的出口（合规要求：拒绝应有明确后果，通常为退出）。

### 方案
1. **不可滑**：`HorizontalPager(..., userScrollEnabled = agreed || currentPage > 0)`。
   第 0 页未同意时完全不可滑；同意后可自由来回（允许回顾条款）。
   同时 `BackHandler(currentPage > 0) { 回退一页 }`；在第 0 页未同意时
   `BackHandler` 吞掉返回（或弹"需先同意才能继续"），避免"返回直接退出但已加载主界面"。
2. **同意门槛上移**：把 `enabled = agreed || currentPage > 0` 改成基于"里程碑"的状态：
   `agreed` 一旦为 true 就永久 true（`rememberSaveable`），页面推进只由 CTA 驱动。
3. **条款正文**：新增
   - `ui/legal/LegalDocuments.kt`：两个纯数据文档 `TermsOfService` / `PrivacyPolicy`
     （分节标题 + 段落，Kotlin 字符串常量，不引第三方 markdown 解析），
     `version` + `effectiveDate` 字段写入设置（`agreedTermsVersion`），
     条款升版时重新征得同意。
   - `ui/screens/LegalScreen.kt`：全屏 `TopAppBar("用户协议"/"隐私政策")` + 滚动正文 +
     底部"打印/复制链接"（可选）。从引导页（点击《用户协议》/《隐私政策》文字）、
     设置·关于页、设置·关于页的"法务与许可"组进入。
4. **合规内容要点**（中国大陆：PIPL / 网络安全法 / 数据安全法 / 《App 违法违规收集使用
   个人信息行为认定方法》/《常见类型移动互联网应用程序必要个人信息范围规定》）：
   - **主体与联系方式**：个人开发者/开源项目（真实姓名留 TODO 占位）+ GitHub Issues
     作为个人信息保护负责人联系渠道。
   - **产品定位与第三方关系**：非官方客户端，与酷狗音乐/腾讯无隶属或授权关系；
     内容与曲库版权归原权利人。（与第 11 项一致）
   - **收集清单（逐项：信息、目的、方式、保存期限、是否必需）**：
     ① 登录态 token（仅本机加密存储 `security-crypto`，用于代你请求接口，注销即删）；
     ② 搜索/歌单/歌单详情等请求参数（含设备型号、系统版本、必要的签名参数，
     经 `KugouDirectClient` 直连酷狗接口，不经我方服务器）；
     ③ 本地缓存（封面/歌词/歌曲片段，可一键清除）；
     ④ 崩溃与运行日志（仅本机，不上传）。
     **明确声明：不采集通讯录、位置、IMEI/IMSI、剪贴板、相册；无广告 SDK、无行为画像。**
   - **第三方 SDK/组件清单**：OkHttp、Coil、Media3/ExoPlayer、ZXing、androidx.palette、
     material-color-utilities —— 均不含个人信息采集。
   - **共享/跨境**：不向第三方出售或共享；请求直连酷狗，可能受其隐私政策约束。
   - **用户权利**：查阅/更正/删除（清除缓存 + 退出登录 + 清空本地数据）、
     撤回同意（设置·关于·"撤回同意并清除本地数据"）、注销（退出登录即注销本机账号态）。
   - **未成年人**：不满 14 周岁需监护人陪同阅读并同意；不满 18 周岁建议监护人指导。
   - **单独同意**：勾选框**默认不勾**（现状已满足），文案明确"我已阅读并同意
     《用户协议》与《隐私政策》"。
   - **拒绝的后果**：第 0 页提供"不同意并退出"文本按钮 → `finish()`（或停在页面并说明）。
   - **变更与生效**：版本号 + 生效日期；重大变更重新征求同意。
   - **适用法律与争议解决**：中华人民共和国法律；协商不成提交开发者所在地有管辖权的法院。
   - **免责/侵权投诉**：DMCA 式通知渠道（GitHub Issues + 邮箱占位）、
     "仅供个人学习研究，请在 24 小时内删除下载内容"之类表述（谨慎，避免过度承诺）。
5. **持久化**：`SonaSettings` 增 `agreedTermsVersion: Int`（或 String），
   `onboarded` 判定加上"条款版本 >= 当前版本"，升版即重新引导。

### 风险
- 合规文本需要真实主体信息（姓名/邮箱/管辖地），我只能给结构化占位 + 明确 TODO，
  **不能编造**。请在合并前确认：① 运营主体写"个人开发者"还是组织名；
  ② 联系邮箱；③ 是否真的要写"24 小时内删除"这类承诺。
- 4 页 pager 里塞全文会很长 → 正文用独立 `LegalScreen`（引导页只放摘要 + 可点开的全文），
  这既满足"可查阅"又不破坏引导节奏。
- `SplashAndOnboardingTest.onboardingRequiresAgreementBeforeLeavingTheFirstPage`
  要扩写成"未勾选时滑动无效"（`performTouchInput { swipeLeft() }` 后仍停在第 0 页）。

### 验证
- 单测：未勾选时 `swipeLeft()` → 页码仍 `1 / 4`、按钮文案仍"请先阅读并同意条款"；
  勾选后 `swipeLeft()` → 到第 2 页；点《用户协议》→ `LegalScreen` 出现标题与"个人信息收集清单"；
  返回后勾选状态保留。
- 文案审阅：把两份文档贴进 PR 描述，等人工确认（法务类不可自动验证）。

---

## 11. README 与「关于」：明确"酷狗概念版第三方客户端"定位

### 现状
`README.md` 开头是"a compact Android music client concept"，功能清单里只有一句
"部分在线内容与服务依赖酷狗音乐接口"；`AboutScreen.kt` 两段泛化介绍，
没有第三方关系声明、没有免责、没有法务入口。仓库里也没有 LICENSE /
免责声明文件（`git ls-files` 无 LICENSE）。

### 方案
- **README 重写**（中文为主 + 一段英文 summary）：
  1. 一句话定位："Sona 是一个**非官方**的酷狗音乐概念版（酷狗概念版）Android 客户端，
     用 Kotlin + Compose + Media3 实现。"；
  2. **免责声明**放最前（非官方、无授权关系、仅供学习研究、内容版权归原权利人）；
  3. 功能一览（按"发现 / 播放 / 歌词 / 资料库 / 外观"分组，带 1 张截图占位）；
  4. 构建（现有内容保留，`local.properties` + `KUGOU_GATEWAY_URL`）；
  5. 隐私与合规（链接到 `docs/legal/` 或 `LegalScreen` 内容）；
  6. 已知限制（API 36 设备测试的既有失败、接口变动风险、非官方接口随时可能失效）；
  7. 致谢（Auxio 的列表与选择交互、m3e-canvas 的配色页、AMLL 的歌词动效思路、
     material-color-utilities）—— 这三者本轮都是"照着做交互"，需明确署名。
- **关于页**：
  - 顶部卡保留（标志 + 版本）。
  - 新增"产品定位"卡：一句话定位 + "非官方客户端"胶囊标签 +
    "与酷狗音乐/腾讯无隶属关系"。
  - "项目与反馈"保留（GitHub / Issues）。
  - 新增"法务与许可"组：用户协议 / 隐私政策 / 个人信息收集清单 / 开源许可
    （复用第 10 项的 `LegalScreen`；开源许可可读 `assets/licenses/`）。
  - 底部加"撤回同意并清除本地数据"（第 10 项的权利项）。
- 新增仓库根 `LICENSE`（需产品确认：GPL-3.0 还是 Apache-2.0。Auxio 是 GPL-3.0，
  我们只是照交互、没有复制代码，可以自选；建议 Apache-2.0 或 MIT）。

### 风险
- 品牌词风险：README 首次出现"酷狗"作为**被兼容对象**是合理描述，
  但应用名/图标不得使用其商标（现状 `ic_sona_brand` 是自有标志，OK）。
- 免责声明不能免责于侵权，只能表达意图；写法要克制（不要承诺"不承担任何责任"）。

### 验证
- 纯文本，人工审阅；`About` 新增条目要有单测（点击"用户协议"→ `LegalScreen`）。

---

## 12. 去掉"长按 → 属性页"，改为 Auxio 式多选

### 现状
- 长按 → 属性：`MusicComponents.kt:315` `onLongClick = { showProperties = true }`
  （`SongRow`，L385 渲染 `SongPropertiesDialog`）；同样写法在
  `QueueSheet.kt:94`、`PersonalRadioCard.kt:176`。
- 选择态 UI：`SongRow` 在 `selecting` 时于行首插 `Checkbox`（L316–L317）；
  选中行背景不变，只有勾。
- 选择工具栏 `SongSelectionToolbar`（`SongSelectionToolbar.kt:49`）：
  "已选 N 首" + `×` + "全选已加载"（TextButton）+ "批量添加到歌单"（图标）。
- `SongSelectionState` 已支持 `start(initial)` / `toggle` / `selectAll` / `finish`。

### Auxio 的做法（已核对源码）
| 维度 | Auxio | 现在 |
|---|---|---|
| 进入多选 | 长按行 → `listModel.select(item)`（`SelectableListListener.bind`） | 长按 → 属性弹窗；靠 FAB 的"多选" |
| 选择中点击 | 有选中时点击 = 切换（`ListFragment.onClick`） | 已是 toggle |
| 行视觉 | `root.isActivated = true` → 背景 `primary @12%`（`sel_item_activated_bg`）、标题/副标题 `primary`（`sel_selectable_text_primary`）、**封面右上角 20dp primary 圆 + 白勾**（`CoverView` selectionBadge） | 行首 `Checkbox` |
| 工具栏 | `MultiToolbar` 切换为 `toolbar_selection`：`×` 退出 + 标题 `%d selected` + 右侧 `play_next` / `playlist_add`（`ifRoom`）+ 溢出菜单（play/shuffle/queue_add/share） | 标题 + 全选文本 + 加入歌单 |
| 退出 | `dropSelection()`（`×`、返回键） | `finish()` |

### 方案
1. **长按语义**（`SongRow`，`QueueSheet`，`PersonalRadioCard`）：
   - 有 `LocalSongSelection` → `selection.start(song)`（而不是 `showProperties`）；
     `longClickLabel` 改"多选"。
   - **无**选择上下文（如首页的 `SongRow` 不在 `selectionAllowed` 页内）→ 长按 = `onMore()`
     （打开既有的 `SongActionSheet`），而不是静默无响应。
   - `SongPropertiesDialog` 本身**保留**，入口改为 `SongActionSheet` 里已有的
     "歌曲属性"菜单项（长按不再直达，但仍可发现）。这满足"移除长按→属性页"，
     又不删掉功能。
2. **行视觉改成 Auxio 式**（不用 Checkbox）：
   - `SongRow`：`selecting && selected` 时
     背景 = `surfaceContainerHigh` 上叠 `primary.copy(alpha = 0.12f)`，
     标题/歌手 `color = primary`，封面右上角叠 20dp `primary` 圆 + 12dp 白勾
     （`Box` 绝对定位在 `AlbumArtwork` 之上，`Modifier.align(TopEnd).offset(x = 2.dp, y = -2.dp)`），
     并在 `Modifier.semantics { selected = true; role = Role.Button; stateDescription = "已选择" }`。
   - 删除行首 `Checkbox` 及其占位（这也会让列表在进入多选时不发生水平跳动 —— 现在
     checkbox 一插就把封面与文字整体右移，Auxio 不会）。
   - 保留 `customActions` 的"切换选择状态"（无障碍）。
3. **工具栏改成 Auxio 布局**（`SongSelectionToolbar`）：
   - 左：`×`（退出）；
   - 标题：`已选 N 首`；
   - 右：`下一首播放`（`QueuePlayNext`）、`加入歌单`（`PlaylistAdd`）、
     `⋮` 溢出（`DropdownMenu`：全选已加载 / 清空选择 / 加入播放队列 / 分享）；
   - "全选已加载"从常驻文本改为溢出项（Auxio 的 selection toolbar 只有两个 action）。
   - 高度 `expandedHeight = 56.dp` 与现有 detail 页顶栏一致（不改）。
4. **选择上下文扩展到更多页**（保持 Auxio 的"任何歌曲列表都能选"）：
   `SonaApp` 的 `selectionAllowed` 已覆盖 PLAYLIST/ARTIST/ALBUM/HISTORY/RECOMMEND/CHART/SEARCH；
   `MINE` 与首页不受影响（首页无 selection context → 长按落到"更多"）。
5. **`PageToolsFab` 的"多选"入口保留**（可发现性；Auxio 靠长按，二者并存不冲突）。
6. **选中数量上限**：无（Auxio 也无）。

### 风险
- `SelectionAndArtistSheetTest.songLongPressShowsPropertiesWhileSelectionClicksNeverPlay`
  与需求**直接冲突**，必须改写为
  `songLongPressEntersSelectionAndSelectedRowShowsBadge`；
  断言"长按后 `selection.active == true`、`count == 1`、未触发播放、
  行 `semantics.selected == true`、封面 badge 存在"。
- 行背景叠加：`SongRow` 的 `clip(groupedShape) → background(High) → nameActions` 顺序
  决定了水波纹裁剪，叠加选中底色必须在 `background` 之后、`clickable` 之前，
  否则涟漪会盖住选中色。
- `QueueSheet` 的长按改成"更多操作"（`onOpenSongActions`，已有参数）而不是多选：
  队列 sheet 内的选择需要自己的一套 state（`LocalSongSelection` 的 available 是页面列表，
  不是队列），本轮不做，避免语义混乱。
- 长按 500ms 与 `nameActions` 的 `combinedClickable` 交互：现在用的是自定义
  `nameActions`（`FullName.kt`），改 `onLongClick` 时不要同时保留 `onClick` 的双重分支。

### 验证
- 单测（改写后）：
  1. 长按 → 进入选择、`count == 1`、未播放；
  2. 选择中点击另一行 → `count == 2`，**仍不播放**；
  3. 再点同一行 → 取消；
  4. `×` 退出 → `active == false`、选中清空、点击恢复播放；
  5. 工具栏溢出菜单里"全选已加载" → `count == 3`；"加入歌单" → 回调收到 3 首；
  6. 无 selection context 时（首页场景）长按 → 触发 `onMore`。
- 视觉：选中行背景为 `primary 12%`（用语义 `stateDescription`/`selected` 断言，不测像素）。

---

## 交叉依赖与实施顺序

```
第 5 项（设置形状） ──┐
                      ├─→ 第 2 项（设置分页） ─→ 第 4 项（圆点取真实色） ─→ 第 3 项（配色页）
第 8 项（loading） ───┴─→ 第 9 项（删开屏）   ← 必须一起做，否则冷启动观感变差
第 6 项（封面按钮） ─→ 第 7 项（删顶栏星标）  ← 同一文件，一次改完
第 10 项（条款正文） ─→ 第 11 项（关于页入口） ← 共用 LegalScreen
第 12 项（多选）独立；第 1 项（歌词）独立
```

建议提交拆分（每个 commit 可独立编译/CI）：
1. `feat(lyrics): 波次位移夹紧 + 新挂载行补 hold`（第 1 项）+ 几何单测
2. `feat(settings): 去掉双层底板 + 大字号胶囊`（第 5 项）
3. `feat(settings): 分页为 4 个子页`（第 2 项）
4. `fix(settings): 主题色预览取真实生效色`（第 4 项）+ `feat(settings): m3e 式配色页`（第 3 项）
5. `fix(playlist): 封面收藏按钮回到 TextButton 样式 + 删除顶栏星标`（第 6+7 项）
6. `feat(states): 统一 LoadPhase，消除首帧"无结果"`（第 8 项）+ `refactor: 删除开屏`（第 9 项）
7. `feat(legal): 用户协议/隐私政策全文 + 引导页不可滑 + 拒绝出口`（第 10 项）
8. `docs: README 重写与关于页定位/法务入口`（第 11 项）+ LICENSE
9. `feat(selection): 长按进入 Auxio 式多选 + 工具栏布局`（第 12 项）
10. `chore: 1.0.0-dev.26`（versionCode 26）

## 需要你确认的 5 件事（会影响第 3/10/11 项的落地形态）

1. **条款主体**：写"个人开发者"还是某个组织名？联系邮箱用什么（GitHub Issues 够不够）？
2. **协议授权**：仓库 LICENSE 用 Apache-2.0 / MIT / GPL-3.0？（Auxio 是 GPL-3.0，
   我们只照交互，没有复制代码。）
3. **配色页即时生效**还是保留"确定"？（m3e 是即时；我要按即时做，并加"重置"。）
4. **设置分页**：四页（外观 / 播放与存储 / 歌词与媒体 / 关于）够不够？
   是否要把"歌词与媒体显示"拆成"歌词"和"显示"两页（现在它有 6 个开关 + 桌面歌词子面板，偏长）？
5. **属性页**：长按不再直达，但 `SongActionSheet` 里保留"歌曲属性"入口 —— 这样可以吗？
