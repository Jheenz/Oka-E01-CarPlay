# Oka-E01-CarPlay v1.0.0

Release candidate for the factory Geely Okavango E01 head unit. The package is
`com.okavango.carplay`, version code 17. Requires Android 5.1 or 5.1.1 (API 22) and
ARMv7. Public distribution is pending parked validation of a provisioned
release APK and clearance for the bundled assets and authentication provisioning.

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

- Use the green CarPlay icon in the launcher, on app screens and for the
  CarPlay return tile. Show **CarPlay** as the app and accessory name.
- Introduce the independently signed production package with API 22,
  ARMv7 and v1 signature support. Code and resource shrinking are disabled.
- Remove development diagnostics and log exports from the release interface.
  Suppress verbose session and transport logs.
- Carry forward wired USB and automatic reconnect, touch and fullscreen
  rendering, E01 steering-wheel media keys and Siri activation, the instrument
  music card and factory audio restoration, and the three-finger quick bar.

## Known limitations

- The candidate supports wired USB. Wireless CarPlay and cluster navigation
  remain disabled. The E01 instrument music card shows text and playback state.
  Album art is unavailable.
- Earlier v16 testing found muffled navigation audio and no usable Siri
  microphone input through CarPlay. Siri activation and microphone input are
  separate checks.
- An APK built without accessory provisioning can open and display its settings.
  Wired CarPlay needs approved provisioning.
- Other head units and firmware versions have yet to be validated.

## Verification so far

All 495 unit tests, debug and release lint, and the signed release build passed.
APK inspection verified code 17, version 1.0.0, API 22, ARMv7, v1/v2 signing
and a non-debuggable manifest. On a parked E01, the unprovisioned build opened
with the green icon, production settings and a provisioning prompt. The privately
provisioned build installed over it and rendered the wired CarPlay dashboard.
The separate v16 development package remained installed.

## Parked validation before publication

On the exact signed, provisioned APK intended for release, verify the initial
USB and VPN prompts, wired connection and reconnect, touch and display fit,
music and navigation audio, Siri activation and microphone input, steering-wheel
media controls, cluster metadata, quick bar actions, and restoration of factory
audio and controls after disconnecting. Keep the validation result with the APK
checksum. Clear asset and provisioning redistribution before uploading the APK.

[Source and notices](../README.md#credits-and-licenses).
