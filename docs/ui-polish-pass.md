# 本轮 UI 收尾：歌词裁切、m3e 分段列表、引导/开屏动效、配色盘

本轮继续现有 PR，不合并 main。目标是把"看起来像 m3e 但细节没做完"的部分补齐，并修掉
歌词在移动过程中被裁切的真实 bug。

## 1. 歌词「被原位置裁切、随即恢复」

三层原因，逐一修掉：

| 层 | 原来 | 现在 |
|---|---|---|
| `PlayerLyricsPage` 行修饰符顺序 | `animateContentSize` 在**最内层**，包住两个 `graphicsLayer` | `animateContentSize` 移到**最外层**。它每帧改的是布局尺寸；被它包裹的 `graphicsLayer` 会随之重测，而 `renderEffect` 图层会被裁到新边界 —— 行在交错波里被钉住时尺寸还在变，于是先被"原位置"切一刀再恢复 |
| `SoftEdges.softEdges()` | `clipToBounds()` + 离屏层：越界内容被**硬边**切掉，渐变蒙版失效 | 去掉 `clipToBounds()`，只保留离屏合成与 DstIn 羽化。越界行/笔锋由渐变淡出，不再切出直边 |
| `TimedLyrics` 逐字高亮 | 绘制层与文字同尺寸，长音抬升 0.8dp + 放大 2.5% 的笔锋被 `clipRect(rect)` 削掉 | canvas 与文字保持**同原点同尺寸**（此前若平移会让高亮与文字错位），强调绘制的 `clipRect` 四周外扩 `LyricHighlightInset`(3dp)/行高 8%，抬升与放大后仍然完整 |

## 2. m3e 分段列表（"相邻小圆角 / 整体大圆角"）

- 新增 `theme/SonaShapes.kt`：`GroupPosition`（SINGLE/FIRST/MIDDLE/LAST）+
  `groupedItemShape(position, outer, inner)`。组首行上侧大圆角、组末行下侧大圆角、
  中间行四角小圆角；外半径小于内半径时夹紧（方形档不会出现反向圆角）。
- `SonaTheme` 现在把 `sonaShapes(scale)` 传给 `MaterialExpressiveTheme`：material3 自带
  组件（Button/Card/Sheet/Menu/TextField…）与 `SonaUi` 自定义圆角第一次使用同一套半径，
  "圆角程度"dial 也因此作用于 m3 自带组件。
- `SettingRow` / `SongRow` / 歌单行 / 榜单单行 / About 卡片 / 搜索框 / 工具药丸全部改到
  `SonaUi.groupedShape(...)`：外侧 16dp 页边距，行间发丝缝（歌曲行 1dp、设置与选项 2dp），
  不再"一行一张独立小卡"。
- 设置页每个组按 FIRST/MIDDLE/LAST 编号（含条件出现的"色彩方案"行），列头与行首用同一
  水平基准对齐（28dp = 16 外边距 + 12 行内边距）。

## 3. 选项行：不再用裸 RadioButton

新增 `components/GroupedList.kt`：`GroupedItem` / `ChoiceRow` / `GroupLabel` / `GroupedIcon`。
整行是可点表面，选中行铺 `secondaryContainer` + 右侧勾选，选中态同时导出到语义树；
显式清零 `LocalMinimumInteractiveComponentSize`，避免每个选项行下方多出 48dp 内边距的空白。
音质 / 音效 / 倍速 / 排序 / 逐字高亮 / 引导页的所有单选组都换成它，`HorizontalDivider`
也不再出现在这些分段列表里。

## 4. 首次启动引导与开屏

- `components/LaunchMotion.kt`：`SonaSplashScreen`（品牌标志 + 径向光晕 + 进度弧 + 字标
  上浮 + 整体淡出，1.25s；系统动画关闭/省电时立即结束）、`SonaMark`（纯画布标志）、
  `rememberStaggeredEntry`（70ms 交错入场）。
- `themes.xml` 增加 `windowSplashScreenBackground / AnimatedIcon / IconBackgroundColor`
  与 `windowBackground`，冷启动第一帧就是品牌色，不再白闪；Compose 层开屏与系统 splash
  使用同一标志与底色。
- `SonaApp` 在最前展示开屏，`rememberSaveable` 保证旋转/回前台不重播；数据加载照常预热。
- 引导页重做：品牌头（`SonaMark` + 页码）、页面视差（0.28 倍速 + 0.06 缩放 + 淡出）、
  每个元素按固定 index 交错入场（循环项用 `key(...)` 保证槽位独立）、m3e 药丸页码指示、
  选项改用 `ChoiceRow`。

## 5. 收藏按钮回到沉浸封面

歌单详情页的收藏按钮从顶栏移到封面按钮组，与"播放"并排：低透明白底 + 白色图标文字的
玻璃按钮（`CollectionGlassButton`），收藏态实心星 + 更亮的底与描边；折叠后封面不可见时
仍可从右下角页面工具进入。

## 6. 配色盘（参考图三）

紧凑单行：36dp 对角双色圆（种子色 / 派生 primary）+ 名称 + 5 个互不重叠的 14dp 色调圆点
（primary / primaryContainer / secondary / secondaryContainer / tertiary）+ 选中勾。
行高 56dp、相邻行 2dp、选中铺 `secondaryContainer`；列表可滚动，小屏/大字号不会挤掉"确定"。
原来 6 个 14dp 叠环（-6dp 间距）会让圆点互相压住、"后面的种子色"看不清。

## 7. 全量排查：哪些页面/控件还不像 m3e

先按"圆角来源 / 行容器 / 分隔线 / 选中态 / 动效"五项逐个页面过了一遍，结论如下
（✅ 本轮已改，◻ 本来就没问题，⚠ 仍留 TODO）：

| 页面 | 圆角/形状 | 行容器 | 分隔线 | 选中态 | 结论 |
|---|---|---|---|---|---|
| 首页 Home | ✅ 榜单入口、歌曲行 | ✅ 歌曲行分段 | ◻ | ◻ | 完成 |
| 我的 Mine | ✅ 歌单/历史/收藏行 | ✅ 分段（首末大圆角） | ⚠ 会员卡内仍用 `HorizontalDivider`（卡内两行，属表格型信息，暂留） | ◻ | 完成 |
| 设置 Settings | ✅ 全部 `SettingRow` | ✅ 分段 + `GroupLabel` | ✅ 已移除 | ✅ `ChoiceRow` | 完成 |
| 播放历史 History | ✅ 歌曲行分段 | ✅ | ◻ | ◻ | 完成 |
| 搜索 Search | ✅ 结果行分段 | ✅ 三段列表各自成组 | ◻ | ◻ | 完成 |
| 歌曲集合 SongCollection | ✅ 专辑行分段、封面 `cardShape` | ✅ | ◻ | ◻ | 完成 |
| 榜单 Charts | ✅ 封面 `coverShape` | ◻ | ◻ | ◻ | 完成 |
| 榜单详情 ChartDetail | ✅ 封面、歌曲行分段 | ✅ | ◻ | ◻ | 完成 |
| 每日推荐 Recommend | ✅ 封面、歌曲行分段 | ✅ | ◻ | ◻ | 完成 |
| 歌单详情 PlaylistDetail | ✅ 封面按钮、行分段 | ✅ | ◻ | ✅ 收藏玻璃按钮 | 完成（收藏已回到封面） |
| 缓存管理 Cache | ✅ 四行改成分段列表 + 上限面板 | ✅ | ✅ 已移除 | ◻ | 完成 |
| 关于 About | ✅ 卡片 `groupedShape` | ◻ | ◻ | ◻ | 完成 |
| 登录 Login | ✅ 二维码底板、选项行 | ✅ | ◻ | ✅ `ChoiceRow` | 完成 |
| 播放器 Player | ◻ | ◻ | ◻ | ◻ | 本来就好（进度条 2dp 直角是刻意的） |
| 播放器快设 QuickSettings | ◻ 药丸按钮 | ◻ | ⚠ 歌词页内三条 `HorizontalDivider` 保留为"参数区 / 开关区 / 源信息"之间的语义分组 | ✅ `ChoiceRow` | 基本完成 |
| 歌词页 Lyrics | ✅ 行/控制条 | n/a | n/a | n/a | 动效修复见 §1 |
| 引导页 Onboarding | ✅ | ✅ | ✅ | ✅ | 重做，见 §4 |
| 各个 Sheet | ✅ 封面/选项统一 | ✅ | ⚠ 队列/歌曲操作 sheet 的列表分隔线保留（浮层内的长列表，暂无 m3e 对照） | ✅ | 基本完成 |

## 8. 其余粗糙点

- 排行榜 / 榜单详情 / 每日推荐的封面圆角、电台面板圆角、搜索框、工具药丸、登录二维码底板、
  歌手选择与添加歌单 sheet 的封面圆角统一到 `SonaUi`（跟随 dial），清掉硬编码 6/8/10/12/14/20/24/28dp。
- "我的"页的播放历史与歌单行改为分段列表（首末行外圈大圆角）。
- 首页"排行榜"入口从裸行改为分段列表行（圆角容器 + 圆角图标底）。

## 验证范围

新增纯函数/组合单测：

- `GroupedShapesTest`：四个位置的四角半径、越界 index、方形档夹紧、`sonaShapes` 跟随 dial。
- `LaunchMotionTest`：两条 emphasized 曲线的端点与前后段快慢、开屏总时长。
- `GroupedListTest`：选中态导出到语义树、整行可点、禁用行不触发、行高 ≥48dp。
- `SplashAndOnboardingTest`：无动效时开屏立即结束、开屏展示标志与字标、引导页首屏必须勾选
  条款后才出现"下一步"。

本沙箱没有 Java/Android SDK（`gradlew` 会以 `JAVA_HOME is not set` 退出），改动靠 CI 在 PR SHA 上
编译与回归。dev.25 这一批的实测结论（run 48969850001 / 48969850009）：

- `assembleDebug` + `testDebugUnitTest`（Robolectric SDK 30/31 与 36）：**通过**。
- 模拟器 UI 测试 API 30 / API 31：**通过**。
- 模拟器 API 36：`PlayerDeviceTest.compactLargeFontLyricsStayAboveControlsInNormalAndImmersiveModes`
  失败，且**同一个用例在本次改动之前的 main（`d3128ba`）上同样失败**（同样的
  "Test run failed to complete. Expected 9 tests, received 6"），属既有的设备/模拟器不稳定，
  与形状 / 设置改动无关，另行跟进。
- 期间修掉的测试基础设施问题：`SonaApp` 的冷启动开屏会先独占 1.25s，导致
  `AppNavigationSeekTest`（20 个用例）与 `MiniPlayerReopenDeviceTest` 首帧找不到
  `mini-player`。`SonaApp` 现在暴露 `showSplash: Boolean = true`，上述两组测试传 `false`；
  开屏本身由 `SplashAndOnboardingTest` 直接测。

## 9. "部分消失"回归（dev.25 修复）

截图（2026-12-12 17:32）里设置页只有 **分组首行 / 末行**不见：外观组的"显示模式与圆角"、
"主题色"，播放与存储组的"在线播放音质"整行透明但**仍占着行高**，中间行（AMOLED、音效、
亮屏、波浪进度条）正常。

### 根因

`SonaGroupShapes.outerRadius = 28dp × shapeScaleFactor`，全圆档 ×1.6 = **44.8dp**；
设置行高 72dp，`2 × 44.8 > 72`。圆角矩形的半径超过半高后，渲染层会把这个 outline 判为
无效，`Modifier.clip()` 退化成**空裁剪** —— 内容不可见、布局照旧，于是页面上留下与行高等高的
空白。只有首行/末行用外圈半径，所以"消失的永远是首末行"，与用户点的是"深浅色 / 主题色 /
在线播放音质"无关，是**任何分组首末行**都会中招。

同类风险：卡片 `cardShape`（20×1.6=32dp）、sheet（28×1.6=44.8dp）、`PersonalRadioCard`
（28dp×1.6）、行内 40dp 图标底 / 34dp 双色圆 / 24dp 勾选圆、22dp 主题色小圆。

### 修法

1. `SonaShapes.ClampedRoundedShape`：自定义 `Shape`，在 `createOutline` 里按**真实尺寸**把每个角
   夹到 `min(宽, 高) / 2`，可选 `minHeight` 作为额外上限。`groupedRowShape`、`cornerShape`、
   `SonaUi` 的 `cardShape/controlShape/sheetShape/expressiveShape/pillShape/coverShape/coverShapeIn`
   全部改走它 —— 任何档位都不会再产出空轮廓；小元素自然退化成圆/胶囊。
2. `SonaTheme`：圆角系数改为 `animateFloatAsState`，并且**同一个动画值**同时喂 `SonaUi` 和
   material3 的 `Shapes`，避免切档那一帧两套半径不同步。
3. 调用点补精确行高：`SettingRow` 72dp、`SongRow` 64dp、`GroupedItem/ChoiceRow` 56dp、
   `AboutScreen` 96/104dp、`CacheScreen` 88/56dp、`MineScreen` 74dp……等。
4. `GroupedShapesTest` 新增三条断言：72dp 行的四个角 ≤ 36dp、40dp 元素半径收到 20dp、
   普通卡片仍按 token 取半径。

### 外观组重排

- "显示模式与圆角"原来把 3+3 个 36dp 图标塞进行尾，行高被撑到 ~100dp（也是被裁掉的受害者
  之一）。改为独立一行：标题/副标题 + 两排 m3e 单选胶囊（`PillChoiceRow`）。
- 分组从"裸行"改为**三层 tonal**：画布 `background` → 组底板 `surfaceContainerLow` →
  行 `surfaceContainerHigh`。底板自带圆角与 6dp 内边距，行内 inset 由
  `LocalGroupRowInset` 归零，2dp 发丝缝才落在底板上而不是漏到画布。
- 行位置改用 `GroupPosition.of(index, count)` 推导（色彩方案行按是否手动配色动态计数），
  不再手写 FIRST/MIDDLE/LAST 而错位。

### 色彩方案弹层

- 色阶带取代 5 个独立圆点：同色相 80/65/50/35/20 tone，18dp 圆、`-6dp` 负间距叠压（共 66dp）。
  旧实现走 `m3ColorScheme` 的 primary/secondary/tertiary，低亮种子（珊瑚、琥珀）会算出
  互不相关、明暗乱跳的色点。
- 弹层表面改 `surfaceContainerHighest`（第三层），宽度直接取锚点宽度（锚点已铺满底板）。

### 阶段 3「自定义」颜色：持久化策略（只存一个种子色）

`SonaSettings.customSeedArgb: Int?` 存 `0xAARRGGBB`，`SettingsRepository.update()/load()`
双端读写（`custom_seed_argb`，0 视为"未设置"）。**不**存整套 token：
`m3ColorScheme` 从种子派生全部 16+ 个槽位，存派生值会和派生算法版本脱钩；
m3e-canvas 的"微调"面板也是展示 `swatch | token | #HEX` 的只读视图。
界面入口在"色彩方案"弹层末尾的"自定义"行（基准色 + HEX + 8 个快捷色点），
收起即清空字段、退回预设色板。

### 版本号

一直是 `1.0.0-dev.24`：dev.23 (`54c84f0`) / dev.24 (`51da726`) 两次 bump 之后没有任何提交再动它，
所以安装包看起来"停在旧版本"。本次提升为 `versionCode 25` / `versionName "1.0.0-dev.25"`。
release 构建的流程是：**每个功能批次最后一个提交顺手 bump**，否则版本号会一直落后于代码。
