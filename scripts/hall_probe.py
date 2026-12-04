"""读取 throne_hall.nbt，输出尺寸、调色板与剖面，用于设计王座厅装修。"""
import gzip
import struct
import sys
from collections import Counter, defaultdict

PATH = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak\src\main\resources\data\deathwhisper\structure\undead_stronghold\throne_hall.nbt"


class Reader:
    def __init__(self, data: bytes):
        self.d = data
        self.i = 0

    def u1(self):
        v = self.d[self.i]
        self.i += 1
        return v

    def i2(self):
        v = struct.unpack(">h", self.d[self.i:self.i + 2])[0]
        self.i += 2
        return v

    def i4(self):
        v = struct.unpack(">i", self.d[self.i:self.i + 4])[0]
        self.i += 4
        return v

    def i8(self):
        v = struct.unpack(">q", self.d[self.i:self.i + 8])[0]
        self.i += 8
        return v

    def f4(self):
        v = struct.unpack(">f", self.d[self.i:self.i + 4])[0]
        self.i += 4
        return v

    def f8(self):
        v = struct.unpack(">d", self.d[self.i:self.i + 8])[0]
        self.i += 8
        return v

    def name(self):
        n = self.i2()
        if n < 0:
            return ""
        s = self.d[self.i:self.i + n].decode("utf-8", "replace")
        self.i += n
        return s

    def payload(self, tag):
        if tag == 0:
            return None
        if tag == 1:
            return self.u1()
        if tag == 2:
            return self.i2()
        if tag == 3:
            return self.i4()
        if tag == 4:
            return self.i8()
        if tag == 5:
            return self.f4()
        if tag == 6:
            return self.f8()
        if tag == 7:
            n = self.i4()
            v = list(self.d[self.i:self.i + n])
            self.i += n
            return v
        if tag == 8:
            return self.name()
        if tag == 9:
            t = self.u1()
            n = self.i4()
            return [self.payload(t) for _ in range(n)]
        if tag == 10:
            out = {}
            while True:
                t = self.u1()
                if t == 0:
                    break
                nm = self.name()
                out[nm] = self.payload(t)
            return out
        if tag == 11:
            n = self.i4()
            v = [self.i4() for _ in range(n)]
            return v
        if tag == 12:
            n = self.i4()
            v = [self.i8() for _ in range(n)]
            return v
        raise ValueError(f"unknown tag {tag}")


with gzip.open(PATH, "rb") as fh:
    raw = fh.read()

r = Reader(raw)
root_tag = r.u1()
root_name = r.name()
root = r.payload(root_tag)
print("root:", root_name, "keys:", list(root.keys()))

size = root.get("size") or root.get("Size")
print("size:", size)
palette = root.get("palette") or root.get("Palette") or []
blocks = root.get("blocks") or root.get("Blocks") or []

names = []
for p in palette:
    nm = p.get("Name", "?")
    props = p.get("Properties") or {}
    if nm == "minecraft:air":
        continue
    short = {k: v for k, v in props.items() if k in ("half", "facing", "waterlogged", "axis", "lit", "level")}
    names.append(nm.replace("minecraft:", "") + (str(short) if short else ""))

print("palette entries:", len(palette), "blocks:", len(blocks))

y_count = Counter()
grid = {}
xs, ys, zs = (size[0], size[1], size[2])
for b in blocks:
    pos = b["pos"]
    st = b["state"]
    idx = st if isinstance(st, int) else st[0]
    nm = palette[idx].get("Name", "?").replace("minecraft:", "")
    if nm == "air":
        continue
    y_count[pos[1]] += 1
    grid[(pos[0], pos[1], pos[2])] = nm

print("\nper-Y block counts:")
for y in sorted(y_count):
    print(f"  y={y:3d}  {y_count[y]}")

# 分类字符
def ch(name):
    if name is None:
        return "."
    n = name
    if "gold" in n:
        return "G"
    if "bone" in n:
        return "B"
    if "blackstone" in n:
        return "S"
    if "glass" in n:
        return "%"
    if "carpet" in n:
        return "r"
    if "glowstone" in n or "lantern" in n or "light" in n:
        return "*"
    if "chains" in n or "chain" in n:
        return "c"
    if "campfire" in n:
        return "f"
    if "sand" in n or "soul_soil" in n or "soul_sand" in n:
        return "s"
    if "water" in n:
        return "~"
    return "?"

print("\n--- section at x=30 (z horizontal, y vertical) ---")
for y in range(size[1] - 1, -1, -1):
    row = "".join(ch(grid.get((30, y, z))) for z in range(zs))
    if row.strip("."):
        print(f"y{y:02d} {row}")

print("\n--- section at x=30, but condensed: y every 2 ---")
for y in range(size[1] - 1, -1, -2):
    row = "".join(ch(grid.get((30, y, z))) for z in range(zs))
    if row.strip("."):
        print(f"y{y:02d} {row}")

for y in (1, 24):
    print(f"\n--- plan y={y} (x horizontal 0..{xs-1}, z rows) ---")
    for z in range(zs):
        row = "".join(ch(grid.get((x, y, z))) for x in range(xs))
        if row.strip("."):
            print(f"z{z:02d} {row}")
