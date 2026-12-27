# M3 Expressive：界面组件与视觉层级

## 约定

- 页面画布使用 `background`；平铺歌曲列表保持透明，不为每首歌添加卡片。
- 设置列表的承托使用 `surfaceContainerLow`，分组选项默认使用 `surfaceContainer`，弹层及更高一层使用 `surfaceContainerHigh`；选择态使用 `secondaryContainer` 和相应的内容色。
- 共用设置行采用 Material 3 `ListItem`，由 Material 处理标题、副标题、leading/trailing 对齐与可访问性；外层只负责分组背景、点击及展开内容。圆角只作用于背景绘制，不裁剪文字和开关。
- 交互态优先使用 Material 的 indication/state layer，不再给每行叠加自制按压缩放。位置或形状变化与颜色变化分别使用不同运动；有机形变仅放在引导页和主播放按钮，并尊重系统关闭动画及省电设置。
- 平铺歌曲的选中态和当前播放态必须同时可辨认，专辑歌曲使用曲目数字代替封面。语义和动作不能依赖颜色。

## 已覆盖范围与限制

本轮改造共享设置行与分组选项组件、其下所有调用处，并保留先前的主题色阶、播放器和歌曲行设计。封面图片、歌词绘制、沉浸式渐变、电台唱片和复杂播放手势具有专门布局，不应机械替换为卡片；它们仍保留各自实现，并应在后续视觉验收中逐页检查。

验证包括分组选择语义、大字号开关与文字、设置圆角切换像素渲染、各 API 构建与模拟器回归。模拟器不能替代真机上的不同字体、动态色和性能检查。

## dev.28 起的硬约束（新增）

- **列表边距只走 token**：`SonaUi.listGutter`(8) + `SonaUi.rowInset`(12) = `listContentInset`(20)。
  列头、骨架、空态、定位高亮必须用同一基准，禁止再写字面量 16/28。
- **顶栏只用 `SonaTopBar`**（或播放/详情页各自的封面 scrim）。禁止裸 `TopAppBar` 不设 colors：
  默认 `surface` 容器与 `background` 画布有色差，会在屏幕顶部留一条色带。
- **涟漪 alpha 全局统一**（pressed 0.10 / focused 0.10 / hovered 0.08 / dragged 0.16）。
  自定义按压动效必须说明替代了什么 state layer，不能只是"忘记加 indication"。
- **blob 只做原地形变**：不参与 shared element 转场；呼吸类动画不得使用
  `rememberInfiniteTransition`（省电与"移除动画"下不会停），统一用 `rememberBreatheAmount`。
- **播放页背景是"封面取色 → 黑"**，遮罩用黑色而非 `background` 色；
  想调深请改 scrim 的分段 alpha，不要改回画布色。
