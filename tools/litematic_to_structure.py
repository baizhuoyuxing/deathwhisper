"""把 Dark Fantasy Castle 的 .litematic 转成模组用的结构 nbt（分块）。

用法: python litematic_to_structure.py <litematic> <outdir> [--chunks X Z] [--dry]
"""
import os, re, sys
import nbtlib
import numpy as np
from nbtlib import Compound, List, Int, String, IntArray

SRC = sys.argv[1]
OUT = sys.argv[2]
args = sys.argv[3:]
dry = "--dry" in args
chunks = (2, 3)
if "--chunks" in args:
    i = args.index("--chunks")
    chunks = (int(args[i + 1]), int(args[i + 2]))

# ---------- 读 litematic ----------
f = nbtlib.load(SRC)
regions = f["Regions"]
r = regions[list(regions.keys())[0]]


def i3(t):
    return int(t["x"]), int(t["y"]), int(t["z"])


sx, sy, sz = i3(r["Size"])
vol = sx * sy * sz
palette_tags = r["BlockStatePalette"]
palette = [str(p.get("Name", "")) for p in palette_tags]
states = np.asarray([int(v) & 0xFFFFFFFFFFFFFFFF for v in r["BlockStates"]], dtype=np.uint64)

bits = max(2, (len(palette) - 1).bit_length())
total_bits = len(states) * 64
by = states.view(np.uint8).reshape(-1)
b = np.unpackbits(by, bitorder="little")[: vol * bits].reshape(vol, bits).astype(np.int32)
w = (1 << np.arange(bits)).astype(np.int32)
idx = (b @ w).astype(np.int32).reshape(sy, sz, sx)   # [y, z, x]

# ---------- 方块替换表 ----------
REMOVE = {
    "minecraft:water", "minecraft:lava", "minecraft:fire", "minecraft:soul_fire",
    "minecraft:nether_portal", "minecraft:bubble_column", "minecraft:seagrass",
    "minecraft:tall_seagrass", "minecraft:kelp", "minecraft:kelp_plant",
    "minecraft:short_grass", "minecraft:tall_grass", "minecraft:fern", "minecraft:large_fern",
    "minecraft:dead_bush", "minecraft:red_tulip", "minecraft:rose_bush", "minecraft:sweet_berry_bush",
    "minecraft:azalea", "minecraft:flowering_azalea", "minecraft:oak_leaves", "minecraft:oak_log",
    "minecraft:vine", "minecraft:cave_vines", "minecraft:cave_vines_plant", "minecraft:moss_block",
    "minecraft:moss_carpet", "minecraft:big_dripleaf", "minecraft:big_dripleaf_stem",
    "minecraft:small_dripleaf", "minecraft:glow_lichen", "minecraft:spore_blossom",
    "minecraft:crimson_fungus", "minecraft:crimson_roots", "minecraft:weeping_vines",
    "minecraft:weeping_vines_plant", "minecraft:nether_wart", "minecraft:player_wall_head",
    "minecraft:carved_pumpkin", "minecraft:potted_red_tulip", "minecraft:cobweb",
    "minecraft:snow", "minecraft:short_grass_block",
}
REPLACE = {
    "minecraft:grass_block": "minecraft:soul_sand",
    "minecraft:dirt": "minecraft:soul_sand",
    "minecraft:coarse_dirt": "minecraft:soul_sand",
    "minecraft:clay": "minecraft:soul_sand",
    "minecraft:sand": "minecraft:soul_sand",
    "minecraft:red_sand": "minecraft:soul_sand",
    "minecraft:gravel": "minecraft:soul_sand",
}
# 陶土（含所有带色变种）是这座城堡的砌体，不删，整批换成深板岩砖，
# 外观从土黄城堡变成石堡，形体一格不动。
CLAY_TO = "minecraft:deepslate_tiles"

new_names = []
out_palette = []
seen = {}
air_id = None
for i, name in enumerate(palette):
    target = name
    if name in REMOVE:
        target = "minecraft:air"
    elif name == "minecraft:terracotta" or name.endswith("_terracotta"):
        target = CLAY_TO
    elif name in REPLACE:
        target = REPLACE[name]
    # 只保留 default state 的 Properties（替换后属性会失配）
    props = palette_tags[i].get("Properties")
    key = (target, str(props) if (target == name and props is not None) else "")
    if key not in seen:
        seen[key] = len(out_palette)
        comp = Compound({"Name": String(target)})
        if target == name and props is not None:
            comp["Properties"] = props
        out_palette.append(comp)
    new_names.append(target)
    if target == "minecraft:air" and air_id is None:
        air_id = seen[key]

idx_map = np.zeros(len(palette), dtype=np.int32)
for i, name in enumerate(palette):
    target = new_names[i]
    props = palette_tags[i].get("Properties")
    key = (target, str(props) if (target == name and props is not None) else "")
    idx_map[i] = seen[key]

mapped = idx_map[idx]
solid = mapped != air_id
print("size", (sx, sy, sz), "| 原始非空气", int((idx != 0).sum()), "| 转换后非空气", int(solid.sum()))
print("out palette", len(out_palette))

# ---------- 先定范围（尺寸必须稳定，Java 侧 PIECES 偏移是写死的） ----------
ys = np.where(solid.any(axis=(1, 2)))[0]
zs = np.where(solid.any(axis=(0, 2)))[0]
xs = np.where(solid.any(axis=(0, 1)))[0]
print("内容范围 y", int(ys.min()), int(ys.max()), "z", int(zs.min()), int(zs.max()), "x", int(xs.min()), int(xs.max()))
y0, y1 = int(ys.min()), int(ys.max()) + 1
z0, z1 = int(zs.min()), int(zs.max()) + 1
x0, x1 = int(xs.min()), int(xs.max()) + 1
print("裁剪后尺寸 x=%d y=%d z=%d" % (x1 - x0, y1 - y0, z1 - z0))

# ---------- 削地形：只留城堡本体 ----------
# 土料名单：山体、草、水、树、碎岩。陶土故意不列进来 ——
# 这座城堡的立面就是陶土砌的，按材质删会连墙一起删（试过，只剩线框骨架）。
TERRAIN = {
    "minecraft:mud", "minecraft:water", "minecraft:stone", "minecraft:andesite",
    "minecraft:granite", "minecraft:diorite", "minecraft:dirt", "minecraft:coarse_dirt",
    "minecraft:grass_block", "minecraft:sand", "minecraft:red_sand", "minecraft:gravel",
    "minecraft:clay", "minecraft:snow", "minecraft:oak_leaves", "minecraft:oak_log",
    "minecraft:cobweb", "minecraft:deepslate", "minecraft:tuff", "minecraft:calcite",
    "minecraft:basalt", "minecraft:netherrack", "minecraft:magma_block",
    "minecraft:short_grass", "minecraft:tall_grass", "minecraft:dead_bush",
    "minecraft:vine", "minecraft:moss_block", "minecraft:obsidian",
}
names_arr = np.asarray(palette, dtype=object)
terrain_idx = [i for i, n in enumerate(palette) if n in TERRAIN]
clay_idx = [i for i, n in enumerate(palette) if n == "minecraft:terracotta" or n.endswith("_terracotta")]

terrain_mask = np.isin(idx, terrain_idx)
skeleton = solid & ~terrain_mask   # 陶土算建筑本体，所以不排除

# 土料两种身份：贴着建筑的（台基、墙根）和堆山的。膨胀 3 格够覆盖台基厚度。
near = skeleton.copy()
for _ in range(3):
    k = near.copy()
    k[1:, :, :] |= near[:-1, :, :]
    k[:-1, :, :] |= near[1:, :, :]
    k[:, 1:, :] |= near[:, :-1, :]
    k[:, :-1, :] |= near[:, 1:, :]
    k[:, :, 1:] |= near[:, :, :-1]
    k[:, :, :-1] |= near[:, :, 1:]
    near = k

# y<56 是城堡埋在沙里的下半截，地基整段不要（ArenaBuilder 的 BASE_OFFSET 会把它压进悲怨沙）
CUT_BELOW_Y = 56
below = np.zeros_like(solid)
below[:CUT_BELOW_Y, :, :] = True

kill = (terrain_mask & ~near) | below
mapped = np.where(kill, air_id, mapped)
solid = mapped != air_id
print("削地形后非空气", int(solid.sum()), "（删了 %d）" % (int((idx != 0).sum()) - int(solid.sum())))

# 清碎块：只留 >=40 格的连通体，防止天上掉零散土点
from collections import deque
coords = np.argwhere(solid)
cell_index = {tuple(c): i for i, c in enumerate(coords)}
seen_cell = np.zeros(len(coords), dtype=bool)
keep_cell = np.zeros(len(coords), dtype=bool)
comps = []
for i in range(len(coords)):
    if seen_cell[i]:
        continue
    q = deque([i]); seen_cell[i] = True; comp = []
    while q:
        k = q.popleft(); comp.append(k)
        cy, cz, cx = coords[k]
        for dy, dz, dx in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            ny, nz, nx = cy + dy, cz + dz, cx + dx
            if 0 <= ny < sy and 0 <= nz < sz and 0 <= nx < sx:
                j = cell_index.get((ny, nz, nx))
                if j is not None and not seen_cell[j]:
                    seen_cell[j] = True; q.append(j)
    comps.append((len(comp), comp))
comps.sort(key=lambda t: -t[0])
comps_max = comps[0][0] if comps else 0
print("连通体 %d 个，主体 %d 块，其余全丢" % (len(comps), comps_max))
for size, comp in comps:
    if size == comps_max:
        keep_cell[comp] = True
if coords.size:
    solid[:, :, :] = solid[:, :, :]
    mapped[coords[~keep_cell, 0], coords[~keep_cell, 1], coords[~keep_cell, 2]] = air_id
solid = mapped != air_id
print("清碎块后非空气", int(solid.sum()), "（连通体 %d 个）" % len(comps))

if dry:
    sys.exit(0)

os.makedirs(OUT, exist_ok=True)
for old in os.listdir(OUT):
    if old.endswith(".nbt"):
        os.remove(os.path.join(OUT, old))

hx = (x1 - x0 + chunks[0] - 1) // chunks[0]
hz = (z1 - z0 + chunks[1] - 1) // chunks[1]
manifest = []
for ci in range(chunks[0]):
    for cj in range(chunks[1]):
        cxa, cxb = x0 + ci * hx, min(x1, x0 + (ci + 1) * hx)
        cza, czb = z0 + cj * hz, min(z1, z0 + (cj + 1) * hz)
        sub = mapped[y0:y1, cza:czb, cxa:cxb]
        mask = sub != air_id
        # 空块也要写出来：Java 侧写死要 6 块，少一块就判定"结构缺失"
        positions = np.argwhere(mask)
        blocks = List[Compound]([])
        for py, pz, px in positions:
            blocks.append(Compound({
                "state": Int(int(sub[py, pz, px])),
                "pos": List[Int]([Int(int(px)), Int(int(py)), Int(int(pz))]),
            }))
        size_tag = [int(cxb - cxa), int(y1 - y0), int(czb - cza)]
        root = Compound({
            "DataVersion": Int(3955),
            "size": List[Int]([Int(v) for v in size_tag]),
            "palette": List[Compound](out_palette),
            "blocks": blocks,
            "entities": List[Compound]([]),
        })
        name = "p%d%d" % (ci, cj)
        path = os.path.join(OUT, name + ".nbt")
        nbtlib.File(root, gzipped=True).save(path)
        manifest.append((name, cxa, y0, cza, size_tag, len(blocks), os.path.getsize(path)))
        print("chunk %s origin_local=(%d,%d,%d) size=%s blocks=%d bytes=%d"
              % (name, cxa, y0, cza, size_tag, len(blocks), os.path.getsize(path)))

print("\nMANIFEST")
for m in manifest:
    print(m[0], "dx=%d dy=%d dz=%d" % (m[1], m[2], m[3]), "size=%s" % (m[4],))
