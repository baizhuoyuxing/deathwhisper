# -*- coding: utf-8 -*-
"""Boss 血条名独立成键：显示「塞拉恩…」，实体/字幕仍叫守门人（死亡第一句才反转）。"""
import json, os, io

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "deathwhisper", "lang")
KEY = "deathwhisper.boss.name"
AFTER = "entity.deathwhisper.necromancer"
VAL = {"zh_cn.json": "塞拉恩…", "en_us.json": "Saelen…"}


def main():
    for name, val in VAL.items():
        p = os.path.join(LANG, name)
        with io.open(p, encoding="utf-8") as f:
            d = json.load(f)
        new = {}
        for k, v in d.items():
            new[k] = v
            if k == AFTER:
                new[KEY] = val
        if KEY not in new:
            new[KEY] = val
        with io.open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(new, f, ensure_ascii=False, indent=2)
            f.write("\n")
        print(name, "keys", len(new), "boss.name =", new[KEY])


if __name__ == "__main__":
    main()
