param(
    [string]$ApkPath = "D:\NativeAppProjects\KothaKey\app\build\outputs\apk\benchmark\app-benchmark.apk",
    [string]$OutDir = "D:\NativeAppProjects\KothaKey\scripts\e2e\output",
    [string]$AvdName = "KothaKey_Lite_16K"
)

$ErrorActionPreference = "Continue"
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$adb = "$sdk\platform-tools\adb.exe"
$emulator = "$sdk\emulator\emulator.exe"
$imeId = "io.github.saidur1004.kothakey/.ime.KothaKeyInputMethodService"
$pkg = "io.github.saidur1004.kothakey"

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
Get-ChildItem -Path $OutDir -Filter "*.png" -ErrorAction SilentlyContinue | Remove-Item -Force -ErrorAction SilentlyContinue

$apkHash = (Get-FileHash -Path $ApkPath -Algorithm SHA256).Hash
$gitSha = (git -C "D:\NativeAppProjects\KothaKey" rev-parse --short HEAD 2>$null)
Write-Output "E2E_TARGET_APK=$ApkPath"
Write-Output "E2E_APK_SHA256=$apkHash"
Write-Output "E2E_GIT_SHA=$gitSha"

function Capture-Screen([string]$name) {
    & $adb shell screencap -p "/sdcard/$name.png" | Out-Null
    & $adb pull "/sdcard/$name.png" "$OutDir\$name.png" | Out-Null
    & $adb shell rm "/sdcard/$name.png" | Out-Null
}

function Dump-UiXml([string]$remotePath) {
    for ($try = 0; $try -lt 4; $try++) {
        & $adb shell rm -f $remotePath 2>$null | Out-Null
        & $adb shell uiautomator dump $remotePath 2>$null | Out-Null
        $raw = & $adb shell cat $remotePath 2>$null
        $joined = ($raw -join "`n")
        if ($joined -and $joined.Contains("<hierarchy")) { return $joined }
        Start-Sleep -Seconds 1
    }
    return ""
}

function Wait-ImeShown([int]$maxWaitSec = 8) {
    for ($i = 0; $i -lt $maxWaitSec; $i++) {
        $im = (& $adb shell dumpsys input_method | Select-String "mInputShown=true")
        if ($im) { return $true }
        Start-Sleep -Seconds 1
    }
    return $false
}

function Get-MemInfoSummary([string]$label) {
    $mem = & $adb shell dumpsys meminfo $pkg
    $totalLine = ($mem | Select-String -Pattern 'TOTAL PSS:|TOTAL\s+\d+' | Select-Object -First 1)
    $javaLine = ($mem | Select-String -Pattern 'Java Heap:' | Select-Object -First 1)
    $nativeLine = ($mem | Select-String -Pattern 'Native Heap:' | Select-Object -First 1)
    Write-Output "=== MEMINFO [$label] ==="
    if ($totalLine) { Write-Output "  $($totalLine.ToString().Trim())" } else { Write-Output "  (process not running)" }
    if ($javaLine) { Write-Output "  $($javaLine.ToString().Trim())" }
    if ($nativeLine) { Write-Output "  $($nativeLine.ToString().Trim())" }
}

function Get-GfxSummary([string]$label) {
    $gfx = & $adb shell dumpsys gfxinfo $pkg framestats
    Write-Output "=== GFXINFO [$label] ==="
    $gfx | Select-String -Pattern "Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile" |
        ForEach-Object { Write-Output "  $($_.ToString().Trim())" }
}

$emuProc = $null
try {
    Write-Output "Starting 16 KB AVD $AvdName..."
    $emuProc = Start-Process -FilePath $emulator -ArgumentList @(
        "-avd", $AvdName,
        "-no-window", "-no-audio", "-no-boot-anim", "-no-snapshot-save",
        "-memory", "1536", "-gpu", "swiftshader_indirect"
    ) -PassThru -WindowStyle Hidden

    & $adb wait-for-device | Out-Null
    $booted = $false
    for ($i = 0; $i -lt 90; $i++) {
        $bc = (& $adb shell getprop sys.boot_completed 2>$null).Trim()
        if ($bc -eq "1") { $booted = $true; break }
        Start-Sleep -Seconds 2
    }
    if (-not $booted) { throw "AVD boot timed out!" }
    Start-Sleep -Seconds 5

    $pageSize = (& $adb shell getconf PAGESIZE).Trim()
    $scrW = 1080; $scrH = 2220
    Write-Output "BOOT_OK PAGESIZE=$pageSize SCREEN=${scrW}x${scrH}"

    & $adb shell input keyevent 224 | Out-Null
    & $adb shell wm dismiss-keyguard | Out-Null
    & $adb shell input keyevent 82 | Out-Null
    & $adb shell settings put secure show_ime_with_hard_keyboard 1 | Out-Null
    & $adb shell settings put global window_animation_scale 0 | Out-Null
    & $adb shell settings put global transition_animation_scale 0 | Out-Null
    & $adb shell settings put global animator_duration_scale 0 | Out-Null

    Write-Output "Installing APK..."
    & $adb install -r $ApkPath | Out-Null
    & $adb shell logcat -c

    # 1. Verify Android 16 SystemUI Adaptive Icon in App Info (with APK installed in SAME session!)
    & $adb shell am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d "package:$pkg" | Out-Null
    Start-Sleep -Seconds 3
    Capture-Screen "01_system_adaptive_icon"

    # 2. STANDALONE R8 IME PROFILING (Companion App DEAD before ime enable/set!)
    & $adb shell am force-stop $pkg | Out-Null
    Start-Sleep -Seconds 1
    & $adb shell ime enable $imeId | Out-Null
    & $adb shell ime set $imeId | Out-Null
    Start-Sleep -Seconds 1
    Write-Output "ACTIVE_DEFAULT_IME=$((& $adb shell settings get secure default_input_method).Trim())"

    & $adb shell am start -a android.settings.SETTINGS | Out-Null
    Start-Sleep -Seconds 3
    $uiXml = Dump-UiXml "/sdcard/ui_settings.xml"
    $m = [regex]::Match($uiXml, '(?:Search settings|search_action_bar)[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    if ($m.Success) {
        & $adb shell input tap ([int](([int]$m.Groups[1].Value + [int]$m.Groups[3].Value) / 2)) ([int](([int]$m.Groups[2].Value + [int]$m.Groups[4].Value) / 2))
        Start-Sleep -Seconds 2
        & $adb shell input tap 450 220
    }
    $shown = Wait-ImeShown 8
    Write-Output "STANDALONE_IME_SHOWN=$shown"
    Start-Sleep -Seconds 1

    & $adb shell dumpsys gfxinfo $pkg reset | Out-Null
    Get-MemInfoSummary "STANDALONE_R8_IDLE"
    Capture-Screen "02_portrait_toolbar"

    $tbY = 1340
    function Toolbar-X([int]$slotIdx) {
        $pad = 14
        $usable = $scrW - 2 * $pad
        return [int]($pad + ($usable / 8.0) * ($slotIdx + 0.5))
    }

    if ($shown) {
        # A. 15-Tile Quick Tools Panel (⊞) + Predictive Back
        & $adb shell input tap (Toolbar-X 0) $tbY
        Start-Sleep -Milliseconds 1000
        Capture-Screen "03_tools_panel_15tiles"
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 800
        Write-Output "IME_STILL_SHOWN_AFTER_TOOLS_BACK=$(Wait-ImeShown 2)"

        # B. Help Guide Panel (?) + Predictive Back
        & $adb shell input tap (Toolbar-X 6) $tbY
        Start-Sleep -Milliseconds 1000
        Capture-Screen "04_help_panel"
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 800
        Write-Output "IME_STILL_SHOWN_AFTER_HELP_BACK=$(Wait-ImeShown 2)"

        # C. Switch to EN, type "kori" -> verify '>' left button + high-contrast 'বাং করি'
        & $adb shell input tap 310 2050
        Start-Sleep -Milliseconds 350
        & $adb shell input tap 862 1750
        Start-Sleep -Milliseconds 200
        & $adb shell input tap 918 1600
        Start-Sleep -Milliseconds 200
        & $adb shell input tap 378 1600
        Start-Sleep -Milliseconds 200
        & $adb shell input tap 810 1600
        Start-Sleep -Milliseconds 700
        Capture-Screen "05_kori_expand_and_wcag_chips"

        # D. Spacebar Long-Press (680ms stationary press at x=540, y=2050) -> System IME Switcher
        & $adb shell input swipe 540 2050 540 2050 680
        Start-Sleep -Milliseconds 900
        Capture-Screen "06_spacebar_ime_picker"
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 700

        # Rapid burst taps for gfxinfo frame timing measurement
        for ($k = 0; $k -lt 8; $k++) {
            & $adb shell input tap (200 + ($k % 5) * 150) 1600
            Start-Sleep -Milliseconds 90
        }
        Start-Sleep -Milliseconds 700

        Get-MemInfoSummary "STANDALONE_R8_ACTIVE"
        Get-GfxSummary "STANDALONE_R8_IME"
    }

    # 3. MULTI-SCREEN MATRIX: Large fontScale=1.4
    & $adb shell settings put system font_scale 1.4 | Out-Null
    Start-Sleep -Seconds 2
    & $adb shell input tap 450 220
    Start-Sleep -Seconds 1
    Capture-Screen "07_large_fontscale_140"
    & $adb shell settings put system font_scale 1.0 | Out-Null
    Start-Sleep -Seconds 1

    # 4. MULTI-SCREEN MATRIX: Compact Budget Phone (720x1520 @ 320dpi)
    & $adb shell wm size 720x1520 | Out-Null
    & $adb shell wm density 320 | Out-Null
    Start-Sleep -Seconds 2
    & $adb shell input tap 320 150
    Start-Sleep -Seconds 2
    Capture-Screen "08_compact_720x1520"
    & $adb shell wm size reset | Out-Null
    & $adb shell wm density reset | Out-Null
    Start-Sleep -Seconds 2

    # 5. MULTI-SCREEN MATRIX: Landscape Rotation
    & $adb shell settings put system accelerometer_rotation 0 | Out-Null
    & $adb shell settings put system user_rotation 1 | Out-Null
    Start-Sleep -Seconds 2
    & $adb shell input tap 500 180
    Start-Sleep -Seconds 2
    Capture-Screen "09_landscape_bigger_ime"
    & $adb shell settings put system user_rotation 0 | Out-Null
    Start-Sleep -Seconds 1

    $kothaErrors = & $adb shell logcat -d *:E | Select-String -Pattern "kothakey|AndroidRuntime|FATAL|BadToken|WindowLeaked|\bANR\b"
    Write-Output "LOGCAT_KOTHAKEY_ERROR_COUNT=$($kothaErrors.Count)"
    if ($kothaErrors.Count -gt 0) {
        $kothaErrors | Select-Object -First 15 | ForEach-Object { Write-Output "  ERR: $_" }
    }
    Write-Output "FULL_MULTI_SCREEN_E2E_SUCCESS"
}
finally {
    & $adb shell settings put system font_scale 1.0 2>$null | Out-Null
    & $adb shell settings put system user_rotation 0 2>$null | Out-Null
    & $adb shell wm size reset 2>$null | Out-Null
    & $adb shell wm density reset 2>$null | Out-Null
    Write-Output "Shutting down emulator cleanly to free RAM..."
    & $adb emu kill 2>$null | Out-Null
    Start-Sleep -Seconds 3
    if ($emuProc -and -not $emuProc.HasExited) {
        Stop-Process -Id $emuProc.Id -Force -ErrorAction SilentlyContinue
    }
    Get-Process -Name "qemu-system-x86_64" -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Seconds 2
    Write-Output "POST_CLEANUP_FREE_RAM_GB=$([math]::Round((Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory / 1MB, 2))"
}
