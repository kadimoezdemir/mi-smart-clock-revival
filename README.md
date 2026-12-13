# Mi Smart Clock Revival

LineageOS and a purpose-built Android kiosk app for the Xiaomi Mi Smart Clock (X04G), replacing the original Google software.

<p align="center">
  <img src="docs/images/clock.jpg" width="560" alt="Mi Smart Clock running the kiosk app with the glass clock over a photo">
</p>

## Background

The touchscreen of the device had failed, and after a factory reset the Google Home app no longer detected it. The clock cannot be used without that setup. Google is also [retiring Assistant on speakers and smart displays on August 2, 2027](https://9to5google.com/2026/11/20/nest-app-google-assistant/).

This project unlocks the bootloader, installs Android 13 and adds an app designed for this hardware. Everything is operated with the three physical buttons, so the defective touchscreen is not needed.

## Demo

| Controls | Night mode |
| --- | --- |
| <video src="https://github.com/user-attachments/assets/b21f993d-44d5-4c15-b48b-64d46863e8ee" controls></video> | <video src="https://github.com/user-attachments/assets/e646d240-90f2-4875-88f5-600d8b1ef3e8" controls></video> |

## Features

- Photo slideshow with a clock overlay
- Glass clock rendered with a custom AGSL shader that refracts the photo behind it
- Automatic brightness and night mode based on the ambient light sensor
- Photo sync from a PC over the local network, without cloud services
- Boot time reduced from over 5 minutes to under 1 minute
- Written in Kotlin without third-party libraries, suited to 1 GB of RAM

## Controls

| Button | Press | Double press |
| --- | --- | --- |
| Volume down | Previous photo | Shuffle or sort by name |
| Middle | Full or automatic brightness | Glass clock or compact clock with date |
| Volume up | Next photo | Animated GIF background |
| Both volume buttons | Check for new photos | |

## Adding photos and GIFs

The app shows the photos from `Pictures/Uhr` on the clock and GIFs from `Pictures/Uhr/GIF`. Files can be copied via USB or synced automatically from any folder on a PC. The [technical guide](docs/guide.md#photos-and-gifs) describes both options.

## Gallery

<p align="center">
  <img src="docs/images/orange-state.jpg" width="49%" alt="Boot screen after unlocking the bootloader">
  <img src="docs/images/recovery.jpg" width="49%" alt="Android recovery menu on the clock">
</p>
<p align="center">
  <img src="docs/images/fastboot.jpg" width="49%" alt="System image being written via fastboot">
  <img src="docs/images/workspace.jpg" width="49%" alt="Desk with the mirrored clock screen and a terminal">
</p>

## Documentation

The [technical guide](docs/guide.md) covers the hardware, the analysis of each problem, flashing, device configuration, building the app and photo sync.

## Credits

- [mtkclient](https://github.com/bkerler/mtkclient): backup and bootloader unlock for MediaTek devices
- [octathorp/x04g_tools](https://github.com/octathorp/x04g_tools): tools for the X04G
- [Xiaomi Mi Smart Clock - Development guide, GSI](https://xdaforums.com/t/xiaomi-mi-smart-clock-development-guide-gsi.4629771/): XDA thread
- [LineageOS](https://lineageos.org/) and [Phh-Treble](https://github.com/phhusson/treble_experimentations): basis of the GSI
- [postmarketOS wiki](https://wiki.postmarketos.org/wiki/Xiaomi_Mi_Smart_Clock_(xiaomi-x04g)): hardware details
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass): reference for the edge refraction
- [Syncthing](https://syncthing.net/) and [Syncthing-Fork](https://github.com/researchxxl/syncthing-android): photo sync

## License

The code is released under the [MIT License](LICENSE). Copies and derived versions must keep the copyright notice, which is included at the top of the source files together with a link to this repository.

This project is not affiliated with Xiaomi or Google.
