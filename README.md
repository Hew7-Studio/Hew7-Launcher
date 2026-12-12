<p align="center">
  <img src="brand/tv-banner-1280x720.png" alt="Hew7" width="480">
</p>

# Hew7

**A launcher for Android TV and Google TV.** One clean app dock, living wallpapers, the time,
weather and a greeting that changes through the day, and a weather screensaver. No accounts, no
ads, no tracking.

![Home screen](docs/screenshots/01-home.jpg)

| | |
|---|---|
| ![App dock and Spotlight](docs/screenshots/02-dock.jpg) | ![Weather for the next hours](docs/screenshots/05-weather.jpg) |
| ![Settings](docs/screenshots/03-settings.jpg) | ![Machine Room](docs/screenshots/04-machine-room.jpg) |
| ![What's new in Settings › About](docs/screenshots/07-whats-new.jpg) | ![Christmas on the screensaver](docs/screenshots/06-screensaver.jpg) |

## Features

- **Spotlight:** select an app and the screen follows it: a glow in the app's colour, its artwork,
  and **Now playing** (what's playing or paused in it, with progress), or what it last played, or
  when you last opened it.
- **Follows the day:** the picture warms around sunrise and sunset and dims at night.
- **App dock** in the order you choose, seven apps at a time with page dots: the selected app
  lifts out in 3D, the highlight walks to the middle and the apps glide past it. A hidden Play Store
  tile sits before the first app, plus reordering and an app menu (long-press or the remote's Menu
  button).
- **Wallpapers** that change every few minutes: Bing daily images or random photos, decoded at
  your screen's size.
- **Readable on any picture:** text and buttons pick light or dark ink from the wallpaper behind
  them; light and dark theme switch at sunrise and sunset.
- **Weather screensaver:** a slowly drifting clock with a glass weather pill and a glass card
  (Now playing, or the TV and network), in ink that follows the picture. Rain, snow, sun and stars
  land on the text and glass. Energy saving: **Calm After** stops the animation (CPU drops from
  ~100% to almost nothing) and **Sleep After** puts the TV in standby.
- **Machine Room:** live CPU, memory, storage and network gauges, plus **Running Apps** to close
  apps one at a time or all at once.
- **Seasonal touches:** the home screen follows the season (petals, fireflies, leaves, snow), and
  on festive days the screensaver is simply decorated, with a little visitor by the weather pill.
  Festivals follow where you live, or the region you choose.
- **Settings:** a glass panel with five sections across the top (Look, Home, Screensaver, Quick
  Settings, About). Nothing changes as you move around: OK on a setting, Left and Right to pick,
  OK to keep or Back to cancel.
- **Quick Settings:** Display and Sound, Network, Bluetooth and Remotes, Accessibility, Apps,
  Accounts, Remote Buttons, All TV Settings, and **Power** (Sleep, Restart, Shut Down).
- **Remote Buttons:** Hew7 reads each button's name from your TV, so any remote works. Set what
  Settings, Apps, Menu, colour and other buttons do; app buttons (Netflix, YouTube, Prime Video…)
  open their apps from anywhere.
- Light: about 14 MB (most of it the festive visitors), ~100 MB of memory, and nothing drawn while idle.

## Install

You set Hew7 up from another device on the same Wi-Fi as the TV: a Windows PC, a Mac, a Linux
computer or an Android phone. It sends the TV [ADB](https://developer.android.com/tools/releases/platform-tools)
commands over the network, and nothing is installed on the device itself apart from ADB. An iPhone
or iPad can't do this: iOS can't run ADB.

**On the TV first:** Settings › System › About › select **Build** 7 times to unlock Developer
options, then switch on **USB debugging** there (and **Network debugging** if it's listed). Note
the TV's IP address (Settings › Network and Internet).

**Get the files:** download this repository (Code › Download ZIP) and unzip it, then put
`Hew7.Launcher-<version>.apk` from [Releases](../../releases) in its `scripts` folder.

Then run Setup, replacing YOUR-TV-IP with your TV's IP address:

| Device | Get ADB | Set up Hew7 |
|---|---|---|
| Windows | [Platform-Tools for Windows](https://developer.android.com/tools/releases/platform-tools), unzipped into `scripts` | `powershell -ExecutionPolicy Bypass -File scripts\Hew7-Setup.ps1 -TvIp YOUR-TV-IP` |
| Mac | `brew install android-platform-tools` | `sh scripts/Hew7-Setup.sh YOUR-TV-IP` |
| Linux | your package manager's `adb` or `android-tools` | `sh scripts/Hew7-Setup.sh YOUR-TV-IP` |
| Android phone | the [Termux](https://f-droid.org/packages/com.termux/) app, then `pkg install android-tools unzip` | `sh scripts/Hew7-Setup.sh YOUR-TV-IP` (see below) |

Setup installs Hew7, gives it the permissions only ADB can give, makes it the home screen and
screensaver, and saves your TV's original settings first. On the TV, switch on **Hew7 Helper**
when the Accessibility page opens (optional, see below).

**From an Android phone:** in Termux, run `termux-setup-storage` once and allow it, then download
the ZIP and the APK with the phone's browser and run:

```sh
cd ~ && unzip -o ~/storage/downloads/Hew7-Launcher-main.zip && cd Hew7-Launcher-main/scripts
cp ~/storage/downloads/Hew7.Launcher-*.apk .
sh Hew7-Setup.sh YOUR-TV-IP
```

**To update Hew7** later, put the new APK in `scripts` and run Setup again with `-Reinstall`
(Windows) or `--reinstall` (Mac, Linux, phone).

**To go back** to the TV's own home screen, and optionally remove Hew7:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\Hew7-Undo.ps1 -TvIp YOUR-TV-IP -Uninstall
```
```sh
sh scripts/Hew7-Undo.sh YOUR-TV-IP --uninstall
```

Either Undo puts back the settings saved by either Setup, as long as the backup file
(`hew7-tv-backup-<TV address>.json` in `scripts`) is in the same folder.

When you're done, turn **USB debugging** off again in the TV's Developer options: while it's on,
any device you approve on the TV can control it (see [SECURITY.md](SECURITY.md)).

Add `-DryRun` (Windows) or `--dry-run` to see what a script would do. More in [`scripts/How to use.txt`](scripts/How%20to%20use.txt).

## Hew7 Helper (optional)

An Accessibility service you switch on yourself, after Hew7 explains what it does. It lets Hew7
do things only the TV's own system can: close apps from Running Apps (by pressing Force Stop for
you), open Display and Sound and Accounts directly, Restart and Shut Down, and make the remote's
Settings, Input, Menu and app buttons work with Hew7. It reads only the TV's settings screens and
power menu while doing these jobs, and collects nothing. While it works, it turns the TV's system
sounds off so its presses don't click, and turns them back on when it's done.

**After an update** the Helper comes back by itself on TCL TVs set up with the latest setup
script (it allows Hew7's auto-start, which TCL blocks by default). On other TVs, or if a Helper
notice appears, open Hew7 first, then go to the TV's Settings › Accessibility › Hew7 Helper and
switch it off and on again. Running the setup script again also fixes it.

## Now playing (optional)

The setup script gives Hew7 Notification access so the Spotlight and the screensaver can show
what's playing or paused in your apps. Hew7 reads only media sessions and media notifications,
ignores every other notification, and keeps what each app last played on the TV for 14 days.
Android doesn't let launchers read other apps' Continue watching lists, so an app that shares
nothing shows when you last opened it instead. Switch it off in Settings › Apps › Special app
access › Notification access.

## Build from source

Requirements: Android Studio (or JDK 17+) and the Android SDK.

```powershell
.\gradlew.bat assembleRelease   # APK
.\gradlew.bat bundleRelease     # App Bundle for Google Play
```

Without a `keystore.properties` file the release build is signed with the debug key (fine for
testing). To sign with your own key, create `keystore.properties` next to `build.gradle.kts`:

```properties
storeFile=../release-keys/your-upload-key.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Tested on a TCL Google TV (Android 11). Some features use TCL's own settings screens and fall
back to standard Android ones on other TVs.

## Privacy

Hew7 keeps your settings on the TV. For the weather it looks up your approximate location from
your internet address and asks Open-Meteo for the forecast; wallpapers come from Bing or Picsum.
Nothing else leaves the TV. Full policy: [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md).

## Disclaimer

**Use Hew7 at your own risk.** Hew7 is free software provided "as is", without warranty of any
kind. Setting it up changes your TV's settings over ADB (Android Debug Bridge), and Hew7 Helper
presses buttons on the TV's own settings screens for you. You are responsible for your TV, your
network and the devices you allow to connect to them, including turning ADB off when you're done.
To the extent the law allows, Hew7 Studio isn't liable for any damage or loss arising from using
Hew7, including data loss, a TV that needs resetting, or security incidents such as unauthorised
access to your TV or network. The binding terms are sections 15 (Disclaimer of Warranty) and 16
(Limitation of Liability) of the [GNU General Public License, version 3](LICENSE).

Found a security problem? Report it privately; see [SECURITY.md](SECURITY.md).

## Lawful use

Hew7 Launcher comes with no warranty, as the GNU General Public License, version 3 says (sections 15
and 16). Use it only on TVs and networks you own or are allowed to change, and within the law where
you live. Hew7 Studio isn't responsible for how others use, change or share copies of Hew7.

## License and trademarks

The source code is licensed under the [GNU General Public License, version 3 only](LICENSE)
(GPL-3.0-only), with [additional terms](ADDITIONAL-TERMS.md) under its section 7: anyone who shares
a copy or a changed version must show "Based on Hew7 Launcher by Hew7 Studio" with a link to this
repository, must not present it as the original or an official Hew7 product, and gets no rights to
the Hew7 names or logos. © 2026 Hew7 Studio.

Hew7 up to and including version 2.1.4 was released under the Apache License 2.0, and those
releases stay under it. The GPL-3.0 and the additional terms apply from version 2.1.5 onwards.

**"Hew7", "Hew7 Launcher", "Hew7 Studio" and the Hew7 logo are trademarks of Hew7 Studio and are
not covered by the license.** If you build your own app from this code, give it a different name,
logo and app ID; see [TRADEMARKS.md](TRADEMARKS.md).

Third-party libraries, fonts and data: [THIRD_PARTY_NOTICES.txt](THIRD_PARTY_NOTICES.txt).
Android, Android TV and Google TV are trademarks of Google LLC; Hew7 isn't affiliated with or
endorsed by Google, TCL, Netflix or other app makers.

