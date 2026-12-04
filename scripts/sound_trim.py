"""把 mob 音效里的"多连音"裁成两连音。

现有素材是把同一声响复制 4 遍拼成的（静音间隙 0.12s 左右），听感是四连音。
本脚本用 ffmpeg silencedetect 找出音块边界，只保留前 2 块 + 一段尾巴，重新编码回 ogg。

用法：
    python sound_trim.py            # 只看统计，不改文件
    python sound_trim.py --apply    # 真正裁剪并覆盖
"""

import re
import subprocess
import sys
from pathlib import Path

FFMPEG = r"C:\Users\LRPE0\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.0.2-full_build\bin\ffmpeg.exe"
ROOT = Path(
    r"C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak"
    r"\src\main\resources\assets\deathwhisper\sounds\mob"
)
NOISE = "-35dB"
MIN_SILENCE = "0.10"
KEEP_BLOCKS = 2
TAIL = 0.18
FADE = 0.12


def probe(path: Path):
    out = subprocess.run(
        [FFMPEG, "-hide_banner", "-i", str(path),
         "-af", f"silencedetect=noise={NOISE}:d={MIN_SILENCE}", "-f", "null", "-"],
        capture_output=True, text=True, errors="replace",
    ).stderr
    duration = 0.0
    match = re.search(r"Duration: (\d+):(\d+):(\d+\.\d+)", out)
    if match:
        hours, minutes, seconds = match.groups()
        duration = int(hours) * 3600 + int(minutes) * 60 + float(seconds)
    silences = []
    start = None
    for line in out.splitlines():
        hit_start = re.search(r"silence_start: ([\d.]+)", line)
        hit_end = re.search(r"silence_end: ([\d.]+)", line)
        if hit_start:
            start = float(hit_start.group(1))
        if hit_end and start is not None:
            silences.append((start, float(hit_end.group(1))))
            start = None
    blocks = []
    cursor = 0.0
    for silence_start, silence_end in silences:
        if silence_start - cursor > 0.05:
            blocks.append((cursor, silence_start))
        cursor = silence_end
    if duration - cursor > 0.05:
        blocks.append((cursor, duration))
    return duration, blocks


def trim(path: Path, blocks, duration: float):
    cut = min(duration, blocks[KEEP_BLOCKS - 1][1] + TAIL)
    fade_start = max(0.0, cut - FADE)
    temp = path.with_suffix(".trim.ogg")
    subprocess.run(
        [FFMPEG, "-y", "-hide_banner", "-loglevel", "error", "-i", str(path),
         "-t", f"{cut:.3f}",
         "-af", f"afade=t=out:st={fade_start:.3f}:d={FADE:.3f}",
         "-c:a", "libvorbis", "-q:a", "5", str(temp)],
        check=True,
    )
    temp.replace(path)
    return cut


def main():
    apply = "--apply" in sys.argv
    files = sorted(ROOT.rglob("*.ogg"))
    changed = 0
    for path in files:
        duration, blocks = probe(path)
        rel = path.relative_to(ROOT)
        if len(blocks) <= KEEP_BLOCKS:
            print(f"skip  {rel}  blocks={len(blocks)}  {duration:.2f}s")
            continue
        target = min(duration, blocks[KEEP_BLOCKS - 1][1] + TAIL)
        print(f"trim  {rel}  blocks={len(blocks)}  {duration:.2f}s -> {target:.2f}s")
        if apply:
            trim(path, blocks, duration)
            changed += 1
    print(f"total={len(files)} changed={changed} apply={apply}")


if __name__ == "__main__":
    main()
