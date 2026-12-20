# Moon.3 targeted validation

Phone 2.2.2-moon.3 / Control 0.1.2, both versionCode 3.

- 25 selected JVM tests passed: ControllerClient 11, WatchOptions 9, SharedPrivacy 4 and phone privacy migration 1.
- 17 distinct affected phone Android tests passed, covering shared phone/watch-host privacy state, name redaction, reveal lifetime, stale acknowledgment rejection, one-time reacceptance, keyboard/scroll behavior, timer-preserving Close, and full Activity placement. Placement also passed at 1.3 text scale and in landscape. Tests ran on the isolated Android/Wear emulator with phone-sized geometry; this is not a physical-phone layout claim.
- Five selected watch Android tests passed, including redaction, acknowledgment gating/placement and scrolling the actual longer warning to its checkbox.
- Final lint passed with zero errors: 71 phone warnings and four watch warnings.
- Final signed non-debuggable APKs passed identity, matching certificate and version checks. The final phone Wear capability resource/value and packaged installer VerifyOnly checks passed.
- Actual signed moon.2 releases updated to the final moon.3 phone/watch releases on the emulator, retaining data markers. Launched UI and pulled installed APK hashes matched delivery files.
- Final signed phone privacy migration passed for both old Discreet and old Always-show choices, including persistence across restart.

The initial phone run exposed an Activity eye below the initial viewport; the header was moved to the top and made responsive, then its affected case passed in normal, larger-text and landscape configurations. A new Close glyph/test label encoding defect was corrected to UTF-8-safe Kotlin escapes. Initial emulator test-window startup failures, an oversized framebuffer fixture and a missing alarm-permission fixture were resolved with narrow reruns; no app failure is left open by those checks.

Unchanged waveform/playback and broad installer suites were not rerun. This validation is deliberately limited to affected behavior plus release integrity/startup checks. The owner installed phone moon.3, and Control 0.1.2 was updated in place on the physical watch. Its pulled APK hash matched; the updated pair displayed Ready / Phone connection: Connected. Owner acceptance of the phone layout and two-way shared-mode propagation remains pending. Physical output/overnight behavior, Coyote 3 buffered ramp/unmute/fade/stop acceptance, clean-machine first pairing and Wear Installer 2 end-to-end behavior remain unvalidated.

The announcement draft was left untouched. The reviewed candidate is prepared for the moon.3 beta prerelease.
