from PIL import Image

img = Image.open(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\build\preview\dmg4_sel_check.png").convert("RGB")
OX, OY = 533, 300

# 放宽：找比背景(约20)亮的像素，扫描客户区 y=340..400, x=20..330
def bright(px):
    r, g, b = px
    return r > 45 and abs(r-g) < 30 and abs(g-b) < 30

# 用列投票画按钮区域
for sy in range(340, 400, 3):
    cnt = 0
    xs = []
    for sx in range(20, 330):
        if bright(img.getpixel((OX+sx, OY+sy))):
            cnt += 1
            xs.append(sx)
    if cnt > 20:
        print("client y", sy, "screen y", OY+sy, "bright cols", min(xs), max(xs), "count", cnt)
