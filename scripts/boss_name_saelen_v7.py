# -*- coding: utf-8 -*-
"""全部对外显示名改为塞拉恩（含实体名/刷怪蛋/字幕/魂匣说明）。
书页里仍写“守门人”——那是真相伏笔，不动。
"""
import json, os, io, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "deathwhisper", "lang")

ZH = {
"item.deathwhisper.necromancer_egg": "塞拉恩刷怪蛋",
"block.deathwhisper.soul_phylactery.desc": "藏着塞拉恩的命魂。匣不毁，他倒下后仍会借魂归来；手持诛王剑右键可将其当场斩碎。若他已被真正杀死，放下魂匣可将其重新唤回。",
"item.deathwhisper.king_slayer_sword.ability_seal": "诛王剑的致命一击会斩断魂匣牵引，使塞拉恩无法借魂复活",
"deathwhisper.necromancer.revived": "魂火重新聚成形。塞拉恩借魂归来。",
"deathwhisper.phylactery.summoned": "魂匣亮起，散落的魂火重新聚拢——塞拉恩被唤了回来。",
"deathwhisper.phylactery.boss_present": "塞拉恩就在附近，魂匣无法再次召唤。",
"entity.deathwhisper.necromancer": "塞拉恩…",
"subtitles.entity.deathwhisper.necromancer.ambient": "塞拉恩：低语诵咒",
"subtitles.entity.deathwhisper.necromancer.hurt": "塞拉恩：骨裂气声",
"subtitles.entity.deathwhisper.necromancer.death": "塞拉恩：崩解长嘶",
"subtitles.entity.deathwhisper.necromancer.bolt": "塞拉恩：虚空撕裂",
"subtitles.entity.deathwhisper.necromancer.vortex": "塞拉恩：魂潮轰鸣",
"subtitles.entity.deathwhisper.necromancer.gaze": "塞拉恩：凝视蓄势",
"subtitles.entity.deathwhisper.necromancer.summon": "塞拉恩：军团应答",
"subtitles.entity.deathwhisper.necromancer.blink": "塞拉恩：虚空折跃",
"subtitles.entity.deathwhisper.necromancer.phase": "塞拉恩：骨冠震鸣",
}

EN = {
"item.deathwhisper.necromancer_egg": "Saelen Spawn Egg",
"block.deathwhisper.soul_phylactery.desc": "Holds Saelen's bound soul. While it stands he borrows his way back from death; right-click it with the Kingslayer to shatter it. If he has truly been slain, placing the vessel down calls him back.",
"item.deathwhisper.king_slayer_sword.ability_seal": "A killing blow from this blade severs the phylactery's pull, so Saelen cannot return.",
"deathwhisper.necromancer.revived": "The souls gather into shape again. Saelen has borrowed his way back.",
"deathwhisper.phylactery.summoned": "The vessel flares as scattered soulfire gathers. Saelen is called back.",
"deathwhisper.phylactery.boss_present": "Saelen is already nearby; the vessel cannot summon another.",
"entity.deathwhisper.necromancer": "Saelen…",
"subtitles.entity.deathwhisper.necromancer.ambient": "Saelen whispers",
"subtitles.entity.deathwhisper.necromancer.hurt": "Saelen rattles",
"subtitles.entity.deathwhisper.necromancer.death": "Saelen shrieks and crumbles",
"subtitles.entity.deathwhisper.necromancer.bolt": "Saelen tears the void",
"subtitles.entity.deathwhisper.necromancer.vortex": "Saelen unleashes a soul tide",
"subtitles.entity.deathwhisper.necromancer.gaze": "Saelen gathers its gaze",
"subtitles.entity.deathwhisper.necromancer.summon": "Saelen calls the legion",
"subtitles.entity.deathwhisper.necromancer.blink": "Saelen blinks through the void",
"subtitles.entity.deathwhisper.necromancer.phase": "Saelen's crown grinds",
}


def patch(name, table):
    p = os.path.join(LANG, name)
    shutil.copy2(p, p + ".v5.bak")
    with io.open(p, encoding="utf-8") as f:
        d = json.load(f)
    miss = [k for k in table if k not in d]
    d.update(table)
    with io.open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(name, "keys", len(d), "missing", miss)
    # 校验：除书页外不应再出现“守门人”
    left = [k for k, v in d.items() if "守门人" in v or "Gatekeeper" in v]
    print("  still mentions:", left)


def main():
    patch("zh_cn.json", ZH)
    patch("en_us.json", EN)


if __name__ == "__main__":
    main()
