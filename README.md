[![Hyperfix — Your HyperOS toolkit for Xiaomi 18 Pro CN. Watch the 30-second tour.](docs/showcase/hyperfix.svg)](#tour)

<p align="center">
  <strong><a href="https://github.com/sammydeni/Hyperfix/releases/latest">Download Hyperfix</a></strong> ·
  <a href="app/src/main/assets/SETUP.md">Setup guide</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#credits">Credits</a>
</p>

Press the AI button once to search what’s on your screen. Press it twice to open the camera. When a notification arrives late, check whether Google Play services is still connected. When you want all of it off, tap one Quick Settings tile.

**Hyperfix** brings these everyday controls together on the **Xiaomi 18 Pro CN**. It uses [Shizuku](https://github.com/RikkaApps/Shizuku) to work with HyperOS without root. Pick the features you need and leave the rest switched off.

## New in 1.64

- **One switch for everything**, in Home and as a **Quick Settings tile**. It turns off the Hyperfix functions and, if you want, Shizuku+ and debugging. Tap again to bring back only what was on.
- **Turn off for an app.** Choose apps that turn everything off while they are open. It comes back by itself after you leave them, also on mobile data.
- **Clearer pages.** Home, Buttons, Notifications, Style and Tools. App lists and detailed settings open as pages, with far fewer dialogs.
- **More control.** Long press actions for the AI key, Circle to Search diagnosis, FCM profiles for several apps and screenshots kept out of the camera folder.

See the [release notes](https://github.com/sammydeni/Hyperfix/releases/latest) for the full list.

## Tour

<a href="https://github.com/sammydeni/Hyperfix/releases/download/v1.40/Hyperfix-Tour-EN.mp4"><img align="right" width="216" src="docs/showcase/tour.gif" alt="Silent preview of the Hyperfix tour. Select to download the video with sound."></a>

**[Get the 30-second tour with sound](https://github.com/sammydeni/Hyperfix/releases/download/v1.40/Hyperfix-Tour-EN.mp4)** · English · MP4 · 5 MB. Recorded with version 1.40, so some menus have moved.

**Home** · Turn everything on or off and see the state of each service and permission at a glance.

**Buttons** · Assign actions to single, double and long presses of the AI key: Circle to Search, camera, flashlight, music, sound modes, any app and more. Long press stays with HyperOS unless you release its Do Not Disturb shortcut, which you can restore later. Check and repair Circle to Search after an update. Turn the Google assistant and Google Wallet shortcuts of the Power button on or off.

**Notifications** · Keep the Firebase Cloud Messaging (FCM) connection of Google Play services alive and reconnect it after an outage. Choose protections for each app, or set a default profile for several apps and, if you want, for new ones. Review up to 24 hours of local events. A handoff to an app does not guarantee a visible notification. Delivery still depends on the network, Google and the receiving app.

**Style** · Pick a system colour palette and keep separate home and lock screen wallpapers. Optional theme protection can help keep an applied MTZ theme from resetting. [Read the alarm warning first](#permissions-and-limits).

**Tools** · Measure battery drain from unplug to reconnect, with live readings and the last seven reports. Move new screenshots out of the camera folder, so Google Photos can leave them out of its backup. Install APKs and split packages after reviewing their version and signing certificate.

<br clear="all">

## Screenshots

<p align="center">
  <a href="docs/showcase/dashboard.png"><img src="docs/showcase/dashboard.png" width="32%" alt="Home with the main switch, Turn off for an app and the Quick Settings tile"></a>
  <a href="docs/showcase/ai-key.png"><img src="docs/showcase/ai-key.png" width="32%" alt="Buttons page with the AI key actions and options"></a>
  <a href="docs/showcase/guide.png"><img src="docs/showcase/guide.png" width="32%" alt="Built-in setup guide with its eight sections"></a>
</p>

*Home, Buttons and the setup guide. Cropped, with one app name removed, from the 1.64 development build on a Xiaomi 18 Pro CN running Android 17 and HyperOS 4.0.37.*

## Quick start

Other models and firmware versions may use different system services or key codes. Open the [full setup guide](app/src/main/assets/SETUP.md) here or tap **Setup guide** in Home.

1. Install the APK and start [Shizuku](https://shizuku.rikka.app/guide/setup/) using wireless debugging. Authorise Hyperfix in Shizuku. Check the service after every reboot.
2. Allow **Background autostart** and set battery saver to **No restrictions** for Hyperfix and Shizuku. Enable notifications. The optional Accessibility service helps keep Hyperfix alive.
3. In HyperOS Settings, search for **AI button**. Set **Single tap → None** to prevent conflicts. Disable other button remappers.
4. For Circle to Search, enable Google services and update [Google](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) and [Speech Recognition & Synthesis](https://play.google.com/store/apps/details?id=com.google.android.tts). Both were present in the tested setup. Set Google as your digital assistant and allow screen context. [Availability varies by device](https://support.google.com/android/answer/14508957?hl=en).
5. In **Buttons**, choose the AI key actions. Turn on **Continuous listening** and test the physical button on an unlocked screen. Long press stays with HyperOS by default.
6. Optional: in **Home**, tap **Quick Settings tile** to add the switch to the notification shade.

## Turning everything off

The switch in **Home**, the **Quick Settings tile** and **Turn on** in the notification do the same thing. Settings and FCM history are kept.

| | Any Shizuku manager | Shizuku+ with its automation plugin |
| --- | --- | --- |
| AI key, FCM protection, screenshots | Off and on | Off and on |
| Shizuku server | Unchanged | Stopped for every app, then started again |
| USB and Wireless debugging | Unchanged | Off, then back to how they were |
| Turn off for an app | Not available | Available, needs the Accessibility service |

With Shizuku+, turn on **Allow automation apps** in the manager. That option lets any installed app ask Shizuku+ to start or stop, so decide whether you accept it. Hyperfix never turns it on. Keep **TCP mode** on to restart without Wi-Fi. After a phone restart, Shizuku+ must start once on Wi-Fi first. Turn off **Include Shizuku+ and debugging** to stop only the Hyperfix functions.

Hyperfix checks which app is in front only if you choose apps in **Turn off for an app**. It does not change or hide anything inside other apps, and Developer options and Accessibility stay on.

## Without a Shizuku manager

An external manager remains the default. Keep it if you use Shizuku with other apps. On an Android 12+ phone without one, the APK can host a single service for Hyperfix alone. Use an authorised Linux computer with Android platform tools, the matching trusted APK and the project scripts. In **Home → Shizuku**, tap **Allow once**, then run `bash scripts/local-service.sh Hyperfix.apk` within two minutes. Keep the terminal open. End the session from **Home → Shizuku**. A new session requires approval after process death or reboot.

## Permissions and limits

Hyperfix declares REQUEST_INSTALL_PACKAGES so external installer lists such as Morphe Manager can discover it. Choose Hyperfix Installer in the calling app. Installation still requires your confirmation and Shizuku.

Shizuku grants powerful shell-level access. Hyperfix uses a fixed set of operations and never opens a general shell for other apps. The AI key listener filters for the dedicated key. Accessibility is optional, cannot read window contents and is told which app is in front only if you use **Turn off for an app**. The Google assistant may receive screen context when invoked. Hyperfix stores preferences, selected app names and saved wallpapers locally. No analytics or tracking SDK is included. Review diagnostics before sharing.

FCM protection can change HyperOS background restrictions for Google Play services. Turning off monitoring does not necessarily undo earlier system changes.

**Theme protection is optional and has system-wide side effects.** It can cancel unrelated system alarms until reboot. Check important alarms and reminders. Disable the option and restart to undo the block. Hyperfix does not import MTZ files or grant theme licences.

## Build and test

Use JDK 17, Android SDK Platform 35 and Build Tools 34.0.0. Set ANDROID_HOME to your SDK directory. On Linux run the following from the project root.

```sh
./scripts/test.sh
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Tests use simulated data and generated APK fixtures. Device behaviour requires a compatible phone. A self-signed build cannot update a release signed with a different key.

The public application ID is `app.hyperfix.android`. Do not run two copies with active listeners on the same phone.

## Credits

The following projects shaped how Hyperfix works.

| Project | Inspiration |
| --- | --- |
| [Magic Rear](https://rear.896.ro/en/) | Mapping the physical AI key and keeping its listener active in the background. |
| [MiCTS](https://github.com/parallelcc/MiCTS) | Triggering Circle to Search on Xiaomi devices. MiCTS was also part of the early prototype. |
| [HyperOS FCM Fix](https://github.com/dingwen07/hyperos-fcm-fix) | Detecting when HyperOS freezes Google Play services and recovering the push connection. |
| [InstallerX Revived](https://github.com/wxxsfxyzm/InstallerX-Revived) | The package review screen and the workflow for installing split APKs. |
| HyperTheme and Zyper | Keeping applied themes active on HyperOS. HyperTheme also informed the investigation into system alarm side effects. |

ChaoMe Theme Editor was a reference during early MTZ import experiments. Theme import is outside the scope of this release.

Hyperfix uses the [Shizuku API](https://github.com/RikkaApps/Shizuku-API) for privileged operations. Its [MIT licence](app/src/main/assets/LICENSE-Shizuku) is included in the app. The interface uses Android Views and draws inspiration from Material 3 Expressive.

Hyperfix is an independent project. It is not affiliated with Xiaomi, Google or the projects listed above.
