"""生成矿脉地图界面的贴图资源（全部 4x 超采样 + LANCZOS 降采样，边缘无锯齿）。

- vein_circle.png  256x256 白色抗锯齿实心圆（绘制时按矿石颜色 tint）
- vein_ring.png    256x256 白色抗锯齿圆环（描边/选中高亮）
- vein_button.png  144x48 九宫格按钮图集：normal / hover / disabled 三态，边框 4px
- vein_panel.png   48x48 九宫格面板（深色底 + 细边框 + 高光）
- vein_slider.png  96x32 滑块图集：轨道 + 填充 + 把手
"""
import os

from PIL import Image, ImageDraw

BASE = r"F:\IDEA\immersiveprospecting\src\main\resources\assets\immersiveprospecting\textures\gui"
os.makedirs(BASE, exist_ok=True)
SS = 4  # 超采样倍数


def circle_alpha(x, y, size, radius):
    hits = 0
    for sy in range(SS):
        for sx in range(SS):
            px = x + (sx + 0.5) / SS
            py = y + (sy + 0.5) / SS
            if (px - size / 2) ** 2 + (py - size / 2) ** 2 <= radius * radius:
                hits += 1
    return hits / (SS * SS)


def make_circle():
    size = 256
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    radius = size / 2 - 1
    for y in range(size):
        for x in range(size):
            a = circle_alpha(x, y, size, radius)
            if a > 0:
                px[x, y] = (255, 255, 255, int(255 * a))
    img.save(os.path.join(BASE, "vein_circle.png"))


def make_ring():
    size = 256
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    outer = size / 2 - 1
    inner = size / 2 - 9
    for y in range(size):
        for x in range(size):
            a = circle_alpha(x, y, size, outer) - circle_alpha(x, y, size, inner)
            if a > 0:
                px[x, y] = (255, 255, 255, int(255 * a))
    img.save(os.path.join(BASE, "vein_ring.png"))


def rounded_gradient(w, h, radius, top, bottom, border, shine, radius_mult=1):
    """超采样画圆角渐变块，最后 LANCZOS 缩小到 w x h。"""
    big = SS
    W, H = w * big, h * big
    R = radius * big
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, H - 1], radius=R, fill=255)
    # 纵向渐变
    for i in range(H):
        t = i / max(1, H - 1)
        c = (
            int(top[0] + (bottom[0] - top[0]) * t),
            int(top[1] + (bottom[1] - top[1]) * t),
            int(top[2] + (bottom[2] - top[2]) * t),
            255,
        )
        d.line([0, i, W - 1, i], fill=c)
    img.putalpha(mask)
    # 细边框
    d.rounded_rectangle([0, 0, W - 1, H - 1], radius=R, outline=border, width=big)
    # 顶部高光
    d.line([R, big, W - R - 1, big], fill=shine, width=max(1, big // 2))
    return img.resize((w, h), Image.LANCZOS)


def make_button():
    tile = 48
    states = [
        ((58, 96, 132, 255), (34, 62, 92, 255), (135, 206, 235, 255), (150, 200, 235, 255)),
        ((80, 134, 182, 255), (44, 82, 122, 255), (186, 222, 255, 255), (210, 236, 255, 255)),
        ((46, 48, 52, 255), (32, 34, 38, 255), (78, 82, 88, 255), (88, 92, 98, 255)),
    ]
    img = Image.new("RGBA", (tile * 3, tile), (0, 0, 0, 0))
    for i, (top, bottom, border, shine) in enumerate(states):
        btn = rounded_gradient(tile, tile, 6, top, bottom, border, shine)
        img.alpha_composite(btn, (i * tile, 0))
    img.save(os.path.join(BASE, "vein_button.png"))


def make_panel():
    tile = 48
    img = Image.new("RGBA", (tile * SS, tile * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    R = 8 * SS
    d.rounded_rectangle([0, 0, tile * SS - 1, tile * SS - 1], radius=R, fill=(16, 16, 16, 255))
    d.rounded_rectangle([0, 0, tile * SS - 1, tile * SS - 1], radius=R,
                        outline=(68, 136, 170, 150), width=SS)
    d.line([R, SS, tile * SS - R, SS], fill=(86, 96, 108, 110), width=max(1, SS // 2))
    img.resize((tile, tile), Image.LANCZOS).save(os.path.join(BASE, "vein_panel.png"))


def make_slider():
    big = SS
    W, H = 96 * big, 32 * big
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def rr(x0, y0, x1, y1, r, fill, outline=None):
        d.rounded_rectangle([x0 * big, y0 * big, x1 * big + big - 1, y1 * big + big - 1],
                            radius=r * big, fill=fill, outline=outline, width=big if outline else 0)

    # 轨道（16x8）
    rr(0, 0, 15, 7, 3, (35, 38, 42, 255), (60, 64, 70, 255))
    # 填充（16x8）
    rr(16, 0, 31, 7, 3, (135, 206, 235, 255), (190, 230, 250, 255))
    # 把手（12x18）
    rr(32, 0, 43, 17, 3, (216, 228, 236, 255), (42, 106, 138, 255))
    d.line([35 * big, 3 * big, 40 * big, 3 * big], fill=(255, 255, 255, 255), width=big)
    img.resize((96, 32), Image.LANCZOS).save(os.path.join(BASE, "vein_slider.png"))


if __name__ == "__main__":
    make_circle()
    make_ring()
    make_button()
    make_panel()
    make_slider()
    print("vein map textures done")
