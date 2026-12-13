# Technical guide

Detailed documentation of the analysis, the changes made to the device and the app. For an overview see the [README](../README.md).

- [Hardware](#hardware)
- [Analysis](#analysis)
- [Installing LineageOS](#installing-lineageos)
- [Device configuration](#device-configuration)
- [App](#app)
- [Photos and GIFs](#photos-and-gifs)
- [Photo sync](#photo-sync)

## Hardware

| Component | Details |
| --- | --- |
| SoC | MediaTek MT8167 |
| Memory | 1 GB RAM, 4 GB eMMC |
| Display | 800x480, 240 dpi |
| ABI | 32 bit only (`armeabi-v7a`) |
| Sensor | Ambient light (`android.sensor.light`) |
| Buttons | Volume down, middle, volume up |

## Analysis

### Touchscreen

Touches are registered only sporadically, sometimes with invalid coordinates (for example X = -100). The sensor is probably partly defective, so the app has to be fully usable with the three buttons.

### Middle button

The button reports `KEY_MICMUTE` (scan code 248) but turns the screen off. The cause is the vendor key layout, `/vendor/usr/keylayout/Generic.kl`:

```
key 248   POWER
```

### Slow boot

With LineageOS the clock took over 5 minutes to boot, once ending in a kernel panic (`kernel_panic,oom`). About 800 MB of RAM were missing although all processes combined used very little. The statistics of the graphics driver (`/sys/kernel/debug/pvr/memtrack_stats`) identified the boot animation as the cause:

| Seconds after start | Graphics memory of the boot animation | Free RAM |
| --- | --- | --- |
| 32 | 52 MB | 631 MB |
| 42 | 388 MB | 313 MB |
| 83 | 598 MB | 115 MB |
| 91 | 668 MB | 33 MB |

## Installing LineageOS

> [!WARNING]
> Unlocking and flashing erases all data and can brick the device. Do not start without a complete backup.

1. **Back up** the entire eMMC with mtkclient, including boot1, boot2, all partitions and checksums. There is no official firmware download for the X04G, so this backup is the only way back. See [BackupFlash](https://github.com/octathorp/x04g_tools/blob/master/howtos/BackupFlash.md).
2. **Unlock the bootloader** with mtkclient. The clock then shows "Orange State" on every boot.

   ```
   mtk e metadata,userdata,md_udc
   mtk da seccfg unlock
   ```

3. **Prepare the images.** This project uses a LineageOS 20 GSI (Android 13, variant `a64_bvS`: 32-bit userspace, no Google apps, with su). The images are built from your own backup as described in [WorkingWithGSI](https://github.com/octathorp/x04g_tools/blob/master/howtos/WorkingWithGSI.md):

   - `super.img`: the original super partition with the GSI as its system image
   - `boot.img`: the original boot partition with a changed kernel command line. It sets SELinux to permissive, without which the GSI does not boot
   - `vbmeta.img`: the vbmeta partition image, flashed with verification disabled in the next step

4. **Flash the images** via fastboot.

   ```
   fastboot flash super super.img
   fastboot --disable-verity --disable-verification flash vbmeta vbmeta.img
   fastboot flash boot boot.img
   fastboot -w
   ```

5. **Apply basic settings** via ADB: 24-hour format, screen stays on while plugged in, animations and Bluetooth off.

   ```
   adb shell settings put system time_12_24 24
   adb shell settings put global stay_on_while_plugged_in 7
   adb shell settings put global window_animation_scale 0
   adb shell settings put global transition_animation_scale 0
   adb shell settings put global animator_duration_scale 0
   adb shell cmd bluetooth_manager disable
   ```

Firmware images and backups are deliberately not part of this repository, see [Credits](../README.md#credits).

### Security

The modified clock is less protected than a regular Android device:

- The GSI used here has the security patch level of November 2022. Later fixes are missing, for example for [CVE-2023-45866](https://source.android.com/docs/security/bulletin/2023-12-01), which lets attackers within Bluetooth range inject keystrokes. Keep Bluetooth off, the app does not need it.
- Root access and permissive SELinux weaken the protection between apps. Use the clock only in a trusted home network and install only apps you trust.
- Anyone with physical access can read all data via USB, including the photos and the Wi-Fi password. Erase the clock before giving it away.

## Device configuration

### Remapping the middle button

Android also looks for key layouts in `/data/system/devices/keylayout/`. A file named after the input device takes precedence over the vendor's `Generic.kl`, so the system and vendor partitions remain unchanged.

[mtk-pmic-keys.kl](../device/keylayout/mtk-pmic-keys.kl) maps the button to `F9`. Android does not use this key itself, so the press goes directly to the app.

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

After the reboot, `adb shell dumpsys input` lists the new file as `KeyLayoutFile` of the device `mtk-pmic-keys`.

To revert, delete the file and reboot. While the mapping is active, the clock has no power button.

### Disabling the boot animation

[local.prop](../device/local.prop) disables the animation. Android reads this file on every boot of a userdebug build. The app is then ready 56 seconds after power-on, compared to over 300 seconds before.

```
adb push device/local.prop /data/local/tmp/
adb shell
/system/xbin/su
cp /data/local/tmp/local.prop /data/local.prop
chown root:root /data/local.prop
chmod 644 /data/local.prop
reboot
```

### Disabling double tap to sleep

The defective touchscreen reports touches that never happened. LineageOS can interpret them as a double tap and turn the screen off.

```
adb shell content insert --uri content://lineagesettings/system --bind name:s:double_tap_sleep_gesture --bind value:s:0
```

### Operating the clock without touch

[scrcpy](https://github.com/Genymobile/scrcpy) mirrors the screen to a PC, where the clock can be controlled with the mouse, for example to connect to Wi-Fi. [scrcpy-watch.ps1](../tools/scrcpy-watch.ps1) opens the window automatically after every reboot of the clock:

```
powershell -ExecutionPolicy Bypass -File tools\scrcpy-watch.ps1 -ScrcpyDir C:\scrcpy
```

## App

- **Slideshow:** the photo changes every 5 minutes. Sorting by name matches Windows Explorer.
- **Glass clock:** an AGSL shader refracts the photo behind the digits. Size, stroke, milkiness and refraction are adjustable via right click in the scrcpy window.
- **Night mode** starts when the light sensor reports darkness and shows only a heavily dimmed clock. Pressing a button brings the slideshow back for 5 minutes.
- **Button sounds** are synthesized by the app and differ for each button and gesture.
- **Touch input** from the defective touchscreen is ignored. Mouse input via scrcpy still works.
- **Languages:** English and German.

### Building and installing

Requires the Android SDK with API level 37 and JDK 21. Outside Android Studio, the environment variable `ANDROID_HOME` must point to the SDK.

```
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant dev.clockrevival.kiosk android.permission.READ_MEDIA_IMAGES
adb shell cmd package set-home-activity dev.clockrevival.kiosk/.MainActivity
```

The last command makes the app the home screen. The Android settings remain accessible with `adb shell am start -a android.settings.SETTINGS`.

## Photos and GIFs

The repository contains no photos. The app reads them from a fixed folder on the clock:

| Content | Folder on the clock | Formats |
| --- | --- | --- |
| Photos | `/sdcard/Pictures/Uhr` | JPG, PNG, WebP, HEIC |
| GIFs | `/sdcard/Pictures/Uhr/GIF` | GIF |

- Photos must be directly in the folder, subfolders are not searched.
- GIFs can also be in the main folder or in a subfolder with another name. If there are several, the app picks one at random.
- The display has an aspect ratio of 5:3. Other photos are cropped to the center.
- Damaged files and extreme proportions are skipped. GIFs can be up to 2000 pixels wide and high.

Create the folders and copy files from a PC, replacing the example path with your own folder:

```
adb shell mkdir -p /sdcard/Pictures/Uhr/GIF
adb push "C:\Path\to\your\photos\." /sdcard/Pictures/Uhr/
```

"Uhr" is German for clock. To use another folder name, change `PHOTO_FOLDER` in [MainActivity.kt](../app/src/main/kotlin/dev/clockrevival/kiosk/MainActivity.kt).

## Photo sync

Optional, as an alternative to copying files manually.

[Syncthing](https://syncthing.net/) keeps the photo folder on the clock in sync with a folder on the PC, without a cloud service. The clock runs [Syncthing-Fork](https://f-droid.org/packages/com.github.catfriend1.syncthingfork/).

1. Create a photo folder anywhere on the PC, with a subfolder `GIF` for GIFs.
2. Add this folder to Syncthing on the PC with the type "Send Only" and share it with the clock.
3. Accept the folder on the clock with the type "Receive Only" and the path `/storage/emulated/0/Pictures/Uhr`.

Notes:

- The PC only sends, the clock only receives. Photos deleted on the PC are also removed from the clock, where this setup keeps them in a trash folder for 14 days (file versioning on the clock).
- Global discovery, relays and NAT traversal can be disabled on both sides, so that all traffic stays on the local network.
- Autostart must be enabled in the behavior settings of the app on the clock.

Storage access is granted via ADB:

```
adb shell appops set com.github.catfriend1.syncthingfork MANAGE_EXTERNAL_STORAGE allow
adb shell cmd deviceidle whitelist +com.github.catfriend1.syncthingfork
```
