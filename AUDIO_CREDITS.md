# 音效来源与处理说明（亡语 / magiccloak）

所有生物与技能音效均来自 **CC0（公有领域）** 免费素材库，CC0 不要求署名，
以下仅作来源留档。导入前统一转码为 Ogg Vorbis、单声道 44.1kHz，并做
响度归一、变速与音高整形、裁切、淡入淡出；黑铠死亡、法师召唤、凝视等
条目由两到三个素材叠加混音而成。

## 使用的素材包

1. rubberduck，《80 CC0 creature SFX》
   https://opengameart.org/content/80-cc0-creature-sfx
   → 亡灵傀儡的呼吸、受伤、死亡；法师与黑铠的野兽咆哮层。

2. rubberduck，《100 CC0 metal and wood SFX》
   https://opengameart.org/content/100-cc0-metal-and-wood-sfx
   → 黑铠殓骸的甲片摩擦、金属落地、锤击、锁链。

3. rubberduck，《80 CC0 RPG SFX》
   https://opengameart.org/content/80-cc0-rpg-sfx
   → 全部法术火焰/施法音、刀锋挥砍、生物受伤与死亡层。

4. qubodup，《Ghost Monster Voice Moaning & Growling》
   https://opengameart.org/content/ghost-monster-voice-moaning-growling
   → 游魂射手的鬼吟与死亡、亡灵法师的低语层、凝视与相位技能的鬼声层。

5. Kenney，《RPG Audio》（50 个音效，CC0）
   https://kenney.nl/assets/rpg-audio
   → 闪现的刀锋划过（knifeSlice / drawKnife）、漩涡的布料缠绕层。

6. Kenney，《Impact Sounds》（CC0）
   https://kenney.nl/assets/impact-sounds
   → 黑铠的重甲受击（impactPlate_heavy / impactMetal_heavy）、
     巨物倒地与金属崩解层。

## 音频处理规范

- 采样：单声道 44.1kHz，libvorbis q4
- 响度：loudnorm I=-18 LUFS（混音第二三路 -20 并降 2dB）
- 峰值：按 sounds.json 中各事件的 volume 反算上限（-1.5dB - 20log10(volume)），
  保证游戏内按 volume 放大后仍不削波；实测全部落在 -8 ~ -1.2dB
- 时长：ambient 循环填满 3.6–4.2s；hurt 1.3–1.7s；death 3.0–3.4s；技能 0.9–2.9s
- 音色：庞大单位（黑铠）用 asetrate 降速降调做出体量感，幽魂系使用原声鬼嗓

## 备注

Freesound 的 CC-BY 素材（Coghezzi《Dark Ghost Warrior Voice Pack》、
SilverIllusionist《Ghostly Whisper》）需账号或 API Token 才能下载，本版未使用。
如后续提供 Token，可继续扩充并在此补充 CC-BY 署名。
