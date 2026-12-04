# -*- coding: utf-8 -*-
"""Boss 身份对齐：亡灵法师 → 守门人（The Gatekeeper）。
- 实体显示名 / 刷怪蛋 / 字幕 / 魂匣说明 / 借魂提示 统一改为守门人
- 结局 6 句塞拉恩独白 → docx 给的 5 句守门人台词（line6 移除）
- 英文人名统一为 Saelen（旧 phylactery 用了 Seran）
"""
import json, os, io, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "deathwhisper", "lang")

ZH = {
"item.deathwhisper.necromancer_egg": "守门人刷怪蛋",
"block.deathwhisper.soul_phylactery.desc": "藏着守门人的命魂。匣不毁，他倒下后仍会借魂归来；手持诛王剑右键可将其当场斩碎。若他已被真正杀死，放下魂匣可将其重新唤回。",
"item.deathwhisper.king_slayer_sword.ability_seal": "诛王剑的致命一击会斩断魂匣牵引，使守门人无法借魂复活",
"deathwhisper.necromancer.revived": "魂火重新聚成形。守门人借魂归来。",
"deathwhisper.phylactery.summoned": "魂匣亮起，散落的魂火重新聚拢——守门人被唤了回来。",
"deathwhisper.phylactery.boss_present": "守门人就在附近，魂匣无法再次召唤。",
"entity.deathwhisper.necromancer": "守门人",
"subtitles.entity.deathwhisper.necromancer.ambient": "守门人：低语诵咒",
"subtitles.entity.deathwhisper.necromancer.hurt": "守门人：骨裂气声",
"subtitles.entity.deathwhisper.necromancer.death": "守门人：崩解长嘶",
"subtitles.entity.deathwhisper.necromancer.bolt": "守门人：虚空撕裂",
"subtitles.entity.deathwhisper.necromancer.vortex": "守门人：魂潮轰鸣",
"subtitles.entity.deathwhisper.necromancer.gaze": "守门人：凝视蓄势",
"subtitles.entity.deathwhisper.necromancer.summon": "守门人：军团应答",
"subtitles.entity.deathwhisper.necromancer.blink": "守门人：虚空折跃",
"subtitles.entity.deathwhisper.necromancer.phase": "守门人：骨冠震鸣",
"deathwhisper.ending.line1": "我只是看守大门的守卫罢了",
"deathwhisper.ending.line2": "你无法阻止塞拉恩大人的计划",
"deathwhisper.ending.line3": "只要塞拉恩大人还在，我就永远不可能消失",
"deathwhisper.ending.line4": "你只不过是暂时胜利了，这不叫成功",
"deathwhisper.ending.line5": "下一次我会回来，把你的灵魂千刀万剐……",
}

EN = {
"item.deathwhisper.necromancer_egg": "Gatekeeper Spawn Egg",
"block.deathwhisper.soul_phylactery.desc": "Holds the Gatekeeper's bound soul. While it stands he borrows his way back from death; right-click it with the Kingslayer to shatter it. If he has truly been slain, placing the vessel down calls him back.",
"item.deathwhisper.king_slayer_sword.ability_seal": "A killing blow from this blade severs the phylactery's pull, so the Gatekeeper cannot return.",
"deathwhisper.necromancer.revived": "The souls gather into shape again. The Gatekeeper has borrowed his way back.",
"deathwhisper.phylactery.summoned": "The vessel flares as scattered soulfire gathers. The Gatekeeper is called back.",
"deathwhisper.phylactery.boss_present": "The Gatekeeper is already nearby; the vessel cannot summon another.",
"entity.deathwhisper.necromancer": "The Gatekeeper",
"subtitles.entity.deathwhisper.necromancer.ambient": "Gatekeeper whispers",
"subtitles.entity.deathwhisper.necromancer.hurt": "Gatekeeper rattles",
"subtitles.entity.deathwhisper.necromancer.death": "Gatekeeper shrieks and crumbles",
"subtitles.entity.deathwhisper.necromancer.bolt": "Gatekeeper tears the void",
"subtitles.entity.deathwhisper.necromancer.vortex": "Gatekeeper unleashes a soul tide",
"subtitles.entity.deathwhisper.necromancer.gaze": "Gatekeeper gathers its gaze",
"subtitles.entity.deathwhisper.necromancer.summon": "Gatekeeper calls the legion",
"subtitles.entity.deathwhisper.necromancer.blink": "Gatekeeper blinks through the void",
"subtitles.entity.deathwhisper.necromancer.phase": "Gatekeeper's crown grinds",
"deathwhisper.ending.line1": "I am only the guard at the gate.",
"deathwhisper.ending.line2": "You cannot stop Lord Saelen's plan.",
"deathwhisper.ending.line3": "As long as Lord Saelen stands, I can never be undone.",
"deathwhisper.ending.line4": "You have won a moment. That is not a victory.",
"deathwhisper.ending.line5": "Next time I return, I will cut your soul into a thousand pieces...",
}


def patch(name, table, drop):
    path = os.path.join(LANG, name)
    shutil.copy2(path, path + ".v4.bak")
    with io.open(path, encoding="utf-8") as f:
        d = json.load(f)
    miss = [k for k in table if k not in d]
    for k, v in table.items():
        d[k] = v
    for k in drop:
        d.pop(k, None)
    with io.open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(name, "keys", len(d), "missing", miss)
    return d


def main():
    patch("zh_cn.json", ZH, ["deathwhisper.ending.line6"])
    patch("en_us.json", EN, ["deathwhisper.ending.line6"])


if __name__ == "__main__":
    main()
