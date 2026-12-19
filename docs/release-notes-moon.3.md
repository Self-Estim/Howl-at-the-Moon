# Howl at the Moon 2.2.2-moon.3 / Control 0.1.2

- One phone-owned privacy selection now controls name displays across the matching phone/watch pair. All eye controls edit that same selection; old separate choices migrate to Discreet unless both were Always show.
- Phone privacy shortcuts are inside Player (beside Recent files), Activity, Recent files and the Sleep/Wake dialog. The separate top toolbar is removed, fixing overlap with system status icons. Both devices retain the three states: Discreet, Show temporarily and Always show.
- Temporary reveal is shared while its initiating screen remains active: phone reveal ends when the phone app leaves the foreground; watch reveal ends on watch page change, closure or its existing visibility lease expiry. The resulting hidden state applies everywhere. Always show remains saved across closing/restarting.
- Expand the Sleep/Wake warning to describe desensitized/numb areas and unrecognized worsening injury. Previous acceptance is invalidated once; timers require acceptance of the new revision, shared between phone and watch. Existing armed Sleep/Wake timers are cancelled on initialization if the new warning has not been accepted.
- Add a visible Close control in the Sleep/Wake title. It dismisses the box without cancelling/arming/replacing timers or accepting the warning.
- Compact the empty Outputs box to one row and make the faint power-meter reference line continuous across the middle, preserving the separate A/B meter fills and link controls.

Update both apps in place; no uninstall/data clearing is needed. Both version codes increase to 3 and retain the existing matching Moon package and signing key. Howl and Waveform remain separate installations.

This is a testing candidate. Targeted checks are recorded separately; physical output/overnight acceptance, Coyote 3 buffered ramp/unmute/fade/stop behavior and clean-machine/Wear Installer 2 installation remain unvalidated. Original Howl Activity algorithms remain; experimental Smooth and Cowboy remain absent.
