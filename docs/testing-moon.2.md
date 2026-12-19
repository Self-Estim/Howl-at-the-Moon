# Moon corrective-candidate acceptance

1. Update the matching phone/watch pair in place. Check phone 2.2.2-moon.2, Control 0.1.1 and retained settings.
2. Verify the FINAL signed phone APK advertises android_wear_capabilities containing control_host_v1.
   Packaging must reject the defective moon.1 phone APK. Matching package/certificate checks still apply.
3. On an actual normally paired phone/watch, open Moon on the phone and Control on the watch.
   Confirm a first valid phone status reaches the watch and controls become Ready. This is a required
   separate integration check; APK installation and emulator startup alone do not establish it.
4. With no reachable Moon phone, check actionable phone guidance and Retry. With watch control off,
   check the explicit switch guidance. Re-enable, retry and confirm connection without playing anything.
5. Reopen after timeout: restore saved page/scroll directly after a valid status, with no invented powers.
6. Check phone link centering against both power numerals with single/multi-digit values and larger text.
   Its touch target and Swap placement must remain usable.
7. On fresh phone settings, verify paired watch control starts on and network remote access stays off.
   An existing explicitly saved off choice must survive an update.
8. Retain the broader first-release checklist for privacy, timers, rates, selection, gestures, output and
   installer behavior. Physical output/overnight checks and Coyote 3 buffered-device acceptance remain open.
