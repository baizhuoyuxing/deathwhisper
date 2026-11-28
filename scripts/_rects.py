from PIL import Image

img = Image.open(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\build\preview\dmg4_loading.png").convert("RGB")
OX, OY = 533, 300
CW, CH = 862, 488

def is_gray_bright(px):
    r, g, b = px
    return r > 80 and abs(r-g) < 25 and abs(g-b) < 25

# 每行的亮段
grid = []
for sy in range(CH):
    segs = []
    start = None
    for sx in range(CW):
        c = is_gray_bright(img.getpixel((OX+sx, OY+sy)))
        if c and start is None:
            start = sx
        elif not c and start is not None:
            if sx-start > 40:
                segs.append((start, sx-1))
            start = None
    grid.append(segs)

# 聚合：找 y 连续且 x 段接近的矩形
i = 0
while i < CH:
    if grid[i]:
        for (a, b) in grid[i]:
            t = i
            j = i+1
            while j < CH and any(abs(pa-a) < 6 and abs(pb-b) < 6 for (pa, pb) in grid[j]):
                j += 1
            bot = j-1
            cx = (a+b)//2
            cy = (t+bot)//2
            print("rect client x", a, b, "y", t, bot, "=> screen center (%d,%d)" % (OX+cx, OY+cy))
        i = j
    else:
        i += 1
