# Local build inputs

## APK signing

The release variant uses its own PKCS#12 key with APK Signature Scheme v1 and v2
enabled. The default signing directory is `~/.android/okavango-carplay-release/`
with `release.p12` and `release-signing.properties`. Use the same key for
future updates to `com.okavango.carplay`. Keep the directory owner-only and
store an encrypted backup of the key and its credentials.

To use a different location, set `OKAVANGO_RELEASE_STORE_FILE` and
`OKAVANGO_RELEASE_SIGNING_PROPERTIES` to paths outside the repository. The private
properties file supplies `storePassword`, `keyAlias` and `keyPassword`. Keep it
and the keystore out of Git and release uploads. Release packaging requires both.

The debug variant retains the separate development signing configuration. It
reads the ignored `build-inputs/signing/okavango-dev.keystore` and
`build-inputs/signing/signing.properties`, with optional overrides through
`COORLAY_SIGNING_STORE_FILE` and `COORLAY_SIGNING_PROPERTIES`.

## Wired accessory provisioning

APK signing and accessory authentication are separate. Set
`COORLAY_AUTH_ASSETS_DIR` only when approved to include the identity in the
intended APK. Point it to a private directory outside the repository containing
`offline-mfi/identity.pk8` and `offline-mfi/certificate.p7b`. Those inputs are
packaged into the APK, so anyone with that APK can extract them. Keep
`COORLAY_AUTH_ASSETS_DIR` unset for host validation and E01 smoke testing without
accessory credentials.

Distribution requires clearance for every bundled asset and for the chosen
authentication provisioning. See the
[third-party notices](../docs/upstream/THIRD_PARTY_NOTICES.md).

## Build and verify

With the Android SDK and NDK installed, run:

```sh
bash ./gradlew test lint lintRelease :coolray43:assembleRelease
```

The release APK is written to
`coolray43/build/outputs/apk/release/coolray43-release.apk`. Verify it with
`apksigner verify --min-sdk-version 22 --verbose --print-certs` and
`aapt dump badging` from Android SDK Build Tools before copying it to the
versioned filename `Oka-E01-CarPlay-v1.0.0.apk`.
