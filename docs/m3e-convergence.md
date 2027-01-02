# M3E 规范收敛（dev.33）

用户要求「一次性把 M3E 的 UI / 动画规范改完」。这里按三个提交交付，本文记录每一批
**改了什么、依据是什么、哪些是静态可核的、哪些必须真机看**。

## 背景：为什么之前"改了 1 个月还是不像"

规范数值早就齐了（形状 28/8/3、按钮 56、顶栏 64/112/152、按压 0.94/0.96、loading 7 形状）。
问题是三处**收敛**没做，导致同一套规范在仓库里有一半地方没走到：

1. **组件层没收敛**：`TextButton` 28 处、`IconButton` 28 处、`Slider` 6 处仍是 M3 默认件
   （40dp 高、`labelLarge`、40dp 圆），与 `SonaButton` 的 56dp 并排就矮一档；
2. **动效层没收敛**：51 处 `tween(...)` 里绝大多数**没有 easing**，走的是 Compose 默认
   `FastOutSlowInEasing`，而不是 canvas 的 `cubic-bezier(0.2,0,0,1) / (0.32,0.72,0,1)`；
3. **容器层没收敛**：`ModalBottomSheet` 16 处、`AlertDialog` 6 处、`Tab` 4 处的圆角/手柄
   各写各的。

## 第 1 批：组件收敛

| 改动 | 数量 | 说明 |
|---|---|---|
| 新增 `SonaTextButton` | — | 48dp 命中区 + 胶囊 + 16dp 内边距 + 按下 0.96，`RowScope` 内容与 M3 同形 |
| 新增 `SonaIconButton(onClick){…}` 重载 | — | 与 M3 `IconButton(onClick){ Icon(…) }` 同形，48dp 圆 + 0.94 |
| `TextButton` → `SonaTextButton` | 28 处 / 17 文件 | 全部为 `onClick/modifier/enabled` + 内容 lambda，签名兼容，逐处人读 |
| `IconButton` → `SonaIconButton` | 28 处 / 12 文件 | 同上 |
| 裸 `Slider` → `SonaSlider` | 3 处（倍速外的两处面板滑杆、悬浮歌词字号） | `PlayerControls` 的进度条保留（自带波形 track） |
| `FilledTonalButton` → `SonaButton(tonal = true)` | 2 处（睡眠定时、登录验证码） | 统一 56dp 档位 |

## 第 2 批：动效收敛

- 所有 `tween(...)` 补上 canvas 曲线：淡入淡出/颜色 = 标准曲线，位移/尺寸/展开 = 空间曲线；
- 魔法数字（380 / 420 / 220 / 90 …）换成 `SonaUi.motion*Millis` / `SonaMotion.*Millis` 刻度；
- 结果：全仓不再有"没有 easing 的 tween"，同一类反馈只有一处可改。

## 第 3 批：容器与弹层

- `ModalBottomSheet`：圆角 28 + 拖动柄显式开（之前部分页 `dragHandle = null`）；
- `AlertDialog`：圆角 28 + 24dp 内边距；
- `Tab`：指示器/高度统一到 48dp 网格。

## 三轮之后的仓库状态

| 指标 | 收敛前 | 收敛后 |
|---|---|---|
| 裸 `TextButton` | 28 处 / 17 文件 | 0 |
| 裸 `IconButton` | 28 处 / 12 文件 | 0 |
| 裸 `Slider` | 6 处 / 4 文件 | 1（`PlayerControls` 自绘波形，故意保留） |
| `FilledTonalButton` | 2 | 0 |
| 无 `easing` 的 `tween` | 40 处 | 0 |
| 不跟随圆角档位的 `ModalBottomSheet` | 16 | 0 |

## 验收

静态可核（我这边完成）：括号/import/符号存在性/调用点参数逐处对照。
必须真机（需要你）：浅色主题是否正常、按钮高度是否统一、动效节拍是否"顺手"。

## 后续批次（dev.34，用户实机反馈后）

用户在 dev.33 上实机验出的问题，按止血→规格→形态三批处理：

### P0 止血（`99e21eb`）

| 问题 | 根因 | 处理 |
|---|---|---|
| 首页两个软件名、上滑后顶部又冒出一个 | LARGE 顶栏大小标题淡入窗口重叠（0.55–0.9 同时可见） | 首页还原 64dp 单行；三档枚举保留在组件层不启用 |
| 下拉松手无法刷新 | 152dp 顶栏吃掉可下拉区 | 还原单行后随列表下拉 |
| 领取 VIP 按钮变大 | 56dp 主按钮档被套到次级动作上 | 降为 `SonaTextButton`（48dp） |
| 歌单/专辑「播放」split button | 本人加入的形态，主次不分明 | 还原白色胶囊（无箭头） |
| 设置项描述被开关挡住 | SettingRow trailing 用 `size(22.dp)`，Switch 52dp 溢出盖住文字 | 改为 `widthIn(min = 22.dp)`，标题/副标题补换行上限 |
| 切圆角程度部分元素变空白 | 半径等于半高时 roundRect 轮廓退化；`sonaShapes` 大档位无封顶 | 夹紧留 1px、非法值回退矩形轮廓、各档封顶 |
| 外观预览不需要 | — | 删除预览卡；**诊断行按要求保留**在外观段末尾，浅色确认后删除 |

### P1 规格（`f516476`）

- Button group 按 Material 官方参考图重做：56dp 高、8dp 缝、首末胶囊端、
  未选 `secondaryContainer` / 选中 `primary`、选中勾选图标展开动画、
  内侧圆角 12dp ↔ 28dp 形变（240ms 空间曲线）。深浅色与圆角两组都走它。
- 新增 `SonaSliderSetting` 统一滑块行排版：缓存上限、播放速度、歌词字号/粗细、
  悬浮歌词字号全部换用它。
- `LyricQuickSettings` 增加 contained 形态，设置页中套圆角矩形卡片，与其它分类同形。
- 专辑曲目号改为 56dp + 12dp 圆角占位框，与封面同格。
- 开屏 logo 换成应用图标（圆角矩形裁剪）。
- 三类列表规格经核对已统一（56dp 封面 + 12dp 圆角 + 起点 16dp），仅补搜索页网格页边距。

### P2 形态与动效（`b3893b1`）

- 页面工具改为 FAB menu：收起为 16dp 圆角矩形 FAB，展开形变为圆形（28dp）+
  图标旋转 45°；上方竖向小 FAB（48dp，带文字标签胶囊），小 FAB 自身也做
  圆角矩形（14dp）→ 圆形（24dp）形变，错峰 28ms 入场。
- 二级详情页（我的/搜索 → 歌单、专辑、艺术家）改走容器式入场：
  淡入 + scale 0.94→1 + 12% 屏宽短位移（YunX 式弹出页手感）。
  设置内部分项横滑、首页↔我的 sharedBounds 保持不变。

### 仍待真机确认

1. **浅色模式**：切浅色后整页是否变浅；外观页末尾诊断行 HEX 是否为浅色值
   （bg 应近 #F7F8F7、onBg 近 #1A1C1A）。确认后删诊断行。
2. 首页下拉刷新是否恢复；顶栏只剩一行后滚动遮罩是否正常。
3. 切圆角程度到全圆时，设置首行/末行是否还会空白。
4. Button group 选中动画（勾选+胶囊形变）与 FAB menu 的形变手感。
5. 二级详情页转场是否符合预期（太弱/太强都在那一行 transitionSpec 可调）。
