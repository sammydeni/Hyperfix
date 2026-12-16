# Hyperfix

[Download the latest release](https://github.com/sammydeni/Hyperfix/releases/latest) · [Setup guide](app/src/main/assets/SETUP.md)

An independent Android utility for the **Xiaomi 18 Pro CN** running HyperOS. The development build was tested on Android 17 with HyperOS 4.0.33. Other models and firmware builds may use different system services or hardware key codes.

[Read the complete setup guide](app/src/main/assets/SETUP.md) or tap **Setup guide** on the Hyperfix dashboard.

## Quick start

1. Install the APK and start [Shizuku](https://shizuku.rikka.app/guide/setup/) using wireless debugging. Authorise Hyperfix in Shizuku. Check the service after every reboot.
2. Allow **Background autostart** and set battery saver to **No restrictions** for Hyperfix and Shizuku. Enable notifications. The optional Accessibility service helps keep Hyperfix alive.
3. In HyperOS Settings, search for **AI button**. Set **Single tap → None** to prevent conflicts. Disable other button remappers.
4. For Circle to Search, enable Google services and update [Google](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) and [Speech Recognition & Synthesis](https://play.google.com/store/apps/details?id=com.google.android.tts). Both were present in the tested setup. Set Google as your digital assistant and allow screen context. [Availability varies by device](https://support.google.com/android/answer/14508957?hl=en).
5. In **AI key**, configure the single and double press actions. Turn on **Continuous listening** and test the physical button on an unlocked screen. HyperOS handles long presses.

## What you can do

- **AI key** assigns shortcuts such as Circle to Search, camera, media controls, flashlight and app launch.
- **Alerts** checks the Google push connection and can reconnect Play services. You can opt into reactivating selected apps after closing them. Delivery still depends on the network, Google and the receiving app.
- **Style** changes system colours and manages home and lock screen wallpapers independently.
- **Battery** shows local use estimates and measures idle drain.
- **APK installer** reviews APKs and split packages before installing through Shizuku. Only install software you trust. Android or HyperOS can still show additional prompts.

## Permissions and limits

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

Includes the [Shizuku API licence](app/src/main/assets/LICENSE-Shizuku). Hyperfix is independent of Xiaomi, Google and Shizuku.
