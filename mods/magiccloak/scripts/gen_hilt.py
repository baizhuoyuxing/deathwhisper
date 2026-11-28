import io
import os
import zipfile
from PIL import Image

N = 16
BASE = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper"
JAR = os.path.join(BASE, ".gradle", "caches", "minecraft", "versions", "1.21.1", "client.jar")
OUT = os.path.join(BASE, "src", "main", "resources", "assets", "deathwhisper", "textures", "item", "broken_hilt.png")
os.makedirs(os.path.dirname(OUT), exist_ok=True)

COLORS = {
    "k": (26, 16, 32),      # 最深描边
    "d": (58, 42, 68),      # 深金属
    "m": (96, 78, 108),     # 基础金属
    "s": (148, 130, 160),   # 高光金属
    "g": (190, 176, 200),   # 断裂亮面
    "B": (86, 58, 36),      # 缠绕棕
    "b": (128, 90, 54),     # 缠绕亮棕
}

with zipfile.ZipFile(JAR) as z:
    ref = Image.open(io.BytesIO(z.read("assets/minecraft/textures/item/netherite_sword.png"))).convert("RGBA")

row_max = {}
for y in range(N):
    xs = [x for x in range(N) if ref.getpixel((x, y))[3] > 0]
    row_max[y] = max(xs) if xs else -1

def metal_shade(lum):
    if lum < 0.34:
        return "d"
    if lum < 0.62:
        return "m"
    return "s"

img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
px = img.load()

# 只取剑掩码 y>=6 的护手与剑柄；剑刃已断，断口在护手右上
for y in range(6, N):
    for x in range(N):
        r, g0, b, a = ref.getpixel((x, y))
        if a == 0:
            continue
        lum = (r + g0 + b) / (3.0 * 255.0)
        if lum < 0.20:
            ch = "k"
        elif x == row_max[y] and y <= 8:
            # 剑刃断端：断裂亮面
            ch = "g"
        elif y >= 11:
            # 柄身缠绕：亮棕/深棕交替
            ch = "b" if lum > 0.45 else "B"
        else:
            ch = metal_shade(lum)
        c = COLORS[ch]
        px[x, y] = (c[0], c[1], c[2], 255)

img.save(OUT)
print("saved", OUT)
