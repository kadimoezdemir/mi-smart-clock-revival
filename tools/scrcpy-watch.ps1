<#
Zeigt den Bildschirm der Uhr mit scrcpy in einem Fenster und öffnet es nach
jedem Neustart der Uhr von selbst wieder.

Schließt man das scrcpy-Fenster, bleibt es bis zum nächsten Neustart zu.
Ganz beenden: dieses PowerShell-Fenster schließen.
#>
param([string]$ScrcpyDir = 'C:\scrcpy')

$adb = Join-Path $ScrcpyDir 'adb.exe'
$scrcpy = Join-Path $ScrcpyDir 'scrcpy.exe'
$scrcpyArgs = '--no-audio', '--max-fps=30', '--video-bit-rate=2M', '--window-title=Mi Smart Clock'

$Host.UI.RawUI.WindowTitle = 'scrcpy-Wächter (Mi Smart Clock)'

# Nur einmal gleichzeitig laufen lassen.
$mutex = New-Object System.Threading.Mutex($false, 'Local\MiSmartClockScrcpy')
try { $isFirst = $mutex.WaitOne(0) } catch [System.Threading.AbandonedMutexException] { $isFirst = $true }
if (-not $isFirst) {
    Write-Host 'Der Wächter läuft schon.'
    exit 1
}

# Ändert sich mit jedem Neustart der Uhr. Leer, wenn die Uhr nicht erreichbar ist.
function Get-BootId {
    & $adb shell cat /proc/sys/kernel/random/boot_id 2>$null
}

# Beim Booten ist der Speicher der Uhr knapp, deshalb erst danach verbinden.
function Wait-Boot {
    & $adb wait-for-device
    while ((& $adb shell getprop sys.boot_completed 2>$null) -ne '1') { Start-Sleep -Seconds 5 }
}

while ($true) {
    Write-Host "$(Get-Date -Format T)  Warte auf die Uhr"
    Wait-Boot
    $bootId = Get-BootId

    & $scrcpy @scrcpyArgs

    if ($LASTEXITCODE -eq 0) {
        Write-Host "$(Get-Date -Format T)  Fenster geschlossen, öffne es nach dem nächsten Neustart der Uhr wieder"
        do {
            Start-Sleep -Seconds 5
            $currentId = Get-BootId
        } while (-not $currentId -or $currentId -eq $bootId)
    }
    else {
        # Verbindung weg oder Android noch nicht so weit: gleich noch einmal versuchen.
        Start-Sleep -Seconds 5
    }
}
