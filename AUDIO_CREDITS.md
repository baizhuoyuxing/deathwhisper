# 音效来源与处理说明（亡语 / deathwhisper）

所有生物与技能音效均来自 **CC0（公有领域）** 免费素材库，CC0 不要求署名，
以下仅作来源留档。导入前统一转码为 Ogg Vorbis、单声道 44.1kHz，并做
响度归一、变速与音高整形、裁切、淡入淡出；黑铠死亡、法师召唤、凝视等
条目由两到三个素材叠加混音而成。

## 使用的素材包（9 套，全部 CC0）

1. rubberduck，《80 CC0 creature SFX》
   https://opengameart.org/content/80-cc0-creature-sfx
   → 生物呼吸、受伤底层、野兽咆哮层。

2. rubberduck，《100 CC0 metal and wood SFX》
   https://opengameart.org/content/100-cc0-metal-and-wood-sfx
   → 黑铠甲片摩擦、金属落地、锤击、锁链。

3. rubberduck，《80 CC0 RPG SFX》
   https://opengameart.org/content/80-cc0-rpg-sfx
   → 刀锋、生物死亡层、少量法术底层。

4. qubodup，《Ghost Monster Voice Moaning & Growling》
   https://opengameart.org/content/ghost-monster-voice-moaning-growling
   → 游魂射手的鬼吟与死亡、法师技能中的鬼声层。

5. Kenney，《RPG Audio》
   https://kenney.nl/assets/rpg-audio
   → 闪现的刀锋划过、漩涡的布料缠绕层。

6. Kenney，《Impact Sounds》
   https://kenney.nl/assets/impact-sounds
   → 黑铠重甲受击（impactPlate_heavy / impactMetal_heavy）。

7. Rubberduck 等，《Monster Sound Effects Pack》（10 段）
   https://opengameart.org/content/monster-sound-effects-pack
   → 亡灵傀儡的呼吸、受伤、死亡。

8. 《Monster Sound Effects 2》（17 段）
   https://opengameart.org/content/monster-sound-effects-2
   → 傀儡与法师的补充兽声。

9. 《demon voice》（3 段恶魔人声）+《Demon voice Game Over》+《Evil Laugh》
   https://opengameart.org/content/demon-voice
   https://opengameart.org/content/demon-voice-game-over
   https://opengameart.org/content/evil-laugh
   → 亡灵法师 Boss 的 ambient / hurt / death 主体，以及凝视技能的低笑。

10. 《100 CC0 SFX》
    https://opengameart.org/content/100-cc0-sfx
    → 锣（gong）与钟（bell）用于死亡凝视、召唤、相位的低频压迫感；
      噪声（noise）用于暗影弹与灵魂漩涡的呼啸底；金属（metal）用于黑铠。

## 音频处理规范

- 采样：单声道 44.1kHz，libvorbis q4
- 响度：loudnorm I=-18 LUFS（混音第二三路 -20 并降 2dB）
- 峰值：按 sounds.json 各事件 volume 反算上限（-1.5dB - 20log10(volume)），
  关闭 alimiter 自动补偿，保证游戏内放大后不削波（实测 -7.5 ~ -1.2dB）
- 时长：ambient 3.6–4.2s（循环填满）；hurt 1.3–1.9s；death 3.0–3.4s；技能 0.85–2.9s
- 音色：庞大单位（黑铠）asetrate 降速降调做体量感；法术改为锣/钟/噪声体系，
  去掉原火焰音底色

## 备注

Freesound 的 CC-BY 素材（Coghezzi《Dark Ghost Warrior Voice Pack》、
SilverIllusionist《Ghostly Whisper》）需账号或 API Token，本版未使用。
CC-BY-SA 的《Spell Sounds Starter Pack》《25 spooky sound effects》因协议
传染性未采用。如提供 Freesound Token，可继续扩充并在此补充 CC-BY 署名。
