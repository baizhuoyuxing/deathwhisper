import os
from PIL import Image

N = 16
BASE = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper"
BLOCK_DIR = os.path.join(BASE, "src", "main", "resources", "assets", "deathwhisper", "textures", "block")
os.makedirs(BLOCK_DIR, exist_ok=True)

COLORS = {
    "k": (26, 16, 32),
    "d": (58, 42, 68),
    "m": (96, 78, 108),
    "s": (148, 130, 160),
    "W": (120, 210, 222),
    "G": (150, 210, 100),
    "F": (248, 176, 62),
    "N": (172, 164, 166),
}

# 顶面：金属边框 + 中央铸剑凹槽 + 四元素色点
TOP = [
    "ssssssssssssssss",
    "smmmmmmmmmmmmmm s".replace(" ", ""),
    "smkkkkkkkkkkkkms",
    "smkddddddddddkms",
    "smkdmmmmmmmmdkms",
    "smkdmmGGFFmmdkms",
    "smkdmmWWNNmmdkms",
    "smkdmmmmmmmmdkms",
    "smkdmmmmmmmmdkms",
    "smkddddddddddkms",
    "smkkkkkkkkkkkkms",
    "smmmmmmmmmmmmms",
    "smmmmmmmmmmmmms",
    "smmmmmmmmmmmmms",
    "smmmmmmmmmmmmms",
    "ssssssssssssssss",
]

# 侧面：金属板 + 铆钉 + 横向加固条
SIDE = [
    "ssssssssssssssss",
    "smmmmmmmmmmmmms",
    "smdmmmmmmmmmdms",
    "smdmsmmmmmsdms",
    "smdmmmmmmmmmdms",
    "smdmmmmmmmmmdms",
    "ssssssssssssssss",
    "dddddddddddddddd",
    "mddddddddddddddm",
    "mddddddddddddddm",
    "mddddddddddddddm",
    "mddddddddddddddm",
    "mddddddddddddddm",
    "mddddddddddddddm",
    "mddddddddddddddm",
    "kkkkkkkkkkkkkkkk",
]

# 底面：深色金属板
BOTTOM = [
    "dddddddddddddddd",
    "dmmmmmmmmmmmmmmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmddddddddddddmd",
    "dmmmmmmmmmmmmmmd",
    "dddddddddddddddd",
]

def build(grid, name):
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(grid):
        row = row.ljust(N, ".")[:N]
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            c = COLORS[ch]
            px[x, y] = (c[0], c[1], c[2], 255)
    p = os.path.join(BLOCK_DIR, name)
    img.save(p)
    print("saved", p)

build(TOP, "forge_station_top.png")
build(SIDE, "forge_station_side.png")
build(BOTTOM, "forge_station_bottom.png")
