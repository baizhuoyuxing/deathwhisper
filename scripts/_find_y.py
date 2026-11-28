from PIL import Image

img = Image.open(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\build\preview\dmg4_worldsel2.png").convert("RGB")
OX, OY = 533, 300
CW, CH = 862, 488

def is_gray_bright(px):
    r, g, b = px
    return r > 80 and abs(r-g) < 25 and abs(g-b) < 25

# 用多列（按钮中心附近 sx=380..470）投票，找每一行属于按钮的列数
rows = []
for sy in range(CH):
    cnt = 0
    for sx in range(300, 550, 4):
        if is_gray_bright(img.getpixel((OX+sx, OY+sy))):
            cnt += 1
    rows.append(cnt)

# 找高投票的连续 y 段（按钮）
start = None
segs = []
for sy, cnt in enumerate(rows):
    if cnt >= 30 and start is None:
        start = sy
    elif cnt < 30 and start is not None:
        segs.append((start, sy-1))
        start = None
if start is not None:
    segs.append((start, CH-1))

print("button y segments in client coords (top,bottom,center) -> screen y:")
for t, b in segs:
    cy = (t+b)//2
    print("client y", t, b, "center", cy, "=> screen y", OY+cy)
