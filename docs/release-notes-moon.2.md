# Howl at the Moon 2.2.2-moon.2 / Control 0.1.1

Corrective testing candidate based on Howl 2.2.2, with original Howl credit and independent fork support retained.

- Remove the experimental Smooth Activity selector and conditioning. Old saved Smooth preferences are ignored;
  original Howl Activity behavior is retained. Cowboy is not present.
- Preserve the phone's dynamically discovered Wear OS capability array in optimized releases.
  The moon.1 phone APK lost this resource during shrinking, preventing Control from discovering it.
- Reject packaging if the FINAL signed phone APK lacks android_wear_capabilities or control_host_v1.
  The check rejects the defective moon.1 release and accepts an APK containing the declaration.
- Replace indefinite Starting Control text with connection/disabled-phone guidance and an explicit Retry button.
  Initial no-phone discovery now reports Phone unavailable. Wear setup/discovery tasks have bounded waits.
- Align the phone power-link button to the measured A/B numeral centers, including text scaling;
  retain its touch target and Swap placement below.
- Paired watch control defaults on for NEW phone installations. A saved off choice remains off.
  The separate HTTP/WebSocket remote API remains off by default and is not required for the watch.

Both apps retain com.selfestim.howlatthemoon and the existing Moon signing key, with versionCode 2.
Update in place; no uninstall/data clearing is required. Howl and Waveform remain separate.

This is still a testing release. Real phone/watch discovery must be confirmed with this matching pair,
separately from emulator UI tests and individual APK startup. Physical output and overnight acceptance
remain open, including Coyote 3 buffered ramp/unmute/fade/stop behavior. Refer to the original release
notes for other features and limitations; do not infer hardware acceptance from a successful connection.
