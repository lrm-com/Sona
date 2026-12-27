# 第五轮 UI 诊断：为什么「还不像 M3E」

> 本轮**只做分析，不改代码**。所有结论都标注了 `文件:行号`，可直接核对。
> 参考实现：`CYQawa/YunX`（AGPL-3.0，Compose + material3 1.5.0-alpha18，
> `SharedTransitionLayout` + `MotionScheme.expressive()` + `ExpressiveShapes`），
> 以及 `youshen2/com.bandbbs.ebook-android`（开屏 / 首次提示 / 更新弹窗）。

---

## 0. 一句话结论

「粗糙」不是某个控件没调好，而是**三套互为冲突的体系同时存在**，用户看到的
「圆角怪 / 涟漪超位 / 列表不像一套」都是它们打架的表面症状：

| 体系 | 我们的现状 | M3E 参考实现 |
|---|---|---|
| 圆角 | 列表组外 **28dp** / 内 **8dp**，行缝 2dp | 外 **16dp** / 内 **2dp**，行缝 1dp（发丝） |
| 封面圆角 | 两套并存：固定 `12dp×scale` 与 `12%×scale` | 单一 percent 体系 |
| 行容器 | 「整组拼壳」：一个 `Column` 逐行 `background(shape)` | **每行独立 `Card` + `clip(shape)`** |
| 按压反馈 | `background(shape)` 后直接 `.clickable` → **无 clip** | `clip(shape)` 后再 `clickable(ripple(bounded=true))` |
| 动效 | 手写 `tween` + cubic-bezier（90/210/300/200ms） | `MotionScheme.expressive()` 弹簧（spatial/effects） |
| 图标语言 | `Icons.Rounded.*` + 40dp 色底圆 | `Icons.Outlined.*` 裸 24dp + `onSurfaceVariant` |

---

## 1. 涟漪「超位」：确定的技术根因（2 处）

用户描述的「按压时高亮跑出圆角外」不是 ripple 波形问题，**是缺少裁剪**。

```kotlin
// MusicComponents.kt:568-575  SettingRow
.padding(horizontal = LocalGroupRowInset.current, vertical = SonaUi.groupedItemGap / 2)
.background(MaterialTheme.colorScheme.surfaceContainerLow, SonaUi.groupedShape(position))
.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
```

```kotlin
// GroupedList.kt:103-112  GroupedItem
.padding(vertical = SonaUi.groupedItemGap / 2)
.background(tint, SonaUi.groupedShape(position))
.then(... Modifier.clickable(enabled = enabled, onClick = onClick))
```

`background(color, shape)` 只是**画**一个圆角底，节点本身仍是矩形，`clickable` 的
indication 也按矩形边界绘制 → 涟漪四角必然溢出。参考实现是：

```kotlin
Card(
    modifier = modifier
        .clip(shape)                                  // ← 先裁
        .toggleable(value, indication = ripple(bounded = true))
) { /* 内容 padding(16.dp) */ }
```

**修法（两处，各一行）**：把 `clip(shape)` 插到 `background` 之前：

```
fillMaxWidth → padding(...) → clip(shape) → background(color) → clickable
```

`groupedShape()` 返回的是自夹紧 `ClampedRoundedShape`，`clip` 与 `background` 用同一
shape 才能像素级重合。

> 顺带：`HomeScreen.kt:177` 的榜单入口卡片顺序是对的（`clip` → `background` → `clickable`），
> 这说明问题不是「不知道」，而是这两处漏了 —— 属遗漏而非设计。

---

## 2. 分组圆角：28dp 是「自定义风」，不是 M3E

`theme/SonaShapes.kt:38-48`

| | 我们 | YunX / M3E |
|---|---|---|
| 组外侧 | `28.dp × scale`（extraLarge） | `16.dp`（large） |
| 组内侧 | `8.dp × scale`（small） | `2.dp` |
| 行缝 | `groupedItemGap = 2.dp` | `ListGroupGap = 3.dp`（首尾相接留 1dp 发丝） |

M3E 的**列表组**用的是 `large`（16dp）；28dp 是 `extraLarge`，在 M3 里属于
**bottom sheet / 大 dialog / FAB** 档。我们把列表组按 sheet 的圆角画，观感自然是
「一片胖药丸」，与设置页想要的「规整列表」正好相反。

同类问题还有四个近似值并存：`cardRadius=20`、`listItemRadius=28`、
`expressiveShape=32`、`sheetShape=28`（`theme/SonaUi.kt:70-78`）—— 需要收敛成
M3 的五档 + 两档扩展（32/48）。

> `SonaShapes.kt:28-36` 的注释把「一整块大圆角板 + 内侧小圆角」写成了 M3E 规范，
> 这条注释本身需要更正 —— 它描述的其实是**我们自创**的分段样式。

---

## 3. 设置行「不像 M3E」的 8 个具体点

行实现：`MusicComponents.kt:553-603`；页内边距：`SettingsScreen.kt:1061-1066`
（`SettingsCard` = `padding(horizontal = 16.dp)` + `LocalGroupRowInset = 0.dp`）。

| 项 | 我们 | M3E / YunX |
|---|---|---|
| 图标容器 | **40dp `primaryContainer` 圆底** + `onPrimaryContainer` | 无容器，裸图标 |
| 图标尺寸 | 未指定（继承 24dp，但被圆底放大视觉重量） | 显式 `24.dp` |
| 图标风格 | `Icons.Rounded.*`（设置页 **43 处**） | `Icons.Outlined.*` |
| 图标 tint | `onPrimaryContainer` | `onSurfaceVariant` |
| 图标-文字间距 | `ListItem` 内部默认（≈16dp，不可控） | 显式 `Spacer(16.dp)` |
| 标题字阶 | `ListItem` 默认 `bodyLarge` | `titleMedium` / SemiBold |
| 副标题 | 默认 `bodyMedium`（无间距控制） | `bodyMedium` + `onSurfaceVariant`，间距 2dp |
| 尾随箭头 | `Icons.Rounded.ChevronRight`，**默认 tint** | `Icons.Outlined.ChevronRight` @ `outline`（更浅） |
| 行高 | `heightIn(min = 72.dp)` + ListItem 自带最小交互尺寸 | `padding(16.dp)` 自然撑开，无额外最小高度 |

结论：**「色底圆图标」是最大的风格偏差**——M3 设置列表从不给图标加容器。这一个改动
就能让设置页立刻「像 M3」，且零风险（纯视觉）。`ListItem` 同时带来不可控的
leading/trailing 内边距，建议改为手写 `Row(padding(16.dp))`。

---

## 4. 三类别表：同一件事有 4 套数值（用户第 5 点）

| 列表 | 位置 | 起始左边距 | 封面 | 封面圆角 | 文字间距 | 行垂直内边距 |
|---|---|---|---|---|---|---|
| 歌曲 `SongRow` | `MusicComponents.kt:340/357/365` | 8+12 = **20dp** | **52dp**（首页 `auxio` **48dp**） | `artworkShape` = **12%**（≈6.2dp） | 12dp | 7 / 10dp |
| 歌单 `PlaylistRow` | `MineScreen.kt:315-329` | 16+12 = **28dp** | **58dp** | `artworkShape` = 12%（≈**7dp**） | 13dp | 10dp |
| 歌单（另一处）| `MineScreen.kt:224` | — | 58dp | `coverShapeIn(58)` = **12dp** | 13dp | — |
| 专辑 `AlbumRow` | `SongCollectionScreen.kt` | 16+12 = **28dp** | **52dp** | `artworkShape` ≈ 6.2dp | 12dp | 10dp |
| 榜单 `ChartRow` | `ChartsScreen.kt:95-112` | **16dp 硬编码** | **56dp** | `coverShape` = **12dp 固定** | — | 8dp |

两个致命细节：

1. **同一个 58dp 歌单封面，两处圆角不同**：`MineScreen:224` 是 12dp（`coverShapeIn`），
   `PlaylistRow:328` 是 7dp（`artworkShape` percent）。用户说「圆角不规范」正是这个。
2. **同一张 52dp 歌曲封面在首页变成 48dp**（`auxio` 分支），列表跳页时封面会「缩一下」。

「以歌单列表为准」= 起始 **28dp**、封面 **58dp**、圆角 **percent 12%**、文字间距 **13dp**、
垂直 **10dp**。但注意这与第三轮定下的「列表边距统一 20dp」冲突（见第 7 节待定项）。

---

## 5. 动效：为什么「打开页面很糙」

我们全 App 只有一个 `AnimatedContent(targetState = page)`（`SonaApp.kt:1139`），
过渡由手写的 `PageMotion` 决定（`components/PageMotion.kt`）：

- **顶层页**（首页 ↔ 我的）：fade-through，出 90ms + 入 210ms（延迟 90ms）+ `scaleIn 0.92`
- **其余所有页**（歌单 / 专辑 / 搜索 / 设置 …）：shared-axis X，**仅 24dp** 位移，
  入 300ms / 出 200ms，全部 `tween` + cubic-bezier

问题有三层：

1. **曲线是 tween，不是 M3E 弹簧**。M3E 的位移/尺寸用 spatial 弹簧（带轻微回弹），
   透明度/颜色用 effects 弹簧。cubic-bezier 线性收尾会显得「顿」。
2. **24dp 位移太小**：M3 的 shared-axis 是「整屏 30% 位移 + 淡入」，24dp 读起来像「抖一下」。
3. **设置子页零动画**：`SettingsScreen.kt:144` 用 `settingsPage: String` 状态 +
   `if (settingsPage == "外观") { ... }`（`:236`/`:349`/`:475`/`:490`）直出 ——
   点进去是**瞬间换内容**，没有过渡。而且状态键是**中文文案**（`:146` 还有
   `"播放与存储" → "播放"` 的兼容映射），改文案 = 导航失效 —— 这是规范性缺陷，不只是观感。

参考实现（YunX，`MainScreen.kt:1127-1600`）用的是**容器变换**：

```kotlin
SharedTransitionLayout(Modifier.fillMaxSize()) {
    AnimatedVisibility(visible = overlayRoute == null) {      // 源：主界面（会被移出组合）
        SettingsScreen(
            themeRowModifier = Modifier.sharedBounds(          // 源侧：被点的那一行
                rememberSharedContentState(OVERLAY_KEY_THEME), animatedVisibilityScope = this)
        )
    }
    AnimatedVisibility(visible = overlayRoute != null,        // 目标：整页
        exit = fadeOut(tween(300))) {                         // 退出必须 ≥ 形变时长
        OverlayPage(Modifier.sharedBounds(rememberSharedContentState(route), targetScope)) { … }
    }
}
```

要点：**源与目标是互斥的两个 `AnimatedVisibility`**（源必须离开组合，否则子页
`Card` 底色画不出来 —— 这是 YunX 踩过的坑，已写进注释）；`sharedBounds` 的
`rememberSharedContentState` 是 `@Composable`，只能在组合作用域里构造；
退出时长必须 ≥ 形变弹簧时长（≈300ms），否则回收形变被截断成「一闪」。

---

## 6. 开屏 / 用户条款 / 引导页

**我们现状**：

- `components/LaunchMotion.kt`（103 行）—— 开屏动效
- `screens/OnboardingScreen.kt`（492 行）—— **4 页** pager：条款 / 外观 / 默认值 / 登录，
  条款页是**勾选式门禁**（`OnboardingTermsPage(agreed, …)`）
- `screens/LegalDocuments.kt` —— 正文 `ModalBottomSheet`（已有）
- 没有「更新说明 / what's new」界面

**YunX 做法**（`OnboardingScreen.kt` 730 行）：

- **3 页**：欢迎（Logo + 一句话 + 事实 chip）/ 能力（GitHub 卡片 + 入口）/ **条款**
- `HorizontalPager` + 每页 `graphicsLayer` 做缩放/淡出视差
- 底部条（`:627-730`）：居中的**胶囊指示器**（选中 22×8dp，未选 8×8dp，
  `animateDpAsState(spatialDefault())` + `animateColorAsState(effectsDefault())`）；
  左「上一步」`AnimatedVisibility` 淡入淡出（第 1 页不占位，保证指示器绝对居中）；
  右「下一步 / 开始使用」用 `AnimatedContent` 淡切，最后一页换成 `Check` 图标
- 条款页 = 3 张 `surfaceContainerLow` 的 `TermsCard`（18dp `primary` 图标 +
  `titleSmall` + 段落 `bodyMedium`），末尾一行居中「继续即视为同意」
- `SafetyNoticeDialog` 负责一次性安全提示（我们对应「首次使用提示」）

**ebook 做法**：首启用 `SuperDialog`（标题 + 摘要 + 两个等宽 TextButton，「我知道了」
用 primary），更新走 `UpdateCheckDialog`。它的价值在**文案结构**：
「一句结论 + 分机型补充说明 + 关闭/我知道了」，不追求花活。

**差异清单**：① 我们 4 页里「登录」是流程混装，应移出引导（引导只讲「这是什么/怎么用/条款」）；
② 条款从「勾选门禁」改为「阅读后继续」（M3E 参考做法，也少一个禁用态）；
③ 缺开屏 → 引导的衔接（Logo 共享元素 / 缩放）；
④ 缺更新说明页。

---

## 7. 改造方案（分批，每批可独立编译 + 人读 diff）

### B1 · 圆角与涟漪（低风险，收益最大）

1. `MusicComponents.kt:568` / `GroupedList.kt:103` 插入 `clip(shape)`。
2. `SonaGroupShapes`：外 28→**16dp**，内 8→**2dp**，`groupedItemGap` 2→**1dp**
   （或 3dp 保留缝，见待定项）。
3. 收敛圆角档位：`cardRadius 20`→16、`listItemRadius 28`→16，补 `extraLargeIncreased=32`、
   `extraExtraLarge=48`（M3E 扩展档），移交 `Shape` 注册表。
4. 更正 `SonaShapes.kt:28-36` 的错误注释。

涉及文件：`theme/SonaShapes.kt`、`theme/SonaUi.kt`、`components/GroupedList.kt`、
`components/MusicComponents.kt`。**风险低**，但影响全 App 圆角观感，需一次性到位。

### B2 · 三类别表统一到「歌单规格」

新增 token（写进 `SonaUi`，禁止再写字面量）：

```
listCoverSize   = 58.dp
listTextGap     = 13.dp
listRowVertical = 10.dp
listStartInset  = listGutter + rowInset   // 20dp（或 28dp，见待定项）
```

改动：`SongRow`（52/48 → 58）、`AlbumRow`（52 → 58）、`ChartRow`（16dp 硬编码 + 56 →
token + 58）、`MineScreen:224`（去掉 `coverShapeIn` 双轨，统一 `artworkShape`）。
删除 `SongRowColumns.CoverSize` 与 `auxio` 的 48dp 分支（否则首页仍会「缩一下」）。

### B3 · 设置行重写（去 `ListItem`、去色底圆、换 Outlined）

手写行替代 `ListItem`：

```
Row(Modifier.heightIn(min = 56.dp).padding(16.dp)) {
    Icon(icon, null, Modifier.size(24.dp), tint = onSurfaceVariant)
    Spacer(16.dp)
    Column(weight(1f)) { Text(title, titleMedium/SemiBold); subtitle?.let { Spacer(2.dp); Text(it, bodyMedium, onSurfaceVariant) } }
    trailing?.invoke()
}
```

`Icons.Rounded` → `Icons.Outlined`（设置页 43 处 + 我的页 9 处 + 组件 6 处），
尾随箭头 `tint = outline`。**必须逐条人读**（图标名不一定一一对应，
例如 `Icons.Rounded.Equalizer` 无 Outlined 变体）。

### B4 · 动效体系（M3E 弹簧 + 设置子页过渡）

1. 新增 `theme/Motion.kt`：`AppMotionScheme = MotionScheme.expressive()` +
   顶层 `spatialDefault()/spatialFast()/effectsDefault()/effectsFast()` 包装
   （`MaterialTheme.motionScheme` 是 `@Composable` 属性，在 `transitionSpec` 这类
   普通 lambda 里读会编译失败 —— 这就是必须包一层的原因）。
2. `PageMotion` 的 tween 换成弹簧；shared-axis 位移 24dp → 屏宽 30%。
3. `settingsPage: String` → `enum class SettingsPage`，子页切换用
   `AnimatedContent(transitionSpec = { … spatial … })`，滚动位置按子页 `rememberSaveable`。

### B5 · 容器变换（高风险，建议最后做）

`SonaApp` 现在是**单栈 `AnimatedContent`**；要做「从被点那一行长成整页」，必须像 YunX
一样拆成「主界面 / 叠加页」两个互斥 `AnimatedVisibility` 放进 `SharedTransitionLayout`。
这会动到 `pageStateHolder`、`DisposableEffect`、MiniPlayer 常驻这几处核心逻辑，
**建议独立一批、做完立刻编译验证**。

### B6 · 开屏 / 引导 / 条款

3 页引导（欢迎 / 能力 / 条款）+ 胶囊指示器 + 上一步/下一步；条款改 `TermsCard` 结构；
登录页移出引导；补「更新说明」sheet。

---

## 8. 定稿数值（2026-12-26，用户拍板）

| 项 | 定稿 | 依据 |
|---|---|---|
| 列表起始边距 | **16dp**（`listGutter 4 + rowInset 12`） | Auxio `item_song.xml`：`paddingStart 16dp` / `paddingEnd 12dp` |
| 封面尺寸 | **56dp**（三类别表 + 榜单 + 历史 + 队列 sheet 统一） | Auxio 48dp 与歌单 58dp 的折中 |
| 封面圆角 | **固定 12dp**（`coverShapeIn`，按尺寸夹紧），废弃百分比 | Auxio `Corner.Medium` = 12dp；同时消除「同一张封面两处圆角不同」 |
| 行垂直内边距 | **8dp**（56 + 16 = 72dp 行高，与 Auxio 48 + 24 = 72dp 一致） | 可视行数不变 |
| 分组圆角 | **外侧 16dp / 内侧 2dp**（M3 `large`），行缝 2dp | Auxio `m3_shape_corners_large` = 16dp；YunX `listGroupShape` 16/2 |
| 范围与顺序 | **B1–B6 一轮全做** | 用户选择 |

### 落地记录（按提交）

- `B1+B2+B3` 圆角/涟漪/列表规格/设置行/图标：见提交《fix(ui): 圆角/涟漪/列表规格按 M3E 与 Auxio 统一》
- `B4+B5` 动效体系（`theme/Motion.kt`）+ 页面转场换弹簧 + 设置二级页枚举与过渡 +
  `SharedTransitionLayout` 容器变换（首页头像 → 我的、我的设置入口 → 设置）
- `B6` 开屏 `SplashScreen` + 引导页重排（欢迎 / 外观 / 默认 / 条款，条款改内联卡片并挪到末页）

### 仍然待做（不在本轮）

- 更新说明（what's new）sheet：仓库没有远端版本检查，先不做假数据。
- `AlbumArtwork` 的大图（详情页头图 140dp+）仍用百分比圆角 —— 大图按比例缩放是合理的，
  只有列表小图必须固定圆角。若后续觉得不统一，再引入「按尺寸分档」的 shape。

---

## 9. 已知限制

- 沙箱无 Android SDK / Gradle，本轮及后续改动都只能靠**人读 + 用户本地编译**验证。
- `material-icons-extended:1.7.6` 已引入，Outlined 变体覆盖大部分常用图标，但
  `Icons.Rounded.X → Icons.Outlined.X` **不是机械替换**（个别名称在 Outlined 包下不存在，
  也有语义更贴切的替代），需逐条人读 + 编译确认。
- 我们用的是 `material3:1.4.0-alpha17`，`MotionScheme` / `extraLargeIncreased` /
  `ShortNavigationBar` 都在 1.4 系列内，无需升级依赖。
