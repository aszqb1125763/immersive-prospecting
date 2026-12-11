"""合成三类物品对比预览与 GUI 游戏内模拟（只读 build/asset-preview）。"""
import os

from PIL import Image, ImageDraw, ImageFont

OUT = r"F:\IDEA\immersiveprospecting\build\asset-preview"
ITEM = os.path.join(OUT, "items")
IE = r"F:\IDEA\immersiveprospecting\build\ie-ref"
FONT = r"C:\Windows\Fonts\msyh.ttc"


def build_compare():
    font = ImageFont.truetype(FONT, 15)
    scale = 8
    rows = [
        ("第一类 工具（手持）", ["core_drill", "vein_scanner"], ["drill_iron", "survey_tools"]),
        ("第二类 中间产物", ["raw_frame", "prospecting_core", "servo_drive", "flux_matrix", "quantum_core", "stabilized_core"],
         ["material_component_steel", "material_coal_coke"]),
        ("第三类 升级插件", ["output_upgrade_1", "output_upgrade_2", "output_upgrade_3", "output_upgrade_4"],
         ["material_component_iron", "material_plate_steel"]),
    ]
    tile = 16 * scale
    pad = 8
    cols = max(len(a) + len(b) + 1 for _, a, b in rows)
    img = Image.new("RGBA", (cols * (tile + pad) + 20, len(rows) * (tile + 34) + 10), (36, 37, 39, 255))
    d = ImageDraw.Draw(img)
    y = 6
    for title, ours, ref in rows:
        d.text((10, y), title, fill=(214, 214, 214, 255), font=font)
        y += 22
        x = 10
        for n in ours:
            p = os.path.join(ITEM, n + ".png")
            if os.path.exists(p):
                img.alpha_composite(Image.open(p).convert("RGBA").resize((tile, tile), Image.NEAREST), (x, y))
            x += tile + pad
        x += 10
        for n in ref:
            p = os.path.join(IE, n + ".png")
            if os.path.exists(p):
                img.alpha_composite(Image.open(p).convert("RGBA").resize((tile, tile), Image.NEAREST), (x, y))
            x += tile + pad
        y += tile + 12
    img.save(os.path.join(OUT, "preview-items.png"))


def build_ingame():
    font = ImageFont.truetype(FONT, 18)
    gui = Image.open(os.path.join(OUT, "gui", "excavator_upgrades.png")).convert("RGBA").crop((0, 0, 176, 142))
    gui3 = gui.resize((176 * 3, 142 * 3), Image.NEAREST)
    canvas = Image.new("RGBA", (176 * 3 + 40, 142 * 3 + 40), (24, 26, 24, 255))
    canvas.alpha_composite(gui3, (20, 20))
    d = ImageDraw.Draw(canvas)
    d.text((20 + 8 * 3, 20 + 4 * 3), "产出升级", fill=(230, 230, 230, 255), font=font)
    d.text((20 + 8 * 3, 20 + 52 * 3 + 1), "物品栏", fill=(230, 230, 230, 255), font=font)

    def paste(name, sx, sy):
        p = os.path.join(ITEM, name + ".png")
        if os.path.exists(p):
            canvas.alpha_composite(Image.open(p).convert("RGBA").resize((48, 48), Image.NEAREST), (20 + sx * 3, 20 + sy * 3))

    paste("output_upgrade_4", 8, 24)
    inv = ["core_drill", "vein_scanner", "raw_frame", "prospecting_core", "servo_drive",
           "flux_matrix", "quantum_core", "stabilized_core", "output_upgrade_1", "output_upgrade_2", "output_upgrade_3"]
    for i, n in enumerate(inv):
        paste(n, 8 + (i % 9) * 18, 62 + (i // 9) * 18)
    canvas.save(os.path.join(OUT, "preview-ingame.png"))


if __name__ == "__main__":
    build_compare()
    build_ingame()
    print("previews rebuilt")
