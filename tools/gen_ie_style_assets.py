"""IE 风格 GUI 与物品贴图（v4：工具 / 中间产物 / 升级插件 三类区分）。

GUI 维持 v3（用户已确认）。
物品：
  第一类 工具（2 个）：斜向构图、手持立体感，贴合功能（钻机 / 扫描仪）
  第二类 中间产物（6 个）：2.5D 零件，贴合名字（机架 / 核心 / 驱动 / 矩阵 / 量子核 / 稳定核）
  第三类 升级插件（4 个）：2.5D 工程方块卡匣 + 金手指 + 散热片 + 等级灯

输出：build/asset-preview/
"""
import os
import random

from PIL import Image, ImageDraw

OUT = r"F:\IDEA\immersiveprospecting\build\asset-preview"
GUI_DIR = os.path.join(OUT, "gui")
ITEM_DIR = os.path.join(OUT, "items")
os.makedirs(GUI_DIR, exist_ok=True)
os.makedirs(ITEM_DIR, exist_ok=True)

SIZE = 256
W, H = 176, 142

# ---------------- GUI（v3，保持不变）
C_FRAME_OUT = (24, 26, 27, 255)
C_FRAME_HI = (146, 150, 153, 255)
C_FRAME_MID = (46, 48, 49, 255)
C_TITLE = (56, 56, 56, 255)
C_ORANGE = (198, 120, 46, 255)
C_BROWN = (74, 42, 25, 255)
C_SLOT_DARK = (16, 17, 18, 255)
C_SLOT_BG = (40, 41, 42, 255)
C_SLOT_SHADOW = (24, 25, 26, 255)
C_SLOT_HI = (112, 114, 116, 255)

# ---------------- 物品调色板
OUTLINE = (24, 26, 28, 255)
DARK = (52, 55, 58, 255)
MID = (94, 98, 101, 255)
LIGHT = (132, 136, 139, 255)
HILIGHT = (176, 180, 183, 255)
WHITE = (228, 232, 235, 255)
COPPER = (174, 104, 58, 255)
COPPER_D = (110, 60, 30, 255)
COPPER_L = (216, 148, 92, 255)
ORANGE = (204, 124, 48, 255)
ORANGE_D = (124, 72, 28, 255)
CYAN = (78, 156, 160, 255)
CYAN_D = (42, 94, 98, 255)
CYAN_L = (156, 220, 224, 255)
RED = (170, 66, 58, 255)
RED_D = (106, 40, 34, 255)
RED_L = (226, 120, 96, 255)
GREEN = (98, 158, 118, 255)
GREEN_D = (54, 96, 68, 255)
GREEN_L = (176, 228, 190, 255)
AMBER = (214, 160, 86, 255)
AMBER_D = (132, 94, 44, 255)
TIER = {
    1: ((98, 148, 100, 255), (52, 88, 56, 255), (176, 222, 178, 255)),
    2: ((88, 126, 170, 255), (46, 72, 104, 255), (168, 204, 238, 255)),
    3: ((128, 100, 166, 255), (72, 54, 100, 255), (200, 176, 232, 255)),
    4: ((196, 136, 64, 255), (120, 78, 34, 255), (250, 206, 140, 255)),
}


def rect(d, x0, y0, x1, y1, c):
    d.rectangle([x0, y0, x1, y1], fill=c)


def px(d, x, y, c):
    d.point((x, y), fill=c)


def noise(d, x0, y0, x1, y1, base, spread, seed):
    rnd = random.Random(seed)
    for y in range(y0, y1):
        for x in range(x0, x1):
            v = base + rnd.randint(-spread, spread)
            v = max(78, min(106, v))
            d.point((x, y), fill=(v, v, v, 255))


# ================================================================ GUI
def gui_slot(d, x, y, brown=False):
    if brown:
        out, bg, shadow, hi = (22, 11, 5, 255), (42, 23, 13, 255), (26, 13, 7, 255), (124, 76, 48, 255)
    else:
        out, bg, shadow, hi = C_SLOT_DARK, C_SLOT_BG, C_SLOT_SHADOW, C_SLOT_HI
    rect(d, x, y, x + 17, y + 17, out)
    rect(d, x + 1, y + 1, x + 16, y + 16, bg)
    d.line([x + 1, y + 1, x + 16, y + 1], fill=shadow)
    d.line([x + 1, y + 1, x + 1, y + 16], fill=shadow)
    d.line([x + 1, y + 16, x + 16, y + 16], fill=hi)
    d.line([x + 16, y + 1, x + 16, y + 16], fill=hi)


def gui_rivet(d, x, y):
    rect(d, x, y, x + 1, y + 1, (168, 172, 175, 255))
    px(d, x + 1, y + 1, (60, 62, 64, 255))


def generate_gui():
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    rect(d, 0, 0, W - 1, H - 1, C_FRAME_OUT)
    rect(d, 1, 1, W - 2, H - 2, C_FRAME_HI)
    rect(d, 2, 2, W - 3, H - 3, C_FRAME_MID)
    noise(d, 3, 3, W - 2, 52, 90, 5, seed=13)
    rect(d, 3, 3, W - 4, 18, C_TITLE)
    noise(d, 4, 4, W - 5, 18, 56, 3, seed=21)
    rect(d, 3, 3, 5, 18, C_ORANGE)
    px(d, 4, 4, (234, 166, 98, 255))
    d.line([3, 19, W - 4, 19], fill=(130, 132, 134, 255))
    d.line([3, 20, W - 4, 20], fill=(54, 56, 57, 255))
    rect(d, 5, 21, 26, 42, (52, 54, 55, 255))
    d.rectangle([5, 21, 26, 42], outline=(34, 36, 37, 255))
    d.line([5, 21, 26, 21], fill=(104, 106, 108, 255))
    gui_slot(d, 7, 23)
    for i in range(3):
        x = 30 + i * 3
        rect(d, x, 24, x + 1, 38, (74, 76, 78, 255))
        d.line([x, 24, x, 38], fill=(104, 106, 108, 255))
    rect(d, 3, 52, W - 4, 55, (42, 43, 44, 255))
    d.line([3, 52, W - 4, 52], fill=(34, 35, 36, 255))
    d.line([3, 55, W - 4, 55], fill=(124, 126, 128, 255))
    rect(d, 3, 56, W - 4, H - 4, C_BROWN)
    rnd = random.Random(5)
    for y in range(56, H - 3):
        for x in range(3, W - 3):
            v = rnd.randint(-6, 6)
            d.point((x, y), fill=(max(0, C_BROWN[0] + v), max(0, C_BROWN[1] + v // 3), max(0, C_BROWN[2] + v // 3), 255))
    d.line([3, 56, W - 4, 56], fill=(104, 60, 38, 255))
    for row in range(3):
        for col in range(9):
            gui_slot(d, 7 + col * 18, 61 + row * 18, brown=True)
    for col in range(9):
        gui_slot(d, 7 + col * 18, 119, brown=True)
    rect(d, 3, H - 4, W - 4, H - 2, (50, 52, 53, 255))
    d.line([3, H - 4, W - 4, H - 4], fill=(98, 100, 102, 255))
    for (x, y) in ((4, 4), (W - 6, 4), (4, H - 6), (W - 6, H - 6)):
        gui_rivet(d, x, y)
    img.save(os.path.join(GUI_DIR, "excavator_upgrades.png"))
    return img


# ================================================================ 通用 2.5D 方块
def block3d(d, x, y, w, h, depth, front, top, side, edge=OUTLINE):
    """正面 (x,y) 起 w×h，向右上斜 depth 的 2.5D 方块。"""
    # 正面
    rect(d, x, y, x + w - 1, y + h - 1, front)
    # 顶面（斜向右上）
    for i in range(depth):
        cx = x + i
        cy = y - 1 - i
        rect(d, cx, cy, cx + w - 1, cy, top if i < depth - 1 else edge)
    # 右侧面
    if depth >= 2:
        rect(d, x + w, y - depth, x + w + depth - 2, y + h - 2, side)
    else:
        px(d, x + w, y + h - 2, side)
    # 轮廓
    rect(d, x, y + h - 1, x + w - 1, y + h - 1, edge)
    px(d, x, y, edge)


def bevel(d, x0, y0, x1, y1, base, light, dark):
    rect(d, x0, y0, x1, y1, OUTLINE)
    rect(d, x0 + 1, y0 + 1, x1 - 1, y1 - 1, base)
    d.line([x0 + 1, y0 + 1, x1 - 1, y0 + 1], fill=light)
    d.line([x0 + 1, y0 + 1, x0 + 1, y1 - 1], fill=light)
    d.line([x0 + 1, y1 - 1, x1 - 1, y1 - 1], fill=dark)
    d.line([x1 - 1, y0 + 1, x1 - 1, y1 - 1], fill=dark)


# ================================================================ 第一类：工具
def item_core_drill(d):
    """手持式岩芯钻井机：电钻（水平机身 + 右侧钻头 + 下方手枪握把）。"""
    # 机身顶面（斜向右上 2px）
    rect(d, 5, 3, 11, 4, LIGHT)
    px(d, 5, 3, HILIGHT)
    rect(d, 5, 4, 11, 4, MID)
    # 机身正面
    rect(d, 3, 5, 11, 9, OUTLINE)
    rect(d, 4, 5, 11, 8, MID)
    # 右侧面
    rect(d, 11, 5, 12, 8, DARK)
    # 散热孔
    for x in (5, 7, 9):
        rect(d, x, 7, x, 7, DARK)
    # 橙色警示条
    rect(d, 4, 6, 11, 6, ORANGE)
    # 钻头（右侧，银色锥形）
    for i in range(3):
        rect(d, 13, 5 + i, 14, 6 + i, HILIGHT)
    rect(d, 15, 6, 15, 7, WHITE)
    px(d, 15, 6, (252, 254, 255, 255))
    # 手枪握把（下方）
    rect(d, 4, 10, 6, 14, OUTLINE)
    rect(d, 5, 10, 6, 13, DARK)
    px(d, 5, 10, LIGHT)
    px(d, 5, 13, (44, 46, 48, 255))
    # 扳机（橙色）
    px(d, 4, 10, ORANGE)
    px(d, 4, 11, ORANGE_D)


def item_vein_scanner(d):
    """矿脉扫描仪：2.5D 平板（金属边框 + 铆钉 + 防腐木 + 青色扫描屏）。"""
    # 顶面（斜向右上 2px，制造平板厚度）
    for i in range(2):
        rect(d, 4 + i, 2 - i, 13 + i, 2 - i, LIGHT if i == 0 else MID)
    # 正面外框
    rect(d, 3, 4, 12, 11, OUTLINE)
    rect(d, 4, 4, 11, 10, MID)
    # 右侧面（厚度）
    rect(d, 12, 4, 13, 9, DARK)
    # 屏幕（青色扫描界面）
    rect(d, 5, 5, 10, 9, (18, 20, 22, 255))
    rect(d, 5, 5, 10, 8, CYAN)
    d.line([5, 8, 10, 8], fill=CYAN_D)
    px(d, 6, 6, CYAN_L)
    px(d, 8, 6, CYAN_L)
    px(d, 9, 7, CYAN_L)
    # 四角铆钉
    for (x, y) in ((4, 4), (11, 4), (4, 9), (11, 9)):
        px(d, x, y, HILIGHT)
    # 防腐木底板（1px）
    rect(d, 4, 10, 11, 11, (74, 46, 28, 255))
    for x in (5, 7, 9):
        px(d, x, 10, (102, 68, 44, 255))
    # 左侧防腐木握边
    rect(d, 2, 5, 3, 10, (66, 40, 24, 255))
    px(d, 2, 6, (96, 62, 40, 255))
    # 摄像头（右上橙色）
    px(d, 11, 5, ORANGE)


# ================================================================ 第二类：中间产物
def item_raw_frame(d):
    """粗制机架：2.5D 空心铁框，四角铆钉。"""
    # 外框 2.5D
    block3d(d, 2, 4, 10, 9, 2, MID, LIGHT, DARK)
    # 挖空
    rect(d, 4, 6, 9, 10, (0, 0, 0, 0))
    d.rectangle([4, 6, 9, 10], outline=OUTLINE)
    # 内框高光
    d.line([4, 6, 9, 6], fill=DARK)
    d.line([4, 6, 4, 10], fill=DARK)
    # 粗糙边缘 + 铆钉
    for (x, y) in ((3, 5), (10, 5), (3, 11), (10, 11)):
        px(d, x, y, HILIGHT)
    px(d, 5, 4, DARK)
    px(d, 8, 4, HILIGHT)


def item_prospecting_core(d):
    """探矿核心：铜核球体 + 金属环 + 四向探针。"""
    # 金属外环
    d.ellipse([3, 3, 12, 12], fill=OUTLINE)
    d.ellipse([4, 4, 11, 11], fill=MID)
    d.ellipse([4, 4, 11, 8], fill=LIGHT)
    d.ellipse([5, 5, 10, 10], fill=(30, 32, 34, 255))
    # 铜核（立体球）
    d.ellipse([5, 6, 10, 12], fill=COPPER_D)
    d.ellipse([6, 6, 9, 11], fill=COPPER)
    d.ellipse([6, 6, 8, 8], fill=COPPER_L)
    px(d, 7, 7, (248, 198, 142, 255))
    # 四向探针
    for (x, y) in ((7, 1), (8, 1), (1, 7), (1, 8), (14, 7), (14, 8), (7, 14), (8, 14)):
        px(d, x, y, LIGHT)
    px(d, 7, 1, HILIGHT)
    px(d, 14, 7, HILIGHT)


def item_servo_drive(d):
    """伺服驱动：电机方块 + 齿轮 + 输出轴。"""
    # 电机 2.5D
    block3d(d, 2, 5, 8, 7, 2, MID, LIGHT, DARK)
    # 散热槽
    for x in (4, 6, 8):
        rect(d, x, 6, x, 10, DARK)
    # 齿轮（右侧）
    rect(d, 9, 4, 14, 9, OUTLINE)
    rect(d, 10, 5, 13, 8, MID)
    for (x, y) in ((11, 2), (12, 2), (11, 11), (12, 11), (7, 11), (8, 11), (15, 6), (15, 7)):
        px(d, x, y, LIGHT)
    rect(d, 11, 6, 12, 7, COPPER)
    px(d, 11, 6, COPPER_L)
    # 输出轴
    rect(d, 13, 6, 14, 7, OUTLINE)
    px(d, 13, 6, HILIGHT)


def item_flux_matrix(d):
    """通量矩阵：2.5D 电路板 + 红色通量节点 + 芯片。"""
    # 板 2.5D
    block3d(d, 2, 4, 11, 8, 2, (46, 50, 52, 255), (72, 78, 80, 255), (32, 36, 38, 255))
    # 走线
    for y in (7, 10):
        d.line([4, y, 10, y], fill=(80, 86, 88, 255))
    for x in (5, 8, 10):
        d.line([x, 5, x, 11], fill=(80, 86, 88, 255))
    # 通量节点
    for (x, y) in ((5, 7), (8, 7), (5, 10), (8, 10)):
        rect(d, x, y, x + 1, y + 1, RED_D)
        px(d, x, y, RED)
        px(d, x, y, RED_L)
    # 中央芯片
    rect(d, 7, 6, 8, 9, OUTLINE)
    rect(d, 7, 6, 8, 6, ORANGE)
    px(d, 7, 7, (240, 180, 110, 255))


def item_quantum_core(d):
    """量子核心：青蓝能量球 + 四向金属扣（短，不贯穿）。"""
    d.ellipse([3, 3, 12, 12], fill=OUTLINE)
    d.ellipse([4, 4, 11, 11], fill=CYAN_D)
    d.ellipse([5, 5, 10, 10], fill=CYAN)
    d.ellipse([6, 6, 9, 9], fill=CYAN_L)
    px(d, 7, 7, WHITE)
    px(d, 5, 6, CYAN_L)
    # 上下金属扣
    rect(d, 6, 1, 9, 2, OUTLINE)
    rect(d, 7, 1, 8, 1, HILIGHT)
    rect(d, 6, 13, 9, 14, OUTLINE)
    rect(d, 7, 14, 8, 14, DARK)
    # 左右金属扣
    rect(d, 1, 6, 2, 9, OUTLINE)
    rect(d, 1, 7, 1, 8, HILIGHT)
    rect(d, 13, 6, 14, 9, OUTLINE)
    rect(d, 14, 7, 14, 8, DARK)
    # 能量辉光
    px(d, 4, 8, CYAN_L)
    px(d, 10, 5, CYAN_L)


def item_stabilized_core(d):
    """稳定量子核心：绿色核心 + 金属稳定环 + 四向卡扣。"""
    d.ellipse([3, 3, 12, 12], fill=OUTLINE)
    d.ellipse([4, 4, 11, 11], fill=GREEN_D)
    d.ellipse([5, 5, 10, 10], fill=GREEN)
    d.ellipse([6, 6, 9, 9], fill=GREEN_L)
    px(d, 7, 7, (228, 250, 234, 255))
    px(d, 5, 6, GREEN_L)
    # 金属稳定环（紧贴球体外圈）
    d.ellipse([3, 3, 12, 12], outline=LIGHT)
    d.ellipse([4, 4, 11, 11], outline=DARK)
    # 四向卡扣
    rect(d, 7, 1, 8, 2, OUTLINE)
    px(d, 7, 1, AMBER)
    rect(d, 7, 13, 8, 14, OUTLINE)
    px(d, 7, 14, AMBER)
    rect(d, 1, 7, 2, 8, OUTLINE)
    px(d, 1, 7, AMBER)
    rect(d, 13, 7, 14, 8, OUTLINE)
    px(d, 14, 7, AMBER)


# ================================================================ 第三类：升级插件
def item_output_upgrade(d, tier):
    glow, glow_d, glow_l = TIER[tier]
    # 2.5D 卡匣
    block3d(d, 2, 4, 10, 9, 2, MID, LIGHT, DARK)
    # 顶部散热片
    for x in (4, 6, 8, 10):
        rect(d, x, 5, x, 7, DARK)
        px(d, x, 5, LIGHT)
    # 正面插槽区
    rect(d, 4, 8, 9, 12, (30, 32, 34, 255))
    # 芯片
    if tier == 1:
        rect(d, 6, 9, 7, 11, glow_d)
        rect(d, 6, 9, 7, 10, glow)
        px(d, 6, 9, glow_l)
    elif tier == 2:
        rect(d, 5, 9, 5, 11, glow_d)
        rect(d, 8, 9, 8, 11, glow_d)
        px(d, 5, 9, glow)
        px(d, 8, 9, glow)
    elif tier == 3:
        rect(d, 6, 9, 7, 11, glow_d)
        rect(d, 6, 9, 7, 10, glow)
        px(d, 5, 8, glow)
        px(d, 8, 8, glow)
        px(d, 6, 7, glow)
        px(d, 7, 7, glow)
    else:
        rect(d, 5, 8, 8, 12, glow_d)
        rect(d, 5, 8, 8, 9, glow)
        d.rectangle([5, 8, 8, 12], outline=(232, 186, 110, 255))
        px(d, 6, 8, (252, 220, 160, 255))
        px(d, 7, 8, (252, 220, 160, 255))
    # 金手指（底部）
    for i in range(3):
        x = 4 + i * 2
        rect(d, x, 13, x + 1, 14, COPPER)
        px(d, x, 13, COPPER_L)
    # 等级灯
    for i in range(tier):
        px(d, 4 + i, 3, glow)
        px(d, 4 + i, 2, glow_d)
    # 角铆钉
    for (x, y) in ((3, 5), (11, 5), (3, 12), (11, 12)):
        px(d, x, y, HILIGHT)


# ================================================================ 输出
def generate_items():
    specs = {
        "core_drill": item_core_drill,
        "vein_scanner": item_vein_scanner,
        "raw_frame": item_raw_frame,
        "prospecting_core": item_prospecting_core,
        "servo_drive": item_servo_drive,
        "flux_matrix": item_flux_matrix,
        "quantum_core": item_quantum_core,
        "stabilized_core": item_stabilized_core,
        "output_upgrade_1": lambda d: item_output_upgrade(d, 1),
        "output_upgrade_2": lambda d: item_output_upgrade(d, 2),
        "output_upgrade_3": lambda d: item_output_upgrade(d, 3),
        "output_upgrade_4": lambda d: item_output_upgrade(d, 4),
    }
    for name, fn in specs.items():
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        fn(ImageDraw.Draw(img))
        img.save(os.path.join(ITEM_DIR, name + ".png"))
    return list(specs.keys())


if __name__ == "__main__":
    gui = generate_gui()
    gui.crop((0, 0, W, H)).resize((W * 3, H * 3), Image.NEAREST).save(os.path.join(OUT, "preview-gui.png"))
    generate_items()
    print("v4 generated")
