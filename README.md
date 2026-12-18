[![Hyperfix — Your HyperOS toolkit for Xiaomi 18 Pro CN. Watch the 30-second tour.](docs/showcase/hyperfix.svg)](#tour)

<p align="center">
  <strong><a href="https://github.com/sammydeni/Hyperfix/releases/latest">Download Hyperfix</a></strong> ·
  <a href="app/src/main/assets/SETUP.md">Setup guide</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#credits">Credits</a>
</p>

Press the AI button once to search what’s on your screen. Press it twice to open the camera. When a notification arrives late, check whether Google Play services is still connected.

**Hyperfix** brings these everyday controls together on the **Xiaomi 18 Pro CN**. It uses [Shizuku](https://github.com/RikkaApps/Shizuku) to work with HyperOS without root. Pick the features you need and leave the rest switched off.

## Tour

<a href="https://github.com/sammydeni/Hyperfix/releases/download/v1.40/Hyperfix-Tour-EN.mp4"><img align="right" width="216" src="docs/showcase/tour.gif" alt="Silent preview of the Hyperfix tour. Select to download the video with sound."></a>

**[Get the 30-second tour with sound](https://github.com/sammydeni/Hyperfix/releases/download/v1.40/Hyperfix-Tour-EN.mp4)** · English · MP4 · 5 MB

**AI key** · Assign separate actions to single and double presses. Start Circle to Search, toggle the flashlight, control music or launch an app. HyperOS keeps the long press.

**Power button** · In **AI key → Power button**, enable or disable the Google assistant shortcut (hold for 0.5 seconds) and Google Wallet (double press) independently. Choose Gemini in Google first. Hyperfix leaves your default assistant and payment app unchanged.

**Alerts** · Review up to 24 hours of local events by app, network state and failed attempts. Check the Firebase Cloud Messaging (FCM) connection and reconnect Google Play services when needed. Manage Auto unstop, Aurogon, Autostart and battery exemptions per app. Optional nighttime protection keeps deep Doze enabled and requires a working network. After an observed outage, Hyperfix requests a reconnect if the network returns and the push socket is still missing. History shows the first 15 minutes of recorded handoffs and failures after an overnight outage. A handoff does not guarantee a visible notification. Delivery still depends on the network, Google and the receiving app.

**APK installer** · Review the package, version and signing certificate in English before installing an APK or a set of splits. Android or HyperOS may still show system prompts. Only install software you trust.

**Style** · Pick a system colour palette and set home and lock screen wallpapers separately. Optional theme protection can help keep an applied MTZ theme from resetting. [Read the alarm warning first](#permissions-and-limits).

**Battery** · Automatically start on unplug and save on reconnect, or use manual controls. Compare screen-on and screen-off drain, deep Doze and per-app estimates across the last seven measurements.

<br clear="all">

## Live battery readings

Open **Battery → Current session** to review screen time, drain, standby and app usage without stopping the measurement. Readings refresh every 30 seconds while the page is open. Android may update energy estimates less frequently.

## Screenshots

<p align="center">
  <a href="docs/showcase/dashboard.png"><img src="docs/showcase/dashboard.png" width="32%" alt="Hyperfix dashboard and service status"></a>
  <a href="docs/showcase/ai-key.png"><img src="docs/showcase/ai-key.png" width="32%" alt="AI key shortcuts and listening controls"></a>
  <a href="docs/showcase/guide.png"><img src="docs/showcase/guide.png" width="32%" alt="Built-in setup guide"></a>
</p>

*Dashboard, AI key and setup guide. Cropped from the 1.40 development build on a Xiaomi 18 Pro CN running Android 17 and HyperOS 4.0.33.*

## Quick start

Other models and firmware versions may use different system services or key codes. Open the [full setup guide](app/src/main/assets/SETUP.md) here or tap **Setup guide** on the dashboard.

1. Install the APK and start [Shizuku](https://shizuku.rikka.app/guide/setup/) using wireless debugging. Authorise Hyperfix in Shizuku. Check the service after every reboot.
2. Allow **Background autostart** and set battery saver to **No restrictions** for Hyperfix and Shizuku. Enable notifications. The optional Accessibility service helps keep Hyperfix alive.
3. In HyperOS Settings, search for **AI button**. Set **Single tap → None** to prevent conflicts. Disable other button remappers.
4. For Circle to Search, enable Google services and update [Google](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) and [Speech Recognition & Synthesis](https://play.google.com/store/apps/details?id=com.google.android.tts). Both were present in the tested setup. Set Google as your digital assistant and allow screen context. [Availability varies by device](https://support.google.com/android/answer/14508957?hl=en).
5. In **AI key**, configure the single and double press actions. Turn on **Continuous listening** and test the physical button on an unlocked screen. HyperOS handles long presses.

## Permissions and limits

Hyperfix declares REQUEST_INSTALL_PACKAGES so external installer lists such as Morphe Manager can discover it. Choose Hyperfix Installer in the calling app. Installation still requires your confirmation and Shizuku.

Shizuku grants powerful shell-level access. The AI key listener filters for the dedicated key. Accessibility is optional and cannot read window contents. The Google assistant may receive screen context when invoked. Hyperfix stores preferences, selected app names and saved wallpapers locally. No analytics or tracking SDK is included. Review diagnostics before sharing.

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
