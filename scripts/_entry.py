from PIL import Image

img = Image.open(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\build\preview\dmg4_sel_check.png").convert("RGB")
OX, OY = 533, 300

# 图标列屏幕 x=735 => client x=202，扫描客户区 y=40..230
print("== vertical at screen x=735 (client 202) ==")
prev = None
for sy in range(40, 235):
    px = img.getpixel((735, OY+sy))
    if px != prev:
        print("client y", sy, "screen y", OY+sy, px)
        prev = px
