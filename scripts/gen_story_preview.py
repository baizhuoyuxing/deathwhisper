# -*- coding: utf-8 -*-
"""从 lang 真实内容生成 docs/story_final.md，保证预览与游戏内一致。"""
import json, os, io

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "deathwhisper", "lang")
PAGES = 16


def load(n):
    with io.open(os.path.join(LANG, n), encoding="utf-8") as f:
        return json.load(f)


def main():
    zh, en = load("zh_cn.json"), load("en_us.json")
    out = ["# 亡语残卷 · 书页全文（用户定稿）", "",
           "> 中文为《设定骨架.docx》原样；英文为对译。共 %d 页。Boss 身份＝守门人。" % PAGES, ""]
    for i in range(1, PAGES + 1):
        k = "book.deathwhisper.page%d" % i
        t = zh.get(k + ".title", "").strip()
        out.append("### 第 %d 页%s" % (i, ("　" + t) if t else ""))
        out.append("")
        out.append(zh[k])
        out.append("")
        out.append("**EN** — " + en.get(k + ".title", "").strip())
        out.append("")
        out.append(en[k])
        out.append("")
    out += ["### 结局台词（守门人真死亡，5 句，已接入 EndingSequence）", ""]
    for i in range(1, 6):
        out.append("- " + zh["deathwhisper.ending.line%d" % i])
        out.append("  - " + en["deathwhisper.ending.line%d" % i])
    out += ["", "**旁白**　" + zh["deathwhisper.ending.epilogue"],
            "", "**提示**　" + zh["deathwhisper.ending.hint"], "",
            "### 处理说明", "",
            "- 页数：docx 共 16 页，代码 PAGE_COUNT 由 18 改为 16",
            "- 笔误修正 2 处：page5「瘾天灾」→「因天灾」；page16「我只是有个遵守秘密的人」→「我只是个守秘密的人」",
            "- Boss 身份：显示名由「亡灵法师」改为「守门人」，内部注册 ID 不变（necromancer）",
            "- 魂匣：改为藏守门人的命魂；结局台词由塞拉恩独白换成守门人 5 句",
            "- 英文人名统一为 Saelen（旧魂匣说明写作 Seran）",
            "- line6 已删除（原「走吧。门要开了。」）", "",
            "> 待定：塞拉恩仍未以实体出场（门后），诛王剑目前靠铸剑台合成而非击杀掉落。"]
    p = os.path.join(ROOT, "docs", "story_final.md")
    with io.open(p, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(out))
    print("written", p, os.path.getsize(p), "bytes")


if __name__ == "__main__":
    main()
