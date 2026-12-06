# Oka-E01-CarPlay v1.0.0

Release candidate for the factory Geely Okavango E01 head unit. The package is
`com.okavango.carplay`, version code 17. Requires Android 5.1 or 5.1.1 (API 22) and
ARMv7. This is the first production-signed release for the E01.

## Installation

1. Confirm the head unit is a Geely Okavango E01 running Android API 22.
   Park the vehicle and keep the head unit powered during installation.
2. Open the authorized `Oka-E01-CarPlay-v1.0.0.apk` with the head unit's file
   manager and follow Android's install prompts. ADB users can run
   `adb install -r Oka-E01-CarPlay-v1.0.0.apk` against the verified head unit.
3. Open **CarPlay**. For an authorized provisioned build, connect an iPhone to
   the car's USB data port. Allow USB access and the Android VPN prompt, then
   approve trust and CarPlay prompts on the iPhone if shown.
4. Keep the existing v16 debug build available as a local fallback. Its
   `com.okavango.carplay.dev` package can coexist with the production package.
   The production app starts with its own settings and pairing state. Keep
   only one CarPlay receiver active during testing.

## Changelog

- Use the green CarPlay icon in the launcher and on app screens. Show
  **CarPlay** as the app and accessory name. The CarPlay return tile uses the
  supplied Geely vehicle image.
- Introduce the independently signed production package with API 22,
  ARMv7 and v1 signature support. Code and resource shrinking are disabled.
- Remove development diagnostics and log exports from the release interface.
  Suppress verbose session and transport logs.
- Add steering-wheel call controls. Press to answer a ringing call, hold for
  0.75 seconds to decline, or press to end an active or outgoing call.
- Carry forward wired USB and automatic reconnect, touch and fullscreen
  rendering, E01 steering-wheel media keys and Siri activation, the instrument
  music card and factory audio restoration, and the three-finger quick bar.

## Known limitations

- The candidate supports wired USB. Wireless CarPlay and cluster navigation
  remain disabled. The E01 instrument music card shows text and playback state.
  Album art is unavailable.
- Earlier v16 testing found muffled navigation audio and unusable Siri
  microphone input. The owner reported that navigation audio and Siri voice
  recognition worked during the v1.0.0 parked test.
- An APK built without accessory provisioning can open and display its settings.
  Wired CarPlay needs approved provisioning.
- Factory Bluetooth call coexistence with the steering-wheel call controls
  remains unverified.
- Other head units and firmware versions have yet to be validated.

## Validation

All 498 unit tests and debug and release lint passed for the updated source.
The earlier production candidate's APK inspection verified code 17, version 1.0.0, API 22, ARMv7, v1/v2 signing
and a non-debuggable manifest. On a parked E01, the unprovisioned build opened
with the green icon, production settings and a provisioning prompt. The privately
provisioned build installed over it and rendered the wired CarPlay dashboard.
The separate v16 development package remained installed. The owner confirmed
steering-wheel next/previous, Siri activation and voice recognition through the
E01 microphone, music and navigation audio, the cluster music card, the
three-finger quick bar, and USB reconnect. Factory audio and steering-wheel
controls returned after unplugging.

The owner also confirmed the Geely return tile and the updated steering-wheel
call controls in a subsequent parked development build.

[Source and notices](../README.md#credits-and-licenses).
