#!/usr/bin/env python3
"""CurseForge 文件上传（纯标准库，无需第三方依赖）。

首发用法（1.1.1 是 CurseForge 上唯一要上传的文件）：
  python upload-curseforge.py --project-id 1234567 --token $env:CF_API_TOKEN \
      --jar immersiveprospecting-1.1.1.jar --dry-run      # 先核对元数据
  python upload-curseforge.py --project-id 1234567 --token $env:CF_API_TOKEN \
      --jar immersiveprospecting-1.1.1.jar                # 确认后上传

不传 --changelog 时默认用本脚本同目录的 changelog-1.1.1.md；
不传 --display-name 时从 jar 文件名自动推导（immersiveprospecting-1.1.1.jar
-> "Immersive Prospecting 1.1.1"）。

端点：POST https://minecraft.curseforge.com/api/projects/{projectId}/upload
Header：X-Api-Token: <作者后台生成的 API Token>
表单：metadata（JSON 字符串）+ file（jar）
注意：本机访问该端点可能被 Cloudflare 拦成 403，此时请改用网页上传。
"""
import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid

UPLOAD_URL = "https://minecraft.curseforge.com/api/projects/{project_id}/upload"
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))

# jar 前缀 -> 页面上显示的模组名（`.title()` 拆不出复合词）
NAME_OVERRIDES = {
    "immersiveprospecting": "Immersive Prospecting",
    "immersive_prospecting": "Immersive Prospecting",
}


def derive_display_name(jar_path):
    """immersive_prospecting-1.21.1-NeoForge-1.1.1.jar -> Immersive Prospecting 1.1.1

    文件名里通常同时带 MC 版本和加载器，显示名只取最后一段版本号（x.y.z 开头的那段）。
    """
    stem = os.path.splitext(os.path.basename(jar_path))[0]
    match = re.match(r"^(.+?)-([0-9][0-9A-Za-z.\-+]*)$", stem)
    if not match:
        return stem
    package, tail = match.group(1), match.group(2)
    name = NAME_OVERRIDES.get(package.lower())
    if name is None:
        name = package.replace("_", " ").replace("-", " ").title()
    versions = re.search(r"(\d+\.\d+(?:\.\d+)?)((?:-[0-9A-Za-z]+)?)$", tail)
    version = (versions.group(1) + versions.group(2)) if versions else tail
    return f"{name} {version}"


def build_multipart(fields, files):
    boundary = "----ImmersiveProspecting" + uuid.uuid4().hex
    body = bytearray()

    def write(text):
        body.extend(text.encode("utf-8"))

    for name, value in fields.items():
        write(f"--{boundary}\r\n")
        write(f'Content-Disposition: form-data; name="{name}"\r\n')
        write("Content-Type: text/plain; charset=utf-8\r\n\r\n")
        write(str(value))
        write("\r\n")

    for name, path, content_type in files:
        filename = os.path.basename(path)
        write(f"--{boundary}\r\n")
        write(f'Content-Disposition: form-data; name="{name}"; filename="{filename}"\r\n')
        write(f"Content-Type: {content_type}\r\n\r\n")
        with open(path, "rb") as f:
            body.extend(f.read())
        write("\r\n")

    write(f"--{boundary}--\r\n")
    return bytes(body), f"multipart/form-data; boundary={boundary}"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--project-id", required=True)
    parser.add_argument("--token", required=True)
    parser.add_argument("--jar", required=True)
    parser.add_argument("--changelog", default=None,
                        help="默认取脚本同目录的 changelog-1.1.1.md")
    parser.add_argument("--display-name", default=None,
                        help="默认从 jar 文件名推导")
    parser.add_argument("--game-version", default="1.21.1")
    parser.add_argument("--loader", default="NeoForge")
    parser.add_argument("--release-type", default="release",
                        choices=["release", "beta", "alpha"])
    parser.add_argument("--dry-run", action="store_true",
                        help="只打印将要提交的元数据，不上传")
    args = parser.parse_args()

    if not os.path.isfile(args.jar):
        sys.exit(f"jar 不存在: {args.jar}")

    changelog_path = args.changelog or os.path.join(SCRIPT_DIR, "changelog-1.1.1.md")
    if not os.path.isfile(changelog_path):
        sys.exit(f"changelog 不存在: {changelog_path}")

    display_name = args.display_name or derive_display_name(args.jar)

    with open(changelog_path, encoding="utf-8") as f:
        changelog = f.read()

    metadata = {
        "changelog": changelog,
        "changelogType": "markdown",
        "displayName": display_name,
        "gameVersions": [args.game_version, args.loader],
        "releaseType": args.release_type,
    }

    print(f"jar          {args.jar} ({os.path.getsize(args.jar):,} bytes)")
    print(f"changelog    {changelog_path} ({len(changelog):,} chars)")
    print(f"displayName  {display_name}")
    print(f"gameVersions {metadata['gameVersions']}")
    print(f"releaseType  {args.release_type}")

    if args.dry_run:
        print("\n[dry-run] 元数据预览（不上传）：")
        preview = dict(metadata)
        preview["changelog"] = changelog[:200] + (" ..." if len(changelog) > 200 else "")
        print(json.dumps(preview, ensure_ascii=False, indent=2))
        return

    body, content_type = build_multipart(
        {"metadata": json.dumps(metadata, ensure_ascii=False)},
        [("file", args.jar, "application/java-archive")],
    )
    url = UPLOAD_URL.format(project_id=args.project_id)
    request = urllib.request.Request(
        url,
        data=body,
        method="POST",
        headers={
            "X-Api-Token": args.token,
            "Content-Type": content_type,
            "Accept": "application/json",
            "User-Agent": "immersiveprospecting-release/1.1.1",
        },
    )
    try:
        with urllib.request.urlopen(request, timeout=120) as response:
            print("HTTP", response.status)
            print(response.read().decode("utf-8", "replace"))
    except urllib.error.HTTPError as e:
        print("HTTP", e.code, file=sys.stderr)
        print(e.read().decode("utf-8", "replace"), file=sys.stderr)
        sys.exit(1)
    except urllib.error.URLError as e:
        print("网络错误:", e.reason, file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
