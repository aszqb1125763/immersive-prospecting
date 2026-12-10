"""生成斗轮采矿机界面贴图（256x256 画布，内容 176x174）。

只画外框、标题条、分隔线、玩家背包格子；
**机器槽位（组件 + 10 个增幅）不画** —— 由 ExcavatorUpgradeScreen 按 Slot 真实坐标绘制，
避免贴图与代码坐标不一致导致某格点不到。
"""
from PIL import Image, ImageDraw

W, H = 256, 256
PANEL_W, PANEL_H = 176, 174

BG = (198, 198, 198, 255)
BORDER = (55, 55, 55, 255)
TITLE_BG = (120, 120, 120, 255)
SLOT_FILL = (139, 139, 139, 255)
SLOT_DARK = (55, 55, 55, 255)
SLOT_LIGHT = (255, 255, 255, 255)

img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

# 面板
d.rectangle([0, 0, PANEL_W - 1, PANEL_H - 1], fill=BG)
d.rectangle([0, 0, PANEL_W - 1, PANEL_H - 1], outline=BORDER)
d.rectangle([1, 1, PANEL_W - 2, PANEL_H - 2], outline=(120, 120, 120, 255))
# 标题条
d.rectangle([2, 2, PANEL_W - 3, 16], fill=TITLE_BG)
d.line([2, 17, PANEL_W - 3, 17], fill=BORDER)
# 分隔线（机器区 / 背包区）
d.line([4, 80, PANEL_W - 5, 80], fill=BORDER)


def slot(x, y):
    d.rectangle([x, y, x + 17, y + 17], fill=SLOT_FILL)
    d.line([x, y, x + 17, y], fill=SLOT_DARK)
    d.line([x, y, x, y + 17], fill=SLOT_DARK)
    d.line([x, y + 17, x + 17, y + 17], fill=SLOT_LIGHT)
    d.line([x + 17, y, x + 17, y + 17], fill=SLOT_LIGHT)


# 玩家背包 3x9（这些是原版槽位，位置固定，可以画在贴图里）
for row in range(3):
    for col in range(9):
        slot(7 + col * 18, 93 + row * 18)
# 快捷栏
for col in range(9):
    slot(7 + col * 18, 151)

img.save(r"F:\IDEA\immersiveprospecting\src\main\resources\assets\immersiveprospecting\textures\gui\excavator_upgrades.png")
print(f"saved {W}x{H} (panel {PANEL_W}x{PANEL_H}, machine slots drawn by code)")
