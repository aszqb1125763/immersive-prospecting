"""离屏复刻 VeinMapScreen 的布局，用于自查间距/对齐/配色。

底图按原版地图的 MapColor 调色板 + 4 级明暗模拟（真实颜色来自世界方块）。
"""
import colorsys
import math
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFont

W, H = 637, 359

C_WINDOW_BG = (0x10, 0x10, 0x10, 0xF0)
C_PANEL_BG = (0x10, 0x10, 0x10, 0xFF)
C_MAP_BG = (0x1A, 0x21, 0x26, 0xFF)
C_ACCENT = (0x87, 0xCE, 0xEB, 0xFF)
C_TITLE = (0xFF, 0xD7, 0x00, 0xFF)
C_BORDER = (0x44, 0x88, 0xAA, 0x55)
C_TEXT = (0xFF, 0xFF, 0xFF, 0xFF)
C_TEXT_DIM = (0xAA, 0xAA, 0xAA, 0xFF)
C_TEXT_FAINT = (0x88, 0x88, 0x88, 0xFF)

R_PANEL, R_ROW, R_BTN = 8, 6, 4
PAD, ROW_H, STATUS_H, SLIDER_H = 8, 14, 15, 22
BTN_W, BTN_H, LIST_TOP = 36, 14, 36

img = Image.new("RGBA", (W, H), C_WINDOW_BG)
d = ImageDraw.Draw(img)
font = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 9)
font_small = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 8)


def fill_round(x, y, w, h, r, color, target=None):
    t = target or d
    for i in range(h):
        if i < r:
            inset = r - round(math.sqrt(r * r - (r - i - 1) ** 2))
        elif i >= h - r:
            dy = i - (h - r)
            inset = r - round(math.sqrt(r * r - dy * dy))
        else:
            inset = 0
        t.rectangle([x + inset, y + i, x + w - inset - 1, y + i], fill=color)


def stroke_round(x, y, w, h, r, color, target=None):
    t = target or d
    t.rectangle([x + r, y, x + w - r - 1, y], fill=color)
    t.rectangle([x + r, y + h - 1, x + w - r - 1, y + h - 1], fill=color)
    t.rectangle([x, y + r, x, y + h - r - 1], fill=color)
    t.rectangle([x + w - 1, y + r, x + w - 1, y + h - r - 1], fill=color)
    for i in range(r):
        dy = r - i - 1
        dx = r - round(math.sqrt(r * r - dy * dy))
        t.point([x + dx, y + i], fill=color)
        t.point([x + w - 1 - dx, y + i], fill=color)
        t.point([x + dx, y + h - 1 - i], fill=color)
        t.point([x + w - 1 - dx, y + h - 1 - i], fill=color)


listW = max(140, min(196, W // 5))
mapX, mapY = PAD, PAD
mapW = max(80, W - listW - PAD * 3)
mapH = max(80, H - PAD * 2 - STATUS_H - SLIDER_H)
listX, listY, listH = mapX + mapW + PAD, PAD, mapH
btnX, btnY = listX + listW - BTN_W, listY + 18
searchX, searchY = listX, listY + 18
searchW = listW - BTN_W - 4

# ---------------- 第一层：原版地图式底图（512 像素，每像素 2 格） ----------------
MP = 512
yy, xx = np.mgrid[0:MP, 0:MP].astype(np.float64)
wx = (xx - MP / 2) * 2
wz = (yy - MP / 2) * 2
hgt = (64
       + 26 * np.sin(wx * 0.0038 + 1.1) * np.cos(wz * 0.0031 - 0.6)
       + 9 * np.sin(wx * 0.0112 + wz * 0.0084)
       + 4 * np.cos(wz * 0.019))

WATER = np.array([0x3F, 0x76, 0xE4], dtype=np.float64)
PLANT = np.array([0x7F, 0xB2, 0x38], dtype=np.float64)
SAND = np.array([0xF7, 0xE9, 0xA3], dtype=np.float64)
STONE = np.array([0x70, 0x70, 0x70], dtype=np.float64)

is_water = hgt < 62
is_sand = (hgt >= 62) & (hgt < 66)
is_land = hgt >= 66

land_mix = np.clip((hgt - 70) / 60.0, 0, 1)[..., None]
land_rgb = PLANT * (1 - land_mix) + STONE * land_mix

rgb = np.zeros((MP, MP, 3), dtype=np.float64)
rgb[is_sand] = SAND
rgb[is_land] = land_rgb[is_land]

depth = np.clip((62 - hgt) / 18.0, 0, 1)
water_rgb = WATER * (1 - depth * 0.45)[..., None] + np.array([0x18, 0x3A, 0x6E]) * (depth * 0.45)[..., None]
rgb[is_water] = water_rgb[is_water]

prev_row = np.roll(hgt, 1, axis=0)
slope = (hgt - prev_row) * 4.0 / 6.0
mod = np.where(slope > 0.6, 1.0, np.where(slope < -0.6, 180 / 255.0, 220 / 255.0))
mod = np.where(is_water, np.where(depth > 0.45, 180 / 255.0, np.where(depth < 0.18, 1.0, 220 / 255.0)), mod)
rgb = np.clip(rgb * mod[..., None], 0, 255).astype(np.uint8)

terrain = Image.fromarray(rgb, "RGB").resize((mapW, mapH), Image.NEAREST)

fill_round(mapX, mapY, mapW, mapH, R_PANEL, C_MAP_BG)
mask = Image.new("L", (mapW, mapH), 0)
ImageDraw.Draw(mask).ellipse([mapW * 0.16, mapH * 0.16, mapW * 0.84, mapH * 0.84], fill=255)
img.paste(terrain, (mapX, mapY), mask)

# 网格（压得很淡）
for gx in range(mapX, mapX + mapW, 40):
    d.line([gx, mapY, gx, mapY + mapH], fill=(255, 255, 255, 0x08))
for gy in range(mapY, mapY + mapH, 40):
    d.line([mapX, gy, mapX + mapW, gy], fill=(255, 255, 255, 0x08))

# ---------------- 第二层：矿脉信息叠加 ----------------
random.seed(7)
overlay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
od = ImageDraw.Draw(overlay)
for _ in range(90):
    cx = random.randint(mapX + 30, mapX + mapW - 30)
    cy = random.randint(mapY + 30, mapY + mapH - 30)
    r = random.randint(8, 34)
    cr, cg, cb = colorsys.hsv_to_rgb(random.random(), random.uniform(0.48, 0.7), random.uniform(0.76, 0.92))
    fill = (int(cr * 255), int(cg * 255), int(cb * 255), 0x80)
    edge = (min(255, int(cr * 255 * 1.38) + 12),
            min(255, int(cg * 255 * 1.38) + 12),
            min(255, int(cb * 255 * 1.38) + 12), 0xC8)
    od.ellipse([cx - r, cy - r, cx + r, cy + r], fill=fill, outline=edge, width=2)
img = Image.alpha_composite(img, overlay)
d = ImageDraw.Draw(img)

px, py = mapX + mapW // 2, mapY + mapH // 2
d.line([px - 7, py, px + 8, py], fill=C_TEXT)
d.line([px, py - 7, px, py + 8], fill=C_TEXT)
d.rectangle([px - 2, py - 2, px + 2, py + 2], fill=C_ACCENT)

stroke_round(mapX, mapY, mapW, mapH, R_PANEL, C_BORDER)

# ---------------- 侧栏 ----------------
fill_round(listX - 5, listY, listW + 10, listH, R_PANEL, C_PANEL_BG)
stroke_round(listX - 5, listY, listW + 10, listH, R_PANEL, C_BORDER)
d.rectangle([listX - 3, listY + 2, listX + listW + 2, listY + 3], fill=C_ACCENT)
d.text((listX, listY + 6), "矿脉 28 类 · 652 处", font=font_small, fill=C_TITLE)

d.rectangle([searchX, searchY, searchX + searchW - 1, searchY + BTN_H - 1],
            fill=(0, 0, 0, 0xFF), outline=(0x50, 0x50, 0x50, 0xFF))
d.text((searchX + 2, searchY + 2), "搜索矿脉", font=font_small, fill=(0x70, 0x70, 0x70, 0xFF))

fill_round(btnX, btnY, BTN_W, BTN_H, R_BTN, (0x24, 0x47, 0x6E, 0xFF))
stroke_round(btnX, btnY, BTN_W, BTN_H, R_BTN, C_ACCENT)
tw = d.textlength("全部", font=font_small)
d.text((btnX + (BTN_W - tw) / 2, btnY + 2), "全部", font=font_small, fill=C_TEXT)

groups = [
    ("金铜矿", 12, True), ("铁矾土矿", 6, False), ("紫晶裂缝", 8, False),
    ("烟煤", 5, False), ("带状铁矿", 9, False), ("氟石矿脉", 7, False),
    ("沥青砂矿脉", 4, False), ("琥珀矿脉", 11, False), ("火成岩", 6, False),
    ("盐矿脉", 5, False), ("银矿脉", 6, False), ("星辉金属矿脉", 3, False),
    ("铬矿脉", 4, False), ("粉砂", 7, False),
]
children = [("46m", "-983,-619"), ("58m", "-901,-580"), ("77m", "-1042,-712")]

top = listY + LIST_TOP
bottom = listY + listH - 30
rows_visible = (bottom - top) // ROW_H
ry = top
count = 0
for name, num, expanded in groups:
    if count >= rows_visible:
        break
    if name == "金铜矿":
        fill_round(listX - 4, ry - 1, listW + 8, ROW_H, R_ROW, (0xFF, 0xD7, 0x00, 0x50))
    col = (random.randint(70, 220), random.randint(70, 220), random.randint(70, 220), 0xFF)
    fill_round(listX, ry + 2, 6, 9, 2, col)
    d.text((listX + 7, ry + 2), "▾" if expanded else "▸", font=font_small,
           fill=C_ACCENT if expanded else C_TEXT_FAINT)
    d.text((listX + 17, ry + 1), name, font=font_small,
           fill=C_TITLE if name == "金铜矿" else C_TEXT)
    right = "×" + str(num)
    rw = d.textlength(right, font=font_small)
    d.text((listX + listW - rw, ry + 1), right, font=font_small, fill=C_TEXT_FAINT)
    ry += ROW_H
    count += 1
    if expanded:
        for dist, pos in children:
            if count >= rows_visible:
                break
            fill_round(listX + 8, ry + 5, 3, 3, 1, col)
            d.text((listX + 15, ry + 1), dist, font=font_small, fill=C_TEXT_DIM)
            pw = d.textlength(pos, font=font_small)
            d.text((listX + listW - pw - 2, ry + 1), pos, font=font_small, fill=C_TEXT_FAINT)
            ry += ROW_H
            count += 1

ax, aw = listX - 2, listW + 4
ay, ah = listY + listH - 26, 20
fill_round(ax, ay, aw, ah, R_BTN, (0x24, 0x47, 0x6E, 0xFF))
stroke_round(ax, ay, aw, ah, R_BTN, C_ACCENT)
label = "传送到此处"
lw = d.textlength(label, font=font_small)
d.text((ax + (aw - lw) / 2, ay + 5), label, font=font_small, fill=C_TEXT)

# ---------------- 不透明度滑块 ----------------
alpha = 0.5
sl_y = mapY + mapH + 3
label = "矿脉"
lw_ = d.textlength(label, font=font_small)
d.text((mapX, sl_y + 5), label, font=font_small, fill=C_TEXT_DIM)
trackX = mapX + lw_ + 8
trackW = max(40, mapW - (trackX - mapX) - 44)
trackY = sl_y + 6
fill_round(trackX, trackY, trackW, 6, 3, (0x23, 0x26, 0x2A, 0xFF))
fw_ = int(trackW * (alpha - 0.1) / 0.9)
if fw_ > 0:
    fill_round(trackX, trackY, fw_, 6, 3, C_ACCENT)
kx = trackX + fw_
fill_round(kx - 4, trackY - 4, 8, 14, 3, (0xD8, 0xE4, 0xEC, 0xFF))
pct = f"{round(alpha * 100)}%"
d.text((mapX + mapW - d.textlength(pct, font=font_small), sl_y + 5), pct,
       font=font_small, fill=C_TITLE)

# ---------------- 状态栏 ----------------
sy = H - STATUS_H
d.rectangle([0, sy, W, H], fill=C_PANEL_BG)
d.rectangle([0, sy, W, sy], fill=C_ACCENT)
d.text((6, sy + 3), "缩放 0.23×  ·  28 类  ·  半径 512m", font=font_small, fill=C_TEXT_DIM)
hint = "拖拽平移  滚轮缩放  右键居中  R 重置  C 最近"
hw = d.textlength(hint, font=font_small)
d.text((W - hw - 6, sy + 3), hint, font=font_small, fill=C_TEXT_FAINT)

img = img.resize((W * 2, H * 2), Image.LANCZOS)
img.save(r"F:\IDEA\immersiveprospecting\tools\preview_layout.png")
print("ok", W, H, "listW", listW, "mapW", mapW, "rows", rows_visible)

