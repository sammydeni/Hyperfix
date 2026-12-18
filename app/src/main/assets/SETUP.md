# Hyperfix setup for Xiaomi 18 Pro CN

## 1. Start Shizuku

Install Shizuku from its official source. Hyperfix uses its elevated Android permissions for the AI key, FCM protection and other system tools. No root is required.

1. In Settings → About phone, tap OS version repeatedly to unlock Developer options.
2. Connect to Wi-Fi. Under Additional settings → Developer options, enable USB debugging and Wireless debugging.
3. In Shizuku, choose Pairing. In Wireless debugging, choose Pair device with pairing code. Enter the code in the Shizuku notification, then tap Start in Shizuku.
4. Open Hyperfix → Home → Shizuku → Authorise. Confirm that it says Running and authorised.

After restarting the phone, start Shizuku again if it is stopped. Keep pairing codes private.

## 2. Keep services running

1. Open Home → Battery restrictions and allow unrestricted background use. In HyperOS app settings, choose Battery saver → No restrictions for Hyperfix and Shizuku where available.
2. Allow Background autostart for both apps. Allow notifications for service warnings and pairing.
3. For extra reliability, open Home → Accessibility and enable Hyperfix. This optional service keeps the process alive. It does not read screen content or filter keys.

Reopen Hyperfix and check the dashboard. Menu names vary by HyperOS version.

## 3. Set up the AI button

In HyperOS Settings, search for AI button. Set Single tap (or Single press) to None. Disable any other AI button remapper. Leave the long press assigned in HyperOS.

In Hyperfix → AI key, choose Single press and Double press, then enable Continuous listening. The defaults are Circle to Search and Camera. Select No action for double press to remove the wait for a second tap.

Test the physical button on an unlocked screen. If two actions fire, recheck the system assignment. Lock screen actions are limited.

## 4. Enable Circle to Search

Enable Basic Google services if your ROM offers that switch. Install or update Google and Speech Recognition & Synthesis by Google from Google Play. Both were installed on the test phone.

In Settings, search for Digital assistant app. Choose Google and enable Use screenshot or screen context if available. Open Google once and complete its setup.

Set Single press to Circle to Search in Hyperfix. Press the AI button on a normal unlocked page and check that Google lets you select text or an image. Availability depends on Google, your ROM and the current screen.

## 5. Protect notifications

Open Alerts → FCM protection. Use FCM details → Full check now to check Google Play services and the push connection. Grant notification permission to each receiving app and check its battery restrictions.

Open History → Last 24 hours to review recent Play services events. Filter by app, failures or network and Doze. An app filter keeps network events for context. A successful handoff does not prove a notification was displayed. Retries count as separate attempts. Hyperfix stores event times, types and package names locally, without notification text or message IDs. The window depends on available Android logs and the local limit of 2,000 events or about 110 KB. Clear removes the timeline. Stopping FCM protection clears its stored history and counters.

Under App protection → Manage apps, FCM marks apps with a visible push receiver or messaging service. This does not confirm active registration. Other launchable apps can be selected manually. Only the main phone profile is supported.

Auto unstop clears the stopped state for selected apps while FCM protection runs. Aurogon FCM adds a HyperOS rule allowing the push broadcast when an app is frozen. HyperOS Autostart and Battery change the system settings for that app. Exemptions may increase battery use.

Nighttime protection is experimental and off by default. It adds a Google Play services exemption that can also apply during the day. Deep Doze stays enabled. If Nighttime mode disconnects the network, messages must wait for connectivity.

Stopping FCM protection pauses checks. Undo system changes individually before uninstalling. Test with a real message while the screen is off. A connected client alone does not confirm delivery.

## 6. Install APKs

Open Home → APK installer → Choose files. Select one APK, a base APK with its splits, or a supported APK archive. Check the source, package, version and signing certificate before confirming. HyperOS may ask for Install via USB.

To open APKs directly, select Hyperfix Installer and Always when Android offers the choice. Some file managers use their own installer.

In Morphe Manager, reopen the installer list after updating Hyperfix. Select Hyperfix Installer as the external installer. The default system option may still open HyperOS. Hyperfix declares REQUEST_INSTALL_PACKAGES for discovery. Review each APK before confirming installation through Shizuku.

## 7. Colours, themes and wallpapers

Open Style → System colours to choose a palette or restore the previous colour. In Wallpapers, choose separate home and lock images. Keep saves a local copy and restores it if it changes.

Theme protection is optional and can cancel unrelated system alarms. Leave it off unless you understand the confirmation. Review Side effects and check important reminders. To undo the block, turn it off and reboot. Import and apply themes in a compatible theme manager.

## 8. Battery and privacy

During a measurement, Battery → Current session refreshes every 30 seconds while the page is open. Use Refresh for an immediate reading. Choose Overview, Display, Standby or Apps to explore the current interval. Reading statistics keeps the original start and does not save a report.

Open Battery → Android usage → Read usage for local Android estimates. Copy summary excludes the app list. Battery → Discharge starts a measurement when you unplug and saves it in Measurement history when you reconnect power. Both switches are on by default. Keep Shizuku and Hyperfix Accessibility running. Avoid rebooting during a measurement. If automatic finish is off, tap Finish before charging.

Finish opens a report for the measured interval. Tap an app for foreground, background and foreground service estimates. The display bar splits time, not energy. Use Measurement history to reopen the last seven reports. A previous summary can be reopened without per-app data. Android rounds energy readings, and brief tests can show no level change. Compare longer, similar sessions.

Settings, app selections, usage reports and saved wallpapers stay on the device. Review diagnostics before sharing. To stop using Hyperfix, turn off its active features, revoke Shizuku access and disable its Accessibility service.
