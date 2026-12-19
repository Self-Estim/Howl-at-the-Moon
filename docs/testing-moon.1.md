# Moon initial-release test checklist

Install the matching Moon phone/watch pair. Keep Howl/Waveform if comparing; their data and
watch connections are separate. Check the app/version and intended output before normal use.

1. Confirm the new phone icon/name, separate installation, and independent settings. Open Moon,
   enable paired watch control, and confirm Control reaches Moon while Waveform's Controller
   remains a separate app. The foreground phone app does not retarget a watch app.
2. On the watch, drag pages from central controls, header and footer. Confirm visible movement
   before release, reversal/cancel, wrapping, vertical scroll and deliberate left-edge exit.
   Seek should adjust position without paging, and swiping should not activate a button.
3. Select a file/activity while stopped and paused, then change viewed pages or refresh. The
   selected item should remain distinct. A separate marker should identify actual playback,
   including when the selected/prepared file differs from the one playing.
4. Check both independent chain controls. They start linked. Phone/watch should agree when
   either toggles a link. Linked manual changes preserve the A/B difference within limits.
   Linked Auto increase uses one cadence; changing linkage or interval does not immediately
   increase power. Unlink restores independent settings. Auto increase activation is separate.
5. Open phone Wake: keypad starts closed, arrows work, and the page scrolls after typing.
   Choose a Wake activity without changing ordinary Activity/current playback. Arm only as
   part of a deliberate normal test; later ordinary selection changes must not alter the plan.
6. Verify privacy: phone and watch choices are independent; hidden current/prepared filenames,
   Activity picker labels, Wake choice and watch summary use neutral labels. Temporary names
   should disappear with their existing lifecycle, including cached data after lease expiry.
7. Reopen watch pages after screen timeout within five minutes. Check direct page/scroll return,
   neutral startup loading, readable pills, centered quick icons and your preferred font size.
8. In a normal controlled playback test, check immediate Pause/Mute/Stop, resume feedback,
   rate reset, output reconnect behavior and timers. A restart cancels Wake. An unavailable,
   muted or missed Wake start must not become a delayed replay.

Installer acceptance: first install and update, already trusted watch, changed connection
port, missing discovery/manual address, multiple devices/duplicate aliases, cancellation,
corrupt/missing APK, newer installed version and signing mismatch. No error should trigger
uninstall, data clearing or installation to a different device. The Windows helper's
simulations do not establish clean-machine downloads, first pairing or Wear Installer 2
end-to-end behavior; record which physical paths you actually try.
