#!/usr/bin/env python3
# 阶段0 风险4：生成「诛王剑」16x16 像素纹理，并输出 8 倍放大预览。
import os
from PIL import Image

MOD_ROOT = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper"
OUT_DIR = os.path.join(MOD_ROOT, "src", "main", "resources",
                       "assets", "deathwhisper", "textures", "item")
PREVIEW_DIR = os.path.join(MOD_ROOT, "build", "preview")

PALETTE = {
    "W": (244, 249, 255, 255),  # 剑脊高光（近白）
    "S": (203, 214, 224, 255),  # 剑身主色（亮银）
    "s": (140, 153, 163, 255),  # 剑身暗面
    "G": (242, 196, 75, 255),   # 护手亮金
    "g": (184, 137, 47, 255),   # 护手暗金
    "H": (110, 75, 44, 255),    # 剑柄深棕
    "h": (135, 96, 56, 255),    # 剑柄亮棕
    "P": (201, 211, 220, 255),  # 剑首金属
    ".": (0, 0, 0, 0),          # 透明
}

GRID = [
    "...............W",
    "..............WS",
    ".............Wss",
    "............Wss.",
    "...........Wss..",
    "..........Wss...",
    ".........Wss....",
    "........Ggs.....",
    ".......GGgss....",
    "......H.Ggss....",
    ".....hH.Gss.....",
    "....H..g........",
    "...H............",
    "..P.............",
    ".P..............",
    "P...............",
]

for row in GRID:
    assert len(row) == 16, f"行长度必须为16: {row}"

img = Image.new("RGBA", (16, 16))
for y, row in enumerate(GRID):
    for x, ch in enumerate(row):
        img.putpixel((x, y), PALETTE[ch])

os.makedirs(OUT_DIR, exist_ok=True)
os.makedirs(PREVIEW_DIR, exist_ok=True)
base_path = os.path.normpath(os.path.join(OUT_DIR, "slayer_sword_proto.png"))
img.save(base_path)

big = img.resize((128, 128), Image.NEAREST)
big_path = os.path.normpath(os.path.join(PREVIEW_DIR, "slayer_sword_big.png"))
big.save(big_path)
print("saved:", base_path)
print("preview:", big_path)
