"""铸剑工艺站 GUI（暗紫魔法阵，材料 1-2-2-1 菱形分布）。176x184。"""
from PIL import Image
import math, os

W, H = 176, 184
img = Image.new("RGB", (W, H), (0, 0, 0))
px = img.load()

# 暗紫调色板
PANEL = (30, 26, 42)
PANEL_LT = (64, 56, 88)
PANEL_DK = (16, 13, 24)
EDGE_HI = (108, 92, 148)
EDGE_LO = (12, 9, 18)
SLOT_IN = (22, 18, 32)
SLOT_HI = (128, 108, 172)
SLOT_LO = (8, 6, 12)
RUNE = (150, 120, 200)
RUNE_DIM = (88, 70, 124)
GLOW = (196, 168, 236)
WIND = (122, 200, 212)
FOREST = (112, 192, 122)
FIRE = (228, 142, 62)
MOUNTAIN = (168, 150, 196)
GOLD = (222, 188, 110)


def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if 0 <= x < W and 0 <= y < H:
                px[x, y] = c


def pset(x, y, c):
    x, y = int(round(x)), int(round(y))
    if 0 <= x < W and 0 <= y < H:
        px[x, y] = c


def circle(cx, cy, r, c, thick=1):
    for a in range(360):
        rad = math.radians(a)
        for t in range(thick):
            pset(cx + (r - t) * math.cos(rad), cy + (r - t) * math.sin(rad), c)


def line(x0, y0, x1, y1, c):
    n = int(max(abs(x1 - x0), abs(y1 - y0), 1))
    for i in range(n + 1):
        t = i / n
        pset(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, c)


def slot(cx, cy, accent=None):
    x0, y0 = cx - 8, cy - 8
    rect(x0, y0, x0 + 17, y0 + 17, SLOT_HI)
    rect(x0, y0 + 17, x0 + 17, y0 + 17, SLOT_LO)
    rect(x0 + 17, y0, x0 + 17, y0 + 17, SLOT_LO)
    rect(x0 + 1, y0 + 1, x0 + 16, y0 + 16, SLOT_IN)
    if accent is not None:
        for dx, dy in ((2, 2), (15, 2), (2, 15), (15, 15)):
            px[x0 + dx, y0 + dy] = accent


# 1) 主面板斜面
rect(0, 0, W - 1, H - 1, PANEL)
for x in range(W):
    px[x, 0] = PANEL_LT; px[x, 1] = PANEL_LT
    px[x, H - 1] = PANEL_DK; px[x, H - 2] = PANEL_DK
for y in range(H):
    px[0, y] = PANEL_LT; px[1, y] = PANEL_LT
    px[W - 1, y] = PANEL_DK; px[W - 2, y] = PANEL_DK

# 2) 魔法阵，中心 (88, 58)
CCX, CCY = 88, 58
circle(CCX, CCY, 50, RUNE_DIM)          # 最外圈
circle(CCX, CCY, 49, RUNE)
circle(CCX, CCY, 44, RUNE_DIM)
circle(CCX, CCY, 34, RUNE_DIM)
circle(CCX, CCY, 24, RUNE_DIM)
# 外圈符文刻度（每 15 度一条短放射线）
for a in range(0, 360, 15):
    rad = math.radians(a)
    x0 = CCX + 44 * math.cos(rad); y0 = CCY + 44 * math.sin(rad)
    x1 = CCX + 48 * math.cos(rad); y1 = CCY + 48 * math.sin(rad)
    line(x0, y0, x1, y1, RUNE if a % 45 else GLOW)

# 3) 1-2-2-1 菱形槽位坐标
nodes = {
    "hilt":     (88, 26, GOLD),
    "wind":     (62, 48, WIND),
    "forest":   (114, 48, FOREST),
    "fire":     (62, 70, FIRE),
    "mountain": (114, 70, MOUNTAIN),
    "result":   (88, 92, GOLD),
}
# 连接六槽的菱形魔法线（先画线，再画槽覆盖）
order = ["hilt", "wind", "fire", "result", "mountain", "forest", "hilt"]
for a, b in zip(order, order[1:]):
    line(nodes[a][0], nodes[a][1], nodes[b][0], nodes[b][1], RUNE)
# 交叉对角线（风-山、林-火）
line(nodes["wind"][0], nodes["wind"][1], nodes["mountain"][0], nodes["mountain"][1], RUNE_DIM)
line(nodes["forest"][0], nodes["forest"][1], nodes["fire"][0], nodes["fire"][1], RUNE_DIM)
# 中心核心光点
circle(CCX, CCY, 3, GLOW)

# 4) 画槽位
for key, (cx, cy, acc) in nodes.items():
    slot(cx, cy, acc)

# 5) 四角小星与符文点
for sx, sy in ((14, 14), (162, 14), (14, 102), (162, 102)):
    pset(sx, sy, GLOW); pset(sx - 1, sy, RUNE); pset(sx + 1, sy, RUNE)
    pset(sx, sy - 1, RUNE); pset(sx, sy + 1, RUNE)

# 6) 玩家背包（材料区底约 100，背包起始中心 y=118）
# 槽框左上角需为 x=8+col*18（整组在 176 宽内左右各约 8/6 居中），slot() 以中心定位故传 16+col*18
INV_TOP = 118
for row in range(3):
    for col in range(9):
        slot(16 + col * 18, INV_TOP + row * 18)
HB_Y = INV_TOP + 58
for col in range(9):
    slot(16 + col * 18, HB_Y)
# 分隔线（与槽组同宽）
for x in range(8, 170):
    px[x, INV_TOP - 12] = (38, 32, 54)
    px[x, INV_TOP - 11] = (22, 18, 32)

out = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\src\main\resources\assets\deathwhisper\textures\gui\forge_station_gui.png"
img.save(out)
print("saved", out)
zoom = img.resize((W * 4, H * 4), Image.NEAREST)
zp = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper\build\preview\forge_gui_zoom.png"
zoom.save(zp)
print("zoom", zp, "hotbar center y =", HB_Y)
