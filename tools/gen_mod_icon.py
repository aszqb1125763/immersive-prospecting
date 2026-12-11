"""生成 Immersive Prospecting 的模组图标（沉浸工程风格）。

风格取自 IE 本体 logo（jar 根目录 logo.png）的实际取色与结构：
  金属外框 + 铆钉/包角 + 橙铜主色 + 中心物件
主色（统计自 IE logo 像素）：
  米灰 #ABA69A / 亮 #C9C4B8 / 暗 #6E6A62
  橙铜 #F2A758 / #D18948 / 深 #A8622F
模组主题是「矿脉探矿」，所以中心物件换成矿脉分布图的微缩：
  暗色圆屏 + 网格 + 虚线扫描环 + 三个矿脉圆 + 探矿十字。

用法：
    python tools/gen_mod_icon.py
输出：
    src/main/resources/icon.png                            （mods.toml 引用，400×400）
    release/curseforge/curseforge-icon-400.png             （CurseForge 项目头像）
    F:/IDEA/输出jar/模组图标-immersive-prospecting-400.png  （发布产物目录备份）
"""

from math import cos, radians, sin
from pathlib import Path

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
RELEASE_DIR = ROOT / "release" / "curseforge"
OUTPUT_JAR_DIR = ROOT.parent / "输出jar"

SS = 4  # 超采样倍数（1600 -> 400）
SIZE = 400
S = SIZE * SS

# ---- 沉浸工程取色 ----
STEEL = (171, 166, 154)        # 米灰金属（IE logo 主色）
STEEL_LIGHT = (205, 200, 188)
STEEL_DARK = (104, 100, 92)
COPPER = (242, 167, 88)        # 橙铜（IE logo 主色）
COPPER_MID = (209, 137, 72)
COPPER_DARK = (150, 86, 41)
PLATE_DARK = (38, 43, 45)      # 底板深钢灰
PLATE_MID = (52, 58, 60)
GLASS_DARK = (12, 16, 19)      # 圆屏玻璃
GLASS_LIGHT = (30, 38, 43)
BONE = (234, 228, 214)         # 米白十字
SCAN_BLUE = (111, 179, 200)    # 扫描青蓝（IE 电/水色系）


def rounded_mask(size: int, radius: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=radius, fill=255)
    return mask


def vertical_gradient(size: int, top, bottom) -> Image.Image:
    ramp = np.linspace(0.0, 1.0, size, dtype=np.float32)[:, None]
    arr = np.zeros((size, size, 3), dtype=np.float32)
    for i in range(3):
        arr[:, :, i] = top[i] + (bottom[i] - top[i]) * ramp
    return Image.fromarray(arr.astype(np.uint8), "RGB")


def brushed_metal(size: int, top, bottom, strength: int = 9) -> Image.Image:
    """竖直渐变 + 水平拉丝，金属板质感。"""
    base = np.asarray(vertical_gradient(size, top, bottom)).astype(np.float32)
    rng = np.random.default_rng(7)
    streaks = rng.normal(0.0, strength, size).astype(np.float32)
    streaks = np.convolve(streaks, np.ones(3) / 3.0, mode="same")[:, None]
    arr = np.clip(base + streaks[:, :, None], 0, 255)
    return Image.fromarray(arr.astype(np.uint8), "RGB")


def radial_glow(size: int, inner, outer) -> Image.Image:
    """以中心为原点的径向渐变（圆屏玻璃）。"""
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    cx = cy = (size - 1) / 2.0
    dist = np.clip(np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / (size * 0.5), 0.0, 1.0)[:, :, None]
    arr = np.array(inner, dtype=np.float32) * (1 - dist) + np.array(outer, dtype=np.float32) * dist
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB")


def rivet(draw: ImageDraw.ImageDraw, x: float, y: float, r: float) -> None:
    """米灰铆钉：暗边 + 亮面 + 左上高光 + 右下暗部。"""
    draw.ellipse((x - r, y - r, x + r, y + r), fill=STEEL_DARK)
    draw.ellipse((x - r * 0.86, y - r * 0.86, x + r * 0.86, y + r * 0.86), fill=STEEL)
    draw.ellipse((x - r * 0.52, y - r * 0.60, x + r * 0.14, y + r * 0.06), fill=STEEL_LIGHT)
    draw.ellipse((x - r * 0.18, y + r * 0.14, x + r * 0.44, y + r * 0.58), fill=STEEL_DARK)


def blend(canvas: Image.Image, size: int, paint) -> None:
    """把一批半透明绘制合成到画布上。

    ImageDraw 在 RGBA 画布上画半透明色是「写像素」不是「混合」，
    直接用会把画布 alpha 打穿（图标变半透明）。半透明元素统一画在独立图层再合成。
    """
    overlay = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    paint(ImageDraw.Draw(overlay, "RGBA"))
    canvas.alpha_composite(overlay)


def screw(img: Image.Image, x: float, y: float, r: float) -> None:
    """四角沉头螺丝：外圈暗、斜面亮、中间一条一字槽。"""
    d = ImageDraw.Draw(img, "RGBA")
    d.ellipse((x - r, y - r, x + r, y + r), fill=STEEL_DARK + (255,))
    d.ellipse((x - r * 0.80, y - r * 0.80, x + r * 0.80, y + r * 0.80), fill=STEEL + (255,))
    d.ellipse((x - r * 0.62, y - r * 0.62, x + r * 0.62, y + r * 0.62), fill=STEEL_LIGHT + (255,))
    slot = r * 0.52
    d.rounded_rectangle((x - slot, y - r * 0.16, x + slot, y + r * 0.16),
                        radius=r * 0.14, fill=STEEL_DARK + (255,))


def main() -> None:
    canvas = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    # ---- 1. 底板：深钢灰拉丝 + 圆角 ----
    plate = brushed_metal(S, PLATE_MID, PLATE_DARK, strength=5).convert("RGBA")
    canvas.paste(plate, (0, 0), rounded_mask(S, int(S * 0.10)))

    d = ImageDraw.Draw(canvas, "RGBA")

    # ---- 2. 外框：橙铜粗框 + 米灰内衬（IE 的橙色金属边）----
    edge = S * 0.032
    d.rounded_rectangle((edge * 0.55, edge * 0.55, S - edge * 0.55, S - edge * 0.55),
                        radius=int(S * 0.098), outline=COPPER_DARK + (255,), width=int(edge * 1.25))
    d.rounded_rectangle((edge * 1.02, edge * 1.02, S - edge * 1.02, S - edge * 1.02),
                        radius=int(S * 0.094), outline=COPPER_MID + (255,), width=int(edge * 0.66))
    d.rounded_rectangle((edge * 1.72, edge * 1.72, S - edge * 1.72, S - edge * 1.72),
                        radius=int(S * 0.089), outline=STEEL + (255,), width=int(edge * 0.22))

    # ---- 3. 四角沉头螺丝 ----
    screw_r = S * 0.026
    inset = S * 0.083
    screw(canvas, inset, inset, screw_r)
    screw(canvas, S - inset, inset, screw_r)
    screw(canvas, inset, S - inset, screw_r)
    screw(canvas, S - inset, S - inset, screw_r)

    # ---- 4. 四颗铆钉（四边中点）----
    rr = S * 0.0145
    mid = S * 0.5
    for x, y in ((mid, edge * 2.5), (mid, S - edge * 2.5),
                 (edge * 2.5, mid), (S - edge * 2.5, mid)):
        rivet(d, x, y, rr)

    # ---- 5. 圆屏：深色玻璃 ----
    win_r = S * 0.383
    cx = cy = S / 2.0
    screen = radial_glow(int(win_r * 2), GLASS_LIGHT, GLASS_DARK)
    screen_mask = Image.new("L", (int(win_r * 2), int(win_r * 2)), 0)
    ImageDraw.Draw(screen_mask).ellipse((0, 0, screen_mask.width - 1, screen_mask.height - 1), fill=255)
    canvas.paste(screen, (int(cx - win_r), int(cy - win_r)), screen_mask)

    # 屏沿：铜色外圈 + 内侧暗边（玻璃嵌进铜框里）
    d.ellipse((cx - win_r, cy - win_r, cx + win_r, cy + win_r),
              outline=COPPER_DARK + (255,), width=int(S * 0.011))
    d.ellipse((cx - win_r - S * 0.006, cy - win_r - S * 0.006,
               cx + win_r + S * 0.006, cy + win_r + S * 0.006),
              outline=COPPER + (255,), width=int(S * 0.007))

    # ---- 6. 屏内网格（微弱，像地图坐标）----
    grid = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grid, "RGBA")
    step = int(S * 0.0766)
    line_w = max(3, S // 400)
    gx = int(cx) - step * 5
    while gx < cx + win_r:
        gd.line((gx, cy - win_r, gx, cy + win_r), fill=STEEL + (22,), width=line_w)
        gx += step
    gy = int(cy) - step * 5
    while gy < cy + win_r:
        gd.line((cx - win_r, gy, cx + win_r, gy), fill=STEEL + (22,), width=line_w)
        gy += step
    # 只用圆屏范围
    grid_mask = Image.new("L", (S, S), 0)
    grid_mask.paste(screen_mask, (int(cx - win_r), int(cy - win_r)))
    grid.putalpha(ImageChops.multiply(grid.getchannel("A"), grid_mask))
    canvas.alpha_composite(grid)

    # ---- 7. 虚线扫描环 + 扫描指针 ----
    scan_r = win_r * 0.845

    def paint_scan(od: ImageDraw.ImageDraw) -> None:
        dash = int(S * 0.012)
        for i in range(0, 360, 11):
            a0, a1 = radians(i), radians(i + 4.2)
            od.line((cx + cos(a0) * scan_r, cy + sin(a0) * scan_r,
                     cx + cos(a1) * scan_r, cy + sin(a1) * scan_r),
                    fill=SCAN_BLUE + (120,), width=max(3, dash))
        # 从中心指向右上的扫描指针
        od.line((cx, cy, cx + cos(radians(-34)) * scan_r, cy + sin(radians(-34)) * scan_r),
                fill=SCAN_BLUE + (90,), width=int(S * 0.005))
        od.ellipse((cx + cos(radians(-34)) * scan_r - S * 0.010,
                    cy + sin(radians(-34)) * scan_r - S * 0.010,
                    cx + cos(radians(-34)) * scan_r + S * 0.010,
                    cy + sin(radians(-34)) * scan_r + S * 0.010),
                   fill=SCAN_BLUE + (210,))

    blend(canvas, S, paint_scan)

    # ---- 8. 三个矿脉圆（地图上的铜色矿脉）----
    veins = (
        (-0.118, -0.082, 0.098, 232),
        (0.136, 0.050, 0.072, 218),
        (-0.012, 0.168, 0.054, 205),
    )
    for ox, oy, r, fill_alpha in veins:
        vx, vy, vr = cx + ox * S, cy + oy * S, r * S

        def paint_vein(od: ImageDraw.ImageDraw, vx=vx, vy=vy, vr=vr, fill_alpha=fill_alpha) -> None:
            od.ellipse((vx - vr, vy - vr, vx + vr, vy + vr),
                       fill=COPPER_MID + (fill_alpha,), outline=COPPER + (255,),
                       width=int(S * 0.010))

        blend(canvas, S, paint_vein)

    # ---- 9. 中心探矿十字 ----
    arm_len = S * 0.056
    arm_w = S * 0.0145
    d.rectangle((cx - arm_len, cy - arm_w / 2, cx + arm_len, cy + arm_w / 2), fill=BONE + (255,))
    d.rectangle((cx - arm_w / 2, cy - arm_len, cx + arm_w / 2, cy + arm_len), fill=BONE + (255,))
    core = S * 0.0165
    d.rectangle((cx - core, cy - core, cx + core, cy + core), fill=SCAN_BLUE + (255,))
    d.rectangle((cx - core, cy - core, cx + core, cy + core), fill=SCAN_BLUE + (255,),
                outline=BONE + (255,), width=max(2, S // 400))

    # ---- 10. 玻璃反光（左上弧）----
    gloss = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gdd = ImageDraw.Draw(gloss, "RGBA")
    gdd.arc((cx - win_r * 0.97, cy - win_r * 0.97, cx + win_r * 0.97, cy + win_r * 0.97),
            198, 258, fill=(255, 255, 255, 44), width=int(S * 0.017))
    gloss = gloss.filter(ImageFilter.GaussianBlur(S * 0.006))
    canvas.alpha_composite(gloss)

    # ---- 11. 缩回目标尺寸 ----
    icon = canvas.resize((SIZE, SIZE), Image.LANCZOS)

    mod_icon = ROOT / "src" / "main" / "resources" / "icon.png"
    cf_icon = RELEASE_DIR / "curseforge-icon-400.png"
    out_icon = OUTPUT_JAR_DIR / "模组图标-immersive-prospecting-400.png"
    RELEASE_DIR.mkdir(parents=True, exist_ok=True)
    OUTPUT_JAR_DIR.mkdir(parents=True, exist_ok=True)
    for path in (mod_icon, cf_icon, out_icon):
        icon.save(path)
        print(f"written: {path}")


if __name__ == "__main__":
    main()
