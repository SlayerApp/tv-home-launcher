# TV Home Launcher

[English](README.md) | [Русский](README.ru.md)

A lightweight Android TV / Google TV home launcher with an Apple TV-inspired interface.

**Portable build 3.8.2-portable11.** For Android TV and Google TV running Android 8–14. The launcher interface and documentation are available in English and Russian.

## Download and install

- [Download the Windows installer (.exe)](https://raw.githubusercontent.com/SlayerApp/tv-home-launcher/main/downloads/TV-Home-Installer.exe?v=3.8.1) — installs over your local network and can switch the stock launcher off and back on. The EXE includes ADB and the launcher APK.
- The Mac installer includes ADB, the APK and the USB guide. It requires macOS 15 or later and supports Apple Silicon and Intel. [Download for macOS](https://github.com/SlayerApp/tv-home-launcher/releases/tag/macos-installer-v1.0.4) · [Mac setup guide](macos-installer/README.md)
- [Download the latest launcher APK for a USB drive](https://github.com/SlayerApp/tv-home-launcher/releases/latest/download/TV-Home-Apple-Style.apk) and [the Russian TXT guide](https://raw.githubusercontent.com/SlayerApp/tv-home-launcher/main/downloads/TV-Home-USB-Instruction.txt?v=3.8.1).
- [Launcher releases, update notes and APK checksums](https://github.com/SlayerApp/tv-home-launcher/releases)
- [Windows setup in English](windows-installer/README.en.md) · [USB installation in English](docs/INSTALL.en.md) · [Windows and TXT checksums](downloads/Windows-SHA256.txt) · [APK checksum](downloads/SHA256.txt)

On 3.8.0 and later, open **Settings → Launcher update → Check for updates → Install update** and confirm in Android. On older versions, install the latest APK over your current one once. Both desktop installers include launcher 3.8.1. To change the Home button after USB installation, connect the TV with either desktop installer and use its stock launcher controls. These controls require network debugging and firmware support for changing Home.

The **Add VPN** option in the downloadable installers gets the official ARM client on first use. It can also save the client alongside the launcher for USB installation. Open **VPN** on the TV to import your own profile. [Client setup on Android TV](https://www.happ.su/main/faq/android-tv)

To install on the TV without internet access from the first run, build the desktop installer with the official 4.10.1 APK embedded. The build verifies the APK before packaging it. [Official APK release](https://github.com/Happ-proxy/happ-android/releases/tag/4.10.1) · [Windows build guide](windows-installer/README.en.md) · [Mac build guide](macos-installer/README.md#сборка)

### AirPlay

Launcher 3.8.2 includes AirPlay Server 0.0.36. After an update, supported TVs without the receiver show a one-time offer. Choose Later to skip it. To install with your remote, select **Settings → AirPlay → AirPlay Server → Install** and confirm in Android. If Android asks, allow installs from this launcher and return. The receiver can be installed offline. If already installed, the AirPlay row opens it directly.

Select Open to start the receiver. On an iPhone connected to the same local network as your TV, open **Control Center → Screen Mirroring** and select the receiver name. Choose startup behaviour in AirPlay Server.

[AirPlay Server by jqssun](https://f-droid.org/packages/io.github.jqssun.airplay/) is a separate, unmodified, developer-signed application. [Corresponding 0.0.36 source](https://f-droid.org/repo/io.github.jqssun.airplay_36_src.tar.gz) · [GPL-3.0-only](app/src/main/assets/airplay/LICENSE.txt). Supports arm64-v8a, armeabi-v7a and x86_64. Accounts and VPN subscriptions are separate. System apps can only be disabled by explicit choice.

## PatchWall

During the first network installation on a compatible Xiaomi TV, the installer asks whether to disable PatchWall. The default choice keeps it on. If you opt in, the installer checks that TV Home Launcher opens and owns Home before it turns off PatchWall and Xiaomi’s app update service. This service can also update Xiaomi TV+ and partner apps such as Rutube and Wink.

To undo the change, connect to the same TV over ADB and choose **Восстановить PatchWall** (Restore PatchWall). The installer saves the previous configuration on the TV. Stock Home selection is a separate control. This option is available to the owner on compatible Xiaomi firmware where PatchWall is separate from Home, Settings and TV inputs.

## Features

- In **Settings → Show apps**, a blue checkmark marks each visible tile. Press OK to hide or restore an app or the TV tile.

- Four large first-row tiles: kino.watch, YouTube, Kinopoisk and START; other installed TV apps appear below.
- English and Russian: **Settings → Language → Русский / English**. The choice survives app updates; the TV’s native settings keep their system language.
- Use **Settings → Launcher update → Check for updates** to find the latest stable GitHub release. Choose **Install update** when it appears and confirm in Android. On the first update, Android may ask you to allow installs from TV Home Launcher.
- Automatic discovery of newly installed TV apps and control over tile visibility.
- Inputs, VPN and network controls in a shared top capsule, with a separate settings button.
- A TV tile for the built-in tuner and custom labels for physical HDMI ports.
- A light settings menu with links to native Bluetooth, network, picture and sound settings.
- Seven bundled background themes, an On/Off switch and four times of day; all 28 images are 3840×2160. [Themes and UI resolution](docs/BACKGROUNDS.en.md).
- Weather with approximate city detection and automatic text sizing for longer city names.
- A restart shortcut that navigates to the native settings menu. The user confirms the actual restart.

The VPN button opens the client or its Google Play page. The TV uses its original screensaver and standby timers.

## Screenshots

Actual captures from the main 3.4 build on a Xiaomi MiTV-MOEU1. The portable build uses the same interface with an embedded theme. English is shown below; Russian captures are in the Russian README.

**Home screen**

![Home screen with four tiles and weather](docs/screenshots/home-en.png)

**Settings**

![Launcher settings menu](docs/screenshots/settings-en.png)

**Language selection**

![English and Russian language picker](docs/screenshots/language.png)

**Inputs**

![HDMI and TV input chooser](docs/screenshots/inputs.png)

## Background themes

[Gallery and background controls](docs/BACKGROUNDS.en.md): forest/lake, mountains, coast, paradise beach, New Year, Halloween forest and After the Bell with Johnny beside Maria. Implemented in APK 3.4; open **Settings → Background**.

Enabled state, theme and time mode are saved. Automatic follows the TV clock; Off restores the previous appearance. All 28 files are 3840×2160 upscaled approved illustrations. The tested Xiaomi reported a 1920×1080 UI on its 4K panel. [Xiaomi UI scale after restart](docs/BACKGROUNDS.en.md#xiaomi-ui-appears-enlarged-after-a-restart)

**Paradise beach — actual TV capture**

![Paradise beach wallpaper on the TV](docs/screenshots/home-beach.png)

**After the Bell at night — Johnny beside Maria**

![Night wallpaper with the four friends and Johnny](docs/screenshots/home-night.png)

**Wallpaper and time-of-day controls**

![Background selection on the TV](docs/screenshots/backgrounds-en.png)

## Tested TVs

| Model | System | Status |
| --- | --- | --- |
| Xiaomi Mini LED 55 2025, MiTV-MOEU1 (lalaland) | Android TV 14 / API 34 | Core functions checked in main 3.2; RU/EN switching and persistence and backgrounds checked in 3.4; TV/Home movement checked in 3.5 |
| KIVI 4K Android TV (bangbae) | Android 11 / API 30 | Portable 3.5: installation, Home after reboot, RU/EN, backgrounds, TV/Home movement, Bluetooth and inputs |
| XGIMI Elfin projector | Android TV | Launcher operation confirmed by the owner |
| Other Android TV / Google TV models | Declared minimum: Android 8 / API 26 | Installation and operation have not been tested on real devices yet |

Xiaomi used the main build. The two KIVI TVs were tested with the portable 3.6-portable6 APK.

See [TESTED_TVS.en.md](docs/TESTED_TVS.en.md) for actual checks and limitations.

## Weather and permissions

Weather requests start only after consent in the interface. IPWhois receives the public IP address to estimate the city. Open-Meteo and the fallback provider wttr.in receive an approximate location and can see request network metadata. GPS is not used. A VPN may change the detected city. Weather can be disabled.

Automatic navigation to the restart menu requires separately enabling “System menu helper” (“Помощник системного меню” in Russian) in Android Accessibility settings. Android grants this service access to screen content and menu control. The implementation acts only after the restart shortcut is pressed, only inside native settings, and for up to 20 seconds. It does not intercept remote keys or press the restart confirmation. Remote navigation commands are supported on Android 13+. Native menu labels and layout depend on the firmware.

AirPlay availability, VPN connectivity and playback in third-party players are separate TV or app functions, not provided by the launcher itself.

## Source and building

`app/src` contains the portable build’s source and JVM tests. Building requires JDK 17 and Android SDK 34. Commands and signing details: [BUILD.en.md](docs/BUILD.en.md).

Build validation for the Android release covered 329 passing JVM tests and 0 lint errors. The [Windows installer source](windows-installer/) includes its build script and verification program.

## Upstream and licenses

Adapted from [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv), base commit `095b71ad93d99ea28d94d97b06385709d354b795`.

- [MIT license and original notice](LICENSE)
- [Outfit font license](FONT-LICENSE-OFL.txt)
- [Upstream notices](NOTICE.md)

This project is not affiliated with Apple, Xiaomi or the developers of the third-party apps shown in the interface.

## KIVI: actual device captures

The portable build on a KIVI 4K Android TV running Android 11. These UI captures are 1920×1080; wallpaper files are 3840×2160.

![KIVI Home in English](docs/screenshots/kivi-home-en.png)

![KIVI settings in English](docs/screenshots/kivi-settings-en.png)

## Arrange tiles and restore the original Home

Hold OK on a tile or press Menu, choose Move, move this tile with the arrows, and press OK to save. Vacant dock positions stay vacant. Add to dock carries only the selected tile into the dock; Remove from dock returns it to the app grid.

To hide an app or the TV tile, hold OK and choose **Remove from Home**. Restore the tile in **Settings → Show apps**. The TV tile and Home tile can each be moved or removed from the dock.

![Independent dock positions, including an empty place](docs/screenshots/kivi-dock-3.6.png)

![Move, remove from dock and hide an ordinary app](docs/screenshots/kivi-app-menu-3.6.png)

For the tested KIVI, use the [recovery script](tools/Restore-Kivi.ps1) and [recovery guide](docs/RESTORE_KIVI.en.md). Restore only the original Home or all 15 packages from the separate cleanup profile while preserving their data. The APK itself does not disable packages.
