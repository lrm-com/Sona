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

本沙箱没有 Java/Android SDK（`gradlew` 会以 `JAVA_HOME is not set` 退出），以上改动**未经本地
编译**；实际编译与 Robolectric 由现有 CI 在 PR SHA 上执行，结果以该次 Checks 为准。JVM
回归不等于真机帧率、GPU 模糊、系统 splash 过渡与真实账号联调验收。
