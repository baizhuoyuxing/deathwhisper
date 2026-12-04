"""把"同一声响连响 4 下"的 mob 音效裁成"连响 2 下"。

素材虽然是复制拼接的，但每一下的语气略有差别，纯自相关不可靠。
改按能量包络找发声块：
  - 能切出 >=3 块：留前 2 块 + 尾巴；
  - 切不出块（间隙太浅）：在半程附近找能量最低点下刀，尽量落在两下之间。

用法：
    python sound_trim3.py            # 只打印切点
    python sound_trim3.py --apply    # 真正裁剪覆盖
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
FRAME = 0.02
TAIL = 0.14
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


def split_blocks(values):
    peak = max(values) if values else 0
    active = [value > peak * 0.10 for value in values]
    starts, ends = [], []
    for index, flag in enumerate(active):
        if flag and not any(active[max(0, index - 4):index]):
            starts.append(index)
        if flag and not any(active[index + 1:index + 5]):
            ends.append(index + 1)
    return starts, ends


def choose_cut(values):
    starts, ends = split_blocks(values)
    span = len(values) * FRAME
    if len(starts) >= 3 and len(ends) >= 2:
        base = ends[1] * FRAME + TAIL
        reason = f"{len(starts)}块之二"
    else:
        base = span * 0.52
        reason = "半程"
    low, high = span * 0.40, span * 0.62
    base = max(low, min(high, base))
    window_low = max(0, int((base - 0.25) / FRAME))
    window_high = min(len(values), int((base + 0.25) / FRAME) + 1)
    if window_high <= window_low:
        return span, "太短，留原样"
    window = list(enumerate(values[window_low:window_high], start=window_low))
    index, level = min(window, key=lambda item: item[1])
    peak = max(values)
    return min(span, index * FRAME), f"{reason} 基准{base:.2f}s 低谷{level:.0f}/{peak:.0f}"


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


def main():
    apply = "--apply" in sys.argv
    files = sorted(ROOT.rglob("*.ogg"))
    for path in files:
        values = envelope(path)
        span = len(values) * FRAME
        cut, reason = choose_cut(values)
        print(f"{path.relative_to(ROOT)}  {span:.2f}s -> {cut:.2f}s  ({reason})")
        if apply and cut < span - 0.05:
            trim(path, cut)
    print("done apply=", apply)


if __name__ == "__main__":
    main()
