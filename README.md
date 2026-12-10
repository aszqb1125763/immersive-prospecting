# Immersive Prospecting（沉浸工程探矿）

Immersive Engineering 1.21.1 NeoForge 的独立探矿附属模组。

- 【Minecraft】 1.21.1
- 【NeoForge】 21.1+
- 【依赖】 Immersive Engineering 12.4.2+
- 【许可】 MIT

【📄 完整更新日志】见仓库根目录 [CHANGELOG.md](CHANGELOG.md) / [Releases](https://github.com/aszqb1125763/immersive-prospecting/releases)

## 安装

1. 从 [Releases](https://github.com/aszqb1125763/immersive-prospecting/releases) 下载 `immersiveprospecting-1.1.0.jar`
2. 把 jar 放进 `mods/`
3. 确保 `mods/` 里有 Immersive Engineering 12.4.2 或更新版本
4. 启动游戏（服务端与客户端都要装，这是双向模组）

## 探矿物品

| 物品 | ID | 用途 |
|---|---|---|
| 手持岩芯钻井机 | `immersiveprospecting:core_drill` | 右键准星方块（或脚下）取芯，生成 IE 岩芯样本。一次写入该点【全部】候选矿脉，不用随机抽样。 |
| 矿脉扫描仪 | `immersiveprospecting:vein_scanner` | 按住右键蓄力 2 秒，扫描半径 512 格内的真实矿脉，打开分布图。 |

## 挖掘机产出插件

空手右键斗轮采矿机（任意一块）打开插件面板。矿机自带 1 个槽，放入插件立即生效，4 级只能选一个。

### 数值基准

IE 原版挖掘机的真实节奏（按 12.4.2 字节码实测）：

- `rotation` 每 tick 转 `excavator_speed` 度（默认 1.0），每 45° 才有 5° 的挖矿窗口；
- 每个窗口只处理 1 个桶、产出 1 个物品 → 1 个 / 45 tick ≈ 0.44 个/秒，一圈 8 个桶共 18 秒；
- 耗电是每 tick 扣 4096 Flux（`excavator_consumption` 默认 4096），不是每次挖矿才扣。

插件按「单次窗口产出几个」放大，耗电倍率略低于产量倍率，所以升级后单位能耗反而下降：

| 等级 | 单次产出 | 实际产能 | 耗电倍率 | 每 tick 耗电 | 单位能耗 |
|---|---|---|---|---|---|
| 原版 | 1 | 0.44 个/秒 | ×1 | 4,096 | 184,320 |
| I | 2 | 0.89 个/秒 | ×1.5 | 6,144 | 138,240 |
| II | 4 | 1.78 个/秒 | ×3 | 12,288 | 138,240 |
| III | 8 | 3.56 个/秒 | ×6 | 24,576 | 138,240 |
| IV | 16 | 7.11 个/秒 | ×12 | 49,152 | 138,240 |

能量容量同步放大到 96,000 / 192,000 / 384,000 / 768,000，缓冲时间与原版一致（约 15.6 tick）。
高等级必须持续供电（高压线、大电容组），否则会像原版一样一断电就停。

### 流水线配方

4 个插件不再由工作台直出，必须先把对应的 IE 机器建好、通电、跑起来：

| 步骤 | 机器 | 产出 | 输入 |
|---|---|---|---|
| 1 | 合金炉 | 粗制机架 ×2 | 铁锭 ×2 + 镍锭 ×1 |
| 2 | 金属压模（铁板模具） | 探矿核心 | 粗制机架 |
| 3 | 金属压模（齿轮模具） | 伺服驱动 | 钢锭 ×2 |
| 4 | 搅拌机 | 红石酸 | 水 250mB + 红石粉 |
| 5 | 灌装机 | 通量矩阵 | 伺服驱动 + 红石酸 500mB |
| 6 | 电弧炉 | 量子核心 | 通量矩阵 + 银锭（添加剂） |
| 7 | 榨油机 / 发酵罐 / 炼油厂 | 生物柴油 | 种子→植物油，苹果→乙醇，+硝石粉 |
| 8 | 灌装机 | 稳定量子核心 | 量子核心 + 生物柴油 1000mB |
| 9 | 粉碎机 | 钢粉 / 铁粉 | 钢锭 / 铁锭 |

最终在装配台（或工作台）组装，四步的材料逐级递增：

- I 级：探矿核心 + 铁板 ×4 + 铁构件 ×2 + 红石
- II 级：伺服驱动 + I 级 + 钢板 ×4 + 钢构件 ×2 + 铜线 ×2
- III 级：通量矩阵 + II 级 + 重型工程块 ×4 + 钢粉 ×3
- IV 级：稳定量子核心 + III 级 ×2 + 重型工程块 ×4 + 铁粉 ×2

覆盖 IE 加工机器 12 台：合金炉、电弧炉、高炉、焦炉、粉碎机、金属压模、装配台、
搅拌机、炼油厂、灌装机、发酵罐、榨油机（约占 IE 全部加工机器的 86%）。
焦炉通过高炉燃料进入链条，高炉负责炼钢，粉碎机负责钢粉/铁粉。

### 为什么不是 ×8 / ×16 / ×32 / ×64

旧版本按「每 tick 产 1 个」估算倍率，实际原版是 1 个 / 45 tick。按旧值 ×64 相当于
28 个/秒，耗电要 524,288/t，而且产量倍率比耗电倍率小，单位能耗翻倍，越升级越亏。
现在按真实频率重新标定，四级都是「更快 + 单位电更省」。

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

产物：`build\libs\immersiveprospecting-1.1.0.jar` → 复制到 `E:\CurseForge\Instances\单模组生存\mods`。

依赖 IE 12.4.2 与 IP 4.5.0 的 jar 放在 `libs\`（compileOnly + runtimeOnly）。

## 图标

`tools\gen_textures.py` 生成 `textures\item\*.png`（16×16），改图标重跑即可。

## 已验证

- Gradle 构建通过（JDK 21 / Gradle 8.8 / ModDevGradle 2.0.78），产物 1.1.0
- 专用服务器加载通过：Mod List 含 Immersive Prospecting 1.1.0，`Done (0.258s)`，
  2607 条配方无解析错误
- 启动自检 ALL PASS：4 级数值 2/4/8/16 与 ×1.5/×3/×6/×12 全部匹配，
  10 个插件与流水线配方 10/10 加载
- 挖矿速率实机实测（专用服务器里真放一台斗轮采矿机 + 桶轮，通矿脉供电，每阶段 240 tick）：
  无插件 2 个、I 级 10 个、IV 级 80 个；耗电 4096 / 6144 / 49152 Flux/t；
  IV 级容量 768,000；断供后 active=false、不再产出
- 客户端 GUI 与贴图尚需进游戏实测（贴图为程序生成的 16×16 像素图）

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
