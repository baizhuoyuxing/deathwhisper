"""分析 mob 音效里到底有几个"音块"（同一声响重复几遍）。

静音检测不可靠——素材是 TTS 拼的，块间间隙小、还有混响尾音。
改用能量包络：解码成 16k 单声道，按 20ms 帧算 RMS，相对最大值定阈值找发声段。

用法：
    python sound_blocks.py            # 只打印每个文件的块起止时间
    python sound_blocks.py --apply    # 保留前 2 块并覆盖原文件
"""

import re
import struct
import subprocess
import sys
from pathlib import Path

FFMPEG = r"C:\Users\LRPE0\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.0.2-full_build\bin\ffmpeg.exe"
ROOT = Path(
    r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak"
    r"\src\main\resources\assets\deathwhisper\sounds\mob"
)
RATE = 16000
FRAME = 0.02
KEEP = 2
TAIL = 0.16
FADE = 0.12


def envelope(path: Path):
    raw = subprocess.run(
        [FFMPEG, "-hide_banner", "-loglevel", "error", "-i", str(path),
         "-f", "s16le", "-ac", "1", "-ar", str(RATE), "-"],
        capture_output=True, check=True,
    ).stdout
    samples = struct.unpack(f"<{len(raw) // 2}h", raw[: len(raw) // 2 * 2])
    step = int(RATE * FRAME)
    frames = []
    for index in range(0, len(samples) - step, step):
        chunk = samples[index:index + step]
        frames.append((sum(s * s for s in chunk) / step) ** 0.5)
    return frames


def segments(path: Path):
    frames = envelope(path)
    if not frames:
        return []
    peak = max(frames)
    threshold = peak * 0.10
    loud = [value > threshold for value in frames]
    # 3 帧滑动平均，抹掉单帧毛刺
    smoothed = []
    for index in range(len(loud)):
        window = loud[max(0, index - 1): index + 2]
        smoothed.append(sum(window) >= 2)
    result = []
    start = None
    for index, active in enumerate(smoothed):
        if active and start is None:
            start = index
        elif not active and start is not None:
            result.append((start * FRAME, index * FRAME))
            start = None
    if start is not None:
        result.append((start * FRAME, len(smoothed) * FRAME))
    # 合并过近的段、丢掉太短的碎响
    merged = []
    for begin, end in result:
        if merged and begin - merged[-1][1] <= 0.13:
            merged[-1] = (merged[-1][0], end)
        else:
            merged.append((begin, end))
    return [seg for seg in merged if seg[1] - seg[0] >= 0.09]


def apply_trim(path: Path, segs):
    cut = segs[KEEP - 1][1] + TAIL
    fade_start = max(0.0, cut - FADE)
    temp = path.with_suffix(".trim.ogg")
    subprocess.run(
        [FFMPEG, "-y", "-hide_banner", "-loglevel", "error", "-i", str(path),
         "-t", f"{cut:.3f}", "-af", f"afade=t=out:st={fade_start:.3f}:d={FADE:.3f}",
         "-c:a", "libvorbis", "-q:a", "5", str(temp)],
        check=True,
    )
    temp.replace(path)
    return cut


def main():
    apply = "--apply" in sys.argv
    files = sorted(ROOT.rglob("*.ogg"))
    counts = {}
    for path in files:
        segs = segments(path)
        counts[len(segs)] = counts.get(len(segs), 0) + 1
        detail = " ".join(f"{b:.2f}-{e:.2f}" for b, e in segs)
        print(f"{len(segs):2d}  {path.relative_to(ROOT)}  {detail}")
        if apply and len(segs) > KEEP:
            cut = apply_trim(path, segs)
            print(f"     -> cut {cut:.2f}s")
    print("块数分布:", dict(sorted(counts.items())), "apply=", apply)


if __name__ == "__main__":
    main()
