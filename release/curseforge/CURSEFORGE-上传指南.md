# CurseForge 发布指南（Immersive Prospecting）

当前状态：GitHub Releases 已有 v1.0.0 与 v1.1.0；CurseForge 尚未上传任何文件。
本目录已备好两个版本的上传材料：

| 文件 | 说明 |
|---|---|
| `immersiveprospecting-1.0.0.jar` | 59,859 字节，纯探矿功能版 |
| `immersiveprospecting-1.1.0.jar` | 103,431 字节，插件 + 流水线配方版（最新） |
| `changelog-1.0.0.md` / `changelog-1.1.0.md` | 对应版本的更新日志（markdown） |
| `description.md` | 项目页面描述（首次创建项目时粘贴） |
| `upload-curseforge.py` | 上传脚本（Python 标准库，无需装依赖） |

## 一、需要准备的两样东西

1. CurseForge 项目 ID
   打开你的项目页面（`https://www.curseforge.com/minecraft/mc-mods/<slug>`），右侧 About 区块或作者后台项目设置里能看到 Project ID（一串数字）。

2. CurseForge API Token
   登录 CurseForge 作者后台，右上角头像 → API Tokens → 生成一个 Token（只显示一次，复制保存）。

如果项目还没创建：作者后台 → Create Project，按下表填写。

| 字段 | 值 |
|---|---|
| Project name | Immersive Prospecting |
| Summary | Immersive Engineering addon adding real ore-vein survey tools and bucket wheel excavator output upgrades, crafted through an IE machine pipeline. |
| Category | Mods → Addons（没有 Addons 就选 Technology） |
| License | MIT |
| Source / Issues | https://github.com/aszqb1125763/immersive-prospecting |
| Game version | Minecraft 1.21.1 |
| Mod loader | NeoForge |
| Description | 粘贴 `description.md` 的内容 |

## 二、手动上传（推荐；本机访问 CurseForge 上传接口会被 Cloudflare 403）

作者后台 → 项目 → Files → Upload File，两次填写：

| 字段 | 1.0.0 | 1.1.0 |
|---|---|---|
| File | `immersiveprospecting-1.0.0.jar` | `immersiveprospecting-1.1.0.jar` |
| Display name | Immersive Prospecting 1.0.0 | Immersive Prospecting 1.1.0 |
| Release type | Release | Release |
| Game version | 1.21.1 | 1.21.1 |
| Mod loader | NeoForge | NeoForge |
| Changelog | 粘贴 `changelog-1.0.0.md` | 粘贴 `changelog-1.1.0.md` |
| Changelog format | Markdown | Markdown |

上传顺序建议先 1.0.0、后 1.1.0，这样 1.1.0 会自然成为最新文件。

作者后台：https://authors.curseforge.com/#/projects

## 三、脚本上传（可选；需要网络能绕过 Cloudflare，成功率低）

2026-12-11 实测：从本机访问 `https://minecraft.curseforge.com/api/projects/{id}/upload` 返回 Cloudflare 403（Just a moment...），所以脚本上传大概率不可用，仅作备用。

```powershell
$env:CF_API_TOKEN = "<你的 Token>"
$py = "C:\Users\Administrator\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe"
cd F:\IDEA\immersiveprospecting\build\release\curseforge

& $py upload-curseforge.py --project-id <项目ID> --token $env:CF_API_TOKEN `
  --jar immersiveprospecting-1.0.0.jar --changelog changelog-1.0.0.md `
  --display-name "Immersive Prospecting 1.0.0"

& $py upload-curseforge.py --project-id <项目ID> --token $env:CF_API_TOKEN `
  --jar immersiveprospecting-1.1.0.jar --changelog changelog-1.1.0.md `
  --display-name "Immersive Prospecting 1.1.0"
```

脚本会以 `gameVersions: ["1.21.1", "NeoForge"]`、`releaseType: "release"`、`changelogType: "markdown"` 上传。返回 HTTP 200/201 即成功，返回 400/401/403 时会在终端打印 CurseForge 的原始错误信息。

## 四、发布后检查

- 项目页面 Files 列表出现两个文件，1.1.0 标记为最新。
- 1.1.0 文件页的依赖项显示 `Immersive Engineering`（来自 `neoforge.mods.toml`，CurseForge 会自动解析）。
- 下载 1.1.0 后 SHA-256 应为 `87DA3BA15194DE05B9BE88768472CCB25783A7A9BF0B7C151B840CCF5120C5C3`，1.0.0 为 `2ACD4FEABAE2B173A80ED07FE07345054B402AB907CE7F3C5970B740A173A9A1`。
