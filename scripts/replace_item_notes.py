import json, io, pathlib

BASE = pathlib.Path(r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak\src\main\resources\assets\deathwhisper\lang")

ZH = {
    "item.deathwhisper.wind_core.story.1": "艾莉娅的一缕残魂，它将指引你前进",
    "item.deathwhisper.wind_core.story.2": "",
    "item.deathwhisper.wind_core.story.3": "",
    "item.deathwhisper.forest_core.story.1": "奥恩的一缕残魂，它将为你遮蔽风雨",
    "item.deathwhisper.forest_core.story.2": "",
    "item.deathwhisper.forest_core.story.3": "",
    "item.deathwhisper.fire_core.story.1": "伊格尼斯的一缕残魂，它将给予你绝对的勇气",
    "item.deathwhisper.fire_core.story.2": "",
    "item.deathwhisper.fire_core.story.3": "",
    "item.deathwhisper.mountain_core.story.1": "泰拉的一缕残魂，它将坚实你的体魄",
    "item.deathwhisper.mountain_core.story.2": "",
    "item.deathwhisper.mountain_core.story.3": "",
    "item.deathwhisper.quad_condensation_sword.story.1": "四位法师的意志汇聚于此",
    "item.deathwhisper.quad_condensation_sword.story.2": "\u3000\u3000这是世界的力量。",
    "item.deathwhisper.quad_condensation_sword.story.3": "",
    "item.deathwhisper.broken_hilt.story.1": "这是五大国还未曾建立前，一位真正的英雄的遗物，",
    "item.deathwhisper.broken_hilt.story.2": "没人知道那名英雄去哪了，",
    "item.deathwhisper.broken_hilt.story.3": "只知道他的力量再往后看千年都不一定有人可以企及。",
    "item.deathwhisper.king_slayer_sword.lore": "莉珂丽丝燃尽自己的权能铸造的能主宰一切的神器",
    "item.deathwhisper.king_slayer_sword.lore2": "“父亲，不要再执迷不悟下去了”",
    "block.deathwhisper.soul_phylactery.desc": "载满千万灵魂的船，真的可以驶向对岸吗",
    "block.deathwhisper.soul_phylactery.hint": "他倒下后有六息：手持诛王剑右键斩碎，他只借回半血；六息内斩不碎，他满血站起。镐、炸药、活塞都砸不开它。",
}

EN = {
    "item.deathwhisper.wind_core.story.1": "A wisp of Aelia's soul. It will point the way ahead.",
    "item.deathwhisper.wind_core.story.2": "",
    "item.deathwhisper.wind_core.story.3": "",
    "item.deathwhisper.forest_core.story.1": "A wisp of Orn's soul. It will shield you from the storm.",
    "item.deathwhisper.forest_core.story.2": "",
    "item.deathwhisper.forest_core.story.3": "",
    "item.deathwhisper.fire_core.story.1": "A wisp of Ignis's soul. It will give you utter courage.",
    "item.deathwhisper.fire_core.story.2": "",
    "item.deathwhisper.fire_core.story.3": "",
    "item.deathwhisper.mountain_core.story.1": "A wisp of Terra's soul. It will steady your frame.",
    "item.deathwhisper.mountain_core.story.2": "",
    "item.deathwhisper.mountain_core.story.3": "",
    "item.deathwhisper.quad_condensation_sword.story.1": "The wills of the four mages meet here.",
    "item.deathwhisper.quad_condensation_sword.story.2": "    This is the world's own strength.",
    "item.deathwhisper.quad_condensation_sword.story.3": "",
    "item.deathwhisper.broken_hilt.story.1": "A relic from before the five kingdoms ever stood - a true hero's.",
    "item.deathwhisper.broken_hilt.story.2": "No one knows where that hero went.",
    "item.deathwhisper.broken_hilt.story.3": "Only that his strength may stand unmatched a thousand years hence.",
    "item.deathwhisper.king_slayer_sword.lore": "Forged by Lycoris, who burned all her authority into a thing that could rule everything.",
    "item.deathwhisper.king_slayer_sword.lore2": "\"Father, do not cling to this any longer.\"",
    "block.deathwhisper.soul_phylactery.desc": "A ship laden with ten million souls - can it truly reach the far shore?",
    "block.deathwhisper.soul_phylactery.hint": "Once he falls you have six heartbeats: right-click it with the King-Slayer and he returns at half health; leave it whole and he rises at full. No pick, blast or piston can break it.",
}

for name, patch in (("zh_cn.json", ZH), ("en_us.json", EN)):
    p = BASE / name
    data = json.load(io.open(p, encoding="utf-8"))
    before = len(data)
    data.update(patch)
    with io.open(p, "w", encoding="utf-8", newline="\n") as out:
        json.dump(data, out, ensure_ascii=False, indent=2)
        out.write("\n")
    print(f"{name}: {before} -> {len(data)} keys")
