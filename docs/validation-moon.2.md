# Moon.2 validation

Phone 2.2.2-moon.2 and Control 0.1.1; application repair source 6005fb0.

- 149 JVM checks, 52 phone Android checks and 54 watch Android checks passed.
- Lint: zero errors; 71 phone warnings and four watch warnings.
- Final signed optimized phone APK retains android_wear_capabilities / control_host_v1; the defective moon.1 APK fails the packaging guard.
- Signed release upgrade checks preserved data markers; installed APK hashes matched delivery files.
- Physical watch update completed in place; pulled APK hash matched. The separate Waveform Controller remains installed.
- Owner installed/opened the corrected phone APK; physical Control displayed Ready / Phone connection: Connected.
- Owner confirmed power-link alignment, absent Smooth/Classic selector, readable persistent selections and good watch scrolling.
- Experimental Smooth processing, selector and preference registration are removed; Cowboy remains absent.

Physical playback/power, overnight behavior, Coyote 3 buffered ramp/unmute/fade/stop acceptance, clean-machine first pairing and Wear Installer 2 end-to-end checks remain open. Successful connection does not establish those results.

The later requested disclaimer revision/renewed acceptance and visible Sleep/Wake Close control are queued for a subsequent version, not included in moon.2.
