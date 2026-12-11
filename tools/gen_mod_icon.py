"""生成 Immersive Prospecting 的模组图标（400x400，同时用于 CurseForge 项目头像）。

设计沿用界面里的三色规范：深黑面板 + 天蓝 #87CEEB + 金色 #FFD700。
主体是「矿脉分布图」的抽象：三层同心矿脉环 + 中心玩家十字，外圈虚线是扫描范围。

用法：
    python tools/gen_mod_icon.py
输出：
    src/main/resources/icon.png          （mods.toml 引用，游戏内模组列表图标）
    release/curseforge/curseforge-icon-400.png  （CurseForge 项目头像）
"""

from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
SS = 4  # 超采样倍数，缩回 400 时边缘抗锯齿
SIZE = 400
CANVAS = SIZE * SS

BG_TOP = (16, 20, 24)
BG_BOTTOM = (26, 33, 38)
BORDER = (135, 206, 235)
GOLD = (255, 215, 0)
GOLD_SOFT = (255, 215, 0, 90)
WHITE = (255, 255, 255)


def rounded_mask(size: int, radius: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=radius, fill=255)
    return mask


def vertical_gradient(size: int, top: tuple, bottom: tuple) -> Image.Image:
    img = Image.new("RGB", (1, size))
    for y in range(size):
        t = y / max(1, size - 1)
        img.putpixel((0, y), tuple(round(top[i] + (bottom[i] - top[i]) * t) for i in range(3)))
    return img.resize((size, size), Image.NEAREST)


def main() -> None:
    canvas = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))

    # 底：深色渐变 + 圆角
    base = vertical_gradient(CANVAS, BG_TOP, BG_BOTTOM).convert("RGBA")
    mask = rounded_mask(CANVAS, int(CANVAS * 0.22))
    canvas.paste(base, (0, 0), mask)

    draw = ImageDraw.Draw(canvas, "RGBA")
    cx = cy = CANVAS / 2

    # 外圈虚线：扫描范围
    ring_r = CANVAS * 0.40
    dash_r = CANVAS * 0.016
    for i in range(36):
        angle = i * 10.0
        if i % 3 == 2:
            continue
        from math import cos, radians, sin

        x = cx + cos(radians(angle)) * ring_r
        y = cy + sin(radians(angle)) * ring_r
        draw.ellipse((x - dash_r, y - dash_r, x + dash_r, y + dash_r), fill=BORDER + (200,))

    # 三层矿脉环：由大到小、金色填充逐渐加深
    rings = [
        (CANVAS * 0.30, 56, (255, 215, 0, 46)),
        (CANVAS * 0.215, 62, (255, 215, 0, 92)),
        (CANVAS * 0.13, 70, (255, 215, 0, 150)),
    ]
    for radius, width, fill in rings:
        draw.ellipse(
            (cx - radius, cy - radius, cx + radius, cy + radius),
            fill=fill,
            outline=GOLD + (235,),
            width=width,
        )

    # 中心玩家十字（白色）+ 天蓝方块
    arm = CANVAS * 0.085
    thick = CANVAS * 0.018
    draw.rectangle((cx - arm, cy - thick, cx + arm, cy + thick), fill=WHITE + (255,))
    draw.rectangle((cx - thick, cy - arm, cx + thick, cy + arm), fill=WHITE + (255,))
    core = CANVAS * 0.030
    draw.rectangle((cx - core, cy - core, cx + core, cy + core), fill=BORDER + (255,))

    # 天蓝圆角边框
    draw.rounded_rectangle(
        (CANVAS * 0.035, CANVAS * 0.035, CANVAS * 0.965, CANVAS * 0.965),
        radius=int(CANVAS * 0.19),
        outline=BORDER + (235,),
        width=int(CANVAS * 0.012),
    )

    icon = canvas.resize((SIZE, SIZE), Image.LANCZOS)

    mod_icon = ROOT / "src" / "main" / "resources" / "icon.png"
    cf_icon = ROOT / "release" / "curseforge" / "curseforge-icon-400.png"
    cf_icon.parent.mkdir(parents=True, exist_ok=True)
    icon.save(mod_icon)
    icon.save(cf_icon)
    print(f"written: {mod_icon}")
    print(f"written: {cf_icon}")


if __name__ == "__main__":
    main()
