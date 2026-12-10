"""生成插件物品贴图与 GUI 贴图，风格对齐沉浸工程。

沉浸工程的视觉特征（参照 IE 机器贴图）：
- 深灰钢板 #2B2B2B / #3C3C3C
- 橙色警示条 #DE8A30
- 黄铜金属 #C9A24A
- 铆钉、网格纹理
"""
from PIL import Image, ImageDraw

OUT_ITEM = r"F:\IDEA\immersiveprospecting\src\main\resources\assets\immersiveprospecting\textures\item"
OUT_GUI = r"F:\IDEA\immersiveprospecting\src\main\resources\assets\immersiveprospecting\textures\gui"

# ---------------- 4 个插件（16x16）----------------
SIZE = 16
STEEL = (60, 60, 60, 255)
STEEL_HI = (96, 96, 96, 255)
STEEL_LO = (36, 36, 36, 255)
RIVET = (130, 130, 130, 255)
BRASS = (201, 162, 74, 255)
BRASS_DK = (150, 116, 46, 255)
ORANGE = (222, 138, 48, 255)

TIERS = [
    ("output_upgrade_1", (86, 196, 118, 255)),
    ("output_upgrade_2", (92, 156, 214, 255)),
    ("output_upgrade_3", (168, 118, 208, 255)),
    ("output_upgrade_4", (226, 150, 62, 255)),
]

for idx, (name, glow) in enumerate(TIERS, start=1):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # 钢板底座 + 倒角
    d.rectangle([1, 1, 14, 14], fill=STEEL)
    d.rectangle([1, 1, 14, 1], fill=STEEL_HI)
    d.rectangle([1, 1, 1, 14], fill=STEEL_HI)
    d.rectangle([1, 14, 14, 14], fill=STEEL_LO)
    d.rectangle([14, 1, 14, 14], fill=STEEL_LO)
    # 四个角铆钉
    for (rx, ry) in ((2, 2), (12, 2), (2, 12), (12, 12)):
        d.rectangle([rx, ry, rx, ry], fill=RIVET)
    # 中央凹槽
    d.rectangle([4, 4, 11, 11], fill=(24, 24, 24, 255))
    d.rectangle([4, 4, 11, 4], fill=(12, 12, 12, 255))
    # 发光齿轮/箭头（等级色）
    d.rectangle([7, 5, 8, 7], fill=glow)
    d.rectangle([6, 6, 9, 7], fill=glow)
    d.rectangle([5, 7, 10, 8], fill=glow)
    d.rectangle([6, 8, 9, 9], fill=(glow[0] // 2, glow[1] // 2, glow[2] // 2, 255))
    d.rectangle([7, 9, 8, 10], fill=(glow[0] // 2, glow[1] // 2, glow[2] // 2, 255))
    # 底部等级刻度（黄铜）
    for k in range(idx):
        d.rectangle([5 + k * 2, 12, 5 + k * 2, 12], fill=BRASS if k % 2 == 0 else BRASS_DK)
    img.save(f"{OUT_ITEM}\\{name}.png")

print("4 plugin textures done (immersive steel style)")

# ---------------- GUI 贴图（256x256，内容 176x142）----------------
W, H = 256, 256
PANEL_W, PANEL_H = 176, 142

BG = (43, 43, 43, 255)
BG_TOP = (52, 52, 52, 255)
BORDER_HI = (140, 140, 140, 255)
BORDER_LO = (24, 24, 24, 255)
SEP = (90, 90, 90, 255)
ORANGE = (222, 138, 48, 255)

img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

# 面板 + 双层边框
d.rectangle([0, 0, PANEL_W - 1, PANEL_H - 1], fill=BG)
d.rectangle([0, 0, PANEL_W - 1, PANEL_H - 1], outline=BORDER_LO)
d.rectangle([1, 1, PANEL_W - 2, PANEL_H - 2], outline=BORDER_HI)
# 标题带 + 橙色下划线（沉浸风格）
d.rectangle([2, 2, PANEL_W - 3, 16], fill=BG_TOP)
d.line([2, 17, PANEL_W - 3, 17], fill=ORANGE)
# 分隔线
d.line([4, 48, PANEL_W - 5, 48], fill=SEP)
# 底部阴影
d.rectangle([2, PANEL_H - 4, PANEL_W - 3, PANEL_H - 2], fill=(30, 30, 30, 255))
# 四角铆钉
for (rx, ry) in ((3, 3), (PANEL_W - 5, 3), (3, PANEL_H - 5), (PANEL_W - 5, PANEL_H - 5)):
    d.rectangle([rx, ry, rx, ry], fill=(130, 130, 130, 255))


def inv_slot(x, y):
    d.rectangle([x, y, x + 17, y + 17], fill=(20, 20, 20, 255))
    d.line([x, y, x + 17, y], fill=(70, 70, 70, 255))
    d.line([x, y, x, y + 17], fill=(70, 70, 70, 255))
    d.line([x, y + 17, x + 17, y + 17], fill=(120, 120, 120, 255))
    d.line([x + 17, y, x + 17, y + 17], fill=(120, 120, 120, 255))


for row in range(3):
    for col in range(9):
        inv_slot(7 + col * 18, 61 + row * 18)
for col in range(9):
    inv_slot(7 + col * 18, 119)

img.save(f"{OUT_GUI}\\excavator_upgrades.png")
print("gui texture done (immersive style, 176x142 content)")
