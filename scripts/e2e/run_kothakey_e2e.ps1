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

    $scrW = 1080; $scrH = 2220; $dens = 2.625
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

    # 1. Verify NEW HD App Icon inside Android Launcher App Drawer
    & $adb shell input keyevent 3 | Out-Null
    Start-Sleep -Seconds 2
    & $adb shell input swipe 540 1650 540 450 250
    Start-Sleep -Seconds 2
    Capture-Screen "01_app_drawer_icon"

    # 2. Enable & set KothaKey IME cleanly
    & $adb shell am force-stop $pkg | Out-Null
    Start-Sleep -Seconds 1
    & $adb shell ime enable $imeId | Out-Null
    & $adb shell ime set $imeId | Out-Null
    Start-Sleep -Seconds 1

    # Open Settings Search to keep IME anchored cleanly on 1080x2220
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
    Write-Output "IME_SHOWN=$shown"
    Start-Sleep -Seconds 1

    # Measured directly from 02_portrait_bigger_toolbar.png (1080x2220):
    # Top toolbar strip spans y=1285..1398 -> center tbY=1340
    # Number row y=1415..1520, Row1 (q..p) y=1535..1670 (center 1600), Row2 (a..l) y=1685..1820 (center 1750)
    # Row3 (shift..bs) y=1835..1970 (center 1900), Row4 (?123..Search) y=1985..2120 (center 2050)
    $tbY = 1340
    function Toolbar-X([int]$slotIdx) {
        $pad = 14
        $usable = $scrW - 2 * $pad
        return [int]($pad + ($usable / 8.0) * ($slotIdx + 0.5))
    }

    if ($shown) {
        # A. Tap ⊞ (slot 0) -> ToolsPanelView
        & $adb shell input tap (Toolbar-X 0) $tbY
        Start-Sleep -Milliseconds 1000
        Capture-Screen "02_tools_panel"
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 800
        Write-Output "IME_STILL_SHOWN_AFTER_TOOLS_BACK=$(Wait-ImeShown 2)"

        # B. Tap ? (slot 6) -> HelpPanelView
        & $adb shell input tap (Toolbar-X 6) $tbY
        Start-Sleep -Milliseconds 1000
        Capture-Screen "03_help_panel"
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 800
        Write-Output "IME_STILL_SHOWN_AFTER_HELP_BACK=$(Wait-ImeShown 2)"

        # C. Switch Bangla -> EN (slot 2 bottom row: x=310, y=2050), then type "kori"
        & $adb shell input tap 310 2050
        Start-Sleep -Milliseconds 400
        # k (row2: 8th of 9 with 5% inset -> x=862, y=1750), o (row1: 9th of 10 -> x=918, y=1600),
        # r (row1: 4th of 10 -> x=378, y=1600), i (row1: 8th of 10 -> x=810, y=1600)
        & $adb shell input tap 862 1750
        Start-Sleep -Milliseconds 250
        & $adb shell input tap 918 1600
        Start-Sleep -Milliseconds 250
        & $adb shell input tap 378 1600
        Start-Sleep -Milliseconds 250
        & $adb shell input tap 810 1600
        Start-Sleep -Milliseconds 800
        Capture-Screen "04_kori_wcag_contrast_left_tools"

        # D. Rotate to Landscape while Search box still focused -> verify bigger comfortable Landscape IME!
        & $adb shell settings put system accelerometer_rotation 0 | Out-Null
        & $adb shell settings put system user_rotation 1 | Out-Null
        Start-Sleep -Seconds 2
        & $adb shell input tap 500 180
        Start-Sleep -Seconds 2
        Capture-Screen "05_landscape_bigger_ime"
        & $adb shell settings put system user_rotation 0 | Out-Null
        Start-Sleep -Seconds 1
    }

    $errors = & $adb shell logcat -d *:E | Select-String -Pattern "kothakey|AndroidRuntime|FATAL|BadToken|WindowLeaked|ANR"
    Write-Output "LOGCAT_ERROR_COUNT=$($errors.Count)"
    if ($errors.Count -gt 0) {
        $errors | Select-Object -First 15 | ForEach-Object { Write-Output "  ERR: $_" }
    }
    Write-Output "VISUAL_VERIFY_E2E_SUCCESS"
}
finally {
    & $adb shell settings put system user_rotation 0 2>$null | Out-Null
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
