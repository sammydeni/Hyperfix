# Hyperfix setup for Xiaomi 18 Pro CN

## 1. Start Shizuku

Install Shizuku from its official source. Hyperfix uses its elevated Android permissions for the AI key, FCM protection and other system tools. No root is required.

1. In Settings → About phone, tap OS version repeatedly to unlock Developer options.
2. Connect to Wi-Fi. Under Additional settings → Developer options, enable USB debugging and Wireless debugging.
3. In Shizuku, choose Pairing. In Wireless debugging, choose Pair device with pairing code. Enter the code in the Shizuku notification, then tap Start in Shizuku.
4. Open Hyperfix → Home → Shizuku and allow access. Confirm that it says Running and authorised.

After restarting the phone, start Shizuku again if it is stopped. Keep pairing codes private.

### Optional built-in service

On Android 12 or later without a Shizuku manager, open Home → Shizuku → Built-in service → Allow once. From an authorised computer run bash scripts/local-service.sh Hyperfix.apk within two minutes. Use the same APK on the computer and phone. Keep the terminal open. To stop, choose Home → Shizuku → End session.

The built-in service runs only Hyperfix operations. It cannot grant permissions to other apps. A new approval is needed after a reboot or if Android ends the Hyperfix process. Keep your external manager if other apps need it. Starting a session does not itself change debugging settings.

### Turn everything on or off

The Hyperfix switch at the top of Home turns off the AI key, FCM protection, profile automation and screenshot moving. With Include Shizuku+ and debugging on, it also stops Shizuku+ for every app and turns off USB debugging and Wireless debugging. A connected computer loses access. Developer options and Accessibility stay on.

Turn the switch on again to bring back only what was on before. Settings and FCM history are kept. Hyperfix stays off until you turn it on. You can also tap Turn on in the notification.

Quick Settings tile puts the same switch in the notification shade. Tap it in Home and confirm, or edit the Quick Settings panel and add Hyperfix. On a locked phone the tile asks you to unlock first.

Shizuku+ and debugging need Shizuku+ with its Locale automation plugin and Allow automation apps on. That option lets any installed app request a start or stop. Hyperfix never turns it on. To restart without Wi-Fi, also keep TCP mode on. After a phone restart, Shizuku+ must start once on Wi-Fi first. If something does not come back, Home shows the reason. Start Shizuku+ from its app and try again. With another Shizuku manager, only the Hyperfix functions turn off.

### Turn off for an app

Home → Turn off for an app lets you choose apps. Opening one turns everything off. After you leave it, what was on comes back without asking, in about 20 seconds or up to a minute without Wi-Fi. This needs Hyperfix Accessibility and the Shizuku+ options above. If you turned Hyperfix off by hand, it stays off.

## 2. Keep services running

1. Open Home → Battery restrictions and allow unrestricted background use. In HyperOS app settings, choose Battery saver → No restrictions for Hyperfix and Shizuku where available.
2. Allow Background autostart for both apps. Allow notifications for service warnings and pairing.
3. For extra reliability, open Home → Accessibility and enable Hyperfix. This optional service keeps the process alive. It does not read screen content or filter keys.

Reopen Hyperfix and check Home. Menu names vary by HyperOS version.

## 3. Set up the AI button

In HyperOS Settings, search for AI button. Set Single tap (or Single press) to None. Disable any other AI button remapper. Leave Long press on System default to keep the HyperOS action.

In Hyperfix → Buttons, choose Single press, Double press and Long press, then enable Continuous listening. The defaults are Circle to Search and Camera. Select No action for double press to remove the wait for a second tap.

To use a custom hold, select Long press and review HyperOS long press. On compatible devices, Set to None releases only the AI button shortcut. It stays disabled even when listening stops. Choose System default and confirm Restore before uninstalling Hyperfix. Unknown system values are left unchanged.

Test the physical button on an unlocked screen. If two actions fire, recheck the system assignment. Lock screen actions are limited.

## 4. Enable Circle to Search

Enable Basic Google services if your ROM offers that switch. Install or update Google and Speech Recognition & Synthesis by Google from Google Play. Both were installed on the test phone.

In Settings, search for Digital assistant app. Choose Google and enable Use screenshot or screen context if available. Open Google once and complete its setup.

Set Single press to Circle to Search in Hyperfix. Press the AI button on a normal unlocked page and check that Google lets you select text or an image. Availability depends on Google, your ROM and the current screen.

After an update, open Buttons → Circle to Search. Follow the assistant settings guide only if needed. The test sends a request after five seconds. Use a page with no sensitive content and check that the Google overlay appears.

## 5. Protect notifications

Open Alerts → FCM protection. Use Details → Full check now to check Google Play services and the push connection. Grant notification permission to each receiving app and check its battery restrictions.

Open History → Last 24 hours to review recent Play services events. Filter by app, failures or network and Doze. An app filter keeps network events for context. A successful handoff does not prove a notification was displayed. Retries count as separate attempts. Hyperfix stores event times, types and package names locally, without notification text or message IDs. The window depends on available Android logs and the local limit of 2,000 events or about 110 KB. Clear removes the timeline. Stopping FCM protection clears its stored history and counters.

Under Apps → Protected apps, tap an app to choose its protections. FCM marks apps with a visible push receiver or messaging service. This does not confirm active registration. Other launchable apps can be selected manually. Only the main phone profile is supported.

Auto unstop clears the stopped state for selected apps while FCM protection runs. Aurogon FCM adds a HyperOS rule allowing the push broadcast when an app is frozen. Autostart and No battery restrictions change the HyperOS settings for that app. Exemptions may increase battery use.

Default profile holds one set of protections for several apps. Choose the protections, then turn on the apps that use it. Turning an app on applies the profile at once. Auto unstop also reverses intentional stops. Protections left off in the profile keep the existing settings of the app.

Apply automatically starts off. New FCM apps applies the profile to eligible apps installed after you turn it on. After app updates and After HyperOS updates recheck only the apps that use the profile. Changing an app in Protected apps, or turning it off in Default profile, stops its automatic checks and keeps its settings. After you change the profile, tap Apply the profile to assigned apps again.

Checks run when Hyperfix receives package events or next runs with Shizuku. Last check shows the latest result. Auto unstop and Aurogon support 50 apps each.

Nighttime protection is experimental and off by default. It adds a Google Play services exemption that can also apply during the day. Deep Doze stays enabled. If Nighttime mode disconnects the network, messages must wait for connectivity.

Stopping FCM protection pauses the FCM monitor. Profile automation has its own controls. Undo system changes individually before uninstalling. Test with a real message while the screen is off. A connected client alone does not confirm delivery.

## 6. Install APKs

Open Tools → APK installer → Choose files. Select one APK, a base APK with its splits, or a supported APK archive. Check the source, package, version and signing certificate before confirming. HyperOS may ask for Install via USB.

To open APKs directly, select Hyperfix Installer and Always when Android offers the choice. Some file managers use their own installer.

In Morphe Manager, reopen the installer list after updating Hyperfix. Select Hyperfix Installer as the external installer. The default system option may still open HyperOS. Hyperfix declares REQUEST_INSTALL_PACKAGES for discovery. Review each APK before confirming installation through Shizuku.

## 7. Colours, themes and wallpapers

Open Style → System colours to choose a palette or restore the previous colour. In Wallpapers, choose separate home and lock images. Keep saves a local copy and restores it if it changes.

Theme protection is optional and can cancel unrelated system alarms. Leave it off unless you understand the confirmation. Review Side effects and check important reminders. To undo the block, turn it off and reboot. Import and apply themes in a compatible theme manager.

### Screenshots and Google Photos

HyperOS saves screenshots in DCIM/Screenshots. Google Photos can treat that folder as part of the camera and back it up with your photos. Tools → Screenshots → Move new screenshots out of DCIM moves each new one to Pictures/Screenshots after about 3 seconds. Move existing screenshots is a separate action with confirmation.

In Google Photos → Backup → Back up device folders, leave the new Screenshots folder off. A fast backup may still upload a screenshot before it moves. Copies already in Google Photos are not deleted. Turning the option off leaves moved files in Pictures.

## 8. Battery and privacy

During a measurement, Tools → Battery now refreshes every 30 seconds while the page is open. Use Refresh for an immediate reading. Choose Overview, Display, Standby or Apps to explore the current interval. Reading statistics keeps the original start and does not save a report.

Open Tools → Battery use by app → Read usage for local Android estimates. Copy summary excludes the app list. Tools → Battery measurement starts a measurement when you unplug and saves it in Measurement history when you reconnect power. Both switches are on by default. Keep Shizuku and Hyperfix Accessibility running. Avoid rebooting during a measurement. If automatic finish is off, tap Finish before charging.

Finish opens a report for the measured interval. Tap an app for foreground, background and foreground service estimates. The display bar splits time, not energy. Use Measurement history to reopen the last seven reports. A previous summary can be reopened without per-app data. Android rounds energy readings, and brief tests can show no level change. Compare longer, similar sessions.

Settings, app selections, usage reports and saved wallpapers stay on the device. Review diagnostics before sharing. To stop using Hyperfix, turn off its active features, revoke Shizuku access and disable its Accessibility service.
