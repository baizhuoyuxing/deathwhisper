import math
import random
from PIL import Image

random.seed(20261116)

OUT = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\src\main\resources\assets\deathwhisper\textures\block\minor_portal.png"

# 暗紫能量调色板（深 -> 亮）
BASE = (18, 12, 28)
DEEP = (26, 17, 40)
MID = (52, 32, 74)
GLOW = (96, 60, 138)
BRIGHT = (150, 104, 200)
RUNE = (190, 150, 230)

img = Image.new("RGB", (16, 16), BASE)
px = img.load()

cx = cy = 7.5
for y in range(16):
    for x in range(16):
        dx = x - cx
        dy = y - cy
        dist = math.hypot(dx, dy)
        ang = math.atan2(dy, dx)
        # 漩涡：角度随半径扭转
        swirl = math.sin(ang + dist * 0.9)
        v = swirl * 0.5 + 0.5
        # 边缘能量环
        edge = max(0.0, 1.0 - abs(dist - 6.0) / 2.2)
        grain = random.uniform(-0.12, 0.12)
        energy = v * 0.45 + edge * 0.55 + grain

        if energy > 0.82:
            c = RUNE
        elif energy > 0.68:
            c = BRIGHT
        elif energy > 0.5:
            c = GLOW
        elif energy > 0.34:
            c = MID
        elif energy > 0.2:
            c = DEEP
        else:
            c = BASE
        px[x, y] = c

# 四角压暗，避免呆板对称 + 增加破碎感
for (x, y) in [(0, 0), (15, 0), (0, 15), (15, 15), (1, 1), (14, 14)]:
    px[x, y] = BASE

# 几个随机的能量高光像素（不对称分布）
for _ in range(7):
    x = random.randint(2, 13)
    y = random.randint(2, 13)
    if math.hypot(x - cx, y - cy) < 7:
        px[x, y] = random.choice([BRIGHT, RUNE, GLOW])

img.save(OUT)
print("saved", OUT)

# 校验尺寸与像素采样
im2 = Image.open(OUT)
print("size", im2.size, "mode", im2.mode)
print("center", im2.getpixel((7, 7)), "corner", im2.getpixel((0, 0)))
