# -*- coding: utf-8 -*-
"""把桌面 `亡语/<模型>/build` 里冻结的 Bedrock geo / animation / skin 搬进模组资源目录。

- geo  -> assets/deathwhisper/models/bedrock/<name>.geo.json
- anim -> assets/deathwhisper/animations/<name>.animation.json（键名去掉 `animation.<id>.` 前缀）
- skin -> assets/deathwhisper/textures/entity/<name>.png
"""
import json
import shutil
from pathlib import Path

DESKTOP = Path.home() / "Desktop" / "亡语"
ROOT = Path(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak")
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "deathwhisper"

GEO_DIR = ASSETS / "models" / "bedrock"
ANIM_DIR = ASSETS / "animations"
TEX_DIR = ASSETS / "textures" / "entity"

SOURCES = [
    {
        "name": "skeleton_white",
        "geo": DESKTOP / "白骷髅" / "build" / "skeleton_white.geo.json",
        "anim": DESKTOP / "白骷髅" / "build" / "skeleton_white.animation.json",
        "skin": DESKTOP / "白骷髅" / "build" / "skeleton_white_skin.png",
    },
    {
        "name": "darkbone",
        "geo": DESKTOP / "黑骷髅" / "build" / "darkbone.geo.json",
        "anim": DESKTOP / "黑骷髅" / "build" / "darkbone.animation.json",
        "skin": DESKTOP / "黑骷髅" / "build" / "darkbone_skin.png",
    },
    {
        "name": "wyvern",
        "geo": DESKTOP / "骨龙" / "build" / "wyvern.geo.json",
        "anim": DESKTOP / "骨龙" / "build" / "wyvern.animation.json",
        "skin": DESKTOP / "骨龙" / "build" / "wyvern_skin.png",
    },
    {
        "name": "spectral_archer",
        "geo": DESKTOP / "幽魂射手" / "冻结_v1律10" / "spectral_archer.geo.json",
        "anim": DESKTOP / "幽魂射手" / "冻结_v1律10" / "spectral_archer.animation.json",
        "skin": DESKTOP / "幽魂射手" / "冻结_v1律10" / "spectral_archer_skin.png",
    },
]


def main():
    for d in (GEO_DIR, ANIM_DIR, TEX_DIR):
        d.mkdir(parents=True, exist_ok=True)

    for item in SOURCES:
        name = item["name"]
        for key in ("geo", "anim", "skin"):
            if not item[key].exists():
                raise SystemExit(f"缺少源文件: {item[key]}")

        shutil.copy2(item["geo"], GEO_DIR / f"{name}.geo.json")
        shutil.copy2(item["skin"], TEX_DIR / f"{name}.png")

        data = json.loads(item["anim"].read_text(encoding="utf-8"))
        anims = data.get("animations", {})
        renamed = {}
        for key, value in anims.items():
            short = key
            prefix = f"animation.{name}."
            if short.startswith(prefix):
                short = short[len(prefix):]
            elif short.startswith("animation."):
                short = short.split(".", 2)[-1]
            renamed[short] = value
        data["animations"] = renamed
        (ANIM_DIR / f"{name}.animation.json").write_text(
            json.dumps(data, ensure_ascii=False), encoding="utf-8"
        )
        print(f"{name}: clips={list(renamed.keys())}")


if __name__ == "__main__":
    main()
