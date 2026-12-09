# Mi Smart Clock Revival

Eine Xiaomi Mi Smart Clock (X04G) ließ sich nach einem Werksreset nicht mehr einrichten und war damit Elektroschrott. Dieses Projekt macht daraus wieder eine Uhr mit Diashow: erst mit LineageOS statt der Google-Software, dann mit einer eigenen kleinen Android-App.

<!-- TODO: Foto der laufenden Uhr, docs/images/uhr.jpg (Seriennummer auf dem Foto schwärzen) -->

| Schritt | Stand |
| --- | --- |
| Backup des kompletten Speichers | erledigt |
| Bootloader entsperrt | erledigt |
| LineageOS 20 (Android 13) läuft | erledigt |
| Mittlere Taste umbelegt | erledigt |
| Bootzeit von über 5 Minuten auf unter 1 Minute gesenkt | erledigt |
| Eigene Kiosk-App | läuft |

## Problem

- Der Touchscreen reagierte nicht mehr, die Sprachsteuerung lief noch.
- Nach dem Werksreset fand die Google-Home-App die Uhr nicht mehr, weder unter iOS noch unter Android. Ohne diese Einrichtung startet die Uhr nicht.
- Ein Fix von Google ist nicht zu erwarten: Der Assistant wird auf Lautsprechern und Displays [ab dem 2. August 2027 abgeschaltet](https://borncity.com/news/google-assistant-abschaltung-auf-smart-speakern-startet-am-2-august-2027/), und für mehrere Smart Displays anderer Hersteller gibt es [schon seit 2023 keine Updates mehr](https://liliputing.com/google-assistant-ends-support-for-third-party-smart-displays/).

## Analyse

### Hardware

| | |
| --- | --- |
| SoC | MediaTek MT8167 |
| Speicher | 1 GB RAM, 4 GB eMMC |
| Display | 800x480, 240 dpi |
| ABI | nur 32 Bit (`armeabi-v7a`) |
| Sensor | Lichtsensor (`android.sensor.light`) |
| Tasten | Leiser, Mitte, Lauter |

### Touchscreen

Berührungen kommen nur sporadisch an, teils mit unsinnigen Koordinaten (zum Beispiel X = -100). Der Sensor ist vermutlich teilweise defekt. Die App muss deshalb komplett über die drei Tasten bedienbar sein.

### Mittlere Taste

Die Taste meldet `KEY_MICMUTE` (Scancode 248), schaltet aber den Bildschirm aus. Der Grund steht im Keylayout des Herstellers, `/vendor/usr/keylayout/Generic.kl`:

```
key 248   POWER
```

### Langsames Booten

Mit LineageOS brauchte die Uhr über 5 Minuten zum Hochfahren, einmal mit Kernel Panic (`kernel_panic,oom`). Auffällig: Rund 800 MB RAM fehlten, obwohl alle Prozesse zusammen kaum etwas belegten. Die Statistik des Grafiktreibers (`/sys/kernel/debug/pvr/memtrack_stats`) zeigte den Grund, die Boot-Animation:

| Sekunden nach dem Start | Grafikspeicher der Boot-Animation | Freier RAM |
| --- | --- | --- |
| 32 | 52 MB | 631 MB |
| 42 | 388 MB | 313 MB |
| 83 | 598 MB | 115 MB |
| 91 | 668 MB | 33 MB |

## Lösung

> [!WARNING]
> Entsperren und Flashen löschen alle Daten und können das Gerät unbrauchbar machen. Ohne vollständiges Backup nicht anfangen.

1. **Backup.** Kompletter eMMC-Dump mit mtkclient, inklusive boot1, boot2, aller Partitionen und Prüfsummen.
2. **Bootloader entsperren** mit mtkclient. Danach zeigt die Uhr beim Start "Orange State".

   ```
   mtk e metadata,userdata,md_udc
   mtk da seccfg unlock
   ```

3. **LineageOS flashen** per fastboot. Verwendet wurde ein LineageOS-20-GSI (Android 13, Variante `a64_bvS`: 32 Bit, ohne Google-Apps, mit su).

   ```
   fastboot flash super super.img
   fastboot --disable-verity --disable-verification flash vbmeta vbmeta.img
   fastboot flash boot boot.img
   fastboot -w
   ```

4. **Grundeinstellungen** per ADB: 24-Stunden-Format, Bildschirm bleibt am Strom an, Animationen aus.

### Mittlere Taste umbelegen

Android sucht Keylayouts auch unter `/data/system/devices/keylayout/`. Eine Datei mit dem Namen des Eingabegeräts hat dort Vorrang vor der `Generic.kl` des Herstellers. Die System- und die Vendor-Partition bleiben also unverändert.

[mtk-pmic-keys.kl](device/keylayout/mtk-pmic-keys.kl) legt die Taste auf `F9`. Android selbst macht damit nichts, der Tastendruck landet direkt in der App.

```
adb push device/keylayout/mtk-pmic-keys.kl /data/local/tmp/
adb shell
/system/xbin/su
mkdir -p /data/system/devices/keylayout
cp /data/local/tmp/mtk-pmic-keys.kl /data/system/devices/keylayout/
chown -R system:system /data/system/devices
chmod 755 /data/system/devices /data/system/devices/keylayout
chmod 644 /data/system/devices/keylayout/mtk-pmic-keys.kl
reboot
```

Nach dem Neustart zeigt `adb shell dumpsys input` beim Gerät `mtk-pmic-keys` die neue Datei als `KeyLayoutFile` an.

Rückgängig machen: Datei löschen und neu starten. Solange die Belegung aktiv ist, hat die Uhr keine Ein/Aus-Taste mehr.

### Boot-Animation abschalten

[local.prop](device/local.prop) schaltet die Animation ab. Android liest die Datei auf Entwickler-Builds (userdebug) bei jedem Start. Danach ist die App 56 statt über 300 Sekunden nach dem Start da.

```
adb push device/local.prop /data/local/tmp/
adb shell
/system/xbin/su
cp /data/local/tmp/local.prop /data/local.prop
chown root:root /data/local.prop
chmod 644 /data/local.prop
reboot
```

### Doppeltipp abschalten

Der defekte Touchscreen meldet Berührungen, die es nicht gibt. LineageOS kann das als Doppeltipp verstehen und den Bildschirm ausschalten.

```
adb shell content insert --uri content://lineagesettings/system --bind name:s:double_tap_sleep_gesture --bind value:s:0
```

Firmware-Images und Backups sind bewusst nicht in diesem Repo, siehe [Quellen](#quellen).

## Eigene App

Eine Kiosk-App in Kotlin, ohne zusätzliche Bibliotheken, weil die Uhr nur 1 GB RAM hat.

| Funktion | Stand |
| --- | --- |
| Vollbild im Querformat, Uhrzeit und Datum | erledigt |
| Diashow aus `/sdcard/Pictures/Uhr`, neues Bild alle 5 Minuten | erledigt |
| Leiser / Lauter: Bild zurück / vor | erledigt |
| Mittlere Taste: volle oder automatische Helligkeit | erledigt |
| Mittlere Taste doppelt: schlanke Uhr mit Datum oben links oder große Uhrzeit aus Glas im Stil von Apples "Liquid Glass" (AGSL-Shader) | erledigt |
| Regler für die Glas-Uhr (Größe, Dicke, Milchigkeit, Lichtbrechung …): Rechtsklick im scrcpy-Fenster | erledigt |
| Touchscreen abgeschaltet: die App ignoriert ihn, die Maus im scrcpy-Fenster geht weiter | erledigt |
| Lauter doppelt: GIF aus `/sdcard/Pictures/Uhr/GIF` als Hintergrund, bis Leiser oder Lauter gedrückt wird | erledigt |
| Leiser doppelt: Bilder gemischt oder nach Dateiname, sortiert wie im Windows-Explorer | erledigt |
| Leiser und Lauter zusammen: auf neue Bilder von Syncthing warten und gleich zeigen | erledigt |
| Tastentöne, von der App selbst berechnet | erledigt |
| Nachtmodus im Dunkeln: schwarzer Bildschirm, nur eine stark gedimmte Uhrzeit in fetten Ziffern wie bei einer Klappzahlenuhr. Ein Tastendruck holt die Diashow für 5 Minuten zurück | erledigt |
| Startet nach dem Boot von selbst | erledigt |
| Neue Bilder kommen per Syncthing vom PC | erledigt |

Bauen und installieren (Android-SDK mit API 37 und JDK 21 vorausgesetzt):

```
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant dev.clockrevival.kiosk android.permission.READ_MEDIA_IMAGES
adb shell cmd package set-home-activity dev.clockrevival.kiosk/.MainActivity
```

Die letzte Zeile macht die App zum Startbildschirm. An die Android-Einstellungen kommt man weiterhin mit `adb shell am start -a android.settings.SETTINGS`.

### Bilder vom PC abgleichen

[Syncthing](https://syncthing.net/) hält den Bilder-Ordner auf der Uhr auf dem Stand des PCs, ohne Cloud. Auf der Uhr läuft dafür [Syncthing-Fork](https://f-droid.org/packages/com.github.catfriend1.syncthingfork/).

- Der PC sendet nur, die Uhr empfängt nur. Was am PC gelöscht wird, verschwindet auch auf der Uhr und liegt dort noch 14 Tage im Papierkorb.
- Globale Suche, Relays und NAT sind auf beiden Seiten aus, der Abgleich bleibt im Heimnetz.
- Auf der Uhr muss in den Einstellungen unter "Verhalten" der Autostart an sein.

Den Speicherzugriff bekommt die App per ADB:

```
adb shell appops set com.github.catfriend1.syncthingfork MANAGE_EXTERNAL_STORAGE allow
adb shell cmd deviceidle whitelist +com.github.catfriend1.syncthingfork
```

<!-- TODO: Screenshots, docs/images/ -->

## Quellen

- [mtkclient](https://github.com/bkerler/mtkclient): Backup und Bootloader-Unlock für MediaTek-Geräte
- [octathorp/x04g_tools](https://github.com/octathorp/x04g_tools): Werkzeuge speziell für die X04G
- XDA-Thread [Xiaomi Mi Smart Clock - Development guide, GSI](https://xdaforums.com/t/xiaomi-mi-smart-clock-development-guide-gsi.4629771/)
- [LineageOS](https://lineageos.org/) und [Phh-Treble](https://github.com/phhusson/treble_experimentations): Grundlage des GSI
- [postmarketOS-Wiki zur X04G](https://wiki.postmarketos.org/wiki/Xiaomi_Mi_Smart_Clock_(xiaomi-x04g)): Hardware-Details
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass): Vorbild für die Lichtbrechung am Glasrand
- [Syncthing](https://syncthing.net/) und [Syncthing-Fork](https://github.com/researchxxl/syncthing-android): Abgleich der Bilder

Dies ist ein privates Bastelprojekt ohne Verbindung zu Xiaomi oder Google.
