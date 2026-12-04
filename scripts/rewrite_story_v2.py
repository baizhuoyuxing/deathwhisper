import json
import os
import shutil

BASE = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak"
LANG_DIR = os.path.join(BASE, "src", "main", "resources", "assets", "deathwhisper", "lang")

zh_new = {
    # ---- 书页 ----
    "book.deathwhisper.page1": "这本书讲的不是怪物，是一个人怎么把自己活成了灾难。\n\n前几任主人读到一半，有的烧了书，有的走进夜里再没回来。\n\n我是彼岸之国的守秘人，最后一个还记得她的人。我把它重新抄录，不是为了吓你。封印正在开裂，你迟早要知道，裂缝的另一边站着一个父亲。",
    "book.deathwhisper.page2.title": "一 · 五个国家\n",
    "book.deathwhisper.page2": "很久以前，这片大陆上有五个国家。\n\n四个由法师执掌：御风的艾莉娅、育林的奥恩、掌火的伊格尼斯、镇山的泰拉。风在林间走，火在山下烧，四国各安其位。\n\n第五个国家在海与陆的交界，没有军队，只有一座座碑。那里的人管它叫彼岸之国。",
    "book.deathwhisper.page3.title": "二 · 莉珂丽丝\n",
    "book.deathwhisper.page3": "彼岸之国的君主是莉珂丽丝。她掌生死之力：让将死的人多留一口气，让已死的人体面地走。\n\n她不为谁延命，也不替谁改命。她只做一件事——把每个人送到该去的地方，再把名字留下来。\n\n那些年，四国的葬礼都要请她去。她走到哪里，哪里的哭声就会小一点。",
    "book.deathwhisper.page4.title": "三 · 忌惮\n",
    "book.deathwhisper.page4": "力量这东西，不怕它伤人，怕它不受控。\n\n莉珂丽丝能让垂死的人活过来，也能让活着的人睡下去。四法师坐在各自的王座上，越想越冷：今天她替谁延命，明天她替谁改命？\n\n他们开始谈论她。谈得越久，她越像一件必须处理掉的东西。",
    "book.deathwhisper.page5.title": "四 · 天灾\n",
    "book.deathwhisper.page5": "后来四国同时出了事。\n\n风之国连月飓风，林之国疫病顺着树根走，火之国的矿道烧了半年不灭，山之国半座山脉塌进深谷。\n\n四法师在各国的祭坛上说了同一句话：这是生死之力失了衡，是彼岸之国招来的天灾。\n\n没有人追问，为什么四场灾来得这样整齐。",
    "book.deathwhisper.page6.title": "五 · 三天三夜\n",
    "book.deathwhisper.page6": "塞拉恩是莉珂丽丝的父亲。他早年就退了位，把国家交到女儿手里，一个人在外游历，看山看海，不问政事。\n\n等他听到消息赶回彼岸之国，王城已经被四国的军队围住。\n\n莉珂丽丝一个人站在城墙上，已经守了三天三夜。她没让城破，也没让一个人白死。",
    "book.deathwhisper.page7.title": "六 · 封印\n",
    "book.deathwhisper.page7": "第四天，四法师一起动了手。\n\n他们知道杀不死她——生死之力护着她的命。于是他们做了一件更狠的事：各自燃尽自己的生命，把她的魂从活人的世界推出去，封进“生命对岸的地狱”。\n\n那里的门只进不出。史官劝过，贵族劝过，没人拦得住。\n\n封印落下时，整座王城安静得像一口井。",
    "book.deathwhisper.page8.title": "七 · 迟到\n",
    "book.deathwhisper.page8": "塞拉恩赶到时，只剩断墙。\n\n他站在封印的裂口前，喊她的名字，喊了三天，里面没有任何回应。\n\n他知道那个地方。灵魂到了生命对岸，就不再是灵魂，只是被世界退回来的东西——不会痛，不会记得，也再没有机会回来。",
    "book.deathwhisper.page9.title": "八 · 魂魔法\n",
    "book.deathwhisper.page9": "他没有留在废墟里哭完一辈子。\n\n他走遍五个国家，问遍每一座图书馆和每一间酒馆，最后从一个被逐出师门的老法师那里听到一件事：有一种魂魔法，与莉珂丽丝的生死魔法同宗同源。\n\n生死魔法送人过去，魂魔法能把人从那边拽回来。\n\n代价是：以千万灵魂为引，一笔一笔，填进那道门。",
    "book.deathwhisper.page10.title": "九 · 傀儡\n",
    "book.deathwhisper.page10": "他开始造傀儡。\n\n成千上万个。它们不杀人，只取魂——把人的灵魂从身体里抽出来，塞进小小的传送门，像往将灭的灯里添油。\n\n第一个被抽走记忆的人，后来成了村里的傻子。那时人们还以为，这只是荒原上多了一种怪物。",
    "book.deathwhisper.page11.title": "十 · 以魂为引\n",
    "book.deathwhisper.page11": "有了魂，他开始造别的。\n\n游魂射手——用战死弓手的魂捏成，射出的每一箭烧的都是别人的命；黑铠殓骸——他最后的近卫，自愿把魂铆进铠甲，王走到哪里，盾就举到哪里；骸骨翼龙——骑士团的坐骑，俯冲的指令刻在骨上，死了也没忘。\n\n这些东西没有名字，也不该有。它们只是他用来开门的手。",
    "book.deathwhisper.page12.title": "十一 · 荒原\n",
    "book.deathwhisper.page12": "门被磨穿的地方，成了死寂荒原。\n\n那里的沙叫悲怨沙，是被抽走名字的人沉成的。天地皆灰，连风到了那里都会迷路。村庄空着，炉火冷透，影子还保持着逃跑的方向。\n\n进去的人，要自己带光。",
    "book.deathwhisper.page13.title": "十二 · 四枚核心\n",
    "book.deathwhisper.page13": "四法师的生命燃尽之后，并没有立刻死。\n\n他们的封印在裂，他们的魂在散，散不掉的那一点，凝成了四枚核心——风、林、火、山。\n\n四国把核心藏进哨塔、废墟、地牢与雪原，既是不舍得丢，也是不敢丢。",
    "book.deathwhisper.page14.title": "十三 · 四凝之剑\n",
    "book.deathwhisper.page14": "四枚核心可以铸成一刃，是为四凝之剑。\n\n四法师当年用生命封住莉珂丽丝，如今他们烧剩的余烬也能伤到塞拉恩——这是他们欠下的债，迟了一千年才还。\n\n但他的命魂寄在魂匣里。匣不毁，剑再利，也只能让他倒下，不能让他死。",
    "book.deathwhisper.page15.title": "十四 · 诛王剑\n",
    "book.deathwhisper.page15": "彼岸之国还有一柄剑，插在王座后的石缝里，叫诛王剑。\n\n那是莉珂丽丝的佩剑，她守城那三天用的就是它。剑身记得她的手，也记得她倒下那一刻。\n\n它的致命一击能斩断魂匣的牵引。用它杀人，人就不会再回来。",
    "book.deathwhisper.page16.title": "十五 · 荒原的器物\n",
    "book.deathwhisper.page16": "荒原不产怜悯，只产残骸，以及用残骸活下去的办法。\n\n翼龙硬骨顺纹磨开，会得到一把很轻、却记得俯冲的刀；挥到极处，身体会跟着那道古老指令向前扑去。\n\n黑铠残片铆上铁，能压成盾；在落刃的最后一瞬举稳，魂火会顺着格挡的缝隙反咬回去。",
    "book.deathwhisper.page17.title": "十六 · 账\n",
    "book.deathwhisper.page17": "没人告诉过你这笔账，所以我写在最后。\n\n千万灵魂堆在门前，只为了换一个人回来。门还没全开，账已经快付清了。\n\n而莉珂丽丝就在门的另一边。她不会记得父亲，不会记得王城，也不会知道自己曾经是一个人。",
    "book.deathwhisper.page18.title": "十七 · 你的职责\n",
    "book.deathwhisper.page18": "你是被降生到这个世界的。\n\n不是来寻宝，不是来成王。你被送进来，只为一件事：阻止他。\n\n一个父亲用一千年的时间，把整个世界换成一个女儿的影子。你可以同情他，但你得先让门关上。\n\n带上刀、盾，和你还没交出去的判断。",

    # ---- 四核心 lore ----
    "item.deathwhisper.wind_core.story.1": "曾属风之国的女王艾莉娅。",
    "item.deathwhisper.wind_core.story.2": "她以一阵疾风卷走掠夺者的箭雨，",
    "item.deathwhisper.wind_core.story.3": "又将最后的呼吸封入这枚核心。",
    "item.deathwhisper.forest_core.story.1": "曾属林之国的君主奥恩。",
    "item.deathwhisper.forest_core.story.2": "他与藤蔓同生，听树叶低语，",
    "item.deathwhisper.forest_core.story.3": "沉睡时把生机凝成了这块翡翠。",
    "item.deathwhisper.fire_core.story.1": "曾属火之国的法师伊格尼斯。",
    "item.deathwhisper.fire_core.story.2": "他在幽暗矿道点燃不熄之火，",
    "item.deathwhisper.fire_core.story.3": "炽热心跳至今仍在核心中跳动。",
    "item.deathwhisper.mountain_core.story.1": "曾属山之国的守护者泰拉。",
    "item.deathwhisper.mountain_core.story.2": "她曾在崩落的城下以身挡下灾厄，",
    "item.deathwhisper.mountain_core.story.3": "不屈的意志化为这块坚石。",
    "item.deathwhisper.quad_condensation_sword.story.3": "唯有它，能斩断这场用千万灵魂换来的灾。",
    "item.deathwhisper.king_slayer_sword.lore": "它真正的主人，还在生命对岸等着。",

    # ---- 魂匣 ----
    "block.deathwhisper.soul_phylactery.desc": "藏着塞拉恩的命魂。匣不毁，他倒下后仍会借魂归来；手持诛王剑右键可将其当场斩碎。若他已被真正杀死，放下魂匣可将其重新唤回。",

    # ---- 成就 ----
    "advancements.deathwhisper.first_puppet.description": "缝线断了，掉出来的是半块旧布，和一句没说完的话。",
    "advancements.deathwhisper.four_cores.description": "风、林、火、山，四份燃尽的生命回到同一个人手里。",
    "advancements.deathwhisper.kill_boss.description": "王座空了。椅子上还留着一点体温，不是他的——她从来没被允许坐上去。",

    # ---- 结局 ----
    "deathwhisper.ending.line1": "……魂匣碎掉的声音，原来是这样。",
    "deathwhisper.ending.line2": "四法师把命烧进封印那天，我就已经没有回头路了。",
    "deathwhisper.ending.line3": "千万条灵魂换一个人。我知道这不公道，可我只剩这一条路。",
    "deathwhisper.ending.line4": "莉珂丽丝还在生命对岸。",
    "deathwhisper.ending.line5": "我答应过带她回家。看来，这句话我也要失信了。",
    "deathwhisper.ending.line6": "走吧。趁门还没听见她。",
}

en_new = {
    "book.deathwhisper.page1": "This book is not about monsters. It is about how a man turned himself into a calamity.\n\nSome of its earlier owners burned it halfway through; others walked into the night and never came back.\n\nI am the Keeper of Secrets of the Shore Kingdom, the last one who still remembers her. I copied this out again not to frighten you. The seal is cracking, and sooner or later you must know that a father stands on the other side of the break.",
    "book.deathwhisper.page2.title": "I · Five Kingdoms\n",
    "book.deathwhisper.page2": "Long ago this land held five kingdoms.\n\nFour were ruled by mages: Aelia of the Wind, Orn of the Grove, Ignis of the Furnace, and Terra of the Stone. Wind walked through the woods, fire burned beneath the mountain, and the four realms kept their places.\n\nThe fifth stood where sea meets land. It had no army, only rows of standing stones. People called it the Shore Kingdom.",
    "book.deathwhisper.page3.title": "II · Lycoris\n",
    "book.deathwhisper.page3": "The Shore Kingdom was ruled by Lycoris. She held the power of life and death: she could keep one breath longer in the dying, and let the dead leave with dignity.\n\nShe lengthened no life for a favourite and rewrote no fate for a price. She did one thing only - send each person where they belonged, and keep the name behind.\n\nIn those years every funeral in the four realms called for her. Wherever she went, the weeping grew a little quieter.",
    "book.deathwhisper.page4.title": "III · The Fear\n",
    "book.deathwhisper.page4": "Power is not feared for what it can hurt. It is feared for what it will not obey.\n\nLycoris could raise the dying and lay the living down. The four mages sat on their thrones and grew colder the longer they thought: whose life will she extend tomorrow, whose fate will she rewrite?\n\nThey began to talk about her. The longer they talked, the more she sounded like something that had to be dealt with.",
    "book.deathwhisper.page5.title": "IV · The Calamities\n",
    "book.deathwhisper.page5": "Then the four realms failed at once.\n\nStorms tore the Wind Kingdom for months; plague crawled along the roots of the Grove; the Furnace shafts burned half a year and would not go out; half a mountain range fell into the Stone Kingdom's deep valleys.\n\nAt every altar the four mages said the same thing: the balance of life and death had slipped, and the Shore Kingdom had brought the calamities.\n\nNo one asked why the four disasters had arrived so neatly together.",
    "book.deathwhisper.page6.title": "V · Three Days and Three Nights\n",
    "book.deathwhisper.page6": "Seran was Lycoris's father. He had stepped down long before, handed the kingdom to his daughter, and wandered the world alone - mountains, seas, no politics.\n\nBy the time the news reached him and he came back, four armies had ringed the capital.\n\nLycoris stood on the wall alone. She had held it for three days and three nights. She had not let it fall, and she had not spent a single life for nothing.",
    "book.deathwhisper.page7.title": "VI · The Seal\n",
    "book.deathwhisper.page7": "On the fourth day the four mages acted together.\n\nThey knew they could not kill her - the power of life and death guarded her own. So they did something crueller: each burned out their own life, pushed her soul out of the living world, and sealed her in the Hell Beyond Life.\n\nThe door there only opens inward. Chroniclers protested, nobles protested, and none of it stopped them.\n\nWhen the seal fell, the whole capital went as quiet as a well.",
    "book.deathwhisper.page8.title": "VII · Too Late\n",
    "book.deathwhisper.page8": "Seran arrived to broken walls.\n\nHe stood at the crack of the seal and called her name for three days. Nothing answered.\n\nHe knew that place. A soul that reaches the far shore is no longer a soul; it is something the world has thrown back - it does not hurt, does not remember, and does not get another chance.",
    "book.deathwhisper.page9.title": "VIII · Soulcraft\n",
    "book.deathwhisper.page9": "He did not stay in the ruins to weep out a lifetime.\n\nHe walked all five kingdoms, every library and every tavern, until an old mage cast out of his order told him one thing: there is a soulcraft that shares its root with Lycoris's power over life and death.\n\nThe power of life and death sends people across. Soulcraft can drag them back.\n\nThe price: ten million souls, paid into that door one by one.",
    "book.deathwhisper.page10.title": "IX · The Puppets\n",
    "book.deathwhisper.page10": "He began to build puppets.\n\nThousands of them. They do not kill; they harvest. They pull a soul out of a body and stuff it into a small portal, like oil into a lamp about to go out.\n\nThe first man drained of memory became the village idiot. Back then people still thought the waste had simply grown one more kind of monster.",
    "book.deathwhisper.page11.title": "X · Drawn by Souls\n",
    "book.deathwhisper.page11": "With souls at hand he made the rest.\n\nWraith archers, pinched out of dead bowmen - every arrow they loose burns someone else's life. Blackguard husks, his last household troops, who chose to rivet their souls into their armour: wherever the king walks, our shields are raised. Skeletal pterosaurs, the knight order's mounts, the command to dive carved into bone and remembered after death.\n\nThese things have no names, and should not. They are only his hands on the door.",
    "book.deathwhisper.page12.title": "XI · The Waste\n",
    "book.deathwhisper.page12": "Where the door wore through, the Silent Waste came to be.\n\nIts sand is Grief-Sand, the names of the drained settled into grains. Sky and earth are grey; even the wind loses its way. Villages stand empty, hearths cold, shadows still frozen in the direction of flight.\n\nWhoever enters must carry their own light.",
    "book.deathwhisper.page13.title": "XII · Four Cores\n",
    "book.deathwhisper.page13": "The four mages did not die when their lives burned out.\n\nThe seal was cracking, their souls were scattering, and what could not scatter condensed into four cores - wind, forest, fire and mountain.\n\nThe four realms hid them in watchtowers, ruins, dungeons and frozen plains: not willing to lose them, and not daring to.",
    "book.deathwhisper.page14.title": "XIII · Sword of Four\n",
    "book.deathwhisper.page14": "Four cores can be forged into one blade: the Sword of Four Condensations.\n\nThe four mages sealed Lycoris with their lives. Their embers can also wound Seran - a debt they owed, paid a thousand years late.\n\nBut his bound soul sits in a phylactery. While it stands, the sharpest blade can only bring him down, never finish him.",
    "book.deathwhisper.page15.title": "XIV · The Kingslayer\n",
    "book.deathwhisper.page15": "The Shore Kingdom had one more sword, standing in a crack behind the throne: the Kingslayer.\n\nIt was Lycoris's own blade. She held the wall with it for those three days. The steel remembers her hand, and it remembers the moment she fell.\n\nIts killing blow cuts the phylactery's pull. Kill with it, and no one comes back.",
    "book.deathwhisper.page16.title": "XV · Tools of the Waste\n",
    "book.deathwhisper.page16": "The waste gives no mercy, only wreckage, and ways to survive it.\n\nA pterosaur's hard bone, ground along the grain, makes a light blade that still remembers the dive; at the edge of a swing the body follows that old command and hurls itself forward.\n\nBlackguard plate riveted with iron becomes a shield. Raise it steady in the last instant before the blow, and soulfire bites back through the gap in the block.",
    "book.deathwhisper.page17.title": "XVI · The Debt\n",
    "book.deathwhisper.page17": "No one told you about this debt, so I write it last.\n\nTen million souls stacked before the door, all to bring one person back. The door is not fully open, and the account is nearly paid.\n\nAnd Lycoris is on the other side of it. She will not remember her father, or the capital, or that she was ever a person.",
    "book.deathwhisper.page18.title": "XVII · Your Duty\n",
    "book.deathwhisper.page18": "You were born into this world.\n\nNot to find treasure, not to take a crown. You were sent in for one thing: to stop him.\n\nA father spent a thousand years trading the whole world for the shadow of one daughter. You may pity him. Close the door first.\n\nTake your blade, your shield, and the judgment you have not yet handed over.",

    "item.deathwhisper.wind_core.story.1": "Once it belonged to Aelia, queen of the Wind Kingdom.",
    "item.deathwhisper.forest_core.story.1": "Once it belonged to Orn, lord of the Grove Kingdom.",
    "item.deathwhisper.fire_core.story.1": "Once it belonged to Ignis, mage of the Furnace Kingdom.",
    "item.deathwhisper.mountain_core.story.1": "Once it belonged to Terra, guardian of the Stone Kingdom.",
    "item.deathwhisper.mountain_core.story.2": "She stood against the calamity beneath the falling city,",
    "item.deathwhisper.quad_condensation_sword.story.3": "Only it can cut the calamity that ten million souls have paid for.",
    "item.deathwhisper.king_slayer_sword.lore": "Its true master is still waiting beyond life.",

    "block.deathwhisper.soul_phylactery.desc": "Holds Seran's bound soul. While it stands he borrows his way back from death; right-click it with the Kingslayer to shatter it. If he has truly been slain, placing the vessel down calls him back.",

    "advancements.deathwhisper.first_puppet.description": "The stitching gave way: half an old cloth, and a sentence never finished.",
    "advancements.deathwhisper.four_cores.description": "Wind, forest, fire, mountain - four spent lives back in one pair of hands.",
    "advancements.deathwhisper.kill_boss.description": "The throne is empty. A little warmth is left on the seat, and it is not his - she was never allowed to sit there.",

    "deathwhisper.ending.line1": "...So that is the sound a phylactery makes when it breaks.",
    "deathwhisper.ending.line2": "The day the four burned their lives into that seal, I had no road back.",
    "deathwhisper.ending.line3": "Ten million souls for one person. I know it was not just. It was the only road I had.",
    "deathwhisper.ending.line4": "Lycoris is still beyond life.",
    "deathwhisper.ending.line5": "I promised to bring her home. It seems I break that promise too.",
    "deathwhisper.ending.line6": "Go. Before the door hears her.",
}


def apply(path, updates):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    missing = [k for k in updates if k not in data]
    shutil.copy(path, path + ".v1.bak")
    data.update(updates)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")
    return missing, len(data)


zh_path = os.path.join(LANG_DIR, "zh_cn.json")
en_path = os.path.join(LANG_DIR, "en_us.json")

for p, u in ((zh_path, zh_new), (en_path, en_new)):
    m, n = apply(p, u)
    print(f"{os.path.basename(p)}: keys={n} missing={m}")

# 校验
for p in (zh_path, en_path):
    with open(p, encoding="utf-8") as f:
        json.load(f)
    print("json ok:", os.path.basename(p))

# 生成中文预览
md_lines = ["# 《亡语：死寂荒原》故事稿 v2", "", "## 设定骨架", "",
            "- 五国：风国（艾莉娅）、林国（奥恩）、火国（伊格尼斯）、山国（泰拉）、彼岸之国（莉珂丽丝）",
            "- 彼岸之国掌生死之力，负责安葬与引渡；四国忌惮其不受控",
            "- 四法师各在己国降灾，嫁祸彼岸之国；莉珂丽丝独守王城三天三夜",
            "- 四法师燃尽生命，将莉珂丽丝封入「生命对岸的地狱」；塞拉恩赶到已迟",
            "- 塞拉恩求得魂魔法（与生死魔法同源），代价千万灵魂；造傀儡吸魂、以魂造怪",
            "- 四法师余烬凝成四枚核心；四凝之剑可伤塞拉恩，诛王剑（莉珂丽丝佩剑）可斩魂匣牵引",
            "- 玩家降生唯一职责：阻止塞拉恩", "", "## 书页正文（zh_cn）", ""]

ZH_TITLES = [
    "序", "I · 五个国家", "II · 莉珂丽丝", "III · 忌惮", "IV · 天灾", "V · 三天三夜",
    "VI · 封印", "VII · 迟到", "VIII · 魂魔法", "IX · 傀儡", "X · 以魂为引", "XI · 荒原",
    "XII · 四枚核心", "XIII · 四凝之剑", "XIV · 诛王剑", "XV · 荒原的器物", "XVI · 账", "XVII · 你的职责",
]
for i in range(1, 19):
    key = f"book.deathwhisper.page{i}"
    body = zh_new.get(key, "")
    md_lines.append(f"### 第 {i} 页 · {ZH_TITLES[i-1]}")
    md_lines.append("")
    md_lines.append(body.replace("\n\n", "\n\n"))
    md_lines.append("")

md_lines += ["## 结局台词", ""] + [f"{i}. {zh_new[f'deathwhisper.ending.line{i}']}" for i in range(1, 7)] + [""]
md_lines += ["## 改动范围", "",
             "- `book.deathwhisper.page1–18` 与 `page2–18.title`：全量重写（中英同步）",
             "- 四核心 lore 首句、山之核心第二句、四凝之剑第 3 句、诛王剑 lore",
             "- 魂匣说明、自制傀儡/四遗/王座成就描述",
             "- `deathwhisper.ending.line1–6`",
             "- 未动：实体名、物品名、字幕、UI 提示、`deathwhisper.invasion.banner`（把名字，还给我）", ""]

md_path = os.path.join(BASE, "docs", "story_v2.md")
os.makedirs(os.path.dirname(md_path), exist_ok=True)
with open(md_path, "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(md_lines))

print("preview:", md_path, os.path.getsize(md_path), "bytes")
