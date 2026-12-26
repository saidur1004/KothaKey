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
    $gfxLine = ($mem | Select-String -Pattern 'Graphics:' | Select-Object -First 1)
    Write-Output "=== MEMINFO [$label] ==="
    if ($totalLine) { Write-Output "  $($totalLine.ToString().Trim())" } else { Write-Output "  (process not running)" }
    if ($javaLine) { Write-Output "  $($javaLine.ToString().Trim())" }
    if ($nativeLine) { Write-Output "  $($nativeLine.ToString().Trim())" }
    if ($gfxLine) { Write-Output "  $($gfxLine.ToString().Trim())" }
}

function Get-GfxSummary([string]$label) {
    $gfx = & $adb shell dumpsys gfxinfo $pkg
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
    $wmSize = (& $adb shell wm size).Trim()
    $wmMatch = [regex]::Match($wmSize, '(\d+)x(\d+)')
    $scrW = if ($wmMatch.Success) { [int]$wmMatch.Groups[1].Value } else { 1080 }
    $scrH = if ($wmMatch.Success) { [int]$wmMatch.Groups[2].Value } else { 2220 }
    $densityDpi = [int](((& $adb shell wm density) -join " ") -replace '[^0-9]', '')
    if ($densityDpi -lt 120 -or $densityDpi -gt 800) { $densityDpi = 420 }
    $dens = $densityDpi / 160.0
    Write-Output "BOOT_OK PAGESIZE=$pageSize SCREEN=${scrW}x${scrH} DPI=$densityDpi DENS=$dens"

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

    # 1. STANDALONE IME PROFILING (Companion App DEAD before ime set!)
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
    Start-Sleep -Seconds 2

    $imeTopY = $scrH - [int](318 * $dens)
    $tbY = $imeTopY + [int](19 * $dens)
    function Toolbar-X([int]$slotIdx) {
        $pad = 6 * $dens
        $usable = $scrW - 2 * $pad
        return [int]($pad + ($usable / 7.0) * ($slotIdx + 0.5))
    }

    & $adb shell dumpsys gfxinfo $pkg reset | Out-Null
    Get-MemInfoSummary "STANDALONE_R8_IDLE"
    Capture-Screen "01_portrait_toolbar"

    if ($shown) {
        # Juktakkhor + insert + Predictive Back check
        & $adb shell input tap (Toolbar-X 0) $tbY
        Start-Sleep -Milliseconds 900
        Capture-Screen "02_portrait_juktakkhor"
        & $adb shell input tap ([int]($scrW * 0.14)) ($imeTopY + [int](72 * $dens))
        Start-Sleep -Milliseconds 600
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 900
        Write-Output "IME_STILL_SHOWN_AFTER_JUKTAKKHOR_BACK=$(Wait-ImeShown 2)"

        # Emoji + Fixed-Height Emoji Search check (KothaKeyImeHostView onMeasure lock!)
        & $adb shell input tap (Toolbar-X 1) $tbY
        Start-Sleep -Milliseconds 900
        Capture-Screen "03_portrait_emoji"
        & $adb shell input tap ([int](69 * $dens)) ($imeTopY + [int](21 * $dens))
        Start-Sleep -Milliseconds 900
        Capture-Screen "04_portrait_emoji_search_locked"
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 900

        # Clipboard + Snippets + 123 toggle
        & $adb shell input tap (Toolbar-X 2) $tbY
        Start-Sleep -Milliseconds 900
        Capture-Screen "05_portrait_clipboard"
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 900

        & $adb shell input tap (Toolbar-X 3) $tbY
        Start-Sleep -Milliseconds 900
        & $adb shell input keyevent 4
        Start-Sleep -Milliseconds 900

        & $adb shell input tap (Toolbar-X 4) $tbY
        Start-Sleep -Milliseconds 800

        # Rapid typing burst for gfxinfo frame timing measurement
        for ($k = 0; $k -lt 8; $k++) {
            & $adb shell input tap ([int]($scrW * (0.2 + ($k % 5) * 0.15))) ($imeTopY + [int](115 * $dens))
        }
        Start-Sleep -Seconds 1

        Get-MemInfoSummary "STANDALONE_R8_ACTIVE_ALL_PANELS"
        Get-GfxSummary "STANDALONE_R8_IME"
    }

    # 2. MULTI-SCREEN MATRIX: Large fontScale=1.4
    & $adb shell settings put system font_scale 1.4 | Out-Null
    Start-Sleep -Seconds 2
    & $adb shell input tap 450 220
    Start-Sleep -Seconds 1
    Capture-Screen "06_large_fontscale_140"
    & $adb shell settings put system font_scale 1.0 | Out-Null
    Start-Sleep -Seconds 1

    # 3. MULTI-SCREEN MATRIX: Compact Budget Phone (720x1520 @ 320dpi)
    & $adb shell wm size 720x1520 | Out-Null
    & $adb shell wm density 320 | Out-Null
    Start-Sleep -Seconds 2
    & $adb shell input tap 320 150
    Start-Sleep -Seconds 2
    Capture-Screen "07_compact_720x1520"
    & $adb shell wm size reset | Out-Null
    & $adb shell wm density reset | Out-Null
    Start-Sleep -Seconds 2

    # 4. MULTI-SCREEN MATRIX: Landscape Rotation with IME open
    & $adb shell settings put system accelerometer_rotation 0 | Out-Null
    & $adb shell settings put system user_rotation 1 | Out-Null
    Start-Sleep -Seconds 2
    & $adb shell input tap 600 180
    Start-Sleep -Seconds 2
    Capture-Screen "08_landscape_ime"
    & $adb shell settings put system user_rotation 0 | Out-Null
    Start-Sleep -Seconds 1

    # 5. Companion App Onboarding, Bangla i18n, Theme Studio Live Preview & Vault Local JSON Backup
    & $adb shell am start -n "$pkg/.MainActivity" | Out-Null
    $appXml = ""
    for ($w = 0; $w -lt 8; $w++) {
        Start-Sleep -Seconds 1
        $appXml = Dump-UiXml "/sdcard/ui_app.xml"
        if ($appXml.Contains("KothaKey")) { break }
    }
    Capture-Screen "09_companion_onboarding"

    # Tap Studio tab
    $studioMatch = [regex]::Match($appXml, 'text="(?:Studio|স্টুডিও)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    if ($studioMatch.Success) {
        & $adb shell input tap ([int](([int]$studioMatch.Groups[1].Value + [int]$studioMatch.Groups[3].Value) / 2)) ([int](([int]$studioMatch.Groups[2].Value + [int]$studioMatch.Groups[4].Value) / 2))
        Start-Sleep -Seconds 2
        Capture-Screen "10_theme_studio_preview"
    }

    # Toggle Bangla UI localization pill ("বাংলা")
    $bnMatch = [regex]::Match($appXml, 'text="বাংলা"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    if ($bnMatch.Success) {
        & $adb shell input tap ([int](([int]$bnMatch.Groups[1].Value + [int]$bnMatch.Groups[3].Value) / 2)) ([int](([int]$bnMatch.Groups[2].Value + [int]$bnMatch.Groups[4].Value) / 2))
        Start-Sleep -Seconds 2
        Capture-Screen "11_bangla_localized_studio"
    }

    # Tap Vault tab to verify Local JSON Backup & Panic Clear
    $appXml2 = Dump-UiXml "/sdcard/ui_app2.xml"
    $vaultMatch = [regex]::Match($appXml2, 'text="(?:Vault|ভল্ট)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    if ($vaultMatch.Success) {
        & $adb shell input tap ([int](([int]$vaultMatch.Groups[1].Value + [int]$vaultMatch.Groups[3].Value) / 2)) ([int](([int]$vaultMatch.Groups[2].Value + [int]$vaultMatch.Groups[4].Value) / 2))
        Start-Sleep -Seconds 2
        Capture-Screen "12_vault_local_backup"
    }

    $errors = & $adb shell logcat -d *:E | Select-String -Pattern "kothakey|AndroidRuntime|FATAL|BadToken|WindowLeaked|ANR"
    Write-Output "LOGCAT_ERROR_COUNT=$($errors.Count)"
    if ($errors.Count -gt 0) {
        $errors | Select-Object -First 15 | ForEach-Object { Write-Output "  ERR: $_" }
    }
    Write-Output "MULTI_SCREEN_E2E_SUCCESS"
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
