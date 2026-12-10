"""生成 6 个流水线中间物的 16x16 图标。

风格与 output_upgrade_*.png 一致：金属底板 + 中央符号 + 右侧/底部色条。
每件中间物对应一台 IE 机器工序，用色相区分工序阶段：
  粗制机架（铁灰） → 探矿核心（铜金） → 伺服驱动（钢蓝）
  → 通量矩阵（红紫） → 量子核心（青） → 稳定量子核心（青绿）
"""
from PIL import Image, ImageDraw

OUT = r"F:\IDEA\immersiveprospecting\src\main\resources\assets\immersiveprospecting\textures\item"
SIZE = 16

FRAME = (198, 200, 202, 255)
FRAME_DK = (150, 154, 158, 255)
PANEL = (126, 130, 134, 255)
PANEL_DK = (98, 102, 106, 255)
SLOT_EDGE = (72, 76, 80, 255)
IRON = (176, 178, 180, 255)
IRON_DK = (120, 122, 124, 255)
COPPER = (201, 132, 74, 255)
COPPER_DK = (148, 92, 48, 255)
STEEL = (140, 164, 190, 255)
STEEL_DK = (92, 112, 136, 255)
CRIMSON = (196, 74, 92, 255)
CRIMSON_DK = (132, 44, 60, 255)
CYAN = (86, 210, 216, 255)
CYAN_DK = (40, 138, 146, 255)
JADE = (98, 214, 156, 255)
JADE_DK = (52, 146, 102, 255)


def box(d, x0, y0, x1, y1, color):
    d.rectangle([x0, y0, x1, y1], fill=color)


def base_plate(d):
    box(d, 1, 1, 14, 14, FRAME)
    box(d, 1, 14, 14, 14, FRAME_DK)
    box(d, 14, 1, 14, 14, FRAME_DK)
    box(d, 2, 2, 13, 13, PANEL)
    box(d, 2, 12, 13, 13, PANEL_DK)


def frame_icon(d):
    """粗制机架：空心方框 + 四个铆钉"""
    box(d, 4, 4, 11, 11, SLOT_EDGE)
    box(d, 5, 5, 10, 10, PANEL)
    for (x, y) in [(3, 3), (11, 3), (3, 11), (11, 11)]:
        box(d, x, y, x + 1, y + 1, IRON)
        box(d, x, y + 1, x + 1, y + 1, IRON_DK)


def core_icon(d):
    """探矿核心：圆形铜核 + 十字准星"""
    box(d, 5, 4, 10, 11, COPPER_DK)
    box(d, 4, 5, 11, 10, COPPER_DK)
    box(d, 5, 5, 10, 10, COPPER)
    box(d, 6, 6, 9, 9, COPPER_DK)
    box(d, 7, 7, 8, 8, COPPER)
    box(d, 7, 2, 8, 3, IRON)
    box(d, 7, 12, 8, 13, IRON)
    box(d, 2, 7, 3, 8, IRON)
    box(d, 12, 7, 13, 8, IRON)


def gear_icon(d):
    """伺服驱动：八齿齿轮"""
    box(d, 5, 3, 10, 12, STEEL_DK)
    box(d, 3, 5, 12, 10, STEEL_DK)
    box(d, 5, 5, 10, 10, STEEL)
    box(d, 6, 6, 9, 9, STEEL_DK)
    box(d, 7, 7, 8, 8, STEEL)
    for (x, y) in [(7, 1), (7, 13), (1, 7), (13, 7)]:
        box(d, x, y, x + 1, y + 1, STEEL)


def matrix_icon(d):
    """通量矩阵：3x3 能量点阵"""
    box(d, 3, 3, 12, 12, SLOT_EDGE)
    for row in range(3):
        for col in range(3):
            x = 4 + col * 3
            y = 4 + row * 3
            color = CRIMSON if (row + col) % 2 == 0 else CRIMSON_DK
            box(d, x, y, x + 1, y + 1, color)
    box(d, 7, 7, 8, 8, (248, 168, 96, 255))


def quantum_icon(d):
    """量子核心：青色同心环 + 中心亮点"""
    box(d, 4, 4, 11, 11, CYAN_DK)
    box(d, 5, 5, 10, 10, PANEL)
    box(d, 6, 6, 9, 9, CYAN_DK)
    box(d, 7, 7, 8, 8, CYAN)
    for (x, y) in [(3, 7), (12, 7), (7, 3), (7, 12)]:
        box(d, x, y, x + 1, y + 1, CYAN)


def stabilized_icon(d):
    """稳定量子核心：青绿核心 + 外圈四点锁扣"""
    box(d, 4, 4, 11, 11, JADE_DK)
    box(d, 5, 5, 10, 10, PANEL)
    box(d, 6, 6, 9, 9, JADE_DK)
    box(d, 7, 7, 8, 8, JADE)
    for (x, y) in [(3, 3), (11, 3), (3, 11), (11, 11)]:
        box(d, x, y, x + 1, y + 1, JADE)
        box(d, x, y + 1, x + 1, y + 1, JADE_DK)


ICONS = [
    ("raw_frame", frame_icon),
    ("prospecting_core", core_icon),
    ("servo_drive", gear_icon),
    ("flux_matrix", matrix_icon),
    ("quantum_core", quantum_icon),
    ("stabilized_core", stabilized_icon),
]

for name, painter in ICONS:
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    base_plate(d)
    painter(d)
    img.save(f"{OUT}\\{name}.png")

print(f"{len(ICONS)} pipeline textures generated")
