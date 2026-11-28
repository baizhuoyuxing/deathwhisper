#!/usr/bin/env python3
# 阶段3：生成铸剑工艺站 GUI 背景（176x166），槽位坐标严格对齐 ForgeStationMenu。
# 色板取自 forge_station 方块贴图与四核心贴图，保证整体视觉统一。
import os
import random

from PIL import Image

random.seed(20261117)

MOD_ROOT = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\deathwhisper"
OUT_PATH = os.path.join(
    MOD_ROOT, "src", "main", "resources",
    "assets", "deathwhisper", "textures", "gui", "forge_station.png",
)
PREVIEW_DIR = os.path.join(MOD_ROOT, "build", "preview")

W, H = 176, 166

# ---- 色板（取自项目现有贴图）----
BASE = (58, 42, 68, 255)      # 面板主色 forge_station_side
MID = (96, 78, 108, 255)      # 中紫
LIGHT = (148, 130, 160, 255)  # 亮紫（高光）
DARK = (26, 16, 32, 255)      # 近黑紫（阴影）
INNER = (40, 28, 48, 255)     # 内嵌区底色
SLOT_BG = (18, 12, 24, 255)   # 槽位内部
GOLD = (214, 168, 84, 255)    # 成品/金色强调
HILT_C = (86, 58, 36, 255)    # 剑柄棕
HILT_D = (56, 37, 23, 255)

WIND = (40, 150, 170, 255)
WIND_D = (24, 96, 110, 255)
FOREST = (80, 155, 45, 255)
FOREST_D = (48, 100, 28, 255)
FIRE = (225, 90, 25, 255)
FIRE_D = (140, 54, 16, 255)
MOUNTAIN = (140, 132, 128, 255)
MOUNTAIN_D = (88, 82, 80, 255)

# ---- 工作站槽坐标（与 ForgeStationMenu 完全一致）----
SLOT_Y = 34
STATION_SLOTS = [
    (26, HILT_C, HILT_D),    # 破碎剑柄
    (50, WIND, WIND_D),      # 风
    (68, FOREST, FOREST_D),  # 林
    (86, FIRE, FIRE_D),      # 火
    (104, MOUNTAIN, MOUNTAIN_D),  # 山
]
RESULT_X = 140

img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
px = img.load()


def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px[x, y] = c


def hline(x0, x1, y, c):
    for x in range(x0, x1 + 1):
        px[x, y] = c


def vline(y0, y1, x, c):
    for y in range(y0, y1 + 1):
        px[x, y] = c


# 1) 面板主体
rect(0, 0, W - 1, H - 1, BASE)

# 2) 石质噪点（避开标题与背包标签文字区）
for _ in range(180):
    x = random.randint(2, W - 3)
    y = random.randint(2, H - 3)
    in_title = (8 <= x <= 120 and 5 <= y <= 12)
    in_invlabel = (8 <= x <= 90 and 70 <= y <= 78)
    if in_title or in_invlabel:
        continue
    px[x, y] = random.choice([MID, MID, DARK])

# 3) 外边框（凸起：左上亮、右下暗）
hline(0, W - 1, 0, LIGHT)
vline(0, H - 1, 0, LIGHT)
hline(0, W - 1, H - 1, DARK)
vline(0, H - 1, W - 1, DARK)
hline(1, W - 2, 1, MID)
vline(1, H - 2, 1, MID)
hline(1, W - 2, H - 2, INNER)
vline(1, H - 2, W - 2, INNER)


def inset_panel(x0, y0, x1, y1):
    """凹陷内嵌面板：左上暗、右下亮。"""
    rect(x0, y0, x1, y1, INNER)
    hline(x0, x1, y0, DARK)
    vline(y0, y1, x0, DARK)
    hline(x0, x1, y1, LIGHT)
    vline(y0, y1, x1, LIGHT)


# 4) 工作区内嵌面板（容纳 6 个工作站槽）
inset_panel(8, 20, 167, 60)
# 5) 背包内嵌面板（容纳 27 + 9 槽）
inset_panel(4, 76, 171, 162)


def draw_slot(x, y, edge_light=LIGHT, inner=SLOT_BG):
    """18x18 标准 MC 凹槽：顶/左暗，底/右亮，内部深色。"""
    rect(x + 1, y + 1, x + 16, y + 16, inner)
    hline(x, x + 17, y, DARK)       # 顶边（含右上角）暗
    hline(x, x + 17, y + 17, edge_light)  # 底边（含右下角）亮
    vline(y + 1, y + 16, x, DARK)   # 左列暗
    vline(y + 1, y + 16, x + 17, edge_light)  # 右列亮


# 6) 工作站槽 + 元素标识
for (sx, c_hi, c_lo) in STATION_SLOTS:
    draw_slot(sx, SLOT_Y)
    # 槽下方 4x2 元素色小条（居中）
    hline(sx + 7, sx + 10, 54, c_hi)
    hline(sx + 7, sx + 10, 55, c_lo)

# 成品槽：金色亮边，内部略亮以突出产出
draw_slot(RESULT_X, SLOT_Y, edge_light=GOLD, inner=(28, 20, 38, 255))
hline(RESULT_X + 7, RESULT_X + 10, 54, GOLD)
hline(RESULT_X + 7, RESULT_X + 10, 55, (150, 112, 52, 255))

# 7) 材料 -> 成品 箭头（带 1px 暗轮廓）
# 暗色底：杆 + 三角
rect(122, 42, 130, 44, DARK)
for dx in range(6):
    x = 131 + dx
    half = 5 - dx
    vline(43 - half, 43 + half, x, DARK)
# 亮色内形
rect(123, 43, 129, 43, LIGHT)
for dx in range(1, 6):
    x = 131 + dx
    half = 4 - dx
    if half >= 0:
        vline(43 - half, 43 + half, x, LIGHT)

# 8) 四角铆钉
for (rx, ry) in [(3, 3), (W - 5, 3), (3, H - 5), (W - 5, H - 5)]:
    rect(rx, ry, rx + 1, ry + 1, MID)
    px[rx, ry] = LIGHT
    px[rx + 1, ry + 1] = DARK

# 9) 石质裂纹（中间空白带 y61-75）
for (cx0, cy0, length) in [(14, 64, 10), (150, 66, 12), (96, 63, 8)]:
    for i in range(length):
        x = cx0 + i
        y = cy0 + (1 if i % 3 == 0 else 0)
        if 0 <= x < W and 0 <= y < H:
            px[x, y] = DARK

# 10) 玩家背包槽（3x9 + 快捷栏 9）
for row in range(3):
    for col in range(9):
        draw_slot(8 + col * 18, 84 + row * 18)
for col in range(9):
    draw_slot(8 + col * 18, 142)

# ---- 保存 ----
os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
os.makedirs(PREVIEW_DIR, exist_ok=True)
img.save(OUT_PATH)

big = img.resize((W * 3, H * 3), Image.NEAREST)
preview_path = os.path.join(PREVIEW_DIR, "forge_station_gui_big.png")
big.save(preview_path)

# ---- 校验 ----
chk = Image.open(OUT_PATH)
assert chk.size == (176, 166), chk.size
print("saved:", OUT_PATH)
print("preview:", preview_path)
print("size:", chk.size, "mode:", chk.mode)
