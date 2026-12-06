<div align="center">

# Okavango E01 CarPlay

**Apple CarPlay for the factory Geely Okavango head unit.**

![Version](https://img.shields.io/badge/version-1.0.0-blue)
![Android](https://img.shields.io/badge/Android-5.1%20%7C%20API%2022-3DDC84)
![Architecture](https://img.shields.io/badge/architecture-ARMv7-lightgrey)
![Wired](https://img.shields.io/badge/Wired-Verified-success)
![Wireless](https://img.shields.io/badge/Wireless-In%20development-orange)

[Releases](https://github.com/Jheenz/Okavango-E01-CarPlay/releases) · [Screenshots](#screenshots) · [Installation](#installation) · [Compatibility](#compatibility) · [Development](#development) · [Credits](#credits-and-licenses)

</div>

An independent CarPlay receiver adapted for the Geely Okavango E01 / Neusoft smart platform. Built on Coorlay with vehicle-specific integrations for the original display, steering wheel controls, instrument cluster and factory audio system.

The app appears as **CarPlay** on the head unit. Wired CarPlay has been verified on the reference vehicle without an external CarPlay dongle.

<p align="center">
  <img src="docs/screenshots/e01-session.png" alt="Connected CarPlay dashboard" width="100%">
</p>

## Features

- **Wired CarPlay** — USB data connection and automatic reconnection.
- **Native display integration** — touch input and rendering adapted to the E01's 1920 × 720 display.
- **Steering wheel controls** — previous/next track, Siri activation and call controls.
- **Siri and audio** — voice recognition through the head unit microphone, music and navigation audio.
- **Instrument cluster** — current track title, artist and playback state.
- **Three-finger quick bar** — convenient session controls over the CarPlay screen.
- **Geely return tile** — vehicle-specific return shortcut.
- **Factory audio restoration** — original audio and steering wheel controls return after disconnecting.

## Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/e01-home.png" alt="Application Home">
      <br>
      <strong>Application Home</strong>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/e01-settings.png" alt="Settings Overview">
      <br>
      <strong>Settings Overview</strong>
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/e01-current.png" alt="USB Connection Progress" width="100%">
  <br>
  <strong>USB Connection Progress</strong>
</p>

<p align="center">
  <img src="docs/screenshots/e01-cluster.png" alt="Instrument Cluster Integration">
  <br>
  <strong>Instrument Cluster Integration</strong>
</p>

## Compatibility

| Component | Reference configuration |
| --- | --- |
| Vehicle | Geely Okavango Urban Plus (2023) |
| Head unit | E01 / Neusoft |
| Processor | MediaTek MT6735 |
| Android | 5.1 / 5.1.1 (API 22) |
| Architecture | ARMv7 |
| Display | 1920 × 720 |
| Tested firmware | `SWVX11A0126H5173.00036` |
| Production package | `com.okavango.carplay` |

Other firmware versions and Geely models have not been validated. Check the head unit software version in the factory settings before installing.

## What has been tested

| Function | Status |
| --- | --- |
| Wired USB CarPlay | Verified |
| Automatic USB reconnect | Verified |
| Touch and display | Verified |
| Steering wheel previous / next | Verified |
| Siri activation and voice recognition | Verified |
| Music and navigation audio | Verified |
| Instrument cluster music card | Verified |
| Three-finger quick bar | Verified |
| Factory audio restoration | Verified |
| Geely return tile and call controls | Verified in subsequent development build |
| Factory Bluetooth call coexistence with call controls | Needs further testing |
| Cluster album artwork | Unavailable |
| Cluster navigation | Not supported |
| Wireless CarPlay | In development |

Validation is based on parked tests on the reference E01. See the [v1.0.0 release notes](docs/RELEASE-v1.0.0.md) for details and limitations.

## Installation

> [!IMPORTANT]
> This is an experimental, independent project. Install only on a compatible head unit while parked. Wired sessions require approved accessory provisioning. An unprovisioned APK can open the launcher and settings but cannot establish a CarPlay session.

1. Confirm that your head unit matches the compatibility information above.
2. Obtain an authorized `Oka-E01-CarPlay-v1.0.0.apk` from the [release page](https://github.com/Jheenz/Okavango-E01-CarPlay/releases), if available, or build it using the local build inputs guide.
3. Install the APK using the factory file manager, or use ADB:

   ```bash
   adb install -r Oka-E01-CarPlay-v1.0.0.apk
   ```

4. Open **CarPlay** and connect your iPhone using a USB data cable.
5. Approve USB access, the Android VPN prompt and the iPhone trust or CarPlay prompts when shown.

Keep only one CarPlay receiver active to avoid USB connection conflicts. The production package uses a separate signing key and settings from earlier development builds.

## Wireless CarPlay

Wireless support is an active development goal, not a released feature. The E01 uses a proprietary Goodocom / Nforetek factory Bluetooth stack. The required Bluetooth data transport is not currently available through the stock interfaces.

The goal is fully wireless initial pairing through the factory Bluetooth interface and automatic reconnection, while preserving factory calls, music and the working wired receiver.

## Development

See the [local build inputs guide](build-inputs/README.md) for signing and approved accessory provisioning, and the [E01 development notes](docs/OKAVANGO-DEVELOPMENT.md) for implementation details and test results.

Run the Gradle Wrapper from the repository root:

```bash
./gradlew test lint
./gradlew :coolray43:assembleRelease
```

Keep signing keys, accessory credentials and private vehicle research outside version control.

### Repository structure

| Directory | Purpose |
| --- | --- |
| `coolray43/` | Application UI and vehicle integration |
| `legacy-core/` | Legacy Android CarPlay transport, audio and video |
| `shared/` | Shared protocol implementation |
| `build-inputs/` | Local build and provisioning instructions |
| `docs/` | Release notes, development documentation and licenses |
| `gradle/` | Gradle Wrapper and build configuration |

## Credits and licenses

- The receiver is based on [Coorlay by otnep](https://github.com/otnep/coorlay), which builds on [DiPlay](https://github.com/shihabal3amri/DiPlay) and [xcertplay by shilapi](https://github.com/shilapi/xcertplay). See the [GPL-3.0 license](LICENSE) and [upstream notices](docs/upstream/THIRD_PARTY_NOTICES.md).
- The E01 integrations and cockpit draw from [MarioZero99's DiPlay-Geely-E01](https://github.com/MarioZero99/DiPlay-Geely-E01). The cockpit and quick bar derive from AGPL-3.0-only code. See the [AGPL-3.0 license](docs/licenses/DiAuto-AGPL-3.0.txt).
- [Lucide](docs/licenses/dependencies/Lucide-LICENSE.txt), [libopus](legacy-core/src/main/jni/opus/COPYING), [Concentus](legacy-core/src/main/java/org/concentus/LICENSE) and [other dependencies](docs/licenses/dependencies) retain their own license terms.

Okavango adaptation maintained by [Jheenz](https://github.com/Jheenz).

CarPlay, iPhone and the green CarPlay icon are Apple marks or artwork. Geely and Okavango are Geely marks. This project is independent of Apple, Geely and Neusoft, is not Apple-certified, and is provided without warranty.
