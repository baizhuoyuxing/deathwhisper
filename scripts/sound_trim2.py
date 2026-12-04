"""把 mob 音效从"连响 4 下"裁成"连响 2 下"。

素材是同一段声音首尾相接重复拼出来的（能量包络能看到 3~4 个形状完全相同的块，
块间有 0.1s 左右的静音）。所以按"发声块"切：保留前 2 块，后面加一点尾巴和淡出。

用法：
    python sound_trim2.py            # 只打印每文件识别到的块数
    python sound_trim2.py --apply    # 真正裁剪覆盖
"""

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
FRAME = 0.05
KEEP = 2
TAIL = 0.15
FADE = 0.10


def envelope(path: Path):
    raw = subprocess.run(
        [FFMPEG, "-hide_banner", "-loglevel", "error", "-i", str(path),
         "-f", "s16le", "-ac", "1", "-ar", str(RATE), "-"],
        capture_output=True, check=True,
    ).stdout
    samples = struct.unpack(f"<{len(raw) // 2}h", raw[: len(raw) // 2 * 2])
    step = int(RATE * FRAME)
    values = []
    for index in range(0, len(samples) - step + 1, step):
        chunk = samples[index:index + step]
        values.append((sum(value * value for value in chunk) / step) ** 0.5)
    return values


def blocks(path: Path):
    values = envelope(path)
    if not values:
        return [], []
    peak = max(values)
    active = [value > peak * 0.12 for value in values]
    starts, ends = [], []
    for index, flag in enumerate(active):
        previous_quiet = index == 0 or not any(active[max(0, index - 3):index])
        if flag and previous_quiet:
            starts.append(index * FRAME)
        following_quiet = index == len(active) - 1 or not any(active[index + 1:index + 4])
        if flag and following_quiet:
            ends.append((index + 1) * FRAME)
    return starts, ends


def trim(path: Path, ends):
    cut = ends[KEEP - 1] + TAIL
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
    distribution = {}
    files = sorted(ROOT.rglob("*.ogg"))
    for path in files:
        starts, ends = blocks(path)
        count = min(len(starts), len(ends))
        distribution[count] = distribution.get(count, 0) + 1
        marks = " ".join(f"{value:.2f}" for value in starts)
        print(f"{count:2d}  {path.relative_to(ROOT)}  starts: {marks}")
        if apply and count >= KEEP + 1:
            cut = trim(path, ends)
            print(f"     -> {cut:.2f}s")
    print("块数分布:", dict(sorted(distribution.items())), "apply=", apply)


if __name__ == "__main__":
    main()
