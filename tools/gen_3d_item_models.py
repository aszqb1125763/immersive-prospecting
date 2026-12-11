"""生成全部 12 个物品的 3D 模型 + 64x64 磨损纹理。

纹理改为 8x8 网格（每格 8x8 像素），增加等级色、金色、绿色等材质。
所有模型共用一张纹理 `immersiveprospecting:item/ie_materials`。
"""
import json
import os
import random

from PIL import Image, ImageDraw

BASE = r"F:\IDEA\immersiveprospecting"
MODEL_DIR = os.path.join(BASE, "src", "main", "resources", "assets", "immersiveprospecting", "models", "item")
TEX_DIR = os.path.join(BASE, "src", "main", "resources", "assets", "immersiveprospecting", "textures", "item")
OUT = os.path.join(BASE, "build", "asset-preview", "models")
os.makedirs(MODEL_DIR, exist_ok=True)
os.makedirs(TEX_DIR, exist_ok=True)
os.makedirs(OUT, exist_ok=True)

TEX_SIZE = 64
GRID = 8
CELL = TEX_SIZE // GRID   # 8 px
CELL_UV = 16 / GRID       # 2 uv

PALETTE = {
    "mid": (0, 0), "light": (1, 0), "dark": (2, 0), "deep": (3, 0),
    "silver": (4, 0), "white": (5, 0), "orange": (6, 0), "copper": (7, 0),
    "wood": (0, 1), "wood_d": (1, 1), "wood_l": (2, 1), "cyan": (3, 1),
    "cyan_l": (4, 1), "rust": (5, 1), "grime": (6, 1), "steel_worn": (7, 1),
    "tier1": (0, 2), "tier2": (1, 2), "tier3": (2, 2), "tier4": (3, 2),
    "gold": (4, 2), "green": (5, 2), "green_l": (6, 2), "purple": (7, 2),
    "red": (0, 3), "red_l": (1, 3), "blue": (2, 3), "black": (3, 3),
}
COLORS = {
    "mid": (94, 98, 101, 255), "light": (132, 136, 139, 255),
    "dark": (52, 55, 58, 255), "deep": (34, 36, 38, 255),
    "silver": (196, 200, 203, 255), "white": (236, 240, 242, 255),
    "orange": (204, 124, 48, 255), "copper": (174, 104, 58, 255),
    "wood": (74, 46, 28, 255), "wood_d": (52, 32, 20, 255), "wood_l": (96, 62, 40, 255),
    "cyan": (78, 156, 160, 255), "cyan_l": (156, 220, 224, 255),
    "rust": (120, 78, 50, 255), "grime": (44, 46, 48, 255), "steel_worn": (110, 114, 117, 255),
    "tier1": (98, 148, 100, 255), "tier2": (88, 126, 170, 255),
    "tier3": (128, 100, 166, 255), "tier4": (196, 136, 64, 255),
    "gold": (232, 186, 110, 255), "green": (110, 170, 120, 255), "green_l": (176, 228, 190, 255),
    "purple": (150, 120, 190, 255), "red": (170, 66, 58, 255), "red_l": (226, 120, 96, 255),
    "blue": (88, 126, 170, 255), "black": (24, 26, 28, 255),
}


def uv(key):
    c, r = PALETTE[key]
    x, y = c * CELL_UV, r * CELL_UV
    return [x, y, x + CELL_UV, y + CELL_UV]


def faces(key, top=None, bottom=None, side=None):
    top = top or key
    bottom = bottom or key
    side = side or key
    return {
        "north": {"uv": uv(key), "texture": "#0"},
        "south": {"uv": uv(key), "texture": "#0"},
        "east": {"uv": uv(side), "texture": "#0"},
        "west": {"uv": uv(side), "texture": "#0"},
        "up": {"uv": uv(top), "texture": "#0"},
        "down": {"uv": uv(bottom), "texture": "#0"},
    }


def el(x0, y0, z0, x1, y1, z1, key, top=None, bottom=None, side=None):
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces(key, top, bottom, side)}


# ================================================================ 模型定义
def core_drill_elements():
    return [
        el(3, 5, 6, 9, 8.5, 11, "mid", top="light", bottom="deep", side="dark"),
        el(3, 6.8, 5.9, 9, 7.4, 6.0, "orange"),
        el(4, 8.5, 6.5, 4.8, 9.1, 10.5, "dark"),
        el(5.4, 8.5, 6.5, 6.2, 9.1, 10.5, "dark"),
        el(6.8, 8.5, 6.5, 7.6, 9.1, 10.5, "dark"),
        el(9, 6, 7.5, 11, 7.5, 9.5, "silver", top="white", bottom="mid", side="steel_worn"),
        el(11, 6.3, 7.8, 12.5, 7.2, 9.2, "steel_worn"),
        el(12.5, 6.5, 8.1, 13.5, 7.0, 8.9, "white"),
        el(4, 1.5, 7.5, 6, 5, 10, "deep", top="dark", bottom="deep", side="dark"),
        el(4.5, 0, 6.2, 6.5, 2.5, 9.2, "deep", top="dark", bottom="deep", side="dark"),
        el(4.1, 3.4, 7.4, 5.9, 3.9, 7.5, "grime"),
        el(4.1, 2.2, 7.4, 5.9, 2.7, 7.5, "grime"),
        el(3.2, 3.8, 6.8, 4.2, 5.4, 7.5, "orange"),
        el(6, 8.5, 7.5, 6.8, 9.3, 9.5, "copper"),
    ]


def vein_scanner_elements():
    return [
        el(3, 3, 7, 13, 4.2, 11, "mid", top="light", bottom="deep", side="dark"),
        el(4.2, 4.2, 7.8, 11.8, 4.45, 10.2, "cyan", top="cyan_l", bottom="cyan", side="cyan"),
        el(2.2, 2.8, 6.8, 3, 4.6, 11.2, "wood", top="wood_l", bottom="wood_d", side="wood_d"),
        el(3, 2.8, 10.6, 12.8, 4.6, 11.4, "wood", top="wood_l", bottom="wood_d", side="wood_d"),
        el(11.4, 4.2, 7.2, 12.2, 4.9, 8.0, "deep", top="dark", bottom="deep", side="dark"),
        el(3.2, 4.3, 7.2, 3.8, 4.5, 7.8, "silver"),
        el(12.2, 4.3, 7.2, 12.8, 4.5, 7.8, "silver"),
        el(3.2, 4.3, 10.2, 3.8, 4.5, 10.8, "silver"),
        el(12.2, 4.3, 10.2, 12.8, 4.5, 10.8, "silver"),
    ]


def raw_frame_elements():
    return [
        # 四根梁围成空心框
        el(2.5, 10, 6, 13.5, 11.5, 8.5, "mid", top="light", bottom="dark", side="dark"),
        el(2.5, 4.5, 6, 13.5, 6, 8.5, "mid", top="light", bottom="dark", side="dark"),
        el(2.5, 6, 6, 4, 10, 8.5, "mid", top="light", bottom="dark", side="dark"),
        el(12, 6, 6, 13.5, 10, 8.5, "mid", top="light", bottom="dark", side="dark"),
        # 四角铆钉
        el(3, 10.1, 5.9, 3.7, 10.8, 6.2, "silver"),
        el(12.3, 10.1, 5.9, 13, 10.8, 6.2, "silver"),
        el(3, 4.6, 5.9, 3.7, 5.3, 6.2, "silver"),
        el(12.3, 4.6, 5.9, 13, 5.3, 6.2, "silver"),
        # 补丁铁片
        el(6, 7.2, 5.8, 7.2, 8.8, 6.0, "steel_worn"),
    ]


def prospecting_core_elements():
    return [
        # 外环
        el(4, 10, 6.5, 12, 11, 9.5, "mid", top="light", bottom="dark", side="dark"),
        el(4, 5, 6.5, 12, 6, 9.5, "mid", top="light", bottom="dark", side="dark"),
        el(4, 6, 6.5, 5, 10, 9.5, "mid", top="light", bottom="dark", side="dark"),
        el(11, 6, 6.5, 12, 10, 9.5, "mid", top="light", bottom="dark", side="dark"),
        # 铜核
        el(6.5, 7, 6.8, 9.5, 9.2, 9.2, "copper", top="copper", bottom="rust", side="rust"),
        # 四向探针
        el(7.8, 11, 7.5, 8.6, 12.2, 8.5, "silver"),
        el(7.8, 3.8, 7.5, 8.6, 5, 8.5, "silver"),
        el(2.5, 7.6, 7.5, 4, 8.4, 8.5, "silver"),
        el(12, 7.6, 7.5, 13.5, 8.4, 8.5, "silver"),
    ]


def servo_drive_elements():
    return [
        # 电机
        el(3, 5, 6.5, 8.5, 10, 9.5, "mid", top="light", bottom="deep", side="dark"),
        # 散热槽
        el(4, 6, 6.4, 7.5, 6.5, 6.5, "grime"),
        el(4, 8, 6.4, 7.5, 8.5, 6.5, "grime"),
        # 齿轮
        el(9, 5.5, 7, 12, 9.5, 9, "silver", top="white", bottom="dark", side="steel_worn"),
        # 齿
        el(10, 9.5, 7.5, 11, 10.4, 8.5, "steel_worn"),
        el(10, 4.6, 7.5, 11, 5.5, 8.5, "steel_worn"),
        el(12, 7, 7.5, 12.9, 8, 8.5, "steel_worn"),
        el(8.1, 7, 7.5, 9, 8, 8.5, "steel_worn"),
        # 轴
        el(12, 7, 7.5, 14, 8, 8.5, "copper"),
    ]


def flux_matrix_elements():
    out = [
        el(2.5, 5, 6, 13.5, 6.4, 10, "dark", top="mid", bottom="deep", side="deep"),
        # 中央芯片
        el(7, 6.4, 7.2, 9, 6.9, 8.8, "gold"),
    ]
    # 3x3 通量节点
    for row in range(3):
        for col in range(3):
            x = 3.6 + col * 2.6
            z = 7.0 + row * 0.9
            out.append(el(x, 6.4, z, x + 0.8, 6.9, z + 0.7, "red_l" if (row + col) % 2 == 0 else "red"))
    return out


def quantum_core_elements():
    return [
        # 十字拼球（中心 + 前后左右上下）
        el(6.5, 6.5, 7, 9.5, 9.5, 9.5, "cyan", top="cyan_l", bottom="cyan", side="cyan"),
        el(5.5, 7, 7, 10.5, 9, 9.5, "cyan_l"),
        el(7, 5.5, 7, 9, 10.5, 9.5, "cyan"),
        el(7, 7, 6, 9, 9, 10.5, "cyan_l"),
        # 水平金属环（球中部两侧）
        el(4.5, 7.5, 7.5, 5.5, 8.5, 9, "mid", top="light", bottom="dark", side="dark"),
        el(10.5, 7.5, 7.5, 11.5, 8.5, 9, "mid", top="light", bottom="dark", side="dark"),
        # 上下金属扣
        el(7.5, 4.5, 7.5, 8.5, 5.5, 9, "silver"),
        el(7.5, 10.5, 7.5, 8.5, 11.5, 9, "silver"),
    ]


def stabilized_core_elements():
    return [
        # 绿色核心
        el(5.5, 5.5, 6.5, 10.5, 10.5, 9.5, "green", top="green_l", bottom="green", side="green"),
        el(6.5, 6.5, 6.0, 9.5, 9.5, 10.0, "green_l"),
        # 金属横带（球前后凸出）
        el(4.5, 7.2, 6.2, 11.5, 8.8, 6.8, "mid", top="light", bottom="dark", side="dark"),
        el(4.5, 7.2, 9.3, 11.5, 8.8, 10.0, "mid", top="light", bottom="dark", side="dark"),
        # 左右卡扣
        el(4.3, 7.2, 7.2, 5.2, 8.8, 9.0, "gold"),
        el(10.8, 7.2, 7.2, 11.7, 8.8, 9.0, "gold"),
        # 上下卡扣
        el(7.5, 4.5, 7.2, 8.5, 5.3, 9.0, "gold"),
        el(7.5, 10.7, 7.2, 8.5, 11.5, 9.0, "gold"),
    ]


def output_upgrade_elements(tier):
    color = f"tier{tier}"
    els = [
        el(2, 4, 5.5, 12, 9, 10, "mid", top="light", bottom="deep", side="dark"),
        # 顶部散热片
        el(3.5, 9, 6, 4.3, 9.6, 9.5, "dark"),
        el(5.5, 9, 6, 6.3, 9.6, 9.5, "dark"),
        el(7.5, 9, 6, 8.3, 9.6, 9.5, "dark"),
        el(9.5, 9, 6, 10.3, 9.6, 9.5, "dark"),
        # 正面插槽框（south 面）
        el(3.5, 5, 9.9, 10.5, 8, 10.0, "deep"),
        # 金手指
        el(3, 2.5, 6.2, 4.2, 3.5, 9.2, "copper"),
        el(5, 2.5, 6.2, 6.2, 3.5, 9.2, "copper"),
        el(7, 2.5, 6.2, 8.2, 3.5, 9.2, "copper"),
        el(9, 2.5, 6.2, 10.2, 3.5, 9.2, "copper"),
        # 等级灯（正面顶部）
        el(3.2, 8.2, 9.9, 3.9, 8.9, 10.0, color),
        el(4.3, 8.2, 9.9, 5.0, 8.9, 10.0, color),
    ]
    # 芯片：放在正面（south，+z 侧），等级越高越复杂
    if tier == 1:
        els.append(el(6, 5.8, 10.0, 8, 7.4, 10.3, color))
    elif tier == 2:
        els.append(el(5, 5.8, 10.0, 6.5, 7.4, 10.3, color))
        els.append(el(7.5, 5.8, 10.0, 9, 7.4, 10.3, color))
    elif tier == 3:
        els.append(el(5, 5.8, 10.0, 6.5, 7.4, 10.3, color))
        els.append(el(7.5, 5.8, 10.0, 9, 7.4, 10.3, color))
        els.append(el(6.3, 7.8, 10.0, 7.7, 9.0, 10.3, "silver"))
    else:
        els.append(el(4.5, 5.8, 10.0, 6.2, 7.4, 10.3, color))
        els.append(el(7.8, 5.8, 10.0, 9.5, 7.4, 10.3, color))
        els.append(el(6.2, 5.5, 10.0, 7.8, 7.8, 10.3, "gold"))
        els.append(el(6.4, 7.9, 10.0, 7.6, 9.0, 10.3, "gold"))
    return els


DISPLAY_DEFAULT = {
    "gui": {"rotation": [0, -45, 0], "scale": [1.25, 1.25, 1.25], "translation": [0, 0, 0]},
    "thirdperson_righthand": {"rotation": [0, -45, 0], "scale": [0.9, 0.9, 0.9], "translation": [0, 3, 0]},
    "thirdperson_lefthand": {"rotation": [0, -45, 0], "scale": [0.9, 0.9, 0.9], "translation": [0, 3, 0]},
    "firstperson_righthand": {"rotation": [0, -45, 0], "scale": [0.8, 0.8, 0.8], "translation": [0, 4, 0]},
    "firstperson_lefthand": {"rotation": [0, -45, 0], "scale": [0.8, 0.8, 0.8], "translation": [0, 4, 0]},
    "ground": {"rotation": [0, 0, 0], "scale": [0.6, 0.6, 0.6], "translation": [0, 2, 0]},
    "fixed": {"rotation": [0, 0, 0], "scale": [1, 1, 1], "translation": [0, 0, 0]},
}

# 钻井机：钻头朝 +x，手持时绕 Y 转 90° 让钻头朝前（-z），不再对着玩家
DISPLAY_DRILL = {
    "gui": {"rotation": [0, 45, 0], "scale": [1.2, 1.2, 1.2], "translation": [0, 0, 0]},
    "thirdperson_righthand": {"rotation": [0, 90, 0], "scale": [0.95, 0.95, 0.95], "translation": [0, 4, 0]},
    "thirdperson_lefthand": {"rotation": [0, 90, 0], "scale": [0.95, 0.95, 0.95], "translation": [0, 4, 0]},
    "firstperson_righthand": {"rotation": [0, 90, 0], "scale": [0.85, 0.85, 0.85], "translation": [0, 5, 0]},
    "firstperson_lefthand": {"rotation": [0, 90, 0], "scale": [0.85, 0.85, 0.85], "translation": [0, 5, 0]},
    "ground": {"rotation": [0, 0, 0], "scale": [0.6, 0.6, 0.6], "translation": [0, 2, 0]},
    "fixed": {"rotation": [0, 0, 0], "scale": [1, 1, 1], "translation": [0, 0, 0]},
}

# 扫描仪：物品栏平摊（略俯视看到屏幕），手持时绕 X 转 90° 让屏幕正面朝向玩家
DISPLAY_SCANNER = {
    "gui": {"rotation": [-20, -45, 0], "scale": [1.2, 1.2, 1.2], "translation": [0, 0, 0]},
    "thirdperson_righthand": {"rotation": [80, -20, 0], "scale": [0.9, 0.9, 0.9], "translation": [0, 4, 0]},
    "thirdperson_lefthand": {"rotation": [80, -20, 0], "scale": [0.9, 0.9, 0.9], "translation": [0, 4, 0]},
    "firstperson_righthand": {"rotation": [90, 0, 0], "scale": [0.8, 0.8, 0.8], "translation": [0, 5, 1]},
    "firstperson_lefthand": {"rotation": [90, 0, 0], "scale": [0.8, 0.8, 0.8], "translation": [0, 5, 1]},
    "ground": {"rotation": [0, 0, 0], "scale": [0.6, 0.6, 0.6], "translation": [0, 2, 0]},
    "fixed": {"rotation": [0, 0, 0], "scale": [1, 1, 1], "translation": [0, 0, 0]},
}


def display_for(name):
    if name == "core_drill":
        return DISPLAY_DRILL
    if name == "vein_scanner":
        return DISPLAY_SCANNER
    return DISPLAY_DEFAULT


def write_model(name, elements):
    model = {
        "credit": "immersiveprospecting",
        "texture_size": [TEX_SIZE, TEX_SIZE],
        "textures": {"0": "immersiveprospecting:item/ie_materials", "particle": "immersiveprospecting:item/ie_materials"},
        "display": display_for(name),
        "elements": elements,
    }
    with open(os.path.join(MODEL_DIR, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(model, f, ensure_ascii=False, indent=2)
        f.write("\n")


# ================================================================ 纹理
def shade(c, d):
    return (max(0, min(255, c[0] + d)), max(0, min(255, c[1] + d)), max(0, min(255, c[2] + d)), 255)


def fill_cell(d, key):
    c, r = PALETTE[key]
    x0, y0 = c * CELL, r * CELL
    base = COLORS[key]
    d.rectangle([x0, y0, x0 + CELL - 1, y0 + CELL - 1], fill=base)
    return x0, y0, base


def paint_metal(d, key, seed, rivets=2):
    x0, y0, base = fill_cell(d, key)
    rnd = random.Random(seed)
    for _ in range(10):
        x = x0 + rnd.randint(0, CELL - 1)
        y = y0 + rnd.randint(0, CELL - 1)
        d.point((x, y), fill=shade(base, rnd.choice([-14, -8, 8, 12])))
    for _ in range(2):
        x = x0 + rnd.randint(0, CELL - 4)
        y = y0 + rnd.randint(1, CELL - 2)
        d.line([x, y, x + rnd.randint(2, 4), y + rnd.choice([-1, 0, 1])], fill=shade(base, -18))
    d.line([x0, y0, x0 + CELL - 1, y0], fill=shade(base, 16))
    d.line([x0, y0, x0, y0 + CELL - 1], fill=shade(base, 10))
    d.line([x0, y0 + CELL - 1, x0 + CELL - 1, y0 + CELL - 1], fill=shade(base, -16))
    d.line([x0 + CELL - 1, y0, x0 + CELL - 1, y0 + CELL - 1], fill=shade(base, -12))
    for _ in range(rivets):
        x = x0 + rnd.randint(1, CELL - 3)
        y = y0 + rnd.randint(1, CELL - 3)
        d.point((x, y), fill=(210, 214, 217, 255))
        d.point((x + 1, y), fill=shade(base, -22))
        d.point((x, y + 1), fill=shade(base, -16))


def paint_orange(d):
    x0, y0, base = fill_cell(d, "orange")
    for (x, y) in ((1, 5), (2, 5), (5, 1), (6, 2)):
        d.point((x0 + x, y0 + y), fill=(52, 55, 58, 255))
    d.line([x0, y0, x0 + CELL - 1, y0], fill=(226, 148, 70, 255))
    d.line([x0, y0 + CELL - 1, x0 + CELL - 1, y0 + CELL - 1], fill=(120, 72, 28, 255))
    for (x, y) in ((3, 2), (4, 6), (6, 4)):
        d.point((x0 + x, y0 + y), fill=(150, 92, 36, 255))


def paint_copper(d):
    x0, y0, base = fill_cell(d, "copper")
    for (x, y) in ((1, 1), (2, 2), (5, 5), (6, 4)):
        d.point((x0 + x, y0 + y), fill=(100, 140, 120, 255))
    d.line([x0, y0, x0 + CELL - 1, y0], fill=(210, 146, 92, 255))
    d.point((x0 + 3, y0 + 3), fill=(232, 174, 116, 255))


def paint_wood(d, key):
    x0, y0, base = fill_cell(d, key)
    rnd = random.Random(5 if key == "wood" else 6)
    for y in range(y0 + 1, y0 + CELL, 2):
        d.line([x0, y, x0 + CELL - 1, y], fill=shade(base, -12))
    for _ in range(3):
        d.point((x0 + rnd.randint(0, CELL - 1), y0 + rnd.randint(0, CELL - 1)), fill=shade(base, 14))
    d.point((x0 + 2, y0 + 6), fill=(24, 18, 12, 255))
    d.point((x0 + 2, y0 + 5), fill=(40, 30, 20, 255))


def paint_screen(d, key):
    x0, y0, base = fill_cell(d, key)
    for y in (y0 + 2, y0 + 5):
        d.line([x0, y, x0 + CELL - 1, y], fill=shade(base, 30))
    d.point((x0 + 2, y0 + 3), fill=(230, 250, 252, 255))
    d.point((x0 + 5, y0 + 6), fill=shade(base, 40))
    d.line([x0, y0, x0 + CELL - 1, y0], fill=shade(base, -18))


def paint_flat(d, key, seed=0):
    x0, y0, base = fill_cell(d, key)
    rnd = random.Random(seed)
    for _ in range(6):
        d.point((x0 + rnd.randint(0, CELL - 1), y0 + rnd.randint(0, CELL - 1)),
                fill=shade(base, rnd.choice([-8, 6, 10])))


def write_texture():
    img = Image.new("RGBA", (TEX_SIZE, TEX_SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    paint_metal(d, "mid", 1, 2)
    paint_metal(d, "light", 2, 1)
    paint_metal(d, "dark", 3, 1)
    paint_metal(d, "deep", 4, 1)
    paint_metal(d, "silver", 5, 1)
    paint_metal(d, "steel_worn", 6, 2)
    fill_cell(d, "white")
    paint_orange(d)
    paint_copper(d)
    paint_wood(d, "wood")
    paint_wood(d, "wood_d")
    paint_wood(d, "wood_l")
    paint_screen(d, "cyan")
    paint_screen(d, "cyan_l")
    paint_flat(d, "rust", 3)
    paint_flat(d, "grime", 4)
    # 等级色（带磨损）
    for key, seed in (("tier1", 11), ("tier2", 12), ("tier3", 13), ("tier4", 14),
                      ("gold", 15), ("green", 16), ("green_l", 17), ("purple", 18),
                      ("red", 19), ("red_l", 20), ("blue", 21), ("black", 22)):
        paint_metal(d, key, seed, 1)
    img.save(os.path.join(TEX_DIR, "ie_materials.png"))
    img.resize((TEX_SIZE * 6, TEX_SIZE * 6), Image.NEAREST).save(os.path.join(OUT, "ie_materials_tex.png"))


# ================================================================ 等轴测渲染
def project(p):
    x, y, z = p
    return (x - z) * 0.866, (x + z) * 0.5 - y


def render(name, elements, size=240):
    img = Image.new("RGBA", (size, size), (38, 39, 41, 255))
    d = ImageDraw.Draw(img)
    all_pts = []
    faces = []
    for e in elements:
        x0, y0, z0 = e["from"]
        x1, y1, z1 = e["to"]
        corners = [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1),
                   (x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)]
        all_pts.extend(corners)
        defs = {
            "up": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
            "down": [(x0, y0, z0), (x0, y0, z1), (x1, y0, z1), (x1, y0, z0)],
            "north": [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)],
            "south": [(x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1)],
            "east": [(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)],
            "west": [(x0, y0, z1), (x0, y0, z0), (x0, y1, z0), (x0, y1, z1)],
        }
        for fname, pts in defs.items():
            face = e["faces"].get(fname)
            if not face:
                continue
            u = face["uv"]
            key = None
            for k, (c, r) in PALETTE.items():
                if abs(u[0] - c * CELL_UV) < 0.01 and abs(u[1] - r * CELL_UV) < 0.01:
                    key = k
                    break
            color = COLORS.get(key, (120, 120, 120, 255))
            mx = sum(p[0] for p in pts) / 4
            my = sum(p[1] for p in pts) / 4
            mz = sum(p[2] for p in pts) / 4
            normals = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1),
                       "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}
            n = normals[fname]
            if n[0] + n[1] + n[2] <= 0:
                continue
            faces.append((mx + my + mz, pts, color, fname))
    proj = [project(p) for p in all_pts]
    minx = min(p[0] for p in proj) - 4
    maxx = max(p[0] for p in proj) + 4
    miny = min(p[1] for p in proj) - 4
    maxy = max(p[1] for p in proj) + 4
    scale = min(size / (maxx - minx), size / (maxy - miny))
    ox = (size - (maxx - minx) * scale) / 2 - minx * scale
    oy = (size - (maxy - miny) * scale) / 2 - miny * scale

    def sp(p):
        x, y = project(p)
        return ox + x * scale, oy + y * scale

    faces.sort(key=lambda f: f[0])
    for _, pts, color, fname in faces:
        poly = [sp(p) for p in pts]
        sv = {"up": 1.08, "down": 0.82, "north": 0.94, "south": 0.94, "east": 1.0, "west": 0.88}[fname]
        c = (min(255, int(color[0] * sv)), min(255, int(color[1] * sv)), min(255, int(color[2] * sv)), 255)
        d.polygon(poly, fill=c, outline=(22, 24, 26, 255))
    img.save(os.path.join(OUT, name + "_iso.png"))


MODELS = {
    "core_drill": core_drill_elements,
    "vein_scanner": vein_scanner_elements,
    "raw_frame": raw_frame_elements,
    "prospecting_core": prospecting_core_elements,
    "servo_drive": servo_drive_elements,
    "flux_matrix": flux_matrix_elements,
    "quantum_core": quantum_core_elements,
    "stabilized_core": stabilized_core_elements,
    "output_upgrade_1": lambda: output_upgrade_elements(1),
    "output_upgrade_2": lambda: output_upgrade_elements(2),
    "output_upgrade_3": lambda: output_upgrade_elements(3),
    "output_upgrade_4": lambda: output_upgrade_elements(4),
}

if __name__ == "__main__":
    write_texture()
    for name, fn in MODELS.items():
        elements = fn()
        write_model(name, elements)
        render(name, elements)
        print(name, len(elements))
    print("all models done")
