import json
import os
import shutil

BASE = r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak"
LANG_DIR = os.path.join(BASE, "src", "main", "resources", "assets", "deathwhisper", "lang")

zh = {
    "book.deathwhisper.page1": "这卷书我抄了三遍，一遍比一遍短。\n\n删掉的部分，我另抄一册，埋在自己的名字底下。\n\n他们叫我守秘人。城中央那道裂，宽不过一掌。",

    "book.deathwhisper.page2.title": "一 · 五国\n",
    "book.deathwhisper.page2": "最早的时候，这片土地上有五个国家，像五根柱子撑着一间屋子。\n\n四根是法师的：艾莉娅管风，奥恩管林，伊格尼斯管火，泰拉管石头。风从她的塔顶过，火在他的矿脉底下烧，林和山各自沉默。\n\n第五根在海边。那地方不产粮，也不养兵，只有碑。石匠在碑上刻名字，刻满一面换一面，一千年没刻完。人们叫它彼岸之国。",

    "book.deathwhisper.page3.title": "二 · 莉珂丽丝\n",
    "book.deathwhisper.page3": "彼岸之国的君主是莉珂丽丝。\n\n她的权柄落在人咽气那一刻：手掌按住胸口，能多留半口气；指节叩一下碑，魂就走了。四国的葬礼都送到她这里，因为她收得干净，名字也不丢。\n\n有人说她冷。她的城里确实没有哭声。四国的送葬队伍在门外排到海边，等她把名字刻完。",

    "book.deathwhisper.page4.title": "三 · 忌惮\n",
    "book.deathwhisper.page4": "四法师起初并不恨她。\n\n忌惮是从账本上来的。风之国算城池，林之国算人口，火之国算粮，山之国算岁月。算到最后一栏，都绕不开她——她一个手势，这些数字就白算了。\n\n王座上的四个人平日很少见面。那一年他们见了很多次，每一次都比上一次坐得更久。",

    "book.deathwhisper.page5.title": "四 · 天灾\n",
    "book.deathwhisper.page5": "然后四国一起出事。\n\n风之国连刮四十天风，麦子全趴在地里；林之国的疫从老根往上爬，树还站着，人先烂了；火之国的矿井烧了半年，井口的石头红得像刚出炉；山之国塌了半座山脉，两个谷地被埋成平地。\n\n祭坛上，四法师的话一字不差：生死失了衡，彼岸之国招的灾。\n\n民间的怨声比风走得快。有人砸了碑，有人把死人抬到她城门口，问她还敢不敢收。",

    "book.deathwhisper.page6.title": "五 · 三天三夜\n",
    "book.deathwhisper.page6": "塞拉恩在极北看雪。\n\n他退位退得干净：玉玺交给女儿，朝服叠好留在柜子里，走的时候只带一匹马、一袋盐。传信的人跑死了三匹，话只有一句——王城被围了。\n\n他赶回来的时候，城墙上的旗换了三面，都是破的。莉珂丽丝站在最高的那面旗下，甲上有血，是别人的。\n\n她已经守了三天三夜。城没破。",

    "book.deathwhisper.page7.title": "六 · 封印\n",
    "book.deathwhisper.page7": "第四天，四法师动了手。\n\n他们杀不死她。生死之力护着她的命，刀砍进去，伤口自己合上。他们从一开始就没打算杀她。\n\n四个人各站城的一角，把命烧了。火光很静，没有一点声音。她的魂被从活人的世界推出去，落进“生命对岸的地狱”。\n\n那里的门只往里去。史官跪在城下喊，喊到嗓子出血，没有人回头看他们一眼。",

    "book.deathwhisper.page8.title": "七 · 迟到\n",
    "book.deathwhisper.page8": "塞拉恩到的时候，城门开着。\n\n他一路走进去，没有人拦。墙是热的，石缝里还有烟。王座还立着，她不在上面。\n\n城中央裂了一道缝，宽不过一掌，黑得看不见底。他跪下去，把手伸进缝里，喊她的名字，喊了三天。\n\n第四天他站起来，走了。他知道那个地方：去那儿的人不会痛，不会老，也不记得自己是谁。没有归途。",

    "book.deathwhisper.page9.title": "八 · 魂术\n",
    "book.deathwhisper.page9": "他没有留在废墟里等死。\n\n此后十七年，他走过五国每一座城，问过每一个还活着的老法师。有人当他是疯子，把他赶出去；有人给他一碗水，让他在柴房睡一夜。\n\n最后是一个被逐出师门的人告诉他的：生死之力把人送过去，另有一门同源的术，能把手伸到那边。\n\n术要引子。千万条魂，一条一条往里填，门才肯开一条缝。",

    "book.deathwhisper.page10.title": "九 · 傀儡\n",
    "book.deathwhisper.page10": "第一批傀儡是他自己缝的。\n\n旧布、麻线，两根骨头做撑。它们不会说话，走起来沙沙响，见了活人就扑上去，从嘴里把魂抽出来，塞进一扇小门。\n\n头一个被抽空的是个赶车的。他后来回了村，什么也不记得，坐在磨盘边上笑。村里人说他傻了。\n\n那时还没人想到，这种东西会越来越多，多到夜里不敢出门。",

    "book.deathwhisper.page11.title": "十 · 以魂为引\n",
    "book.deathwhisper.page11": "魂攒够了，他开始捏别的。\n\n弓手的魂最好使。捏出来的射手还记得怎么开弓，箭上带着别人的命，一箭射空两个人。近卫的魂最硬——他让它们把魂铆进铠甲，铠甲立着，人就立着，王走到哪里，盾就举到哪里。\n\n翼龙是骑士团的坐骑。他挖出它们的骨头，把俯冲那道口令刻回去。骨头记得，死了一千年也记得。",

    "book.deathwhisper.page12.title": "十一 · 荒原\n",
    "book.deathwhisper.page12": "门被磨穿的地方，成了荒原。\n\n沙是灰的。抓一把，细得像磨过的骨。底下埋着被抽空的人，名字沉在沙里，风一吹就翻上来一点。\n\n村庄空着，炉子冷透。有一间屋里还摆着四副碗筷，影子落在墙上，保持着往外跑的样子。\n\n进去的人，要自己带光。",

    "book.deathwhisper.page13.title": "十二 · 四核\n",
    "book.deathwhisper.page13": "四法师烧完命，没有当场倒下。\n\n封印在裂，他们的魂四处散。散不干净的，凝成四块东西：风、林、火、山。四国把它们收走，藏进塔顶、树根、矿底和雪线以上。\n\n藏起来，一半是舍不得。另一半是不敢再让它们聚在一处。",

    "book.deathwhisper.page14.title": "十三 · 四凝之剑\n",
    "book.deathwhisper.page14": "四块东西能铸成一柄剑。\n\n铸剑的是四国的铁匠，炉子烧了七天，谁也没敢用第四国的炭。剑成那天，四国都说这是自己的东西。\n\n它能伤到塞拉恩。他拿命换来的东西，怕的正是别人烧掉的命。\n\n可他把命魂寄在匣里。匣不碎，剑只能让他躺下。",

    "book.deathwhisper.page15.title": "十四 · 诛王剑\n",
    "book.deathwhisper.page15": "彼岸之国的王座后面，石缝里插着一柄剑。\n\n莉珂丽丝守城那三天用的就是它。剑柄上缠的绳早断了，剩下半截，颜色像干了的血。\n\n四国的人都拔过，拔不动。\n\n这一剑落下去，能斩断匣里的牵引。用它杀的人，不会再回来。",

    "book.deathwhisper.page16.title": "十五 · 荒原的器物\n",
    "book.deathwhisper.page16": "荒原不产粮食，只产骨头，和用骨头活命的法子。\n\n翼龙的硬骨顺着纹磨开，磨出一把很轻的刀。挥到尽头，手会自己往前送——那是骑手刻在骨上的老口令。\n\n黑铠的残片铆上铁，压成一面盾。落刃那一瞬举稳了，魂火会顺着缝反咬回去，咬得很深。",

    "book.deathwhisper.page17.title": "十六 · 账\n",
    "book.deathwhisper.page17": "这笔账，四国的史书里没有。\n\n千万条魂堆在门前，换一个人。门还没全开，账快付清了。荒原上每一粒沙，都是账上的一笔。\n\n莉珂丽丝在门的那一边。她不痛，不老，不记得父亲，也不记得自己曾经是个人。\n\n她只是还在那里。",

    "book.deathwhisper.page18.title": "十七 · 你的职责\n",
    "book.deathwhisper.page18": "你出生那天，这本书就在你的包里。\n\n没有人为你解释过。现在我说：你被送到这里，只为一件——在他把门完全推开之前，杀了他。\n\n他这一千年只做了一件事：把整个世界换成一个人的影子。你可以恨他，也可以可怜他。手别停。\n\n刀在左边，盾在右边。路往西，风从荒原来。",

    "item.deathwhisper.wind_core.story.1": "曾属风国女王艾莉娅。",
    "item.deathwhisper.wind_core.story.2": "她以一阵疾风卷走掠夺者的箭雨，",
    "item.deathwhisper.wind_core.story.3": "把最后一口气封进了这枚核心。",
    "item.deathwhisper.forest_core.story.1": "曾属林国君主奥恩。",
    "item.deathwhisper.forest_core.story.2": "他与藤蔓同生，听树叶低语，",
    "item.deathwhisper.forest_core.story.3": "睡着的时候把生机凝成了这块翡翠。",
    "item.deathwhisper.fire_core.story.1": "曾属火国法师伊格尼斯。",
    "item.deathwhisper.fire_core.story.2": "他在幽暗矿道里点起不熄的火，",
    "item.deathwhisper.fire_core.story.3": "心跳至今还在核心深处烧着。",
    "item.deathwhisper.mountain_core.story.1": "曾属山国守护者泰拉。",
    "item.deathwhisper.mountain_core.story.2": "她曾在崩落的城下以身挡灾，",
    "item.deathwhisper.mountain_core.story.3": "不肯弯的那口气，成了这块石头。",
    "item.deathwhisper.quad_condensation_sword.story.3": "只这一柄，能割开他烧命换来的东西。",
    "item.deathwhisper.king_slayer_sword.lore": "它的主人，还在门那边。",

    "block.deathwhisper.soul_phylactery.desc": "藏着塞拉恩的命魂。匣不毁，他倒下后仍会借魂归来；手持诛王剑右键可将其当场斩碎。若他已被真正杀死，放下魂匣可将其重新唤回。",

    "advancements.deathwhisper.first_puppet.description": "缝线断了，里面是空的。",
    "advancements.deathwhisper.four_cores.description": "风、林、火、山。四个人烧剩的东西，现在都在你手里。",
    "advancements.deathwhisper.kill_boss.description": "王座空了。座位是凉的，从来没有人被允许坐上去。",

    "deathwhisper.ending.line1": "……原来是这个声音。",
    "deathwhisper.ending.line2": "那年他们烧命封城，我在极北看雪。",
    "deathwhisper.ending.line3": "千万条魂换她一个。这笔账，我算不过来。",
    "deathwhisper.ending.line4": "她还在那边。",
    "deathwhisper.ending.line5": "我答应过带她回家。这句话说了十七年，说到死。",
    "deathwhisper.ending.line6": "走吧。门要开了。",
}

en = {
    "book.deathwhisper.page1": "I have copied this book three times, each copy shorter than the last.\n\nWhat I cut out I copied into a second book and buried under my own name.\n\nThey call me the Keeper of Secrets. In the middle of the city there is a crack, no wider than a hand.",

    "book.deathwhisper.page2.title": "I · Five Kingdoms\n",
    "book.deathwhisper.page2": "In the beginning this land held five kingdoms, five pillars under one roof.\n\nFour of the pillars belonged to mages: Aelia kept the wind, Orn the groves, Ignis the fire, Terra the stone. Wind crossed her tower tops, fire burned beneath his shafts, wood and mountain kept to themselves.\n\nThe fifth pillar stood by the sea. That country grew no grain and kept no soldiers. It had only stones. Masons cut names into them, filled one face and turned to the next, and in a thousand years they never ran out of names. People called it the Shore Kingdom.",

    "book.deathwhisper.page3.title": "II · Lycoris\n",
    "book.deathwhisper.page3": "The Shore Kingdom belonged to Lycoris.\n\nHer power fell on the moment a person stops breathing: a palm on the chest could hold half a breath a little longer; a knuckle against a stone, and the soul went. All four realms sent their funerals to her, because she took them clean and never lost the name.\n\nSome said she was cold. There was no weeping in her city. The funeral trains of four realms queued outside the gate, all the way to the sea, waiting for her to finish the names.",

    "book.deathwhisper.page4.title": "III · The Reckoning\n",
    "book.deathwhisper.page4": "At first the four mages did not hate her.\n\nFear came out of the ledgers. The Wind Kingdom counted cities, the Grove counted people, the Furnace counted grain, the Stone counted years. At the bottom of every column stood the same obstacle: one gesture of hers, and the numbers had to be counted again.\n\nThe four of them rarely met in those days. In that year they met often, and each time they sat longer than the last.",

    "book.deathwhisper.page5.title": "IV · The Calamities\n",
    "book.deathwhisper.page5": "Then the four realms broke at once.\n\nForty days of wind flattened the wheat in the Wind Kingdom. Plague climbed the old roots of the Grove; the trees stood, the people rotted. The Furnace shafts burned for half a year, and the stones at the pit mouth glowed like fresh iron. Half a mountain range fell in the Stone Kingdom and buried two valleys flat.\n\nAt the altars the four mages said the same words, word for word: the balance of life and death had slipped, and the Shore Kingdom had called the calamities down.\n\nThe grievance travelled faster than the wind. Men smashed the stones. Men carried their dead to her gate and asked whether she still dared to take them.",

    "book.deathwhisper.page6.title": "V · Three Days and Three Nights\n",
    "book.deathwhisper.page6": "Seran was in the far north, watching snow.\n\nHe had abdicated cleanly: the seal to his daughter, the court robes folded in a cupboard, and a horse and a bag of salt for the road. Three messengers rode horses to death to reach him. Their message was one sentence. The capital is surrounded.\n\nWhen he got back, three of the banners on the wall had been replaced, all of them torn. Lycoris stood under the tallest one. There was blood on her armour, and none of it was hers.\n\nShe had held the wall for three days and three nights. The city had not fallen.",

    "book.deathwhisper.page7.title": "VI · The Seal\n",
    "book.deathwhisper.page7": "On the fourth day the four mages moved.\n\nThey could not kill her. The power of life and death closed her wounds as the blade opened them. They had never intended to kill her.\n\nThe four of them stood at four corners of the city and burned their lives. The fire made no sound. Her soul was pushed out of the living world and fell into the Hell Beyond Life.\n\nThe door there opens one way. Chroniclers knelt at the wall and shouted until their throats bled. Nobody looked back at them.",

    "book.deathwhisper.page8.title": "VII · Too Late\n",
    "book.deathwhisper.page8": "The gates were open when Seran arrived.\n\nHe walked in. Nobody stopped him. The walls were warm. Smoke still came out of the joints. The throne was standing, and she was not on it.\n\nA crack ran through the middle of the courtyard, no wider than a hand, and black to the bottom. He knelt, put his hand into it, and called her name for three days.\n\nOn the fourth day he stood up and left. He knew that place. Those who go there do not hurt, do not age, and do not remember who they were. There is no road back.",

    "book.deathwhisper.page9.title": "VIII · Soulcraft\n",
    "book.deathwhisper.page9": "He did not stay in the ruins waiting to die.\n\nFor seventeen years he walked every city in the five realms and questioned every old mage still breathing. Some took him for a madman and drove him out. Some gave him a bowl of water and a night in the wood shed.\n\nThe last answer came from a man cast out of his order: the power of life and death sends people across. There is a sister craft that puts a hand on the other side.\n\nThe craft needs fuel. Ten million souls, fed in one at a time, before the door will open a finger's width.",

    "book.deathwhisper.page10.title": "IX · The Puppets\n",
    "book.deathwhisper.page10": "He sewed the first puppets himself.\n\nOld cloth, hemp thread, two bones for a frame. They could not speak. They rustled when they walked. They fell on the living, pulled the soul out through the mouth, and put it into a small door.\n\nThe first man emptied was a carter. He went home afterwards and remembered nothing; he sat by the millstone and smiled. The village said he had gone simple.\n\nNo one yet guessed that such things would multiply until people stopped going out after dark.",

    "book.deathwhisper.page11.title": "X · Drawn by Souls\n",
    "book.deathwhisper.page11": "When he had enough souls, he made the rest.\n\nArchers were the easiest. A dead bowman still knew how to draw; the arrow carried someone else's life, and one shot emptied two. The household guard were the hardest. He riveted their souls into their armour, and while the armour stood, they stood: wherever the king walks, our shields are raised.\n\nThe pterosaurs had been the knight order's mounts. He dug out their bones and carved the old command to dive back in. Bone remembers. A thousand years dead, and bone remembers.",

    "book.deathwhisper.page12.title": "XI · The Waste\n",
    "book.deathwhisper.page12": "Where the door wore through, the waste began.\n\nIts sand is grey. Take a handful and it runs fine as ground bone. The emptied are buried under it, their names sunk into the grains, and the wind turns a little of them up with every gust.\n\nThe villages are empty and the hearths are cold. In one house four bowls still sit on the table, and the shadows on the wall are still running for the door.\n\nWhoever goes in must bring their own light.",

    "book.deathwhisper.page13.title": "XII · Four Cores\n",
    "book.deathwhisper.page13": "The four mages did not fall when their lives burned out.\n\nThe seal was cracking and their souls were scattering. What would not scatter condensed into four things: wind, forest, fire, stone. The four realms took them away and hid them in tower tops, under roots, at the bottom of shafts and above the snow line.\n\nHalf of it was that they could not bear to lose them. The other half was that they did not dare let them stand together again.",

    "book.deathwhisper.page14.title": "XIII · The Sword of Four\n",
    "book.deathwhisper.page14": "Four things can be forged into one blade.\n\nThe smiths of four realms worked the furnace for seven days, and none of them dared use another realm's coal. On the day it was finished, each of the four claimed it as their own.\n\nIt can wound Seran. What he bought with his life fears what others burned away.\n\nBut his name-soul sits in a vessel. Until that vessel breaks, the blade can only lay him down.",

    "book.deathwhisper.page15.title": "XIV · The Kingslayer\n",
    "book.deathwhisper.page15": "Behind the throne of the Shore Kingdom, a sword stands in a crack of stone.\n\nLycoris held the wall with it for those three days. The cord on the grip snapped long ago; half of it remains, the colour of dried blood.\n\nMen from all four realms have pulled at it. It does not come out.\n\nOne blow from that edge cuts the pull of the vessel. Whoever it kills does not come back.",

    "book.deathwhisper.page16.title": "XV · Tools of the Waste\n",
    "book.deathwhisper.page16": "The waste grows no grain. It grows bone, and ways to live on bone.\n\nA pterosaur's hard bone, ground along the grain, makes a light blade. At the end of a swing the hand goes forward by itself - an old command carved into the bone by a rider.\n\nBlackguard plate, riveted onto iron, presses into a shield. Hold it steady in the last instant before the blow lands, and soulfire bites back through the seam. It bites deep.",

    "book.deathwhisper.page17.title": "XVI · The Debt\n",
    "book.deathwhisper.page17": "This debt is in no chronicle of the four realms.\n\nTen million souls piled before the door, for one person. The door is not fully open, and the account is nearly settled. Every grain in the waste is an entry in it.\n\nLycoris is on the other side. She does not hurt, does not age, does not remember her father, and does not remember being a person.\n\nShe is simply still there.",

    "book.deathwhisper.page18.title": "XVII · Your Duty\n",
    "book.deathwhisper.page18": "On the day you were born, this book was already in your pack.\n\nNobody explained it to you. I will. You were sent here for one thing: kill him before he pushes the door all the way open.\n\nFor a thousand years he has done one thing: traded the whole world for one person's shadow. You may hate him. You may pity him. Do not stop your hand.\n\nBlade on the left, shield on the right. The road runs west, and the wind comes off the waste.",

    "item.deathwhisper.wind_core.story.1": "Once it belonged to Aelia, queen of the Wind Kingdom.",
    "item.deathwhisper.wind_core.story.3": "and sealed her last breath inside it.",
    "item.deathwhisper.forest_core.story.1": "Once it belonged to Orn, lord of the Grove Kingdom.",
    "item.deathwhisper.forest_core.story.3": "and in his sleep he condensed life into this emerald.",
    "item.deathwhisper.fire_core.story.1": "Once it belonged to Ignis, mage of the Furnace Kingdom.",
    "item.deathwhisper.fire_core.story.3": "and its heartbeat still burns deep inside.",
    "item.deathwhisper.mountain_core.story.1": "Once it belonged to Terra, guardian of the Stone Kingdom.",
    "item.deathwhisper.mountain_core.story.2": "She stood against the calamity beneath the falling city,",
    "item.deathwhisper.mountain_core.story.3": "and the breath she would not bend became this stone.",
    "item.deathwhisper.quad_condensation_sword.story.3": "Only this edge can cut what he bought with his life.",
    "item.deathwhisper.king_slayer_sword.lore": "Its owner is still on the other side of the door.",

    "block.deathwhisper.soul_phylactery.desc": "Holds Seran's bound soul. While it stands he borrows his way back from death; right-click it with the Kingslayer to shatter it. If he has truly been slain, placing the vessel down calls him back.",

    "advancements.deathwhisper.first_puppet.description": "The stitching gave way. There was nothing inside.",
    "advancements.deathwhisper.four_cores.description": "Wind, forest, fire, stone. Four men burned down to this, and now it is in your hands.",
    "advancements.deathwhisper.kill_boss.description": "The throne is empty. The seat is cold. No one was ever allowed to sit in it.",

    "deathwhisper.ending.line1": "...So that is what it sounds like.",
    "deathwhisper.ending.line2": "The year they burned their lives into that city, I was in the far north, watching snow.",
    "deathwhisper.ending.line3": "Ten million souls for one of her. I cannot make the sum come out.",
    "deathwhisper.ending.line4": "She is still over there.",
    "deathwhisper.ending.line5": "I promised to bring her home. I said it for seventeen years. I say it now, dying.",
    "deathwhisper.ending.line6": "Go. The door is opening.",
}


def apply(path, updates):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    missing = [k for k in updates if k not in data]
    shutil.copy(path, path + ".v2.bak")
    data.update(updates)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")
    return missing, len(data)


for name, upd in (("zh_cn.json", zh), ("en_us.json", en)):
    p = os.path.join(LANG_DIR, name)
    m, n = apply(p, upd)
    print(f"{name}: keys={n} missing={m}")
    with open(p, encoding="utf-8") as f:
        json.load(f)
    print("json ok:", name)

TITLES = [
    "序", "一 · 五国", "二 · 莉珂丽丝", "三 · 忌惮", "四 · 天灾", "五 · 三天三夜",
    "六 · 封印", "七 · 迟到", "八 · 魂术", "九 · 傀儡", "十 · 以魂为引", "十一 · 荒原",
    "十二 · 四核", "十三 · 四凝之剑", "十四 · 诛王剑", "十五 · 荒原的器物", "十六 · 账", "十七 · 你的职责",
]

lines = ["# 《亡语：死寂荒原》故事稿", "", "> 第二版：按用户梗概重写，去掉格言腔与总结句，改用具体物象与冷叙述。", "", "## 设定骨架", "",
         "- 五国：风（艾莉娅）、林（奥恩）、火（伊格尼斯）、山（泰拉）、彼岸之国（莉珂丽丝）", 
         "- 莉珂丽丝掌生死之力，收葬、留名；四国忌惮其不受控", 
         "- 四法师各在己国降灾，嫁祸彼岸之国；莉珂丽丝独守王城三天三夜", 
         "- 四法师燃尽生命，把她封入「生命对岸的地狱」；塞拉恩迟到，只剩断墙与裂口", 
         "- 塞拉恩求得同源魂术，代价千万灵魂；十七年间造傀儡吸魂、以魂造怪", 
         "- 四法师余烬凝成四核，四凝之剑可伤他；诛王剑为莉珂丽丝佩剑，可斩魂匣牵引", 
         "- 玩家降生唯一职责：在他推开门之前杀了他", "", "## 书页全文", ""]

for i in range(1, 19):
    body = zh[f"book.deathwhisper.page{i}"]
    lines.append(f"### 第 {i} 页 · {TITLES[i-1]}")
    lines.append("")
    lines.append(body)
    lines.append("")

lines += ["## 结局台词", ""]
lines += [f"{i}. {zh[f'deathwhisper.ending.line{i}']}" for i in range(1, 7)]
lines += ["", "## 本版改动要点", "",
          "- 扉页改为史官口吻，交代“抄了三遍、每遍更短”，删掉原版直白的封印警告",
          "- 各国灾情写到具体数字与物象（四十天风、半年矿火、两个谷地被埋平）",
          "- 封印段取消“更狠的事”“安静得像一口井”这类比喻式定调，改成动作与声音细节",
          "- 傀儡段补“第一批是他自己缝的”“旧布麻线两根骨头”，落地到手工质感",
          "- 荒原段改用四副碗筷与墙上影子，代替抽象的“影子保持逃跑方向”",
          "- 结局六句全部改为第一人称短句，去掉“不公道/只剩这一条路”的说明腔", ""]

md_path = os.path.join(BASE, "docs", "story_v2.md")
with open(md_path, "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(lines))
print("preview:", md_path, os.path.getsize(md_path), "bytes")
