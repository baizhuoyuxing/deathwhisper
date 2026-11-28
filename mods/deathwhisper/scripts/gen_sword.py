import io
import os
import zipfile
from PIL import Image

N = 16
BASE = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper"
JAR = os.path.join(BASE, ".gradle", "caches", "minecraft", "versions", "1.21.1", "client.jar")
OUT = os.path.join(BASE, "src", "main", "resources", "assets", "deathwhisper", "textures", "item", "quad_condensation_sword.png")
os.makedirs(os.path.dirname(OUT), exist_ok=True)

# 四元素 dark/mid/light
ELEMENTS = {
    "wind":    ((42, 122, 142), (95, 190, 206), (170, 232, 240)),
    "forest":  ((56, 122, 46), (112, 186, 72), (182, 232, 122)),
    "fire":    ((172, 82, 30), (242, 152, 46), (255, 212, 122)),
    "mountain": ((96, 88, 92), (152, 142, 144), (214, 210, 210)),
}
GLOW = (242, 250, 255)
# 金属护手/剑柄 dark/mid/light
METAL = ((40, 28, 48), (88, 70, 100), (150, 132, 162))
OUTLINE = (22, 14, 28)
# 缠绕枝条
BRANCH_DARK = (86, 58, 36)
BRANCH_LIGHT = (128, 90, 54)
LEAF = (120, 190, 80)
LEAF_DARK = (92, 150, 62)

# 缠绕枝条：棕色藤蔓为主，绿叶精简点缀
BRANCHES = [
    # 剑脊外侧藤蔓（左下）
    (9, 3, BRANCH_LIGHT), (8, 4, BRANCH_DARK), (7, 5, BRANCH_LIGHT),
    (6, 6, BRANCH_DARK), (5, 7, BRANCH_LIGHT),
    (9, 2, LEAF), (6, 5, LEAF), (4, 6, LEAF_DARK),
    # 刃口外侧藤蔓（右上）
    (15, 3, BRANCH_DARK), (14, 4, BRANCH_LIGHT), (13, 5, BRANCH_DARK),
    (12, 6, BRANCH_LIGHT), (11, 7, BRANCH_DARK),
    (15, 4, LEAF), (13, 6, LEAF), (15, 5, LEAF_DARK),
    # 护手缠绕
    (1, 7, BRANCH_DARK), (1, 8, BRANCH_LIGHT), (2, 9, BRANCH_DARK), (3, 10, BRANCH_LIGHT),
    (1, 9, LEAF), (2, 10, LEAF),
]

with zipfile.ZipFile(JAR) as z:
    ref = Image.open(io.BytesIO(z.read("assets/minecraft/textures/item/netherite_sword.png"))).convert("RGBA")

# 每行最右非空 x（剑刃刃口位置）
row_max = {}
for y in range(N):
    xs = [x for x in range(N) if ref.getpixel((x, y))[3] > 0]
    row_max[y] = max(xs) if xs else -1

def element_for_y(y):
    if y <= 2:
        return "wind"
    if y <= 4:
        return "forest"
    if y <= 7:
        return "fire"
    return "mountain"

def shade(palette, lum):
    if lum < 0.34:
        return palette[0]
    if lum < 0.62:
        return palette[1]
    return palette[2]

img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
px = img.load()

for y in range(N):
    for x in range(N):
        r, g, b, a = ref.getpixel((x, y))
        if a == 0:
            continue
        lum = (r + g + b) / (3.0 * 255.0)
        is_blade = (x + y) >= 14 and y <= 10
        if lum < 0.20:
            col = OUTLINE
        elif is_blade:
            # 刃口（每行最右）的亮像素：发光白，形成贯穿刃线
            if x == row_max[y] and lum > 0.40:
                col = GLOW
            else:
                col = shade(ELEMENTS[element_for_y(y)], lum)
        else:
            col = shade(METAL, lum)
        px[x, y] = (col[0], col[1], col[2], 255)

for x, y, col in BRANCHES:
    assert px[x, y][3] == 0, ("branch conflict", x, y, px[x, y])
    px[x, y] = (col[0], col[1], col[2], 255)

img.save(OUT)
print("saved", OUT)
