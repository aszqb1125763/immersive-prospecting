#!/usr/bin/env python3
"""CurseForge 文件上传（纯标准库，无需第三方依赖）。

用法：
  python upload-curseforge.py --project-id 1234567 --token $env:CF_API_TOKEN \
      --jar immersiveprospecting-1.1.0.jar --changelog changelog-1.1.0.md \
      --display-name "Immersive Prospecting 1.1.0"

端点：POST https://minecraft.curseforge.com/api/projects/{projectId}/upload
Header：X-Api-Token: <作者后台生成的 API Token>
表单：metadata（JSON 字符串）+ file（jar）
"""
import argparse
import json
import os
import sys
import urllib.error
import urllib.request
import uuid

UPLOAD_URL = "https://minecraft.curseforge.com/api/projects/{project_id}/upload"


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
    parser.add_argument("--changelog", required=True)
    parser.add_argument("--display-name", required=True)
    parser.add_argument("--game-version", default="1.21.1")
    parser.add_argument("--loader", default="NeoForge")
    parser.add_argument("--release-type", default="release",
                        choices=["release", "beta", "alpha"])
    args = parser.parse_args()

    if not os.path.isfile(args.jar):
        sys.exit(f"jar 不存在: {args.jar}")
    if not os.path.isfile(args.changelog):
        sys.exit(f"changelog 不存在: {args.changelog}")

    with open(args.changelog, encoding="utf-8") as f:
        changelog = f.read()

    metadata = {
        "changelog": changelog,
        "changelogType": "markdown",
        "displayName": args.display_name,
        "gameVersions": [args.game_version, args.loader],
        "releaseType": args.release_type,
    }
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
            "User-Agent": "immersiveprospecting-release/1.0",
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
