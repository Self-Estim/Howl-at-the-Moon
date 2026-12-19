# Howl at the Moon 2.2.2-moon.1 / Control 0.1.0

Initial public **testing release** of an independently maintained, unofficial fork of
[Howl by Amethyst-Sysadmin](https://github.com/Amethyst-Sysadmin/Howl), based on Howl 2.2.2.
Support for this fork is provided through the Howl-at-the-Moon repository.

## New identity

The phone uses the selected Howl at the Moon icon and launcher name. Its optional watch app
remains Control. Both have the separate app ID `com.selfestim.howlatthemoon`, so they coexist
with original Howl and Waveform; settings/permissions are not transferred automatically.
Control targets Moon only. The Waveform test watch app can coexist as Controller.

## Included changes

- Wake can choose its own activity as well as its own file, without changing ordinary selection.
  Arming freezes the chosen configuration. Discreet labels apply to both selection and summaries.
- A/B manual power linkage appears between phone power values, above Swap, and on the watch.
  Auto increase has its own link control on both devices. Both link choices default on and
  reflect the phone's saved state. Linked automatic changes share one timing phase; Auto
  increase itself still needs to be enabled separately.
- Watch horizontal pages follow the finger, with release settling, reversal/cancellation and
  the existing protection against button-triggered actions during drags. Vertical scrolling,
  intentional edge exit and seek-slider ownership are retained.
- Watch file/activity selection remains highlighted through pause and page changes. Selected
  and actually-playing indications are separate; preparing another item does not falsely mark it playing.
- Existing fork features include independent privacy, mode rates, recent files, progress, shared
  Sleep/Wake acknowledgment, timed fades, stable saved-page startup and global Play/Pause resume.
- The Windows helper attempts an existing trusted wireless connection before manual setup,
  explains first install versus update, shows version information and refuses downgrades.

## Boundaries

A phone restart cancels armed Wake. Missed/blocked starts are not retried later. Sleep/Wake
require the in-app risk acknowledgment. Selected power limits, phone-side Stop/Mute paths and raw
recording behavior are retained. Watch control needs compatible Play services and matching
Moon APKs. Remote API ports remain compatible with Howl; run that optional server in one
variant at a time on a phone.

Automated validation and signing metadata accompany the candidate. Physical-device behavior,
overnight power management and device/model coverage remain acceptance work; this is an early
release for feedback, not a guarantee for all hardware. Wear Installer 2 remains an external
installation alternative; its procedure has not been tested end to end by this build process.

### Buffered-device acceptance

This source batches Coyote 3 pulses in groups of four. Software-envelope tests do not prove
that a device discards already-buffered output. Coyote 3 ramp/unmute/fade/stop response has
not been physically validated for this fork release; complete that device-specific acceptance
before describing those paths as verified. Other physical devices likewise need their own
acceptance checks.
