# Howl at the Moon

<img src="docs/images/moon-icon.png" alt="Howl at the Moon icon" width="128">

An independently maintained, unofficial fork of [Howl](https://github.com/Amethyst-Sysadmin/Howl)
by **Amethyst-Sysadmin**. Based on Howl 2.2.2, with fork development and support by **Self-Estim**.
The original maintainer does not maintain or provide support for this fork.

Howl at the Moon is an Android app for playing and generating patterns for supported estim
devices. It is hobbyist software, supplied without warranty; use of the software and devices
is at your own risk. Preserve the original device instructions and read the in-app notices.

## Initial testing release

Phone **2.2.2-moon.3** and Wear OS **Control 0.1.2** are a matching pair.

- [Release downloads](https://github.com/Self-Estim/Howl-at-the-Moon/releases).
- [Illustrated installation guide](docs/watch-installation.md).
- [Changes and known limitations](docs/release-notes-moon.3.md).
- [Testing checklist](docs/testing-moon.3.md).

The phone APK installs normally on Android. The optional watch APK can be installed with the
included Windows helper or Wear Installer 2 from the phone. Android Studio is not needed.

The app uses a separate identity, `com.selfestim.howlatthemoon`, so it can coexist with original
Howl and private Waveform builds. Their settings and permissions are separate. The Moon watch
app **Control** controls Moon only; it does not switch to whichever phone app is in front.
The private Waveform watch app can remain installed as **Controller**.

## Fork features

- Optional five-page watch controller: Power, Player, Generator, Activity, Sleep/Wake.
- One shared phone/watch privacy mode, with shortcuts near file/activity names and neutral labels when hidden.
- Phone-owned Sleep/Wake timers, acknowledged risk notice, Sleep fade and ten-second Wake ramp.
- Separate Wake file/activity selection, frozen when armed without changing ordinary selection.
- Linked A/B power controls and linked Auto increase timing, with separate saved link choices.
- Mode-specific rates, Generator rate multiplication, recent files, and simultaneous Player progress.
- Continuous watch page dragging, retained selection indication, and global Play/Pause resume.

Original playback, generation, device integration and most of the application come from Howl.
See the [upstream documentation](docs/original-howl-readme.md) for background and device support.
This release does not claim physical validation on every supported device or watch.

## Privacy and connections

The optional watch feature uses Wear OS Data Layer and compatible Google Play services. It can
use Google's relay when needed; it is not strictly local. Watch control defaults on for new installations; an existing saved off choice is retained.
The phone switch can disable it at any time. Discreet display controls hide labels in the app, not file contents, document
pickers, debug logs, screenshots or the Android task preview.

The optional HTTP/WebSocket remote API retains Howl-compatible ports 4695/4696. If several
variants run on the same phone, enable that network API in only one at a time. It is separate
from watch control and is off by default.

## Source and support

Report fork bugs in [this repository](https://github.com/Self-Estim/Howl-at-the-Moon/issues),
including the app versions, Android/Wear OS version, device model and steps to reproduce.
Check reports/screenshots for private file or activity names before sharing them.

The MIT licence and original copyright notices are retained in [license.md](license.md).
The original [branding policy](trademarks.md) is retained; this fork is not an official release.

For source builds, use JDK 21, the Android SDK matching the Gradle configuration, and the
included Gradle wrapper. Run `./gradlew :app:assembleDebug :wear:assembleDebug` (or `gradlew.bat`
on Windows). Debug signing is separate from public release signing. Release packaging is
documented in [docs/build-release.md](docs/build-release.md).
