from PIL import Image

img = Image.open(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\build\preview\dmg4_worldsel2.png").convert("RGB")

# 客户区（屏幕坐标）
OX, OY = 533, 300
CW, CH = 862, 488

def is_gray_bright(px):
    r, g, b = px
    return r > 80 and abs(r-g) < 25 and abs(g-b) < 25

# 对每一行找亮灰连续段，统计出现频率，识别按钮
from collections import defaultdict
seg_count = defaultdict(int)
for sy in range(0, CH, 2):
    y = OY + sy
    start = None
    for sx in range(0, CW):
        x = OX + sx
        c = is_gray_bright(img.getpixel((x, y)))
        if c and start is None:
            start = sx
        elif not c and start is not None:
            if sx - start > 60:  # 只保留宽段（按钮）
                seg_count[(start, sx-1)] += 1
            start = None

# 合并相近的段
segs = sorted(seg_count.items(), key=lambda kv: -kv[1])
print("wide bright segments (client x-range, count):")
for (a, b), n in segs[:12]:
    print("x", a, b, "width", b-a, "rows", n)
