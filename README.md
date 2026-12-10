# Immersive Prospecting（沉浸工程探矿）

Immersive Engineering 1.21.1 NeoForge 的独立探矿附属模组。

- 【Minecraft】 1.21.1
- 【NeoForge】 21.1+
- 【依赖】 Immersive Engineering 12.4.2+
- 【许可】 MIT

【📄 完整更新日志】见仓库根目录 [CHANGELOG.md](CHANGELOG.md) / [Releases](https://github.com/aszqb1125763/immersive-prospecting/releases)

## 安装

1. 从 [Releases](https://github.com/aszqb1125763/immersive-prospecting/releases) 下载 `immersiveprospecting-1.0.0.jar`
2. 把 jar 放进 `mods/`
3. 确保 `mods/` 里有 Immersive Engineering 12.4.2 或更新版本
4. 启动游戏（服务端与客户端都要装，这是双向模组）

## 两个物品

| 物品 | ID | 用途 |
|---|---|---|
| 手持岩芯钻井机 | `immersiveprospecting:core_drill` | 右键准星方块（或脚下）取芯，生成 IE 岩芯样本。一次写入该点【全部】候选矿脉，不用随机抽样。 |
| 矿脉扫描仪 | `immersiveprospecting:vein_scanner` | 按住右键蓄力 2 秒，扫描半径 512 格内的真实矿脉，打开分布图。 |

## 矿脉分布图

视觉沿用技能树模组的一套规范：深黑面板 `0xFF101010`、天蓝标题条 `0xFF87CEEB`、金色标题 `0xFFFFD700`、
半透明蓝紫边框 `0x554488AA`、圆角 8/6、按钮深蓝底 + 天蓝边。

- 背景叠加地形底图：服务端按 16 格步长采样 33×33 的高度与生物群系（水面按深度渐蓝、沙滩、
  草地按生物群系草色、高处转岩石灰、雪线转白），压暗 62% 作底衬
- 画的是 IE 真实矿脉几何：圆心 + 半径 + 已采次数，不是逐点采样拼的格子
- 左键拖拽平移、滚轮缩放（以鼠标位置为中心）、右键把视图中心移到鼠标处
- 右侧列表按【矿脉类别】聚合：每类一行，显示 `×数量`；点击展开才列出该类每一处（距离 + 坐标），
  同时在地图上把同类矿脉全部保持高亮、其它类别淡化
- 搜索框按矿脉名 / ID 过滤类别；「全部」按钮清空过滤、收起所有类别、取消选中
- 悬浮/选中提示显示：距离、半径、【具体产出（物品名 + 概率，最多 5 条）】、开采状态、生成权重、坐标
- 选中矿脉后侧栏底部出现操作条：有 OP 是「传送到此处」，无 OP 是「无 OP 权限 · 已标记光柱」
- `R` 重置视图，`C` 居中到最近矿脉，`F` 居中到选中矿脉/选中类别，`↑/↓` 滚动列表

### 地形图的限制

只采样【当前已加载的区块】（`getChunkNow`，绝不阻塞加载），所以地形底图只覆盖玩家探索过的范围，
其余是深色底。这样做是为了避免一次扫描把上千个区块同步生成、把主线程卡死。

### 传送与光柱

- 传送是服务端权威：客户端只发矿脉中心坐标，服务端用 `hasPermissions(2)` 校验 OP，
  再按 64 格容差回查矿脉表确认存在后才 `teleportTo` 到地表，不信任客户端其它数据
- 无 OP 玩家关界面时，在选中矿脉中心升起一道同色光柱（两片交叉发光面 + 柱底粒子，持续 60 秒），
  照着地图走过去即可

## 扫描仪的使用动画

- 按住右键进入望远镜视角，期间环绕玩家上升青色光点 + 电弧粒子，每 10 tick 一声节拍提示音
- 蓄满释放：信标激活音 + 服务端扫描，结果一次性推给客户端


## 为什么不用 `getRandomMineral`

IE 1.21.1 的 `ExcavatorHandler.getRandomMineral(level, pos)` 实现是：

```java
getMineralWorldInfo(level, pos).getMineralVein(ApiUtils.RANDOM)
```

即【按权重从全局 RANDOM 随机抽一条矿脉】。用它逐点采样画地图，同一位置每次结果都可能不同，
相邻格子会互相矛盾。所以本模组改为直接读：

- `ExcavatorHandler.getMineralVeinList()` → 该维度全部 `MineralVein`（`pos` + `radius` + `depletion`）
- `ExcavatorHandler.getMineralWorldInfo(level, pos).getAllVeins()` → 某点命中的全部候选矿脉及权重（取芯用）

## 构建

```powershell
$env:JAVA_HOME="C:\Program Files\Zulu\zulu-21"
cd F:\IDEA\immersiveprospecting
& "C:\Users\Administrator\.gradle\wrapper\dists\gradle-8.8-bin\dl7vupf4psengwqhwktix4v1\gradle-8.8\bin\gradle.bat" build --no-daemon
```

产物：`build\libs\immersiveprospecting-1.0.0.jar` → 复制到 `E:\CurseForge\Instances\单模组生存\mods`。

依赖 IE 12.4.2 与 IP 4.5.0 的 jar 放在 `libs\`（compileOnly + runtimeOnly）。

## 图标

`tools\gen_textures.py` 生成 `textures\item\*.png`（16×16），改图标重跑即可。

## 已验证

- Gradle 构建通过（JDK 21 / Gradle 8.8 / ModDevGradle 2.0.78）
- 专用服务器加载通过：Mod List 含 Immersive Prospecting 1.0.0，`Done (0.464s)`，配方 2458 条无解析错误
- 客户端 GUI 尚需进游戏实测

## 已知限制

- 扫描半径固定 512 格（`VeinScannerItem.RANGE`），矿脉收满 2048 条后按距离截断
- IE 矿脉没有 Y 轴数据，图上不显示高度
- 同存档里若同时装着 `veinscanner`，两者物品各自独立、互不影响
- 底图只采样已加载区块；缩放时纹理是拉伸的，放大 2 倍以上会有像素块（最近邻，保留原版地图观感）

## 兼容性与安全检查（2026-12-10）

| 检查项 | 结果 |
|---|---|
| 服务端加载 | ✅ 专用服务器实测 `Done (0.5s)`，配方 2458 条无解析错误 |
| 客户端类隔离 | ✅ `ClientPayloadHandlers` 只在 `FMLEnvironment.dist == CLIENT` 时注册；服务端注册空 handler |
| 网络包注册 | ✅ `playToServer` 两端一致；`playToClient` 按 dist 分支，codec 相同不破坏协商 |
| 运行时纹理 | ✅ `prospect_map` / `prospect_veins` 均在 `removed()` 中用 `TextureManager.release` 释放 |
| 静态状态 | ✅ 只有 `veinAlpha`（float）与光柱状态（几个基本类型），无静态集合/缓存泄漏 |
| 传送安全 | ✅ 服务端 `hasPermissions(2)` 校验 + 64 格容差回查矿脉表，不信任客户端坐标 |
| 模组 ID 冲突 | ✅ `immersiveprospecting` 命名空间独有；物品/配方均在此命名空间下 |
| 与 veinscanner 共存 | ✅ modid 与物品 ID 均不同，可同时安装 |

## 许可

MIT，见 [LICENSE](LICENSE)。
