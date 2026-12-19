# Owner review — announcement draft

Draft only; nothing has been posted to Reddit. This draft describes the corrective testing release: phone **2.2.2-moon.2** / Control **0.1.1**. Both updates are installed on the owner's devices, and the physical watch showed **Ready / Phone connection: Connected**. Software checks verified the phone power-link alignment; the owner also confirmed its appearance, readable persistent selections and good physical-watch scrolling. Release/download links target moon.2. This remains an unposted announcement draft. The additions below were checked against official Howl 2.2.2, this fork's base. Experimental Smooth Activity waveforms and Cowboy are absent; original Howl Activity algorithms remain. The newly requested disclaimer wording and renewed acceptance are queued for a later version and are not included in moon.2.

---

**Suggested title:** Howl at the Moon — an unofficial Howl fork with an optional Wear OS controller, privacy controls and Sleep/Wake timers

I've been working on **Howl at the Moon**, my independently maintained fork of [Howl by Amethyst-Sysadmin](https://github.com/Amethyst-Sysadmin/Howl), based on Howl 2.2.2. Most of the underlying playback, pattern generation and device support come from Howl. The original maintainer does not maintain or provide support for this fork.

I'm making a **testing release** available for feedback: phone **2.2.2-moon.2** and optional Control **0.1.1**. The phone app works on its own; the Wear OS app is optional and appears on the watch as **Control**.

**[Downloads, release notes and known limitations](https://github.com/Self-Estim/Howl-at-the-Moon/releases/tag/moon.2)** · **[Illustrated installation guide](https://github.com/Self-Estim/Howl-at-the-Moon/blob/moon.2/docs/watch-installation.md)**

### Additions beyond Howl 2.2.2

**Phone and shared controls**

- **Independent privacy controls for phone and watch:** discreet labels, temporary reveal and always-show behavior, with matching eye icons accessible without scrolling into Settings. Hidden labels include current/prepared filenames, Recent files, Activity names and Wake selections. Temporary phone reveal clears when the app leaves the foreground; temporary watch reveal clears when leaving the page.
- **Sleep timer:** choose a duration up to five hours, with presets, a countdown/progress display and start/stop/restart controls. Output fades during the final ten seconds before playback stops. Its countdown continues through pause and mute, and selected power values stay unchanged.
- **One-time Wake timer:** schedule Player, Activity or Generator playback. Choose a separate Wake file or activity without changing ordinary selection/current playback. Arming captures the chosen settings, rate and powers, with a ten-second output ramp. Files start at the beginning. Wake is cancelled by a phone restart; a missed, muted, unavailable or interrupted start is not queued for a later retry.
- **Shared Sleep/Wake risk acknowledgment:** the same phone-owned wording appears on both devices, including the injury risks. Once accepted, the notice is below the controls on subsequent openings. Wake's phone keypad starts closed; time fields offer arrows and remain scrollable when editing.
- **Gentle start:** an independently switchable software fade-in for starting/resuming/unmuting playback and newly ready outputs. It defaults on, taking one second at selected powers up to 30, or two seconds if either channel is higher. The Sleep fade and ten-second Wake ramp are separate.
- **A/B power linkage:** chain-link toggles on phone and watch move the channels together while preserving their difference within the selected limits.
- **Separate Auto increase linkage:** independently link the two channels' timing on a shared cadence, or use separate delays. Both link choices default on; Auto increase itself remains a separate on/off choice. Longer delay presets extend to 60 minutes. Zero-power channels are not automatically started.
- **Separate Player, Activity and Generator rates:** saved 0.25×–4× controls with reset-to-1× icons. Generator's overall multiplier applies on top of its channel base speeds, with base/effective values displayed. Timer clocks and automatic-change timing stay in real time. Externally synchronized files retain their external timing.
- **Recent files:** up to 20 entries with stable numbered aliases, stopped loading, individual Forget and Clear history controls. The phone can prepare a newly picked file while current playback continues, then switch when Play is pressed. Prepared and currently playing names are distinct and follow privacy settings.

**Optional Wear OS controller**

- **Five pages:** Power, Player, Generator, Activity and Sleep/Wake. Manual remains phone-only.
- **Common Mute, Swap and Play/Pause controls:** Play resumes the phone's current source. When that source belongs to another page, a centered parenthetical page name appears for about a second without moving you to that page.
- **Power page:** A/B adjustments, power/link state, Auto increase on/off and interval/link controls, plus Sleep/Wake shortcuts with timer indications.
- **Output connections:** view connection states and available battery levels, and connect/disconnect devices already configured and remembered on the phone. Initial device setup remains on the phone.
- **Player page:** current filename or discreet label; elapsed time, time remaining, percent played and play count shown together; seek slider and ten-second skip controls; playback rate/reset; and Recent files. The currently playing file is promoted to the top while playing.
- **Activity page:** browse/select activities, play/pause, restart the selected activity, adjust its speed, and change the automatic activity-change probability.
- **Generator page:** play/pause, randomize, toggle Auto change, adjust each channel's base speed, and control the overall multiplier with effective-speed readouts.
- **Sleep/Wake page:** view and control the phone-owned timers, adjust supported timing/power choices and accept the shared acknowledgment. Separate Wake file/activity picking is done on the phone.
- **Persistent selection and explicit playback state:** selected file/activity rows stay highlighted through pause and page changes. A separate playing marker identifies the actual active item; pages also show plain Playing/Paused/Inactive text.
- **Watch interaction and readability:** pages follow horizontal drags, with reversal/cancellation, vertical scrolling, seek-slider ownership and left-edge exit. Reopening within five minutes restores the saved page and scroll positions directly. A neutral loading screen replaces blank startup; controls use readable pill text, centered quick icons and large touch targets. The screen stays awake for a minute after interaction.
- **Connection feedback:** actionable startup/waiting guidance and Retry, plus Ready, Pending, Last known and Offline indications; ordinary commands require current phone state, and increases are not queued for reconnect. Losing the watch connection leaves phone playback running. Paired watch control defaults on for new installations; an existing saved off choice is retained, and the phone switch can disable it. The HTTP remote API remains separate and off by default.

**Installation and identity**

- **Separate installation from Howl and Waveform**, with separate settings and permissions, the new Howl at the Moon icon, and matching signed phone/watch APKs. Moon's Control always targets Moon; Waveform's Controller can remain installed separately.
- **A single installation ZIP**, individual APKs, a standalone illustrated HTML guide, checksums, public signing certificate, source archive and testing notes. The optional Windows helper verifies the package, reuses trusted connections where possible, offers guided pairing/manual fallback, explains first install versus update, and refuses downgrades without uninstalling or clearing data. Wear Installer 2 is the phone-only watch-installation alternative.

### Planned Sleep/Wake disclaimer update — next version

The following revised warning is queued for the version after moon.2; it is not the wording shipped in moon.2. Existing acceptance will be reset once when that update is installed, and accepting the revised notice on either device will satisfy the shared phone/watch acknowledgment.

> Warning: During sleep, electrodes and wires can migrate, become disconnected, entangle or strangulate body parts, creating unexpected results and risks of injury to areas which may have become desensitized/numb, making a user unable to feel the injury as it becomes more serious through the night. Conductive gels can also dry, creating unexpected results and risks of injury. Use Sleep or Wake features at your own risk.

Checkbox wording remains:

> I have read, understand, and accept these risks and agree to hold the app and device developers harmless if I experience adverse results and/or injury.

### Testing and limits

This is hobbyist testing software, supplied without warranty and used at your own risk. Read the in-app notices and your device's instructions. Software checks include 149 JVM tests, 52 phone Android checks, 54 watch Android checks, final signed-APK capability verification, and signed-release update/data-preservation checks. The corrected pair also connected successfully on a physical phone and Wear OS watch. They do not establish every physical device or overnight behavior. **Coyote 3 buffered ramp/unmute/fade/stop response still needs device-specific physical acceptance.** Clean-machine first pairing and Wear Installer 2 were not tested end to end by this build process.

Watch transport requires compatible Google Play services and may use Google's encrypted relay. Discreet display hides names in the app; it does not hide file contents, document pickers, logs, screenshots or Android task previews. The optional HTTP API retains Howl-compatible ports, so enable that API in only one variant at a time on the same phone.

Feedback belongs in **[the fork's Issues page](https://github.com/Self-Estim/Howl-at-the-Moon/issues)**. Useful reports include phone/watch models, Android/Wear OS versions, app versions and reproduction steps. Please check screenshots and logs for private file/activity names before sharing them.
