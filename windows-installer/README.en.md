# TV Home Installer for Windows

[English](README.en.md) | [Русский](README.md)

Run `TV-Home-Installer.exe` on Windows 10 or 11. It embeds the 3.8.2 APK used for USB installation on Android TV and Google TV with Android 8–14. The installer UI and the USB guide are in Russian. The **Инструкция** button opens the guide, and **APK для флешки** saves the APK and guide. [Downloads](../README.md#download-and-install)

The **Добавить VPN** (Add VPN) option installs the official ARM client when it is missing from the TV. After the initial download, the verified APK can be reused offline or saved to USB. Import your profile in the client on the TV. [Client setup on Android TV](https://www.happ.su/main/faq/android-tv)

1. Put the PC and TV on the same network. Open **About** on the TV and press OK seven times on **Build** or **Android TV OS build**. Go back to **Developer options** and enable network or wireless debugging. Find the TV's IPv4 address in its connected network settings. The default ADB port is 5555. Enter `IP:port` when the TV displays a different connection port. [Android developer options](https://developer.android.com/studio/debug/dev-options)
2. For wireless debugging by pairing code, use **Сопряжение…**. Enter the address and code from the TV pairing dialog. After pairing, enter the connection address and port from the main wireless debugging screen.
3. Click **Установить лаунчер** to install. By default the tool opens and verifies the new Home before disabling the stock Home. If Android reports several possible stock Home apps, click **Подключить** and select one from the list.
4. To restore the stock Home, click **Включить старый**. When the stock Home is enabled, the same button reads **Выключить старый**.

For USB installation, open the APK using the TV's file manager. Afterwards, connect the TV in the Windows installer and click **Выключить старый**. This step requires authorized ADB. Stock Home control and network debugging depend on the TV firmware. [Android ADB documentation](https://developer.android.com/tools/adb#connect-to-a-device-over-wi-fi)

ADB lets the computer connect to the TV. ADB 37.0.1 is bundled in the EXE and extracted on first use. Installation works offline over the local network. [Bundled ADB components and licenses](vendor/README.md)

To build from a repository checkout, run `windows-installer/Build.ps1` in PowerShell. The script validates the APK from `downloads/` or `export/`, compiles the installer using the local .NET Framework compiler, and writes the EXE and TXT to `export/`.

To build with the VPN APK inside, run `.\windows-installer\Build.ps1 -VpnApk 'C:\path\Happ.apk'` from the repository root. The script checks the official 4.10.1 APK and writes `export/TV-Home-Installer-Offline.exe`. A local network is enough for the first installation. [Official APK release](https://github.com/Happ-proxy/happ-android/releases/tag/4.10.1)

## PatchWall

During the first network installation on a compatible Xiaomi TV, the installer asks whether to disable PatchWall. The default choice keeps it on. If you opt in, the installer checks that TV Home Launcher opens and owns Home before it turns off PatchWall and Xiaomi’s app update service. This service can also update Xiaomi TV+ and partner apps such as Rutube and Wink.

To undo the change, connect to the same TV over ADB and choose **Восстановить PatchWall** (Restore PatchWall). The installer saves the previous configuration on the TV. Stock Home selection is a separate control. This option is available to the owner on compatible Xiaomi firmware where PatchWall is separate from Home, Settings and TV inputs.

## AirPlay

AirPlay Server 0.0.36 is included in launcher APK 3.8.2. On compatible TVs accept its first-launch offer or choose Later. Select Settings → AirPlay to install it later or open the existing receiver.

[GPL-3.0-only](../app/src/main/assets/airplay/LICENSE.txt) · [Source](https://f-droid.org/repo/io.github.jqssun.airplay_36_src.tar.gz).
