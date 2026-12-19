# Install Howl at the Moon and Control

This is the initial **unofficial testing release**, based on Howl by Amethyst-Sysadmin.
Fork downloads and support are provided by Self-Estim, separately from the original project.

| Device | APK | Launcher name |
| --- | --- | --- |
| Android phone | **Howl-at-the-Moon-phone-2.2.2-moon.3.apk** | **Howl at the Moon** |
| Wear OS watch | **Howl-at-the-Moon-watch-0.1.2.apk** | **Control** |

Install the phone first. The watch is optional. Android 8/API 26 and Wear OS 3/API 30 are the
build minimums; compatible Google Play services and your watch's own phone requirements also
apply. Apple Watch is not supported.

## Existing Howl or Waveform users

Keep them installed if you want. Moon is a **separate app**, with separate settings, output
setup and file permissions. It does not overwrite Howl, Waveform, or Waveform's Controller watch
app. Moon's Control communicates only with the matching Moon phone app, even while Waveform
or another phone app is open. Ordinary phone/watch pairing remains unchanged.

Future Moon updates install over Moon and retain its data when signed by the same release key.
Do not uninstall an existing app to get around a signature or downgrade error.

## 1. Install the phone APK

1. Download **Howl-at-the-Moon-phone-2.2.2-moon.3.apk** from the
   [fork release page](https://github.com/Self-Estim/Howl-at-the-Moon/releases).
2. Open your phone's Files app, go to Downloads and tap that APK.
3. If Android asks, allow this Files app to install unknown apps, return and choose Install.
   You can remove that permission afterward. On future Moon versions, choose Update.
4. Open **Howl at the Moon**, grant the required Bluetooth permissions, and configure your
   intended output in this app. Existing setup in Howl/Waveform is not imported automatically.

This route does not need phone Developer options or USB debugging. Device policies can vary;
see troubleshooting below if Android blocks installation.

## 2. Prepare the watch

Keep the watch normally paired with the phone. For installation, keep it awake on the same
trusted Wi-Fi network as the installing phone or computer.

On Pixel Watch, open Settings, then System, About, Versions. Tap Build number seven times.
Return to the main Settings list, open Developer options, enable ADB debugging and Wireless
debugging, and allow your current network if asked. Other watches may use different menus.

![Example watch developer and wireless-debugging screens](images/watch-setup.svg)

There are **two different ports**:

- Pair new device / Pair with pairing code shows a temporary pairing address and code.
- The main Wireless debugging screen shows the current connection address and port. Return
  to that screen after pairing; do not reuse the pairing port for connection.

Existing trusted pairing can normally be reused. An empty discovery result does not mean the
computer has forgotten the watch. Use the current address on the main screen when needed.
The example addresses/codes in illustrations are not values to enter on your watch.

## 3A. Install the watch from the phone

1. Install [Wear Installer 2 by Malcolm Bryant](https://play.google.com/store/apps/details?id=org.freepoc.wearinstaller2).
2. Download **Howl-at-the-Moon-watch-0.1.2.apk** to the phone.
3. In Wear Installer 2, enter the watch's current Wi-Fi address. If this phone installer is
   not paired for debugging, follow its pairing flow with the watch's temporary code/port.
4. Return to the main Wireless debugging screen and supply its current connection port.
5. Choose **Custom APK**, select **Howl-at-the-Moon-watch-0.1.2.apk**, and install it.

Opening the watch APK in the phone's regular Files app does not send it to the watch.
Windows debugging trust and Wear Installer 2 debugging trust are separate.

![Example Wear Installer 2 flow](images/watch-wear-installer.svg)

## 3B. Install the watch with the Windows helper

1. Download the installation ZIP from the fork release page and choose **Extract all** in
   File Explorer. Do not run the launcher inside the ZIP preview.
2. Keep the APKs, **verification.json**, **Install-Controller.ps1** and **Start-Installer.cmd**
   together. Double-click **Start-Installer.cmd** and choose Watch.
3. The helper checks the release files and looks for existing Google Platform Tools/ADB.
   It can reuse a saved ADB location. If none is available, it explains the official Google
   tools download/licence and asks before downloading verified tools; Android Studio is not needed.
4. It first looks for an already-authorized watch and attempts current discovered connections.
   If none works, follow the guided manual path using the watch's current connection address.
   Pair only if this computer is not already trusted, then return to the main screen's port.
5. If several watches are available, select the intended one. The helper shows whether Moon's
   Control is already installed and the installed versus proposed version. Confirm Install or
   Update for the selected watch.
6. Wait for Success and version confirmation. The helper preserves app data and refuses a
   downgrade. A checksum, connection or signing error does not cause it to uninstall an app.

The helper can also install the phone APK using USB debugging, but normal phone APK installation
in section 1 is simpler. It never changes global PowerShell policy or requires administrator access.
You can turn watch debugging off afterward; normal controller use does not require it.

## 4. Enable the Moon phone/watch connection

1. In **Howl at the Moon**, open Settings in the mode-tab row, then Remote access.
2. Check **Allow paired watch control**. It defaults on for a new installation; an existing saved
   off choice stays off, so turn it on if needed. The HTTP remote API/key is a separate option and
   is not needed. Follow the app's permission guidance for background playback where required.
3. Choose the shared name-display mode using an eye shortcut on either device. Player, Activity, Recent files and Sleep/Wake use the same choice. Temporary reveal ends when the screen that revealed names leaves its viewing context; Always show remains saved. An update from separate privacy settings keeps names hidden unless both previous settings allowed permanent display.
4. Open **Control** on the watch. Wait for phone-confirmed values. If Waveform's **Controller**
   is also installed, that is the separate watch app for Waveform.

![Example phone Settings controls](images/watch-phone-settings.svg)

Ordinary control uses Wear OS Data Layer, which requires matching package IDs and signatures
on the phone/watch and compatible Play services. Google's relay can be used, so the transport
is not guaranteed to stay on the local network. ADB and the installing computer are not needed
for normal use. See [Android's Data Layer overview](https://developer.android.com/training/wearables/data/overview).

## 5. First-use controls

- Swipe through **Power, Player, Generator, Activity, Sleep/Wake**. Pages follow a deliberate
  horizontal drag and settle on release. Scroll lists vertically. The left-edge strip exits.
- Linked/broken-chain controls independently link manual power and Auto increase timing.
  Both links default on; Auto increase itself has its separate on/off control. Manual linkage
  preserves the A/B offset within both limits. A zero channel is not started by Auto increase.
- Player/Activity selection remains highlighted. A playing marker separately identifies the
  actual active item. Selecting a recent file loads it stopped; it does not start playback.
- The common footer provides Mute, Swap and Play/Pause. Play resumes the phone's current source;
  resuming another page briefly identifies that page without navigating to it.
- Sleep/Wake require the in-app risk acknowledgment. Accepted wording is below setup on reopening.
  Wake can choose its own file or activity; the choice is frozen when armed. A phone restart
  cancels Wake, and a missed or interrupted start is never queued for later retry.

Use [the testing checklist](https://github.com/Self-Estim/Howl-at-the-Moon/blob/codex/howl-at-the-moon-public/docs/testing-moon.3.md)
for this early release. Emulated checks do not establish physical-output or overnight reliability.

## Troubleshooting

| Problem | What to check |
| --- | --- |
| Control does not find the phone | Open Moon on the phone, enable paired watch control there, and check matching Moon APKs/Play services. Opening Waveform does not retarget Moon Control. |
| Pairing worked but connection fails | Use the current connection port on the main Wireless debugging screen, not the temporary pairing port or an old port. |
| Automatic discovery finds nothing | Keep the watch awake/on Wi-Fi and enter the current main-screen address manually. Existing pairing may still be valid. |
| Two entries identify the same watch | The helper combines aliases only when a reliable device identity matches; distinct devices still require a choice. |
| Android blocks the APK | Read the exact message. Device management, Play Protect, manufacturer settings or regional developer-verification rules may affect sideloading. See Google's current verification guidance below; do not uninstall an existing app to bypass a mismatch. |
| Watch APK selected on phone | Use Wear Installer 2 Custom APK or the Windows helper for the watch. Install the phone APK normally. |
| Checksum/signature/newer-version error | Stop and obtain the matching intended release. The helper does not uninstall or downgrade. |
| Remote API port already in use | Its optional ports are shared with Howl/Waveform. Enable that network API in only one variant at a time. |

References: [Android developer verification](https://developer.android.com/developer-verification),
[Wear Installer 2](https://play.google.com/store/apps/details?id=org.freepoc.wearinstaller2).
