# Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
# Copyright (c) 2026 Kadim Özdemir
# SPDX-License-Identifier: MIT

<#
Mirrors the clock in a scrcpy window and reopens it automatically after
every reboot of the clock.

Closing the scrcpy window keeps it closed until the next reboot.
To quit completely, close this PowerShell window.
#>
param([string]$ScrcpyDir = 'C:\scrcpy')

$adb = Join-Path $ScrcpyDir 'adb.exe'
$scrcpy = Join-Path $ScrcpyDir 'scrcpy.exe'
$scrcpyArgs = '--no-audio', '--max-fps=30', '--video-bit-rate=2M', '--window-title=Mi Smart Clock'

$Host.UI.RawUI.WindowTitle = 'scrcpy watcher (Mi Smart Clock)'

# Allow only one instance at a time.
$mutex = New-Object System.Threading.Mutex($false, 'Local\MiSmartClockScrcpy')
try { $isFirst = $mutex.WaitOne(0) } catch [System.Threading.AbandonedMutexException] { $isFirst = $true }
if (-not $isFirst) {
    Write-Host 'The watcher is already running.'
    exit 1
}

# Changes with every reboot of the clock. Empty if the clock is unreachable.
function Get-BootId {
    & $adb shell cat /proc/sys/kernel/random/boot_id 2>$null
}

# Memory is tight while the clock boots, so only connect afterwards.
function Wait-Boot {
    & $adb wait-for-device
    while ((& $adb shell getprop sys.boot_completed 2>$null) -ne '1') { Start-Sleep -Seconds 5 }
}

while ($true) {
    Write-Host "$(Get-Date -Format T)  Waiting for the clock"
    Wait-Boot
    $bootId = Get-BootId

    & $scrcpy @scrcpyArgs

    if ($LASTEXITCODE -eq 0) {
        Write-Host "$(Get-Date -Format T)  Window closed, reopening it after the next reboot of the clock"
        do {
            Start-Sleep -Seconds 5
            $currentId = Get-BootId
        } while (-not $currentId -or $currentId -eq $bootId)
    }
    else {
        # Connection lost or Android not ready yet: try again shortly.
        Start-Sleep -Seconds 5
    }
}
