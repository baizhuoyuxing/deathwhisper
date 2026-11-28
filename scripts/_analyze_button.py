from PIL import Image
import os

base = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper"
im = Image.open(os.path.join(base, "build", "preview", "ss_worldsel5.png")).convert("RGB")
W, H = im.size
print("size", W, H)
px = im.load()

def isbtn(r, g, b):
    return abs(r - g) < 18 and abs(g - b) < 18 and 90 < r < 190

for y in range(340, 430, 4):
    runs = []
    x = 0
    while x < W:
        if isbtn(*px[x, y]):
            x0 = x
            while x < W and isbtn(*px[x, y]):
                x += 1
            if x - x0 > 120:
                runs.append((x0, x))
        else:
            x += 1
    if runs:
        print("y", y, "runs", runs)
