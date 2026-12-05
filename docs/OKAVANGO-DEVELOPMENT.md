# Okavango E01 development

The branch `okavango/e01-wired-baseline` starts at Coorlay commit `2575a9a0c3f08c5c7c815103ac573d12f68a2ff8`. The development application is `com.okavango.carplay.dev` (CarPlay Dev). Mario’s DiPlay-Geely-E01 commit `473fdc8b78b4104a0f8ee200765ae2b599d1cc7d` is the E01 reference. See [Coorlay’s LICENSE](../LICENSE) and [upstream notices](upstream/THIRD_PARTY_NOTICES.md).

## Diagnostic APK

The default build is diagnostic only. The launcher checks Android API level, the display, Android’s visible Apple USB device count, AVC decoder names, and JNI loading with an invalid USB file descriptor. It does not request USB or VPN permission, open a phone connection, or start CarPlay. Boot and USB-attach launches are disabled. The project’s initial wired configuration also disables automatic retry, wireless CarPlay, and Coolray-specific Bluetooth, cluster, and wheel integrations.

Use JDK 25, Gradle Wrapper 9.5.0, AGP 9.3.0, Android SDK Platform 37.0, Build Tools 37.0.0, and NDK `23.2.8568313`. Point `sdk.dir` in the ignored `local.properties` at the SDK. The APK targets API 22, requires API 22, and packages `armeabi-v7a` with APK Signature Scheme v1.

The local build uses the ignored `build-inputs/signing/okavango-dev.keystore` and `signing.properties`, or the paths provided by `COORLAY_SIGNING_STORE_FILE` and `COORLAY_SIGNING_PROPERTIES`. Keep those files private. The working `com.CarPlay` app uses a separate application ID.

```sh
bash ./gradlew :legacy-core:testDebugUnitTest :coolray43:testDebugUnitTest :coolray43:assembleDebug
```

## Authorized wired build

The pinned source needs an MFi accessory identity and uses it for authenticated wired negotiation. The APK development signing key serves a separate purpose. If the project has approved file-based material, set `COORLAY_AUTH_ASSETS_DIR` to its external directory, which must contain `offline-mfi/identity.pk8` and `offline-mfi/certificate.p7b`. `CoorlayBootstrap` validates the inputs at runtime and stages them in the app’s private storage. Approval must cover including that identity in this test APK. A signing provider that keeps its key off the device will require an adapter at the local authentication boundary. Apple covers vehicle-side USB CarPlay and authorized software authentication providers under the MFi Program. [Apple MFi FAQ](https://mfi.apple.com/faqs/)

The future wired build requires `-PokavangoAuthorizedWired=true` and an explicit `-PokavangoWiredCurrentMilliAmps=<approved-value>`. Set the advertisement after confirming the port rating or measuring under an approved parked test. The iAP2 advertisement and the physical overcurrent limit are separate. Installation and launch require separate approval.

## Parked wheel capture

1. Verify the ADB transport and use `adb shell getevent -pl` to identify `rpc-keys` and the touchscreen. The event numbers can change across boots.
2. Start a terminal-backed capture with `adb shell -tt getevent -lt`. Keep only `EV_KEY` lines. Cue Next and Previous as separate single presses, allow a few seconds between them, and note whether the stock radio changes. On this firmware `rpc-keys` was `/dev/input/event0`, and `Generic.kl` maps scans 163 and 165 to Android `MEDIA_NEXT` and `MEDIA_PREVIOUS`.
3. Tap a blank screen area once as a control, then stop the host listener. Compare the wheel capture with key entries in Android’s `dumpsys input` recent queue. Read existing input or media logs only if needed.

The live capture observed `BTN_TOUCH` down and up on `/dev/input/event2`. The physical Next and Previous tests gave no matching raw key or recent Android dispatch event. The owner observed the stock radio respond to Previous. Standard Android media delivery and physical dispatch through `rpc-keys` were not observed. `EcarxInputDispatcherService` advertises `android.content.IInputDispatcherService`, with no observed delivery for these presses.

Activity Manager showed the running radio package `com.neusoft.shockwave.radio` bound to `com.neusoft.HardKeyAidlInterface` on `com.neusoft.optimus.wheeljack.popview/.filters.AppAidlService`. The media-control and Bluetooth-phone packages were also bound. The existing radio binding and observed response make the HardKey interface the leading candidate. Per-press callback delivery and access from the development app remain unverified. A later approved logger can check a focused window and an OEM callback independently. Record the source, action and repeat count for each press, and compare with stock radio behavior before adding CarPlay forwarding.

## Instrument cluster interfaces on firmware SWVX11A0126H5173.00036

Package manager and offline inspection of the stock IPKServer manifest and DEX established the following contracts. No cluster service was bound, started, or sent a transaction or broadcast.

| Component | Static interface |
| --- | --- |
| `com.neusoft.shockwave.instrumentserver/com.ecarx.xui.adaptapi.diminteraction.MediaService` | Exported and resolves action `com.ecarx.xui.adaptapi.diminteraction.MediaService`. Its binder uses `com.ecarx.xui.adaptapi.diminteraction.IDimTransListener` with a callback of type `IDimListener`. The method signatures match Mario’s interface declarations. |
| `com.neusoft.shockwave.instrumentserver/.specific.media.AlbumService` | Resolves action `com.neusoft.shockwave.instrumentserver.specific.media.AlbumService`. `onBind()` returns null. Its service lifecycle registers `com.neusoft.shockwave.audio.AlbumPathBroadcast` (extras `albumPath` string and `type` int) and `com.neusoft.shockwave.audio.AlbumShowBroadcast` (`isShow` boolean). It emits `com.neusoft.shockwave.audio.AlbumFinishBroadcast` with `isAlbumFinish` boolean. The stock implementation uses an Android secondary-display presentation and reads artwork from a path. |

`IDimTransListener` exposes `updateMedia(int, String, String, String, String, int)`, `onSourceChanged(int)`, `onUpdate(int, int, String)`, `onAction(int, int)`, `onListChanged(int, int)`, `onRadioListChanged(int, int)`, `setHighLight(String, String, int)`, `setMode(int, int)`, `setMute(int)`, and `registerCallBack(IDimListener)`. Mario’s `XingruiInstrumentBridge.kt` calls `updateMedia` with title, album, artist, media path, and source type after its leading integer. Source types, normal-app access, path handling, and visible cluster behavior still need verification on the Okavango. Use the observed `MediaService` metadata path as the candidate for a later title/artist test. Album presentation needs its own validation.
