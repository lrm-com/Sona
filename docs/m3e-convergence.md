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
