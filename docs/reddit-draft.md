# Owner review — announcement draft

Draft only; nothing has been posted to Reddit. This draft describes the corrective testing release: phone **2.2.2-moon.2** / Control **0.1.1**. Both updates are installed on the owner's devices, and the physical watch showed **Ready / Phone connection: Connected**. Software checks verified the phone power-link alignment; the owner also confirmed its appearance, readable persistent selections and good physical-watch scrolling. Release/download links target moon.2. This remains an unposted announcement draft. The additions below were checked against official Howl 2.2.2, this fork's base. Experimental Smooth Activity waveforms and Cowboy are absent; original Howl Activity algorithms remain. The newly requested disclaimer wording and renewed acceptance are queued for a later version and are not included in moon.2.

---

** Howl at the Moon — an unofficial Howl fork with an optional Wear OS smartwatch controller, Sleep/Wake timers and privacy controls

I'm happy to announce the first public release of **Howl at the Moon**, my independently maintained fork of [Howl by Amethyst-Sysadmin](https://github.com/Amethyst-Sysadmin/Howl) that I've been working on, based on Howl 2.2.2. Most of the app came from the Howl open-source repository written by Amethyst-Sysadmin, which is a fantastic piece of work that I and so many others have come to enjoy (no pun intended). This app's name is an acknowledgement that it is a derivative work modified from Howl, and that it is also a separate space to try out my own loony ideas. I originally made my modifications with the intent for them to be just offered as contributions to the official Howl app. However, after some discussion with Amethyst-Sysadmin, the flagship feature of its Wear OS smartwatch controller is not currently appropriate for official Howl. I have the smartwatch hardware that I have been using to develop and test this feature on, so I'm following his recommendation of releasing this unofficial fork, supporting and maintaining it myself as I am able. Amethyst-Sysadmin does not maintain or provide support for this fork, so please don't bother him about it. I still plan to offer the various features I try here as contributions to Howl. Whether or not these features align with Amethyst-Sysadmin's vision and high standards of official Howl for eventual inclusion there will not be for me to determine, but will always be a welcome possibility.

A major motivation of mine for making **Howl at the Moon** is that the Coyote 3's portability and completely silent operation expand the opportunities for for enjoying it beyond private times and places, but adjusting it's operation has involved opening an app interface that can display terminology, like activity and file names, that I want to remain private. Since I have a smart watch, controlling the phone app from the watch seemed like a great way to be more discreet as I adjust power and select different files or patterns with less visibility to others around me about what I'm adjusting. I decided to take this idea further and allow a click on either the watch or phone app that completely hides the file and activity names from the screen, to be even more discreet without giving up any control over the app. So, a smart watch is not even required to achieve this discretion, since you can open **Howl at the Moon** on your phone in public using discreet mode and avoid displaying the file and activity names on the phone's screen.  If you do happen to have a Wear OS smartwatch, installing the **Control** app on it is a great option. I've been adjusting my Coyote 3 for a while now right in front of my woman and she still has no idea I'm even wearing it.

Another feature of this release is the Sleep/Wake timers. You can set them to power down the output to zero after a certain amount of time, if you should fall asleep without doing so yourself. Separately, you can tell it to power back up at a certain time in the morning, and choose a different program and/or power level when it does so from the one you fell asleep to. In either case, the power down or power up is a gentle ramp, not a sudden shift between zero and your power setting.

**Safety Warning:** Sleeping while wired up for e-stim might be dangerous to your genitals! I heard of people falling asleep while wearing cock rings or rubber bands and their circulation was cut off, with the affected body part completely numbed by the strangulation so they didn't wake up from any pain. People have apparently lost important body parts that way during the night. If your anatomy gets twisted up in wires while you sleep and you lose circulation that way, it could also be very bad. So just be aware of this possible risk and decide if you want to accept it or not before falling asleep wired for e-stim! Other potential issues could be conductive gel drying during the night before the Wake feature activates, electrodes migrating away from where you placed them as you move around in your sleep or becoming unplugged, waking up to a live pin contact or a small hot spot on an electrode. Just thinking. There's a disclaimer on this to acknowledge in the app before using the Sleep or Wake feature.

I'm making a **testing release** available for use and feedback: phone **2.2.2-moon.2** and its optional companion watch app Control **0.1.1**. The phone app works on its own with new features including Sleep/Wake timers (please read safety warnings below before trying), discreet display modes and some others described below; the Wear OS app is optional and appears on the watch as **Control**.

**[Downloads, release notes and known limitations](https://github.com/Self-Estim/Howl-at-the-Moon/releases/tag/moon.2)** · **[Illustrated installation guide](https://github.com/Self-Estim/Howl-at-the-Moon/blob/moon.2/docs/watch-installation.md)**

### Additions beyond Howl 2.2.2

**Phone and shared controls**

- **Independent privacy controls for phone and watch:** discreet labels, temporary reveal and always-show behavior, with matching eye icons accessible without scrolling into Settings. Hidden labels include current/prepared filenames, Recent files, Activity names and Wake selections. Temporary phone reveal clears when the app leaves the foreground; temporary watch reveal clears when leaving the page.
- **Gentle start:** an independently switchable software fade-in for starting/resuming/unmuting playback and newly ready outputs, beyond the similar feature in the Sleep/Wake features. It defaults on, taking one second to ramp to the selected power level if it is set up to 30, or two seconds if either channel is higher than 30. The Sleep fade and ten-second Wake ramp are separate.
- **A/B power linkage:** the chain-link icon toggles on the phone and watch make power level channels increment together while preserving any difference set between them.
- **Separate Auto increase linkage:** independently link the two channels' timing on a shared cadence, or use separate delays. Both link choices default on; Auto increase itself remains a separate on/off choice. Longer delay presets extend to 60 minutes. Zero-power channels are not automatically started.
- **Separate Player, Activity and Generator rates:** saved 0.25×–4× controls with a reset-to-1× icons next to it. The generator's overall multiplier applies on top of its channel base speeds, with base/effective values displayed. Timer clocks and automatic-change timing stay in real time. Externally synchronized files retain their external timing.
- **Recent files:** up to 20 entries with stable numbered aliases, stopped loading, individual Forget and Clear history controls. The phone can prepare a newly picked file while current playback continues, then switch when Play is pressed. Prepared and currently playing names are distinct and follow privacy settings.

**Sleep/Wake timers**

**Sleep timer:** choose a duration up to five hours, with presets, a countdown/progress display and start/stop/restart controls. Output fades during the final ten seconds before playback stops. Its countdown continues through pause and mute, and selected power values stay unchanged.

**One-time Wake timer:** schedule Player, Activity or Generator playback. Choose a separate Wake file or activity without changing ordinary selection/current playback. Arming captures the chosen settings, rate and powers, with a ten-second output ramp. Files start at the beginning. Wake is cancelled by a phone restart; a missed, muted, unavailable or interrupted start is not queued for a later retry.

Sleep/Wake needs particular care because a sleeping user may not notice changing electrode contact or an injury. The app includes a shared risk acknowledgment, shown on both devices; after acceptance it moves below the timer controls on subsequent openings. Wake's phone keypad starts closed, and the time fields offer arrows and remain scrollable while editing. The warning is being expanded for the **next version after moon.2** to read:

> Warning: During sleep, electrodes and wires can migrate, become disconnected, entangle or strangulate body parts, creating unexpected results and risks of injury to areas which may have become desensitized/numb, making a user unable to feel the injury as it becomes more serious through the night. Conductive gels can also dry, creating unexpected results and risks of injury. Use Sleep or Wake features at your own risk.

The acknowledgment reads:

> I have read, understand, and accept these risks and agree to hold the app and device developers harmless if I experience adverse results and/or injury.

That next update will require one fresh acceptance of the revised wording, shared between phone and watch. Moon.2 still contains the earlier warning.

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

### Testing and limits

This is hobbyist testing software, supplied without warranty and used at your own risk. Read the in-app notices and your device's instructions. Software checks include 149 JVM tests, 52 phone Android checks, 54 watch Android checks, final signed-APK capability verification, and signed-release update/data-preservation checks. The corrected pair also connected successfully on a physical phone and Wear OS watch. They do not establish every physical device or overnight behavior. **Coyote 3 buffered ramp/unmute/fade/stop response still needs device-specific physical acceptance.** Clean-machine first pairing and Wear Installer 2 were not tested end to end by this build process.

Watch transport requires compatible Google Play services and may use Google's encrypted relay. Discreet display hides names in the app; it does not hide file contents, document pickers, logs, screenshots or Android task previews. The optional HTTP API retains Howl-compatible ports, so enable that API in only one variant at a time on the same phone.

Feedback belongs in **[the fork's Issues page](https://github.com/Self-Estim/Howl-at-the-Moon/issues)**. Useful reports include phone/watch models, Android/Wear OS versions, app versions and reproduction steps. Please check screenshots and logs for private file/activity names before sharing them.
