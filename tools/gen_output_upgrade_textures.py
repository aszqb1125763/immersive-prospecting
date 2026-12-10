"""生成 4 个产出升级物品的图标（16x16），沿用 MekEnthalpy 的金属板风格。

等级配色：T1 绿 / T2 蓝 / T3 紫 / T4 橙金
左上角橙色等级块数量 = 等级（1~3），T4 用 4 块。
"""
from PIL import Image, ImageDraw

OUT = r"F:\IDEA\immersiveprospecting\src\main\resources\assets\immersiveprospecting\textures\item"
SIZE = 16

FRAME = (198, 200, 202, 255)
FRAME_DK = (150, 154, 158, 255)
PANEL = (126, 130, 134, 255)
PANEL_DK = (98, 102, 106, 255)
SLOT_EDGE = (72, 76, 80, 255)
ORANGE = (222, 138, 48, 255)
ORANGE_DK = (168, 98, 30, 255)
BRASS = (201, 162, 74, 255)
BRASS_DK = (150, 116, 46, 255)

TIERS = [
    ("output_upgrade_1", 1, (86, 196, 118, 255), (48, 132, 74, 255)),
    ("output_upgrade_2", 2, (92, 156, 214, 255), (48, 96, 150, 255)),
    ("output_upgrade_3", 3, (168, 118, 208, 255), (110, 70, 146, 255)),
    ("output_upgrade_4", 4, (226, 150, 62, 255), (168, 100, 30, 255)),
]


def box(d, x0, y0, x1, y1, color):
    d.rectangle([x0, y0, x1, y1], fill=color)


def base_plate(d, tiers):
    box(d, 1, 1, 14, 14, FRAME)
    box(d, 1, 14, 14, 14, FRAME_DK)
    box(d, 14, 1, 14, 14, FRAME_DK)
    box(d, 2, 2, 13, 13, PANEL)
    box(d, 2, 12, 13, 13, PANEL_DK)
    box(d, 4, 5, 11, 12, SLOT_EDGE)
    for i in range(tiers):
        x = 2 + i * 3
        box(d, x, 2, x + 1, 3, ORANGE)
        box(d, x, 3, x + 1, 3, ORANGE_DK)


for name, level, main, dark in TIERS:
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    base_plate(d, min(4, level))

    # 中央：向上的箭头（产出提升）+ 等级条
    box(d, 7, 6, 8, 8, main)
    box(d, 6, 7, 9, 8, main)
    box(d, 5, 8, 10, 9, main)
    box(d, 6, 9, 9, 10, dark)
    box(d, 7, 10, 8, 11, dark)

    # 底部等级刻度
    for i in range(level):
        box(d, 4 + i, 11, 4 + i, 11, BRASS if i % 2 == 0 else BRASS_DK)

    img.save(f"{OUT}\\{name}.png")

print("4 upgrade textures generated")
