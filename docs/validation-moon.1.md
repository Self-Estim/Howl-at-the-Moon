# Moon initial-release validation

Application source commit: `b896d04` (Howl at the Moon 2.2.2-moon.1 / Control 0.1.0).
The source archive also includes this validation record.

## Completed software checks

- Release phone/watch builds and debug/test builds passed with JDK 21 and the configured SDK.
- 165 JVM tests passed: phone 51, controller-core 104, watch 10; no failures or errors.
- Debug lint: no errors; phone 72 warnings, watch four warnings. Warnings include dependency
  update notices, existing API/style/resource findings and launcher icon recommendations.
- Phone Android checks: 49 ordinary tests and the standalone cold-recovery test passed.
  Twelve focused phone regressions passed after the final link-clock/current-file changes.
- Watch final regression run: 34 tests passed, covering continuous drag, reversal/cancellation,
  normal paging, edge exit, sliders, selected/playing rows, privacy, links and quick controls.
  Another 16 startup/control checks passed before the final pointer-cancellation change.
- Both actual signed, non-debuggable release APKs updated emulator installations without
  uninstalling. Private data markers survived, the apps launched and displayed their UI,
  versions matched, and pulled installed APKs matched the supplied APK hashes byte for byte.
- Nineteen isolated Windows PowerShell 5.1 installer scenarios and ten setup scenarios passed.
  These simulations used no real ADB device or network. Packaged Phone/Watch VerifyOnly checks
  passed for the actual signed APKs.

The emulator used a Wear OS API 34 image; phone tests used an enlarged phone-sized viewport.
This is software regression coverage, with the physical acceptance scope below still open.
The debug instrumentation runner depends on runtime names removed by release optimization;
release installation/data/UI checks therefore used Android platform tools directly.

## APK identity

Both APKs use `com.selfestim.howlatthemoon` and versionCode 1. Phone label: **Howl at the Moon**;
watch label: **Control**. Signing certificate SHA-256:

`221a9c9d4e5af0e36c22a278310cebb57da553e9e5e74afaa95ad053ee9591e1`

| APK | SHA-256 |
| --- | --- |
| Howl-at-the-Moon-phone-2.2.2-moon.1.apk | 2B2B2290B454F2E6B0372091491FED6631413BCD9F191C6411A0CBBD2260E2CC |
| Howl-at-the-Moon-watch-0.1.0.apk | 5E62652C9FB32CD7B094B3450C658755F90FDB8B3F3E5823641A603A537E1985 |

## Physical acceptance still needed

Complete the [hands-on checklist](testing-moon.1.md) for real-watch gesture response, phone/watch
transport, device-specific output, overnight power management and supported hardware coverage.
Coyote 3 buffered ramp/unmute/fade/stop behavior remains physically unvalidated, as described in
[release notes](release-notes-moon.1.md). A successful installation does not establish output behavior.
Clean-machine first pairing/downloads and Wear Installer 2 installation were not exercised end to end.
