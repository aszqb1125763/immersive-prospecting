# CurseForge 首发指南（Immersive Prospecting 1.1.1）

当前状态：GitHub 已有 v1.0.0 / v1.1.0 开发历史；CurseForge 从未上传任何文件。
因此这次是【首发】，CurseForge 上只需要一个文件：`immersive_prospecting-1.21.1-NeoForge-1.1.1.jar`。
1.0.0 / 1.1.0 的材料已归档到 `_archive/`，不要上传，否则页面上会出现没人下载过的旧版本。

## 一、本目录文件

| 文件 | 用途 |
|---|---|
| `description.md` | 项目页面描述（首发版，覆盖 1.1.1 全部内容）。创建项目时粘贴 |
| `changelog-1.1.1.md` | 首发文件页的更新日志（Markdown）。上传文件时粘贴 |
| `short-copy-zh-en.txt` | Summary 单行字段 + 中英短版描述（备用，页面上方简介用） |
| `curseforge-icon-400.png` | 项目头像，400×400（必填） |
| `full-report-1.1.1-first-release.txt` | 内部完整技术报告（配方/数值/实测/发布清单），不用上传 |
| `upload-curseforge.py` | 脚本上传（备用，见第四节） |
| `immersive_prospecting-1.21.1-NeoForge-1.1.1.jar` | 要上传的发布文件本体（`build/libs/immersiveprospecting-1.1.1.jar` 按命名规范重命名，同一份内容，不进 git） |
| `_archive/` | 未发布的 1.0.0 / 1.1.0 旧材料，仅供查阅 |

发布文件本体在 `release/curseforge/immersive_prospecting-1.21.1-NeoForge-1.1.1.jar`
（`F:\IDEA\输出jar\` 下也放了一份同名的，方便直接拖拽上传）：

- 大小 203,657 字节
- SHA-256 `0D8FB2105CEE69F26901E438316AEA9D333F422F09A46D64571CCAD3760FEB83`

## 二、创建项目（只做一次）

作者后台 Create Project，按下表填写：

| 字段 | 值 |
|---|---|
| Project name | Immersive Prospecting |
| Slug | immersive-prospecting（与 GitHub 仓库同名，好记） |
| Summary | Immersive Engineering addon: real ore-vein survey tools (core drill, vein scanner, vein map on actual IE vein geometry) plus a four-tier Bucket Wheel Excavator output upgrade line built through IE machines. |
| Category | Mods → Addons（没有 Addons 就选 Technology） |
| License | MIT |
| Source | https://github.com/aszqb1125763/immersive-prospecting |
| Issues | 同上（GitHub Issues） |
| Game version | Minecraft 1.21.1 |
| Mod loader | NeoForge |
| Project avatar | 上传 `curseforge-icon-400.png` |
| Description | 粘贴 `description.md` 全文 |

Summary 有 300 字符上限，上面这行是 236 字符，可以直接用。
中文备选（若想页面主语言为中文）：`沉浸工程附属：真实矿脉探矿工具（岩芯钻井机 / 矿脉扫描仪 / 真实矿脉分布图）+ 斗轮采矿机 4 级产出插件与 IE 机器流水线。`

## 三、上传文件（首发只有一个）

作者后台 → 项目 → Files → Upload File：

| 字段 | 值 |
|---|---|
| File | `immersive_prospecting-1.21.1-NeoForge-1.1.1.jar` |
| Display name | Immersive Prospecting 1.1.1 |
| Release type | Release |
| Game version | 1.21.1 |
| Mod loader | NeoForge |
| Changelog | 粘贴 `changelog-1.1.1.md` |
| Changelog format | Markdown |
| Dependencies | Immersive Engineering（必填依赖；通常会自动从 mods.toml 解析，若没有就手动加，类型 Required） |

上传顺序无所谓——首发就一个文件，它会自动成为 Latest。

## 四、脚本上传（备用）

2026-12-11 实测：从本机访问 `https://minecraft.curseforge.com/api/projects/{id}/upload`
返回 Cloudflare 403（Just a moment...），脚本大概率不可用，只作备用/异地网络再用。
优先用网页上传。

```powershell
$env:CF_API_TOKEN = "<作者后台 API Token>"
$py = "C:\Users\Administrator\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe"
cd F:\IDEA\输出jar

# 先干跑核对元数据（不上传）
& $py F:\IDEA\immersiveprospecting\release\curseforge\upload-curseforge.py `
  --project-id <项目ID> --token $env:CF_API_TOKEN `
  --jar immersive_prospecting-1.21.1-NeoForge-1.1.1.jar --dry-run

# 确认后正式上传
& $py F:\IDEA\immersiveprospecting\release\curseforge\upload-curseforge.py `
  --project-id <项目ID> --token $env:CF_API_TOKEN `
  --jar immersive_prospecting-1.21.1-NeoForge-1.1.1.jar
```

不传 `--display-name` 时脚本会从 jar 文件名自动推导为 `Immersive Prospecting 1.1.1`；
不传 `--changelog` 时默认使用同目录的 `changelog-1.1.1.md`。
以 `gameVersions: ["1.21.1", "NeoForge"]`、`releaseType: "release"`、`changelogType: "markdown"` 提交，
HTTP 200/201 成功，400/401/403 会打印 CurseForge 原始错误。

## 五、发布后检查

- 项目页 Files 只有 1 个文件，标记 Latest，版本 1.1.1
- 文件页依赖项显示 Immersive Engineering（来自 `neoforge.mods.toml`）
- 项目头像显示正常（不是拉伸/糊的 400×400）
- 描述里中文与英文摘要都能正常换行，没有被富文本编辑器吃掉分隔线
- 下载一次 jar 校对 SHA-256：
  `0D8FB2105CEE69F26901E438316AEA9D333F422F09A46D64571CCAD3760FEB83`

## 六、常见坑

1. 描述粘贴后格式乱：先粘到记事本再全选粘进编辑器，避免带 Word/网页样式。
   分隔线用 `━` 字符而不是 Markdown 的 `---`，粘进富文本不会变成水平线。
2. Summary 超 300 字符会被截断，不要写长句。
3. 依赖项一定要有 Immersive Engineering，否则玩家装了主模组也启动失败（硬前置）。
4. 首发不要上传 1.0.0 / 1.1.0，否则 Latest 会乱、页面出现两个没人下载的版本。
5. 项目创建后 slug 不能改，先定好 `immersive-prospecting`。
