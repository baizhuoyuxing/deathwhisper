import os
from PIL import Image

N = 16
BASE = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper"
EMERALD = os.path.join(BASE, "build", "preview", "ref_emerald.png")
OUTDIR = os.path.join(BASE, "src", "main", "resources", "assets", "deathwhisper", "textures", "item")
os.makedirs(OUTDIR, exist_ok=True)

# 绿宝石原始颜色 -> 角色（保持其切面明暗关系，仅替换色相）
ROLE = {
    (0xDB, 0xFF, 0xEB): "white_hi",
    (0xAF, 0xFD, 0xCD): "light",
    (0x82, 0xF6, 0xAD): "face_light",
    (0x41, 0xF3, 0x84): "face_mid",
    (0x17, 0xDD, 0x62): "base",
    (0x00, 0xAA, 0x2C): "dark1",
    (0x00, 0x95, 0x29): "dark2",
    (0x00, 0x7B, 0x18): "dark3",
    (0x00, 0x53, 0x00): "edge1",
    (0x00, 0x2D, 0x00): "edge2",
}
ROLES = ["white_hi", "light", "face_light", "face_mid", "base", "dark1", "dark2", "dark3", "edge1", "edge2"]

# 每个元素的 10 档切面色（与绿宝石同明暗结构）
PALETTES = {
    "wind": {
        "white_hi": (235, 250, 252), "light": (180, 235, 240), "face_light": (120, 210, 222),
        "face_mid": (70, 180, 198), "base": (40, 150, 170), "dark1": (28, 120, 140),
        "dark2": (22, 96, 116), "dark3": (16, 74, 92), "edge1": (18, 60, 76), "edge2": (10, 40, 54),
    },
    "forest": {
        "white_hi": (240, 250, 225), "light": (200, 235, 160), "face_light": (150, 210, 100),
        "face_mid": (110, 185, 60), "base": (80, 155, 45), "dark1": (60, 125, 35),
        "dark2": (48, 100, 28), "dark3": (36, 78, 22), "edge1": (30, 62, 18), "edge2": (20, 42, 12),
    },
    "fire": {
        "white_hi": (255, 245, 210), "light": (255, 215, 140), "face_light": (250, 170, 70),
        "face_mid": (240, 130, 40), "base": (225, 90, 25), "dark1": (195, 60, 20),
        "dark2": (160, 42, 18), "dark3": (125, 30, 16), "edge1": (95, 28, 14), "edge2": (66, 18, 10),
    },
    "mountain": {
        "white_hi": (228, 224, 222), "light": (190, 184, 180), "face_light": (158, 150, 146),
        "face_mid": (130, 122, 118), "base": (108, 100, 98), "dark1": (86, 80, 80),
        "dark2": (70, 64, 66), "dark3": (54, 50, 54), "edge1": (44, 40, 44), "edge2": (30, 28, 32),
    },
}

# 环绕树枝：左枝（底->顶，绕左外缘）+ 右枝（顶->底，绕右外缘）+ 分叉
LEFT_BRANCH = [(6, 14), (5, 14), (4, 13), (3, 12), (2, 11), (1, 10), (1, 9), (0, 8),
               (1, 7), (2, 6), (2, 5), (3, 4), (4, 3), (5, 2), (6, 1)]
RIGHT_BRANCH = [(9, 1), (10, 2), (11, 3), (12, 4), (13, 5), (13, 6), (14, 7), (15, 8),
                (14, 9), (14, 10), (13, 11), (12, 12), (11, 13), (10, 14), (9, 14)]
TWIGS = [(0, 7), (1, 4), (3, 14), (15, 7), (13, 3), (12, 14)]
BRANCH_MAIN = (102, 68, 38)
BRANCH_LIGHT = (138, 94, 50)
BRANCH_DARK = (76, 49, 27)

# 零星绿叶：坐标 -> 亮/暗
LEAF_BRIGHT = (96, 180, 52)
LEAF_DARK = (56, 128, 33)
LEAVES = {
    (0, 6): "b", (1, 3): "b", (2, 14): "d", (0, 9): "d",
    (15, 6): "b", (14, 2): "b", (13, 15): "d", (15, 9): "d",
    (3, 13): "b", (12, 13): "b",
}

emerald = Image.open(EMERALD).convert("RGBA")

for name, pal in PALETTES.items():
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    px = img.load()

    # 1) 树枝（主枝 + 少量高光/暗像素交替，避免平涂）
    for i, (x, y) in enumerate(LEFT_BRANCH + RIGHT_BRANCH):
        col = BRANCH_LIGHT if i % 4 == 0 else (BRANCH_DARK if i % 4 == 2 else BRANCH_MAIN)
        px[x, y] = (col[0], col[1], col[2], 255)
    for x, y in TWIGS:
        px[x, y] = (BRANCH_DARK[0], BRANCH_DARK[1], BRANCH_DARK[2], 255)

    # 2) 零星绿叶
    for (x, y), shade in LEAVES.items():
        col = LEAF_BRIGHT if shade == "b" else LEAF_DARK
        px[x, y] = (col[0], col[1], col[2], 255)

    # 3) 宝石（绿宝石模板改色）
    for y in range(N):
        for x in range(N):
            r, g, b, a = emerald.getpixel((x, y))
            if a == 0:
                continue
            role = ROLE[(r, g, b)]
            c = pal[role]
            px[x, y] = (c[0], c[1], c[2], 255)

    out = os.path.join(OUTDIR, name + "_core.png")
    img.save(out)
    print("saved", out)
