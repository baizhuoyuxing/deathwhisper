"""把"同一声响重复 4 遍"的 mob 音效裁成 2 遍。

素材是同一段声音首尾拼接复制的，所以先用能量包络做自相关找出重复周期，
再保留「前导静音 + 2 个周期 + 一点尾巴」，末尾加淡出。

用法：
    python sound_repeat_trim.py            # 只看识别结果
    python sound_repeat_trim.py --apply    # 真正裁剪覆盖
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
TAIL = 0.12
FADE = 0.10
MIN_LAG = 4          # 最短周期 0.2s
MAX_LAG = 60         # 最长周期 3.0s
MIN_CORR = 0.45      # 自相关峰值低于这个就不认为是重复结构


def frames(path: Path):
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


def period(values):
    if len(values) < MIN_LAG * 3:
        return 0.0, 0.0, 0.0
    mean = sum(values) / len(values)
    centered = [value - mean for value in values]
    norm = sum(value * value for value in centered)
    if norm <= 0:
        return 0.0, 0.0, 0.0
    best_lag, best_corr = 0, 0.0
    limit = min(MAX_LAG, len(centered) // 2)
    for lag in range(MIN_LAG, limit + 1):
        corr = sum(centered[index] * centered[index + lag]
                   for index in range(len(centered) - lag)) / norm
        if corr > best_corr:
            best_lag, best_corr = lag, corr
    lead = 0.0
    peak = max(values)
    for index, value in enumerate(values):
        if value > peak * 0.12:
            lead = index * FRAME
            break
    return best_lag * FRAME, best_corr, lead


def trim(path: Path, cut: float):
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


def duration_of(values):
    return len(values) * FRAME


def main():
    apply = "--apply" in sys.argv
    files = sorted(ROOT.rglob("*.ogg"))
    skipped, changed = [], 0
    for path in files:
        rel = path.relative_to(ROOT)
        values = frames(path)
        span = duration_of(values)
        cycle, corr, lead = period(values)
        if corr < MIN_CORR or cycle <= 0:
            print(f"skip  {rel}  {span:.2f}s  周期不明( corr={corr:.2f} )")
            skipped.append(str(rel))
            continue
        cut = min(span, lead + cycle * 2 + TAIL)
        print(f"trim  {rel}  {span:.2f}s -> {cut:.2f}s  周期{cycle:.2f}s corr={corr:.2f}")
        if apply:
            trim(path, cut)
            changed += 1
    print(f"total={len(files)} changed={changed} 未处理={len(skipped)} apply={apply}")
    for item in skipped:
        print("  -", item)


if __name__ == "__main__":
    main()
