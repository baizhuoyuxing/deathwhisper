import json, io, sys, pathlib

LANGS = {
    "zh_cn.json": {
        "deathwhisper.book.screen.title": "亡语残卷",
        "deathwhisper.book.screen.author": "最后的守秘人",
        "deathwhisper.book.screen.hint": "滚轮翻动　Esc 合上",
    },
    "en_us.json": {
        "deathwhisper.book.screen.title": "Soulwhisper Codex",
        "deathwhisper.book.screen.author": "The Last Keeper",
        "deathwhisper.book.screen.hint": "Scroll to read  ·  Esc to close",
    },
}

base = pathlib.Path(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak\src\main\resources\assets\deathwhisper\lang")

for name, keys in LANGS.items():
    p = base / name
    with io.open(p, "r", encoding="utf-8") as f:
        data = json.load(f)
    before = len(data)
    for k, v in keys.items():
        data[k] = v
    with io.open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(f"{name}: {before} -> {len(data)} keys; added {sorted(keys)}")
