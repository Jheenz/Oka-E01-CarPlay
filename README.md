# Oka-E01-CarPlay

Wired CarPlay for the Geely Okavango's factory E01 / Neusoft head unit
with Android 5.1 or 5.1.1 (API 22) and ARMv7. The app appears as **CarPlay**.

Version 1.0.0 uses the production package and signing key. A signed installation without MFi
provisioning can be used for launcher and settings checks. Wired sessions require
approved accessory provisioning. See the [release notes](docs/RELEASE-v1.0.0.md)
for installation, validation and known limitations.

Build and provision the app using the [local build inputs guide](build-inputs/README.md).
See the [E01 development notes](docs/OKAVANGO-DEVELOPMENT.md) for the vehicle
integration and the results from earlier builds.

## Credits and licenses

- The receiver is based on [Coorlay by otnep](https://github.com/otnep/coorlay),
  which builds on [DiPlay](https://github.com/shihabal3amri/DiPlay) and
  [xcertplay by shilapi](https://github.com/shilapi/xcertplay). See the
  [GPL-3.0 license](LICENSE) and [upstream notices](docs/upstream/THIRD_PARTY_NOTICES.md).
- The E01 integrations and cockpit draw from
  [MarioZero99's DiPlay-Geely-E01](https://github.com/MarioZero99/DiPlay-Geely-E01).
  The cockpit and quick bar derive from AGPL-3.0-only code. See the
  [AGPL-3.0 license](docs/licenses/DiAuto-AGPL-3.0.txt).
- [Lucide](docs/licenses/dependencies/Lucide-LICENSE.txt),
  [libopus](legacy-core/src/main/jni/opus/COPYING),
  [Concentus](legacy-core/src/main/java/org/concentus/LICENSE) and
  [other dependencies](docs/licenses/dependencies) retain their own license terms.
- CarPlay, iPhone and the green CarPlay icon are Apple marks or artwork. Geely and
  Okavango are Geely marks. This project is independent of Apple, Geely and Neusoft.
