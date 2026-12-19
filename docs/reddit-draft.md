# Draft: Howl at the Moon - an unofficial Howl fork with an optional watch controller

I've been working on **Howl at the Moon**, my independently maintained fork of
[Howl by Amethyst-Sysadmin](https://github.com/Amethyst-Sysadmin/Howl). Most of the underlying
app and device support come from Howl; this is my fork, not an official release or something
the original maintainer is responsible for supporting.

I'm preparing an initial testing release based on Howl 2.2.2. Additions include an optional
Wear OS controller, phone-owned Sleep/Wake timers, separate Wake activity/file choices,
linked power/Auto increase controls, privacy shortcuts, mode speeds and recent-file/progress
improvements. The watch launcher is simply **Control**.

It installs separately from Howl and Waveform, with separate settings. Control connects only
to the matching Moon phone app. You can install the phone APK normally; the download also
includes an illustrated guide and optional Windows helper for the watch, with Wear Installer 2
as a phone-only alternative.

**Testing downloads:** https://github.com/Self-Estim/Howl-at-the-Moon/releases/tag/moon.1

This is an early release for feedback. Please read the release's known limitations and in-app
Sleep/Wake acknowledgment. Emulator tests do not establish every physical device or overnight
behavior; buffered-output behavior, particularly on Coyote 3, still needs device-specific acceptance.

Fork feedback/issues: https://github.com/Self-Estim/Howl-at-the-Moon/issues

Useful reports include phone/watch models, Android/Wear OS versions, app versions and reproduction
steps. Please remove private file/activity names from screenshots before sharing them.

*Owner draft: verify the release is live, review the stated features/results and adjust the post
before posting. This file is not a posted Reddit message.*
