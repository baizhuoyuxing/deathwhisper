from PIL import Image

img = Image.open(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\build\preview\dmg4_worldsel2.png").convert("RGB")

# 打印 y=465 上 x=750..1160 的像素，每 10 个采样
print("== horizontal y=465 ==")
for x in range(750, 1170, 10):
    print(x, img.getpixel((x, 465)))

# 打印 x=957 上 y=430..500 的像素
print("== vertical x=957 ==")
for y in range(430, 505, 5):
    print(y, img.getpixel((957, y)))
