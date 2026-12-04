param(
    [string]$Out = "C:\Users\LRPE0\Doubao\chats\2026-11-14\new-chat\mc-mod-workspace\mods\magiccloak\build\game-shot.png",
    [int]$TargetPid = 0,
    [string]$TitleLike = "Minecraft",
    [switch]$Activate,
    [switch]$ListOnly
)

Add-Type -AssemblyName System.Drawing
Add-Type @"
using System;
using System.Collections.Generic;
using System.Runtime.InteropServices;
using System.Text;
public class GameWin2 {
    public delegate bool EnumProc(IntPtr h, IntPtr l);
    [DllImport("user32.dll")] public static extern bool EnumWindows(EnumProc cb, IntPtr l);
    [DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr h, out uint pid);
    [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr h);
    [DllImport("user32.dll")] public static extern int GetWindowTextW(IntPtr h, StringBuilder s, int n);
    [DllImport("user32.dll")] public static extern bool GetClientRect(IntPtr h, out RECT r);
    [DllImport("user32.dll")] public static extern bool ClientToScreen(IntPtr h, ref POINT p);
    [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr h);
    [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr h, int cmd);
    [DllImport("user32.dll")] public static extern bool IsIconic(IntPtr h);
    public struct RECT { public int Left, Top, Right, Bottom; }
    public struct POINT { public int X, Y; }

    public static List<IntPtr> Handles = new List<IntPtr>();
    public static List<string> Pids = new List<string>();
    public static List<string> Titles = new List<string>();

    public static bool Collect(IntPtr h, IntPtr l) {
        if (!IsWindowVisible(h)) return true;
        StringBuilder sb = new StringBuilder(512);
        GetWindowTextW(h, sb, 512);
        string title = sb.ToString();
        if (title.Length == 0) return true;
        uint pid;
        GetWindowThreadProcessId(h, out pid);
        Handles.Add(h);
        Pids.Add(pid.ToString());
        Titles.Add(title);
        return true;
    }

    public static void Run() {
        Handles.Clear(); Pids.Clear(); Titles.Clear();
        EnumWindows(Collect, IntPtr.Zero);
    }
}
"@

[GameWin2]::Run()
$rows = for ($i = 0; $i -lt [GameWin2]::Handles.Count; $i++) {
    [pscustomobject]@{
        Handle = [GameWin2]::Handles[$i]
        Pid    = [GameWin2]::Pids[$i]
        Title  = [GameWin2]::Titles[$i]
    }
}

if ($ListOnly) {
    $rows | Format-Table -AutoSize | Out-String -Width 200
    return
}

$win = $null
if ($TargetPid -gt 0) {
    $win = $rows | Where-Object { [int]$_.Pid -eq $TargetPid } | Select-Object -First 1
}
if (-not $win -and $TitleLike) {
    $win = $rows | Where-Object { $_.Title -like "*$TitleLike*" } | Select-Object -First 1
}
if (-not $win) {
    Write-Output "NO_WINDOW targetPid=$TargetPid titleLike=$TitleLike"
    $rows | Format-Table -AutoSize | Out-String -Width 200
    exit 1
}

Write-Output ("WINDOW handle={0} pid={1} title={2}" -f $win.Handle, $win.Pid, $win.Title)

if ($Activate) {
    if ([GameWin2]::IsIconic($win.Handle)) { [GameWin2]::ShowWindow($win.Handle, 9) | Out-Null }
    [GameWin2]::SetForegroundWindow($win.Handle) | Out-Null
    Start-Sleep -Milliseconds 450
}

$origin = New-Object GameWin2+POINT
[GameWin2]::ClientToScreen($win.Handle, [ref]$origin) | Out-Null
$client = New-Object GameWin2+RECT
[GameWin2]::GetClientRect($win.Handle, [ref]$client) | Out-Null
$width = $client.Right - $client.Left
$height = $client.Bottom - $client.Top
if ($width -le 0 -or $height -le 0) {
    Write-Output "BAD_CLIENT ${width}x${height}"
    exit 1
}

$dir = Split-Path -Parent $Out
if (-not (Test-Path -LiteralPath $dir)) { New-Item -ItemType Directory -Path $dir | Out-Null }
$bmp = New-Object System.Drawing.Bitmap $width, $height
$gfx = [System.Drawing.Graphics]::FromImage($bmp)
$gfx.CopyFromScreen($origin.X, $origin.Y, 0, 0, $bmp.Size)
$bmp.Save($Out, [System.Drawing.Imaging.ImageFormat]::Png)
$gfx.Dispose()
$bmp.Dispose()
Write-Output ("SHOT {0} {1}x{2}" -f $Out, $width, $height)
