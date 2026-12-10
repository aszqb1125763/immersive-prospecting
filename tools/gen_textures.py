"""生成 Immersive Prospecting 的两个 16x16 物品图标。"""
from PIL import Image, ImageDraw

SIZE = 16
OUT = r"F:\IDEA\immersiveprospecting\src\main\resources\assets\immersiveprospecting\textures\item"

STEEL = (138, 147, 153, 255)
STEEL_HI = (196, 204, 209, 255)
STEEL_LO = (88, 97, 102, 255)
DARK = (52, 58, 63, 255)
DARKER = (35, 40, 44, 255)
WOOD = (112, 78, 45, 255)
WOOD_HI = (140, 100, 60, 255)
BRASS = (201, 162, 74, 255)
BRASS_LO = (160, 124, 50, 255)
SCREEN = (44, 210, 196, 255)
SCREEN_HI = (150, 250, 240, 255)
RED = (214, 78, 62, 255)


def canvas():
    return Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))


def box(d, x0, y0, x1, y1, color):
    d.rectangle([x0, y0, x1, y1], fill=color)


# ---------------- core_drill ----------------
img = canvas()
d = ImageDraw.Draw(img)

# 机身（横置）
box(d, 2, 2, 10, 7, STEEL)
box(d, 2, 2, 10, 2, STEEL_HI)          # 顶部高光
box(d, 2, 7, 10, 7, STEEL_LO)          # 底部暗边
box(d, 2, 2, 2, 7, STEEL_HI)           # 左侧高光
box(d, 10, 2, 10, 7, STEEL_LO)         # 右侧暗边
# 机身铭牌 + 散热槽
box(d, 4, 4, 7, 4, BRASS)
box(d, 5, 5, 9, 5, DARK)
# 手柄（向下）
box(d, 4, 8, 7, 13, DARK)
box(d, 4, 8, 4, 13, DARKER)
box(d, 7, 8, 7, 13, DARKER)
box(d, 5, 10, 6, 10, DARKER)           # 防滑纹
box(d, 5, 12, 6, 12, DARKER)
# 夹头
box(d, 11, 3, 11, 6, BRASS)
box(d, 11, 3, 11, 3, BRASS_LO)
# 钻头（金铜，向右收尖）
box(d, 12, 4, 13, 5, BRASS)
box(d, 14, 4, 14, 4, BRASS_LO)
box(d, 15, 4, 15, 4, DARKER)
img.save(OUT + r"\core_drill.png")

# ---------------- vein_scanner ----------------
img = canvas()
d = ImageDraw.Draw(img)

# 天线
box(d, 11, 0, 11, 1, STEEL_LO)
box(d, 11, 2, 11, 2, BRASS)
# 机身外壳
box(d, 3, 3, 10, 12, STEEL)
box(d, 3, 3, 3, 12, STEEL_HI)
box(d, 10, 3, 10, 12, STEEL_LO)
# 屏幕凹陷
box(d, 5, 5, 9, 10, DARK)
# 屏幕内容
box(d, 5, 5, 9, 9, SCREEN)
box(d, 6, 6, 8, 6, SCREEN_HI)
box(d, 5, 8, 9, 8, SCREEN_HI)
# 底部指示灯
box(d, 4, 11, 4, 11, RED)
box(d, 9, 11, 9, 11, SCREEN)
# 握把
box(d, 4, 13, 9, 15, DARK)
box(d, 4, 13, 4, 15, DARKER)
box(d, 9, 13, 9, 15, DARKER)
img.save(OUT + r"\vein_scanner.png")

print("done")
