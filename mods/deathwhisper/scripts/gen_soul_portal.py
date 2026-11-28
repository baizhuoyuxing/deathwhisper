import math, os, random
from PIL import Image

random.seed(20261116)
N = 16
OUT = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\src\main\resources\assets\deathwhisper\textures\entity\soul_portal.png"
os.makedirs(os.path.dirname(OUT), exist_ok=True)

img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
px = img.load()
cx = cy = (N - 1) / 2.0
maxr = N / 2.0

for y in range(N):
    for x in range(N):
        dx = x - cx
        dy = y - cy
        r = math.hypot(dx, dy) / maxr          # 0 center -> 1 edge
        ang = math.atan2(dy, dx)
        # 螺旋漩涡：相位随半径扭转
        swirl = 0.5 + 0.5 * math.sin(ang * 3.0 + r * 14.0)
        ring = 0.5 + 0.5 * math.sin(r * 18.0 - 2.0)
        core = max(0.0, 1.0 - r * 1.4)         # 中心亮核
        # 能量亮度
        energy = 0.25 * swirl + 0.25 * ring + 1.1 * core
        # 外圈是饱和可见的青色（G/B 明显高于 R），内圈高能处 RGB 共同拉高趋近白色
        rr = int(15 + 135 * energy)
        gg = int(105 + 90 * energy)
        bb = int(125 + 80 * energy)
        # alpha：径向渐隐更平缓，让最外圈保留可见的青色
        a = max(0.0, min(1.0, (1.02 - r) / 0.5))
        # 边缘抖动，避免完美圆形
        a *= 0.85 + 0.15 * math.sin(ang * 5.0 + 1.7)
        aa = int(255 * a * (0.7 + 0.3 * min(1.0, energy)))
        if aa > 4:
            px[x, y] = (min(255, rr), min(255, gg), min(255, bb), min(255, aa))

img.save(OUT)
print("saved", OUT, img.size)
# 自检
im2 = Image.open(OUT).convert("RGBA")
print("corners", [im2.getpixel(p) for p in [(0,0),(15,15),(8,8),(7,8)]])
