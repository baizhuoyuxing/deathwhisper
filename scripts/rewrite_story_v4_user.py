# -*- coding: utf-8 -*-
"""把用户《设定骨架.docx》的 16 页正文原样写入 lang，并补齐英文。
中文不做改写，仅修两处明显笔误（见 FIX_NOTES）。
"""
import json, os, shutil, io

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "deathwhisper", "lang")

FIX_NOTES = [
    "page5: 数以万计的无辜人民瘾天灾而死 -> 因天灾而死（明显笔误）",
    "page16: 我只是有个遵守秘密的人 -> 我只是个守秘密的人（语句不成句）",
]

ZH = {
1: "这卷书我抄了三遍，一遍比一遍短。\n\n他们叫我守秘人。",

2: "这片土地上有五个国家，艾莉娅掌管飓风之国，奥恩掌管森林之国，伊格尼斯掌管烈火之国，泰拉掌管土地之国。他们都是赫赫有名的法师。\n\n第五个国家在海的对岸。据说在四大国建立前就已经存在，那地方很安静，没有人知道那个地方究竟有没有人居住，只知道有石匠在城堡下的山上刻下名字，那都是逝去之人的名字。人们叫它彼岸之国。",

3: "彼岸之国的君主是莉珂丽丝。\n\n她掌握的生死魔法世间只有两个人能使用，她和她的父亲。但她的父亲早年退位，将自己的魔法封印，国家的一切都交给了她来打理。因为生死魔法的缘故，他们是不死的，所以没人知道他们活了多久。",

4: "五大国家原本一直都和平相处。\n\n直到有一天，莉珂丽丝走出了彼岸之国，四处寻找将死的必死之人，以他们想要的方式提前将他们的生命结束。\n\n四法师见识到了她能力的恐怖之处：只需要抬抬手，不管是谁的灵魂都可以取走。\n\n事实上，莉珂丽丝是一位仁慈的君主，她见过太多的死亡，她也不想看见灵魂痛苦的形状。可身居高位又掌握着这种掌控生死的力量，本就不该仁慈。",

5: "四国的首领做出了一个疯狂的决定。\n\n在莉珂丽丝回到彼岸之国后，四大国爆发了瘟疫天灾，数以万计的无辜人民因天灾而死，饿殍遍野。\n\n此等惨状，纵是掌管死亡的君主都忍不住落泪。\n\n四法师将天灾之罪名赐予了掌管生死的人，毕竟死亡的力量并非一般人所能控制。\n\n莉珂丽丝想告诉大家此事并非她所为，但无人相信。",

6: "于是，四大国集结了军队，将彼岸之国的退路彻底封死，他们不是要让她谢罪，而是这个世界容不下“异类”。\n\n生死需要有人引渡，塞拉恩早已退位，如今只有莉珂丽丝一人可以指引亡魂往生，而死去的灵魂也是可以说话的。\n\n莉珂丽丝指引冤死的灵魂为她辩解，四法师向众人诡辩，这场“战争”持续了三天三夜。",

7: "第四天，四法师先动了手。\n\n但他们杀不死她。掌握生死的人本身就不会死亡，如今已走到这一步，她也不得不还手，这无疑让众人更加坚信，天灾就是她所为。\n\n死亡的力量是绝对的，四法师的能力怎可能比得上千年不死的修炼之人，于是他们动用了世界上鲜有人知的禁忌魔法：以燃烧四人生命为代价，将莉珂丽丝的灵魂驱逐到生命彼岸的地狱。",

8: "等塞拉恩赶到的时候，一切都已经来不及了。\n\n莉珂丽丝的灵魂已经被拘禁，就算是能引渡亡灵的人也无法将她带回来，因为她还活着，只是没有了肉身，灵魂在生命彼岸的地狱内会遭受无尽的折磨。\n\n再懊恼又有什么用呢？罪魁祸首的灵魂燃烧殆尽，但仅存的一缕残魂也能在百年内重生。于是塞拉恩疯了。他也以生命为代价，解开了自己封印的魔法，将四法师的残魂封在城堡内，他们永世不得往生。至于那些军队和普通人，无一幸免。但他的做法触犯了平衡，塞拉恩将会在一千年后真正的死去。",

9: "此后百年，他查阅了各种书籍，在世界上寻找了无数的法师，没人知晓彼岸的地狱究竟该怎么前往，没人知道如何让灵魂归家。\n\n有一天，一个自称守门人的法师找到了他，守门人告诉塞拉恩他有办法让莉珂丽丝回家。\n\n塞拉恩起初并不相信，直到守门人向他展示了他如何将在地狱中受尽折磨的灵魂带回这个世界，他才看到了希望。",

10: "守门人说，生死魔法与魂魔法同宗同源，但只有魂魔法可以将地狱中的灵魂带回现世。\n\n可凡事都有代价，更何况是关于灵魂的交易。如果只是普通人，那就只需一个灵魂作为交换，但莉珂丽丝不一样，她是掌握生死的君主，世间无数的灵魂都需要她来引渡，想要做交换，那就需要成千上万个灵魂才能救她回家。\n\n塞拉恩犹豫了。以前的他也是仁慈的君王，他不得不考虑这一切是否值得，但他作为父亲，更无法眼睁睁看着自己的女儿因如此荒谬的事再受尽折磨。\n\n他学习了魂魔法，并在五十年内就已经掌握完全。",

11: "距离莉珂丽丝身死已经过去了数百年，世间几乎已经无人知道彼岸之国是否还真的存在，但四法师封印莉珂丽丝的故事在民间流传，人们奉四法师为救世英雄。\n\n塞拉恩听到了传颂四大传奇的歌谣，听到了众人指责莉珂丽丝的作为，他愤怒了。\n\n一夜之间，四国之内数个村庄凭空消失，没有人知道那些人去哪了，但每当深夜，海的对岸总有哀嚎传来。",

12: "塞拉恩将这些愚昧之人的灵魂做成了傀儡，这本是魂魔法无法做到的，但他将生死魔法融入其中，就可以改变灵魂的形状。\n\n守门人告诉他，让这些傀儡去掠取灵魂吧！不出百年，莉珂丽丝将重回人间！\n\n冤死的灵魂占满了彼岸之国的位置，原本安静的国度，如今变得嘈杂。他们的灵魂融入进了彼岸之国的各个角落，诞生了许多不可名状的怪物，这让彼岸之国变得更加可怖。\n\n彼岸之国的边界离地狱大门越来越近。",

13: "日复一日的掠取和杀戮让塞拉恩逐渐迷失自己的本心，在他的记忆里，他还记得自己要救自己的女儿回来，但野心已经慢慢站上高位，他从一个仁慈的君王变成了杀戮机器，他要释放地狱所有的灵魂，征战世界。\n\n这一切都被莉珂丽丝看在眼里，她知道现在的人已经无法阻止他了，他的父亲想要的是整个世界为她陪葬。",

14: "四法师的残魂逃了出来。\n\n他们目睹了一切，深知自己犯下了多大的错误，于是借用魔法的权柄短暂见到了莉珂丽丝，向其询问阻止塞拉恩的方法。但莉珂丽丝也无能为力，毕竟自己的父亲比自己强上数倍，世间已没有他的对手。\n\n塞拉恩用魂魔法看到了他们的对话，于是强行将四法师的灵魂封印在他们已经死去的躯壳内，任由他摆布。\n\n在生命的最后一刻，四法师用自己一半的残魂凝结成象征自己本心的核心，只有击败死去的他们才能获得他们所掌控的力量。",

15: "莉珂丽丝见证了四法师最后的遗志。\n\n她燃尽自己最后的一丝魔法，打造了最终的兵器：诛王剑。只有这把剑可以斩断彼岸之国和地狱的桥梁，斩断自己和父亲的羁绊，她是仁慈的君主，不愿意看到世间生灵涂炭。\n\n她将剑藏在了守门人的身上，守门人没有发现。",

16: "你是莉珂丽丝在地狱最深处发现的灵魂，或许在你身上具有打败塞拉恩的力量。\n\n你是这片大陆最后的希望，拿起武器吧！\n\n风会指引你的道路，林会为你遮蔽风雨，火会赐予你绝对的勇气，山会给予你坚实的体魄。\n\n只有阻止塞拉恩的计划，你才能活下去。\n\n至于我，我不重要，我只是个守秘密的人。",
}

EN = {
1: "I have copied this book three times. Each copy came out shorter than the last.\n\nThey call me the Keeper.",

2: "Five nations stand on this land. Aelia rules the storm; Orn rules the forest; Ignis rules the flame; Terra rules the stone. Every one of them a mage of great name.\n\nThe fifth lies across the sea. They say it stood before the other four were founded. It is a quiet place. No one knows whether anyone lives there at all — only that masons carved names into the hill beneath the castle, and every name was a name of the dead. People call it the Land Beyond.",

3: "Lycoris is its sovereign.\n\nOnly two in this world can wield the magic of life and death: she and her father. He abdicated long ago and sealed his own power away, and left the whole country in her keeping. That magic keeps them from dying, so no one knows how long they have lived.",

4: "For a long time the five nations kept the peace.\n\nThen Lycoris left her country. She walked the roads looking for the dying, and ended their lives early, in the way each of them asked for.\n\nThe four mages saw what her power could do: a hand lifted, and any soul at all could be taken.\n\nShe was, in truth, a merciful sovereign. She had seen too much death, and did not want to watch souls twist in pain. But to hold her seat and hold that power over life and death — mercy was never hers to keep.",

5: "The four rulers made a mad decision.\n\nAfter Lycoris returned to her own country, plague broke out in all four nations at once. Tens of thousands died. The fields were strewn with the starved.\n\nEven the sovereign of death wept at the sight.\n\nThe four mages laid the blame on the one who held life and death — for what ordinary hand could command death on such a scale?\n\nLycoris tried to tell them it was not her work. No one believed her.",

6: "So the four nations gathered their armies and sealed every road out of the Land Beyond. They had not come to make her answer for anything. The world simply had no room for a thing like her.\n\nDeath must be ferried. Saelen had abdicated; Lycoris alone could guide souls onward now. And the dead can speak.\n\nShe called up the wrongfully dead to speak for her. The four mages argued them down. That war of words ran three days and three nights.",

7: "On the fourth day, the four struck first.\n\nThey could not kill her. One who holds life and death does not die. By then she had no choice but to strike back, and that only proved them right.\n\nDeath is absolute. What were four mages against a thousand years of one who never died? So they used a forbidden rite few in the world had ever heard of: they burned their own lives, and drove her soul across to the hell on the far shore of life.",

8: "By the time Saelen arrived, it was already over.\n\nHer soul was caged. Even a man who can ferry the dead cannot bring her back, because she was not dead — only bodiless, and a soul in that hell suffers without end.\n\nWhat good was grief? The souls of the guilty were burned to ash, but a last sliver of them would return within a hundred years. So Saelen broke. He paid with his own life, unsealed the magic he had put away, and shut the four mages' remnants inside the castle, never to pass on. The armies, the common folk — none were spared. But that broke the balance. In a thousand years, Saelen will truly die.",

9: "A hundred years he read. He searched the world for mages, and none knew the road to that hell, or how to bring a soul home.\n\nThen a mage came to him calling himself the Gatekeeper, and said he had a way to bring Lycoris back.\n\nSaelen did not believe him — until the Gatekeeper showed him how a soul in torment could be pulled out of that hell and into this world. Then he believed.",

10: "The Gatekeeper told him that soul magic and the magic of life and death come from the same root, but only soul magic can bring a soul back from hell.\n\nEverything has its price, and a trade in souls more than most. For a common man, one soul would do. Lycoris was different. She was the sovereign of life and death; countless souls waited on her to be ferried. To buy her back would take thousands upon thousands.\n\nSaelen hesitated. He had been a merciful king once, and he had to weigh whether it was worth it. But he was a father, and he could not stand to see his daughter suffer one hour more for so absurd a reason.\n\nHe learned soul magic. Within fifty years he had mastered it.",

11: "Centuries had passed since Lycoris died. Almost no one still knew whether the Land Beyond existed at all. But the tale of the four mages sealing her away lived on, and the people called them saviours.\n\nSaelen heard the songs made for those four legends. He heard the crowds lay the blame on Lycoris. And he burned.\n\nIn one night, villages vanished from all four nations. No one knew where the people went. But late at night, wailing came across the water.",

12: "Saelen made puppets out of those foolish souls. Soul magic alone could not do it; he folded the magic of life and death into it, and the shape of a soul could be changed.\n\nThe Gatekeeper told him: send them out to take souls. Within a hundred years, Lycoris will walk again.\n\nWrongfully dead souls filled the Land Beyond. A quiet country turned noisy. Souls seeped into every corner of it and bore monsters no one could name, and the land grew fouler.\n\nThe border of the Land Beyond drew closer to the gate of hell.",

13: "Day after day of taking and killing wore Saelen's own heart away. Somewhere in his memory he still knew he was bringing his daughter home. But ambition had climbed higher, and the merciful king had become a machine for slaughter. He would open hell and let every soul out, and take the world.\n\nLycoris saw all of it. She knew that no one left alive could stop him now. What her father wanted was the whole world buried with her.",

14: "The remnants of the four mages broke free.\n\nThey had seen everything, and knew the size of their mistake. Borrowing the power they still had, they reached Lycoris for a moment and asked how Saelen could be stopped. She had no answer. Her father was several times stronger than she was, and no one in the world was his match.\n\nSaelen saw the whole conversation through soul magic. He forced their souls into the corpses they had left behind, to be moved as he pleased.\n\nAt the end, the four mages gathered half of what remained of themselves into cores — the shape of what they had once meant. Only by defeating the dead could anyone take the power they held.",

15: "Lycoris witnessed the four mages' last will.\n\nShe burned the last of her magic to forge a final weapon: the King-Slaying Sword. Only that blade can cut the bridge between the Land Beyond and hell, and cut the bond between her and her father. She was a merciful sovereign, and she would not watch the living world be wasted.\n\nShe hid the sword on the Gatekeeper. He never noticed.",

16: "You are the soul Lycoris found in the deepest part of hell. Perhaps the power to bring Saelen down is in you.\n\nYou are this continent's last hope. Take up a weapon.\n\nWind will show you the road. Forest will shelter you from the rain. Fire will give you its courage. Mountain will give you its bones.\n\nOnly by stopping Saelen will you live.\n\nAs for me — I do not matter. I only keep secrets.",
}

ZH_T = {
2: "一 · 彼岸之国\n", 3: "二 · 莉珂丽丝\n", 4: "三 · 忌惮\n", 5: "四 · 天灾\n",
6: "五 · 冤声\n", 7: "六 · 封印\n", 8: "七 · 父亲\n", 9: "八 · 希望\n",
10: "九 · 魂魔法\n", 11: "十 · 疯狂的计划\n", 12: "十一 · 地狱门口\n",
13: "十二 · 迷失\n", 14: "十三 · 悔过\n", 15: "十四 · 诛王剑\n", 16: "十五 · 降世之人\n",
}

EN_T = {
2: "I · The Land Beyond the Sea\n", 3: "II · Lycoris\n", 4: "III · Fear\n",
5: "IV · The Plague\n", 6: "V · Voices of the Wronged\n", 7: "VI · The Seal\n",
8: "VII · The Father\n", 9: "VIII · Hope\n", 10: "IX · Soul Magic\n",
11: "X · The Mad Design\n", 12: "XI · The Mouth of Hell\n", 13: "XII · Lost\n",
14: "XIII · Repentance\n", 15: "XIV · The King-Slaying Sword\n", 16: "XV · The One Who Came Down\n",
}


def backup(path, n):
    bak = path + n
    if not os.path.exists(bak):
        shutil.copy2(path, bak)
        print("backup ->", os.path.basename(bak))


def load(path):
    with io.open(path, encoding="utf-8") as f:
        return json.load(f)


def dump(path, data):
    with io.open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def apply(lang_dir, name, body, titles, n_pages):
    path = os.path.join(lang_dir, name)
    data = load(path)
    for i in range(1, n_pages + 1):
        data["book.deathwhisper.page%d" % i] = body[i]
        if i in titles:
            data["book.deathwhisper.page%d.title" % i] = titles[i]
    for i in range(n_pages + 1, 19):
        data.pop("book.deathwhisper.page%d" % i, None)
        data.pop("book.deathwhisper.page%d.title" % i, None)
    dump(path, data)
    return data


def main():
    for n in ("zh_cn.json", "en_us.json"):
        backup(os.path.join(LANG, n), ".v3.bak")
    zh = apply(LANG, "zh_cn.json", ZH, ZH_T, 16)
    en = apply(LANG, "en_us.json", EN, EN_T, 16)
    print("zh keys", len(zh), "en keys", len(en))
    print("zh diff", set(zh) ^ set(en))

    # 预览稿
    md = ["# 亡语残卷 · 书页全文（用户定稿）", "",
          "> 中文为《设定骨架.docx》原样；英文为对译。共 16 页。", ""]
    for i in range(1, 17):
        md.append("### 第 %d 页%s" % (i, ("　" + ZH_T[i].strip()) if i in ZH_T else ""))
        md.append("")
        md.append(ZH[i])
        md.append("")
        md.append("**EN** — " + (EN_T[i].strip() if i in EN_T else ""))
        md.append("")
        md.append(EN[i])
        md.append("")
    md.append("### 结局台词（docx 提供，5 句，暂无代码槽位）")
    md.append("")
    for s in ["我只是看守大门的守卫罢了",
              "你无法阻止塞拉恩大人的计划",
              "只要塞拉恩大人还在，我就永远不可能消失",
              "你只不过是暂时胜利了，这不叫成功",
              "下一次我会回来，把你的灵魂千刀万剐......"]:
        md.append("- " + s)
    md.append("")
    md.append("### 处理说明")
    md.append("")
    for s in FIX_NOTES:
        md.append("- " + s)
    doc = os.path.join(ROOT, "docs", "story_final.md")
    with io.open(doc, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(md))
    print("preview ->", doc, os.path.getsize(doc), "bytes")


if __name__ == "__main__":
    main()
