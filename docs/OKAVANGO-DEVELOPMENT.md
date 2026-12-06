# Okavango E01 development

The branch `okavango/e01-wired-baseline` starts at Coorlay commit `2575a9a0c3f08c5c7c815103ac573d12f68a2ff8`. The development application is `com.okavango.carplay.dev` (CarPlay). Mario’s DiPlay-Geely-E01 commit `473fdc8b78b4104a0f8ee200765ae2b599d1cc7d` is the E01 reference. See [Coorlay’s LICENSE](../LICENSE) and [upstream notices](upstream/THIRD_PARTY_NOTICES.md).

## E01 vehicle integration

The Android media-key adapter follows DiPlay's steering-wheel mapping and live-session ownership
approach: Next, Previous and Rewind are claimed only while video and an AirPlay session are active.
The media-button receiver is released when the session ends. The physical wheel did not deliver
these Android keys during parked testing. The separately approved E01 HardKey adapter binds the
factory service only while a CarPlay session is live and the wheel setting is enabled; it forwards
the observed media keys and unregisters on disconnect. Factory logs showed codes
163 and 165 with action 1 on press and 0 on release. In parked testing the adapter registered,
received these callbacks and sent both commands; the driver confirmed both buttons worked.
The listener unregistered on disconnect and registered again on reconnect; the driver confirmed
both buttons worked after reconnection and factory audio and wheel controls worked while
disconnected. A later passive test identified the pushable center lever as key 267; the factory
reported action 2 after approximately 1.5 seconds, but did not show that action being dispatched
to listeners. During parked testing, a short press toggled play/pause and a two-second hold
opened Siri; the driver requested a shorter hold. The installed update uses 1.5 seconds but has
not yet been tested on the vehicle. The next update uses 0.75 seconds. The factory still receives its own key events, including any
cluster OK action. Source reference:
DiPlay-Geely-E01 at the commit above,
`CarPlayMediaKeyMapper.kt` and `HeadUnitMediaButtons.kt` (GPL-3.0).

On 2026-12-06 a parked passive factory-log capture identified the wheel phone button as key 269:
action 1 on press and action 0 on release. The factory logged action 2 after 1.5 seconds, but
only press and release were observed forwarded to listeners. The staged E01 adapter measures the
hold locally: a short press answers a ringing CarPlay call, and a hold declines it after 0.75 seconds
without waiting for release. A press ends an active or outgoing call. It does nothing without a known CarPlay call or
while the factory reports an HFP call. Call-state changes and disconnect cancel pending presses.
The factory still receives this key and may open its phone screen; the app attempts to return to
CarPlay. Actual incoming, declined and active-call behavior and factory-phone coexistence remain
subject to the head unit's simultaneous key handling. In parked testing on 2026-12-06 the driver
confirmed answer, end and hold-to-decline with the earlier 1.5-second, release-triggered behavior,
without the factory phone screen appearing. The dev journal recorded the matching CarPlay commands
and call-state changes. The driver subsequently confirmed the 0.75-second decline fired while the
button was still held, and the journal recorded the command before release. Factory HFP-call
coexistence has not yet been tested.

The existing fullscreen display selection uses the actual viewport, with 1920 × 720 as the E01
fallback, and aspect-fits the negotiated stream. The E01 media card sends title, album, artist and
playback state through DiPlay's instrument-server and extraservice endpoints, rate-limited to one
update per two seconds. It releases the card on disconnect and does not claim it while another
source owns the audio. The reference Xingrui bridge deliberately sends an HTTP placeholder instead
of artwork; this port therefore does **not** display album art on the cluster. Coorlay's current
receiver retains an artwork transfer ID but has no artwork-data callback. The driver confirmed
track information and playback state on the E01 cluster during parked testing.
DiPlay's cluster notes explain that the placeholder bypasses artwork-layer initialization waits
and errors, and its E01 release notes say the instrument card does not show covers. There is
therefore no verified safe end-to-end E01 artwork path to port; the existing media-card behavior
is retained rather than changing the working iAP2 connection or risking the factory cluster.

The card may temporarily set the Android system setting `BTAudio` to `Connected` without root.
The original value is saved before the write and restored on release; if another process changes
the setting meanwhile, its newer value is left alone. A pending restoration is retried at the next
app startup after an unexpected process termination. A denied setting write is logged and does not
stop CarPlay. Settings separately control the wheel adapter, cluster card, BTAudio adjustment and
three-finger quick bar; all default on for this E01 build. They require a parked validation before
relying on them. Wireless and active cluster navigation remain disabled.

The quick bar imports [Mario's DiPlay-Geely-E01](https://github.com/MarioZero99/DiPlay-Geely-E01)
`ThreeFingerSwipeDetector.kt` and adapts `QuickHudView.kt` at the reference commit above.
These files are AGPL-3.0-only; the license text is
[DiAuto-AGPL-3.0.txt](licenses/DiAuto-AGPL-3.0.txt). The bar offers disconnect, a navigation
audio stream selection effective on the next connection, day/night and exit. Before a stream is
selected, Coorlay's original audio route is unchanged. The horizontal cluster-fly actions are
disabled. The combined application's distribution must comply with the applicable AGPL terms.
The home and settings cockpit palette and arrangement are also adapted from DiPlay/DiAuto and
are AGPL-3.0-only. The production app uses the green CarPlay icon credited in the upstream notices.
The home and settings screens use green accents on the dark palette. The home sidebar uses accessible icon-only settings and exit buttons; the settings overview uses matching icons adapted from the supplied Lucide SVGs. See [Lucide's license](licenses/dependencies/Lucide-LICENSE.txt).
The user-supplied Geely vehicle-tile image is stored locally in ignored `.private/carplay-assets/`
as a 256x256 PNG for future builds; the original is kept separately under `.private/`. It is not
part of the source distribution. Builds without a valid local image log a warning and use the
existing default tile. An APK built with the local image contains it and must not be published
without appropriate rights. The driver confirmed the Geely tile was visible in the parked dev
session on 2026-12-06.
On 2026-12-06 the icon-only home sidebar, settings overview icons and green vehicle switches
were visually checked on the E01. CarPlay was disconnected during that check.
The settings tabs update within one panel, with a dedicated vehicle-integration tab. Wireless
controls are hidden while wireless is disabled, and the USB-current control is hidden while power
advertisement is omitted. On 2026-12-06 the dark interface, vehicle and connection tabs, and
return to the running wired CarPlay session were checked on the E01 after an approved installation.
The first black-corner mask was installed for testing, but the driver reported that its curve did
not align with CarPlay. The unmasked E01 map showed an approximately 60-pixel outer radius; the
revised build uses 40 dp (60 pixels at the E01's density). It also uses a full-screen
connection display and a 0.75-second Siri hold. After installation, the driver confirmed the
corners aligned and the 0.75-second hold opened Siri. This does not verify microphone audio.
The connection screen uses non-interactive progress markers and connecting lines. After an
approved installation, the screen was inspected on the E01 and wired CarPlay reconnected.

The installed v16 test build established wired CarPlay. The driver confirmed touch, music,
the quick bar, and a correctly proportioned picture above the factory bar (1920 × 640 app
viewport). Automatic reconnection worked after the duplicate-start guard was added. Navigation
audio sounded muffled, and Siri did not hear the driver; these issues remain unresolved. The
driver reports Siri works directly on the phone, but not through CarPlay. The recorded CarPlay
attempt opened the Android microphone and sent uplink packets; this does not establish that the
head unit supplied usable audio. Android selected speech-recognition source 6 and input device
`0x80000004` during that attempt. The wheel-key update passed 488 unit tests and Android lint
before installation.

## Diagnostic APK

Build the diagnostic APK from `:diagnostics`. The launcher checks Android API level, the display, connected USB devices and their interfaces, AVC decoder names, and JNI loading with an invalid USB file descriptor. USB refresh, per-device permission requests, and the code 12 open-and-close probe originate from buttons in the diagnostic activity. The probe checks that Android supplied a valid file descriptor, then closes it without claiming an interface or transferring USB data. The standalone diagnostic module has its own manifest and does not compile the CarPlay receiver, transport or vehicle integration classes. Boot and USB-attach launches are disabled. The pinned `:coolray43` application and `:legacy-core` remain in the checkout for regression coverage and future wired work.

Use JDK 25, Gradle Wrapper 9.5.0, AGP 9.3.0, Android SDK Platform 37.0, Build Tools 37.0.0, and NDK `23.2.8568313`. Point `sdk.dir` in the ignored `local.properties` at the SDK. The APK targets API 22, requires API 22, and packages `armeabi-v7a` with APK Signature Scheme v1.

The local build uses the ignored `build-inputs/signing/okavango-dev.keystore` and `signing.properties`, or the paths provided by `COORLAY_SIGNING_STORE_FILE` and `COORLAY_SIGNING_PROPERTIES`. Keep those files private. The original `com.CarPlay` package uses a separate application ID. Its installation status is recorded in the parked test findings below.

```sh
bash ./gradlew :legacy-core:testDebugUnitTest :coolray43:testDebugUnitTest \
  :legacy-core:lintDebug :coolray43:lintDebug :diagnostics:lintDebug :diagnostics:assembleDebug
```

## Authorized wired build

The pinned source needs an MFi accessory identity and uses it for authenticated wired negotiation. The APK development signing key serves a separate purpose. If the project has approved file-based material, set `COORLAY_AUTH_ASSETS_DIR` to its external directory, which must contain `offline-mfi/identity.pk8` and `offline-mfi/certificate.p7b`. `CoorlayBootstrap` validates the inputs at runtime and stages them in the app’s private storage. Approval must cover including that identity in this test APK. A signing provider that keeps its key off the device will require an adapter at the local authentication boundary. Apple covers vehicle-side USB CarPlay and authorized software authentication providers under the MFi Program. [Apple MFi FAQ](https://mfi.apple.com/faqs/)

The current wired configuration requires neither of the former `-PokavangoAuthorizedWired` or
`-PokavangoWiredCurrentMilliAmps` properties. It omits `PowerSourceUpdate` rather than advertising
an unverified current; the hardware's factory charging behavior is unchanged. Acceptance of that
omission in an authenticated session remains unverified. A functional APK still requires the
separately authorized MFi files above and the existing development signing inputs. Building and
installation require separate approval.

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

## Parked on-device diagnostics · 2026-12-05

Tested the diagnostic APK built from `fbf731dd` on the verified E01 `VF12LQJ`, MT6735, firmware `SWVX11A0126H5173.00036`, Android API 22. The host ADB server had restarted. Reconnecting at the previous Wi-Fi endpoint restored the transport, and the firmware and device ID were checked before installation. The APK SHA-256 was `34acce191f0cdefaf4bc40fe29ba03b4342b560d1e250f585d0d9232f70e0564`. ADB performed a fresh install of `com.okavango.carplay.dev`, code 10, version `1.0.4-2-okavango-diagnostics`, UID 10059, primary ABI `armeabi-v7a`. The existing `com.CarPlay` was present before installation at version `1.0.4-2-debug`, code 10, with its own APK and data directories.

| Check | Result |
| --- | --- |
| Startup and display | Both ADB launches of `OkavangoDiagnosticsActivity` returned `Status: ok`. The app drew at 1920 × 720 on API 22. The device reported activity render times of 558 ms and 934 ms. Its separate task-total figures were 31.761 s and 21.231 s. |
| Runtime exceptions | The app-scoped Android logs contained zero crash-buffer entries, `AndroidRuntime` exceptions, or ANRs. A vendor crash-watcher notification coincided with the explicit diagnostic-only force-stop used to reread USB on startup. The replacement process launched successfully. |
| USB JNI | The invalid-file-descriptor self-check passed before and after the phone was connected. Both diagnostic processes mapped `libcoorlay_legacy_usb.so` according to their process maps. The check validates loading and the expected `-EBADF` result. Live I/O and the other packaged native libraries were outside the diagnostic activity’s checks. |
| USB before cable attach | The diagnostic app reported 0 Apple USB devices. Kernel USB inventory showed `04b8:0910` and the Linux USB root hub. The USB permission dump showed no device grant. |
| USB after cable attach | The app reported 1 Apple USB device. Android USB Host State and kernel USB inventory agreed on `05ac:12a8`. The observed grant for `/dev/bus/usb/001/006` listed UID 10058, the UID of the original app according to the package removal log. The dump showed no grant for diagnostic UID 10059. The diagnostic app enumerates devices through `UsbManager` without requesting permission or opening the device. |
| AVC | Android enumerated the MediaTek hardware decoder `OMX.MTK.VIDEO.DECODER.AVC` and software decoder `OMX.google.h264.decoder`. The firmware XML declares 64 × 64 through 1920 × 1088 and adaptive playback for the MediaTek decoder. Enumeration and the advertised range leave actual stream decoding and sustained performance unverified. |

**Original package removal.** Connecting the phone invoked the existing Android USB route to `com.CarPlay` twice. The owner subsequently confirmed they intentionally uninstalled `com.CarPlay` to prevent those automatic launches and asked to end the uninstall investigation. Both `pm path com.CarPlay` and `pm list packages -u com.CarPlay` returned no entry afterward. The diagnostic ADB commands installed only the new package, started only its activity, and force-stopped only its own package during the refresh. No reinstall, restore, private-data read, or USB-default change was performed.

**HardKey and cluster.** Activity Manager showed existing radio, media-control, and Bluetooth-phone bindings to the enabled, exported `com.neusoft.optimus.wheeljack.popview/.filters.AppAidlService`. The stock device manifest confirms the `com.neusoft.HardKeyAidlInterface` action. Offline inspection of the declared stock interfaces found the same `IRequestInterface`, `IEcarxkeyInterface`, and `requestEcarxkeyCallBack` strings used by the Coorlay adapter. This inspection establishes an interface match. Callback delivery, runtime access from a regular app, and button mapping remain unverified. No key was injected and no listener was registered. The documented cluster interfaces were left untouched.

## Phase 2.1 · diagnostic changes and next tests

The remaining uninstall investigation stopped on the owner’s instruction. Before that instruction, the host preserved the available main, system, events, radio and crash log buffers plus Package Manager state in a private capture under `/private/tmp/okavango-incident.bYxu2BBs`. The directory also records the unavailable kernel and security buffers. The pre-stop Package Manager snapshot showed only the owner profile, no `com.CarPlay` package entry, and no directories at the two checked standard private-data paths. A local file named `CarPlay.apk` was found in Downloads. Its version, signer and provenance were left unverified, and recovery was not attempted. If the owner later requests recovery, verify the original signed package before any installation and confirm separately whether an authorized data backup exists.

### USB diagnostics and log export

Open CarPlay Dev manually. Use **Refresh USB** before and after connecting the iPhone. Each device row reports its VID:PID, enumeration status, `UsbManager.hasPermission()`, and interface IDs, alternate settings, class, subclass, protocol and endpoint counts. Use the device’s **Request USB permission** button to invoke Android’s per-device grant prompt. Verify the result with the displayed `hasPermission()` value. The request grants access for this diagnostic session when accepted. It does not claim a USB-attach intent filter, set an automatic launch default, or open the phone. [Android USB host documentation](https://developer.android.com/develop/connectivity/usb/host)

**Export log** writes the bounded app journal through the Android document picker. On firmware without the picker, it saves `okavango-diagnostics.txt` in the app’s private files for a later authorized `run-as` read. The app-scoped logcat tag is `OkavangoDiagnostics`. Entries omit USB serial numbers, device names and credentials. The diagnostic launcher uses the green CarPlay artwork already present in Mario’s E01 repository. The source artwork remains separately attributed under Mario’s upstream notices. [Artwork and notices](https://github.com/MarioZero99/DiPlay-Geely-E01/blob/473fdc8b78b4104a0f8ee200765ae2b599d1cc7d/docs/THIRD_PARTY_NOTICES.md)

### Local MediaTek AVC test

**Run local AVC test** opens a bundled 1920 × 720, 30 fps, 60-frame H.264 Constrained Baseline Level 4.0 clip with no audio. The clip is generated from FFmpeg’s `testsrc2` pattern. With the car parked and the phone unplugged, open the test once and record whether `OMX.MTK.VIDEO.DECODER.AVC` reaches end-of-stream, releases 60 frames to the Surface, and reports elapsed time. The test selects the MediaTek decoder by name and reports vendor configuration, runtime, timeout, and frame-count errors. The stock MediaTek declaration advertises this frame size and adaptive playback. The result measures one local AVC decode path. CarPlay stream handling, display frame pacing, and long-session stability require separate tests. [Android MediaCodec reference](https://developer.android.com/reference/android/media/MediaCodec)

### Parked steering callback test for later approval

Coorlay’s `OemHardKeys.kt` names the action, `IRequestInterface` and `IEcarxkeyInterface` descriptors observed on the Okavango. Its adapter uses request and unregister transactions 10 and 11 and expects callback transaction 1 with a key code and action. The stock component and descriptor strings were verified in the previous phase. Transaction behavior, regular-app access and Okavango button-code mapping remain unverified. Coorlay’s candidate previous and next codes are `0x108` and `0x109`.

For a later approved build, register a temporary logging listener from a foreground activity using the explicit stock component and verify its binder descriptor. Record only timestamp, code and action. While parked, have the owner press **Next**, then **Previous**, with a pause between them. Compare the callback log with standard input events and verify the radio still handles each press. Release the listener when the screen closes or the activity stops. Keep forwarding, key injection and cluster commands disabled. End the test if stock controls behave differently.

### Coexistence and future USB/NCM gate

Keep `com.okavango.carplay.dev` separate from any restored `com.CarPlay`. The diagnostic build has no attach receiver and claims no default. If the owner later restores the original app and its stock USB default, that default may still open it when the phone is plugged in. A later parked coexistence test should check the current owner and request a diagnostic grant only by button. Run one transport owner at a time using an owner-approved procedure, and verify the original app’s launch and configuration afterward.

Coorlay’s pinned wired path identifies the Apple device, asks Android for USB access, reads the configuration descriptors, selects the phone configuration with the required control and CDC-NCM interfaces, and handles re-enumeration. Permission and device identity must be checked again after re-enumeration. Later tests must validate interface selection, exclusion of another owner, NCM startup, disconnect cleanup and recovery before adding steering integration. This build only observes descriptors and permission state and sends no USB control requests. Authenticated transport still requires authorized MFi input and a verified Okavango current advertisement. No current value has been selected or changed.

### Host verification

The new APK is `diagnostics/build/outputs/apk/debug/diagnostics-debug.apk`, version `1.0.4-2-okavango-diagnostics.2`, code 11. It retains the development signing certificate used for code 10. APK inspection confirmed API 22 minimum and target, APK v1 signing, an ARMv7 JNI library, the green launcher icon, and the uncompressed AVC sample. The manifest contains no requested permissions, boot or USB-attach handlers, or service declarations. The DEX scan found none of the legacy CarPlay controller, vehicle integration, shell execution, or package removal and disable entry points.

Both host unit suites were rerun. All 389 legacy-core and 75 Coolray tests passed. Lint completed with zero errors across the three modules and four warnings in the new diagnostic module. FFmpeg decoded the bundled test clip successfully on the host. The approved follow-up for this APK is recorded below.

## Code 11 parked validation · 2026-12-05

ADB verified E01 `VF12LQJ`, firmware `SWVX11A0126H5173.00036`, API 22. The signed code 11 APK, SHA-256 `bf5474231f19ac17b3250b6bceb335b911f1a67188ccfa4159b19af980b6b14d`, updated only the existing CarPlay Dev installation. Package Manager reported `com.okavango.carplay.dev`, UID 10059 and `armeabi-v7a`. The stock launcher showed the green CarPlay Dev icon.

| Check | Result |
| --- | --- |
| Enumeration and refresh | Connected `05ac:12a8` → manual refresh after unplug showed zero devices → manual refresh after reconnect showed one Apple device. The fresh connection was `/dev/bus/usb/001/007`, high speed at 480 Mb/s, active configuration 1 of four. |
| Permission | `hasPermission()` returned true on initial enumeration and on the fresh connection. The system USB table displayed a grant for UID 10059 on the fresh node. The code 11 UI offers a request only while permission is false, so Android presented neither a grant nor a denial prompt in this run. USB defaults and app data were left in place. |
| Open, close, and wheel | Code 11 exposes enumeration and permission only. Live USB open and close remain unverified. The conditional passive HardKey callback test was deferred, and no callback was registered or wheel event injected. |
| Decoder initialization | With the phone unplugged, `OMX.MTK.VIDEO.DECODER.AVC` reached Executing, negotiated visible 1920 × 720 with stride 1920 and vendor slice height 736, and completed EOS. Vendor queries and setters logged OMX `BadParameter (0x80001005)` during setup. The decoder continued and the diagnostic reported success. |
| Frames and performance | Code 11 submitted all 60 decoded frames to the Surface in 1,861 ms including codec configuration and start. SurfaceFlinger recorded 60 distinct present timestamps for that app layer, with 1,906 ms between first and last, a median gap of 34.04 ms and a maximum gap of 68.08 ms. Zero frames were missing in this short run. The longest interval shows that display pacing was uneven. |
| Scaling | The hardware composer mapped the 1920 × 720 crop to the 1920 × 609 video area, with the status line and navigation chrome outside it. The preview used a vertical scale of about 0.85. Code 12 adds aspect-fit layout while keeping the decoder Surface at 1920 × 720. |
| Log export | The E01 could not handle the Android document picker action. The private-file fallback succeeded. Reading the file as CarPlay Dev verified 52 lines and 4,749 bytes, including both USB transitions and the AVC result. Host evidence is in the private directory `/private/tmp/okavango-parked-v11.Py0kTNac`. |

The prior removal of the original app is closed on the owner’s instruction. No recovery was attempted. Wireless CarPlay and all active cluster integration remain disabled.

## Wired transport preparation

Keep Coorlay’s pinned implementation as the starting point. The next build compiles the wired source with `-PokavangoAuthorizedWired=false`. The APK is for host verification until the requirements below are met. The future wired variant has version code 13 to follow the staged code 12 diagnostic update. The authenticated switch, accessory inputs, current advertisement, and installation each remain gated.

| Component | Okavango plan |
| --- | --- |
| USB host and iAP2 | Reuse `LegacyIphoneUsbHost.kt`, `LegacyUsbConfigurationSelector.kt`, `LegacyCarPlayController.kt`, `Iap2UsbMuxHost.kt` and `Iap2WiredControlClient.kt`. Code 12 first checks open and close using Android’s host API, without USB I/O. For the authorized session, validate the pinned descriptor selection and reacquire permission after phone re-enumeration. Fail and record interface ownership on a busy port before considering any kernel-driver detach fallback. |
| NCM networking | Reuse `LegacyNcmControlSetup.kt`, `LegacyNcmUsbBridge.kt`, `LegacyIpv6NcmBridge.kt`, `Ntb16Codec.kt` and `LegacyCarPlayVpnService.kt`. Test VPN consent on API 22, NCM data alternate and bulk endpoints, and teardown after detach or a failed session. |
| Video and touch | Reuse `CarPlayMediaEngine.kt`, `LegacyMediaSink.kt`, `CarPlayTouchMapper.kt` and `CarPlayResolution.kt`. The Okavango activity now prefers the verified `OMX.MTK.VIDEO.DECODER.AVC`; the pinned backend’s fallbacks remain. Test the negotiated H.264 stream, fitted viewport, touch corners and navigation-strip exclusion. Preserve source crop separately from the MediaTek buffer stride and slice height. |
| Audio | Reuse the pinned PCM/legacy `AudioTrack` and microphone paths on API 22. Check media, prompts, Siri and calls, gain and focus isolation, and restoration of stock audio after disconnect. Leave the Coolray-specific Bluetooth, cluster and steering hooks disabled. |

**Authentication.** The pinned local path expects an authorized, matching P-256 EC private key in PKCS#8 and one X.509 accessory certificate in `certificate.p7b`, each non-empty and at most 16 KiB. Coorlay checks the key/certificate pair and implements the MFi v3 challenge interface. The certificate and signing capability must be authorized for this project and accepted by the test iPhone. An approved hosted or hardware signer would need an adapter to the existing authenticator boundary in place of the file-based bootstrap. Keep the APK signing keystore and accessory identity separate. No MFi input was provisioned.

**USB hardware.** Use the confirmed data port and cable. Verify a valid Android USB handle and stable High-Speed enumeration first. Fresh Android descriptors showed four configurations and active ID 1 with a still-image interface. Configuration 4 in that snapshot listed vendor-specific interfaces and alternate settings. A separate initial read reported NCM-class control and data interfaces. The final post-transition USBMUX and CDC-NCM configuration and paired bulk endpoints must be verified on the same live enumeration. Keep descriptor selection automatic for the first authorized test. Obtain the Okavango port’s approved continuous-current and protection limits or approved measurements that cover attachment and re-enumeration on this cable and iPhone. USB link speed and configuration descriptors do not establish the supply’s safe current. Neither build changed the iAP2 current advertisement.

Next approved installation should be the code 12 diagnostic APK. Exercise its open-and-close button after verifying `hasPermission()`, recheck aspect-fit and frame statistics, and collect a permission-denial result only if Android offers a real prompt under an approved test setup. Authenticate and bind the passive wheel logger only in their separately approved parked stages.

Both host builds succeeded and all 464 regression tests passed. Android lint reported zero errors. The code 12 APK at `diagnostics/build/outputs/apk/debug/diagnostics-debug.apk` has SHA-256 `8387180861051b2265888a2ffe43d8954a438727b2389f958b191a4f1d04593f`. It verifies for API 22 APK v1 signing, packages ARMv7, and its APK contains the open-and-close probe but no USB transfer or interface claim methods. The host transport APK at `coolray43/build/outputs/apk/debug/coolray43-debug.apk` has the wired switch off, VPN service disabled, and no credential assets. Host checks separately confirmed the future wired switch refuses missing authentication and a missing current setting. Neither staged APK was installed in this test.

## Code 12 parked validation · 2026-12-05

Code 12 was installed successfully over the verified Wi-Fi ADB endpoint as
`com.okavango.carplay.dev`, version `1.0.4-2-okavango-diagnostics.3`, code 12.
The standalone diagnostic module remains the only code 12 component on the
device. Wired transport, Wireless CarPlay, active instrument cluster integration,
HardKey forwarding, and key injection remain disabled.

| Check | Result |
| --- | --- |
| USB open and close | Passed with iPhone `05ac:12a8`. Android returned a valid USB connection file descriptor and the probe closed it immediately. The probe does not claim an interface and does not issue control or bulk transfers. |
| Permission persistence | Passed after a complete cable disconnect and reconnect. `UsbManager.hasPermission()` remained true for UID 10059 and Android enumerated one Apple device in the fresh connection. |
| USB configuration discovery | Passed as a diagnostic enumeration. The live phone exposed four configurations. Configurations 1 and 3 contained iAP/USBMUX vendor-interface patterns; configuration 4 contained iAP/USBMUX and CDC-NCM-style interface patterns. The upstream active-selection logic must still validate the post-enumeration configuration and bulk endpoint pair in the wired build. |
| Aspect-fit scaling | Passed at display `1920 × 720`. The code 12 preview measures a `1920 × 720` source Surface and fits it inside the 1920 × 609 preview area using an exact `8:3` aspect ratio. The source is not vertically compressed. |
| MediaTek hardware decode | Repeat passed with `OMX.MTK.VIDEO.DECODER.AVC`. The local 1920 × 720 H.264 fixture decoded and released all 60 frames to the Surface in 1,940 ms. |

The passive Neusoft HardKey callback test was not added to code 12. Code 12
contains no callback registration. Running that test would require a separately
approved diagnostic build or a temporary in-app code path and was therefore
deferred rather than bundled by assumption. No key callback was registered,
no press was injected, and no cluster or steering integration was activated.
This completes the standalone code 12 diagnostic phase: no additional diagnostic
build is required.

## Wired Coorlay reuse map

The Okavango wired build must start from Coorlay's existing pinned implementation
rather than reconstructing the transport.

| Upstream component | Reuse status | Okavango-specific action |
| --- | --- | --- |
| `LegacyIphoneUsbHost.kt`, `LegacyUsbConfigurationSelector.kt`, `LegacyUsbDescriptorReader.kt` | Reuse unchanged initially | Re-run against the actual post-connect/re-enumeration descriptors; add a fail-closed owner check before any interface claim or detach attempt. |
| `Iap2UsbMuxHost.kt`, `Iap2IdentificationClient.kt`, `Iap2WiredControlClient.kt`, `LockdownPairingClient.kt`, `LockdownPlistChannel.kt` | Reuse unchanged initially | Keep the existing protocol framing and pairing flow; adapt only if live iPhone re-enumeration exposes an Okavango-specific timing or descriptor mismatch. |
| `LegacyNcmControlSetup.kt`, `LegacyNcmUsbBridge.kt`, `LegacyIpv6NcmBridge.kt`, `Ntb16Codec.kt`, `LegacyCarPlayVpnService.kt` | Reuse unchanged initially | Verify the final CDC-NCM control/data alternate, bulk endpoints, IPv6 interface, VPN consent, and teardown on disconnect. |
| `CarPlayMediaEngine.kt`, `LegacyMediaSink.kt`, `CarPlayTouchMapper.kt`, `CarPlayResolution.kt` | Reuse; minor Okavango layout action | Keep the upstream decoder and touch code. Preserve the verified MediaTek AVC preference, 1920 × 720 source, exact 8:3 aspect-fit, and the source-crop/MediaTek-stride separation. |
| `OemHardKeys.kt` | Work unchanged only behind an explicit integration gate | Do not bind or forward until a separately approved passive callback test. It must remain disabled in the first wired build. |
| `CoolrayActivity.kt` cluster/Bluetooth/soft-AP/wireless branches | Reuse build surface, but keep vehicle-specific branches disabled | `COOLRAY_INTEGRATION_ENABLED=false`, `WIRELESS_ENABLED=false`, and `AUTOMATIC_CONNECTION_ENABLED=false` are mandatory for the first wired build. |

**API 22 fullscreen.** The existing Holo fullscreen/NoActionBar manifest and
landscape configuration cover API 22, and code 12 observed the activity at
`1920 × 720`. The application should keep `screenOrientation="landscape"` and
use immersive flags where the pinned API 22 implementation is already supported;
do not rely on API 30-only window APIs or change the display geometry. The first
rendered session should be measured on the fitted 1920 × 609 content band and
not expanded by stretching.

**Authentication and USB hardware gates.** Coorlay's existing file-based MFi
boundary requires an authorized matching P-256 accessory private key and
certificate. The project may use approved project-owned MFi accessory
authentication assets or an approved hardware/hosted signing adapter that
implements the existing local authentication boundary. The APK signing key is not
an MFi identity. No credential was added. USB safe current remains unknown:
do not invent a milliampere rating or change the iAP2 advertisement until the
Okavango port's approved continuous-current and protection specification or a
measurement is available.

**Remaining blockers before the first wired installation**

1. Approved MFi accessory identity or approved signing-provider adapter.
2. Verified approved current advertisement for the Okavango USB port.
3. Live post-reenumeration USBMUX and CDC-NCM descriptor/endpoint pair.
4. VPN consent and disconnect/recovery behavior on API 22.

## Standalone diagnostic phase closure · 2026-12-05

The standalone code 12 diagnostic phase is officially closed. Results are
accepted on the verified E01 unit, and no additional standalone diagnostic APK
is authorized. Future USB, AVC, VPN, USBMUX, NCM, and re-enumeration evidence
belongs in the staged `:coolray43` wired transport build.

## Phase 3 — Coorlay wired transport integration

The upstream and Okavango wired implementations are source-compatible at the
transport boundary. Reused unchanged: `LegacyIphoneUsbHost`,
`LegacyUsbConfigurationSelector`, `LegacyUsbDescriptorReader`, `Iap2UsbMuxHost`,
`Iap2WiredControlClient`, `LegacyNcmUsbBridge`, `LegacyIpv6NcmBridge`,
`Ntb16Codec`, `LegacyCarPlayVpnService`, `LegacyMediaSink`,
`AndroidMediaSink`, `CarPlayMediaEngine`, `CarPlayTouchMapper`, and the iAP2
locking/framing code in `legacy-core` and `shared`.

**MFi.** Upstream supports four authentication targets:

| Target | Legitimate use | Okavango status |
| --- | --- | --- |
| `LOCAL` | Matching approved P-256 accessory private key plus an authorized X.509 accessory certificate staged as `offline-mfi/identity.pk8` and `offline-mfi/certificate.p7b` | Supported by the existing bootstrap, but no credential is provisioned |
| `I2C` | Board-provided Linux `/dev/i2c-N` plus an authorized MFi coprocessor | Requires hardware verification on Okavango; no I2C node or coprocessor is assumed |
| `USB_CH341` | Authorized CH341-attached MFi coprocessor, with deployment-owned VID/PID, reset GPIO, and I2C settings | Not selected: requires a physically verified coprocessor and matching approved identity |
| `REMOTE` | Approved HTTPS signing service that returns an authorized certificate and challenge signature | Supported by the upstream HTTP client contract, but no server, certificate, or token is provisioned |

The APK signing key is separate from the MFi accessory identity. The public
Coorlay preview's experimental identities are not approved project credentials.
No unauthorized identity, private key, server, or certificate is staged.

**USB current.** Upstream defaults to 2400 mA and also supports a 1000 mA UI
setting. That preference is transmitted in the iAP2 `PowerSourceUpdate`;
it is a vehicle-advertised available-current claim, not an Android USB
descriptor-derived measurement. The Okavango build now requires a deployment
property instead of a preference, but currently remains blocked at build time
from using a fabricated value. Installation will require `-PokavangoWiredCurrent`
only after an approved port specification or measurement supplies the value.

**USBNUX/CDC-NCM validation.** The staged wired build must retain the
fail-closed sequence:

1. Enumerate and verify the Apple VID/PID and Android USB permission.
2. Request re-enumeration only after the active endpoint validation gate.
3. Refresh the device configuration and verify USBMUX interface 0xff/0xfe/0x02
   plus one bulk OUT and one bulk IN endpoint.
4. Discover the CDC-NCM control interface and data interface/alternate setting,
   then verify its paired bulk endpoints and status endpoint if present.
5. Select configuration only if the target is not busy. Reject an
   `usbfs` owner and reject unknown kernel-driver ownership instead of silently
   claiming it. Kernel detach is permitted only by the existing
   `LegacyUsbConfigurationSelector` after descriptor-backed ownership is checked.
6. Verify `GET_CONFIGURATION` after selection and reacquire permission if a
   physical or logical re-enumeration replaced the `UsbDevice`.
7. Stop and close iAP2/NCM/VPN resources in one teardown path after detach.

**VPN/API 22.** `VpnService.prepare` is used for consent, and the existing
activity waits for system consent before starting the wired session. The
`onRevoke` override now releases the tunnel, NCM bridge, listener, and sessions
instead of leaving stale state behind. `onDestroy` remains a second teardown
path. The code uses APIs available on API 22 and no API 30-only VPN behavior.
Actual establish, TUN read/write, listener binding, revoke, disconnect, and
reconnect behavior remain on-device wired-session gates.

**Rendering/API 22.** The E01 fallback canvas is now `1920 × 720`, and the
existing exact aspect-fit code preserves the 8:3 source. The API 22 fullscreen
window flags remain in the transport activity. The verified
`OMX.MTK.VIDEO.DECODER.AVC` preference is retained ahead of fallback decoders.
Surface stride/slice-height handling stays in `LegacyMediaSink`; viewport fitting
does not alter the decoder format or stretch the Surface.

**Known compatibility status.** The actual transport is API-18 source-compatible
and targets API 22. The remaining runtime issues are external and live:
MFi backend/identity, verified USB current, actual re-enumerated endpoints,
VPN establish/revoke, and USB configuration ownership. Wireless, HardKey,
Bluetooth/OEM, and cluster branches remain compile-gated off.

## Phase 3 blocker investigation · 2026-12-05

### MFi provenance and authorized authentication

The local archive `mfi files 2.zip` was SHA-256
`74b9b7a703f5b25f11c41af40cc88ed9444dda23167d34c1ff9da8a462892fe2`.
Its relevant files are DER/PKCS data. A bounded format check using OpenSSL and
the JDK confirmed:

- `offline-mfi/identity.pk8` loads as a DER PKCS#8 P-256 EC private key.
- `offline-mfi/certificate.p7b` loads as a DER PKCS#7 X.509 package containing
  one Apple accessory certificate.
- The private key and certificate public-key fingerprints match:
  `663bc43b3e214bb42767ccb648c77d8cd2572806d88707d8eb2e686c653af68b`.
- JDK `KeyFactory("EC")`, `PKCS8EncodedKeySpec`,
  `Signature("NONEwithECDSA")`, and `CertificateFactory("X.509")` loaded the
  pair, produced a 64-byte raw signature, and verified it successfully.

The private key and certificate were not copied into the repository or build
inputs, and no credential file was staged. The certificate/key were inspected
only for format, P-256 identity, and key/certificate consistency.

Upstream evidence is explicit:

- [Coorlay README](https://github.com/otnep/coorlay/blob/main/README.en.md)
  says the build requires external `identity.pk8` and `certificate.p7b`.
- Coorlay's build input documentation says it uses experimental data from
  DiPlay and warns that those keys are not Apple-issued project credentials.
- [DiPlay public preview documentation](https://github.com/shihabal3amri/DiPlay/blob/v0.2.8/README.md)
  says its preview recovered an experimental identity from public Carlinkit
  firmware, that the private key is extractable, and that compatibility is
  unresolved.
- [DiPlay third-party notices](https://github.com/shihabal3amri/DiPlay/blob/v0.2.8/docs/THIRD_PARTY_NOTICES.md)
  says the public-preview accessory identity is not a newly Apple-issued
  identity for DiPlay.
- [Coorlay source](https://github.com/otnep/coorlay)
  contains no official Apple provisioning workflow or publicly supported
  authentication service endpoint for an Okavango identity.
- [xcertplay upstream documentation](https://github.com/shilapi/xcertplay)
  describes CH341, Linux I2C, and remote-MFi research options. It says its
  remote client can use BAA and that only BAA authentication is currently
  tested. It does not authorize any third-party identity or provide an
  Apple-authorized signing service for this project.

Therefore the archive is a public/third-party experimental identity, not
evidence of project authorization. It must not be embedded or used in a
transport test. Upstream's working Coolray build used the external local
identity assets at build time; it does not obtain credentials from source
control. The valid external options remain an Apple-authorized project-owned
MFi identity, an authorized hardware MFi coprocessor, or an explicitly
authorized remote/BAA signing provider.

The Okavango device currently exposes `/dev/i2c-0` through `/dev/i2c-3`, but
there is no verified MFi coprocessor on those nodes and no vendor authentication
package was found. Android USB inventory did not identify a CH341 device.
Probing I2C addresses or binding to a vendor interface would require a separate
hardware safety decision and was not performed.

`LocalMfiAuthenticationClient`, `MfiRuntime`, `COORLAY_AUTH_ASSETS_DIR`, and
the remote MFi client dependencies are source-present. The external dependency
is the actual identity/certificate, coprocessor, or authorized remote service.
The source also includes Bouncy Castle and Conscrypt 2.5.2. Coorlay calls
`NONEwithECDSA` locally, while its `LegacyUsbTls` installs a bundled Conscrypt
provider for Lockdown TLS. The archive pair is compatible in host JDK checks;
an actual API 22 Android provider check requires the integrated transport
build's `LocalMfiProbe` or equivalent, without starting CarPlay.

### USB current

Upstream `CarPlayRuntimeConfig.availableCurrentMilliAmps` defaults to 2400 mA.
The Coolray UI offers 1000 mA and 2400 mA choices. After identification and
MFi authentication, `Iap2WiredControlClient` always sends iAP2
`PowerSourceUpdate(availableCurrentMilliAmps, charging=true)`. It does not
advertise a custom current outside this iAP2 message.

The source has no upstream-supported "omit PowerSourceUpdate" path. The config
allows integer values from 0 through 65535, but downstream protocol and
hardware acceptance are not proven. A 0 or 2400 value must not be inferred from
USB Hi-Speed enumeration or omitted as a guessed rating. The shortest safe path
is to retain a gated build-time value and set it only from the approved
Okavango port specification or measured supply limit.

The public Coorlay source does not prove whether 1000 mA or 2400 mA is mandatory
for iPhone session establishment. The field is sent in every upstream wired
bring-up, so its omission requires an upstream compatibility change and a live
test; it is not yet established as removable for session success.

### USBMUX and CDC-NCM testability

The following endpoint checks are independent of MFi and can be performed
after an approved integrated transport build is installed:

1. Enumerate and confirm `05ac` and Android USB permission.
2. Refresh descriptors and record USBMUX/NCM classes, alternates, and endpoints.
3. Confirm USBMUX has one bulk OUT and one bulk IN endpoint.
4. Confirm CDC-NCM control/data interfaces, the data alternate setting, paired
   bulk endpoints, and status endpoint if present.
5. Exercise configuration selection only as a descriptor-validated change.
   Reject unknown or `usbfs` interface ownership rather than detaching blindly.
6. Issue re-enumeration, wait for a replacement `UsbDevice`, reacquire Android
   permission, refresh descriptors again, and verify the final configuration.

The code 12 open/close result and permission-persistence result are reusable
preconditions. No standalone diagnostic APK is required.

### VPN testability

API 22 VPN consent and establishment are independent of MFi in the transport
code. `VpnService.prepare` can be exercised before iAP2 authentication.
An integrated-build test can verify:

- first consent, already-granted consent, and denial;
- `establish()`, TUN interface/address/MTU, NCM bridge start, and listener bind;
- normal stock network behavior while VPN is attached;
- `detach()`, `onDestroy()`, and `onRevoke()` teardown;
- disconnect/reconnect and failed-establish recovery.

The existing `onRevoke` implementation releases the listener, bridge, tunnel,
and active sessions. It remains appropriate for API 22 and was preserved.

### First-session go/no-go

No-go for installing or activating authenticated wired transport now:

- External MFi authorization is unresolved.
- No verified Okavango USB current rating or measurement exists.
- Live post-reenumeration USBMUX/CDC-NCM endpoints are unverified.
- Live VPN establish/revoke behavior is unverified.

The shortest legitimate sequence once those prerequisites are approved is:

1. Build one staged transport APK with wired enabled, wireless and cluster
   integration off, and only approved MFi/current inputs.
2. Verify VPN consent and USB descriptor selection independently on the parked
   vehicle.
3. Establish USBMUX, NCM, and MFi/iAP2 in the existing upstream sequence.
4. Negotiate the existing 1920 × 720 display, MediaTek AVC decoder, and touch
   implementation.
5. Test disconnect/recovery before enabling any optional OEM integration.

No software rewrite is indicated by the current evidence. The remaining
blockers are external authorization/hardware/current specifications plus
on-device runtime validation.

## Phase 3B — integrated transport validation · prepared 2026-12-05

The existing `:coolray43` application now has a build-gated transport
validation mode. Build it with
`-PokavangoPhase3bValidation=true` and without `okavangoAuthorizedWired=true`.
It is not an authenticated CarPlay build:

- `WIRED_ENABLED=false`
- `WIRELESS_ENABLED=false`
- `COOLRAY_INTEGRATION_ENABLED=false`
- `AUTOMATIC_CONNECTION_ENABLED=false`
- No MFi identity assets are staged.
- `WIRED_CURRENT_MILLIAMPS=0`
- No iAP2 `PowerSourceUpdate` is sent.
- The green Coorlay/Okavango launcher and MediaTek 1920 × 720 rendering remain.

Settings → Diagnostics exposes four explicit Phase 3B actions:

| Probe | Behavior and safety boundary |
| --- | --- |
| Validate USB and NCM | Refreshes descriptors, opens and closes a USBMUX pipe, discovers/configures the NCM control/data path, and closes every owned resource. It does not run iAP2 identification, MFi, VPN attachment, or `PowerSourceUpdate`. |
| Request re-enumeration | Calls only Coorlay's existing C0/52 transition and waits for an owner-approved descriptor refresh. It is separate from authenticated bring-up and sends no custom current. |
| Validate VPN | Requests normal Android consent and establishes an isolated TUN with one `fe80::/64` address/route. It closes the TUN immediately and does not start NCM or the AirPlay listener. |
| Validate P-256 crypto | Generates disposable P-256 PKCS#8/private-key and X.509 data in app cache, then exercises the production `LocalMfiAuthenticationClient` and `NONEwithECDSA`. It uses no public archive identity. |

The synthetic crypto probe reports PKCS#8 size, certificate count, 64-byte
raw-signature size, changed-challenge rejection, and JCA provider names.
The implementation has an API-18-compatible app-cache directory and is covered
by a focused unit test.

Prepared APK: `coolray43/build/outputs/apk/debug/coolray43-debug.apk`

Prepared APK SHA-256:
`795ff380c160f997fd5ad5c26276b978a761bd7e451f3a4604df5b0cd1abac3f`

The compatibility-fix rebuild for live vendor-NCM descriptors has final APK
SHA-256:
`1be763811f3f95c63b6c708104ac8e660cc2ba8557d4a15a585b82b414665632`.

Host verification passed:

- Coolray43 unit tests
- Legacy-core unit tests
- Coolray43 lint
- Legacy-core lint
- Diagnostics lint

Go/no-go for parked on-device testing:

- **Go** for USB descriptor, USBMUX open/close, NCM open/close,
  re-enumeration, isolated VPN establish/teardown, and synthetic crypto.
- **No-go** for installation until vehicle-owner approval is received.
- **No-go** for authenticated wired CarPlay until authorized MFi inputs and
  verified Okavango USB current/port specifications are available.

### Phase 3B parked on-device results · 2026-12-05

Code 14 was approved by the vehicle owner and installed without authenticated
CarPlay, wireless CarPlay, cluster integration, or HardKey forwarding.

| Probe | Result |
| --- | --- |
| Synthetic P-256 crypto | Passed. The E01 reported a 138-byte PKCS#8 key, 322-byte certificate, one certificate, P-256, 64-byte `NONEwithECDSA`, changed-challenge rejection, and providers `AndroidOpenSSL+BC`. |
| USB/NCM descriptor discovery | Passed. The iPhone `05ac:12a8` exposed four configurations and permission remained granted. Configuration 4 was selected and `GET_CONFIGURATION` confirmed 4. |
| USBMUX | Passed. Configuration 4 USBMUX opened and closed; no iAP2 authentication or `PowerSourceUpdate` ran. |
| Vendor-NCM compatibility | Passed. The live vendor interface `0xff/0xfd/0x01` alternate 2 exposed bulk IN `0x86` and bulk OUT `0x05`. Alternate 2 opened and closed cleanly; no status endpoint was present. |
| Re-enumeration | Passed as a transition request. The iPhone accepted `c0/52`, index 4, with one transferred byte and response zero. |
| Post-re-enumeration reconnect | Passed. The complete cable cycle restored one Apple device with permission; configuration 4, USBMUX, NCM alternate 2, and endpoint cleanup repeated successfully. |
| VPN consent and establish | Passed. Android displayed the normal VPN consent dialog, the probe established TUN fd 52 with the isolated `fe80::/64` route, closed immediately, and left no active VPN/TUN. |
| Network restoration | Passed. Wi-Fi stayed connected on `wlan0` with the normal Internet and non-VPN network state after the VPN probe. |

The USB test discovered a real compatibility issue: the E01 iPhone currently
uses vendor interface `255/253/1` for the data path rather than standard
CDC-NCM `2/13` + `10`. Coorlay's descriptor selection now accepts vendor
alternate 2 only when it contains paired bulk IN/OUT endpoints, while standard
CDC-NCM remains preferred. This change passed the legacy and Coolray unit suites
and lint.

The first independent blocker set is now resolved: USB descriptor and endpoint
handling, re-enumeration, API 22 VPN, and on-device P-256 cryptographic
compatibility are all validated. Remaining external blockers are:

- authorized MFi accessory identity or approved signer/coprocessor;
- a live authenticated iAP2/control session to confirm the iPhone accepts
  omitting `PowerSourceUpdate`; only if omission is rejected, obtain an approved
  USB-current capability before considering an advertisement.

## Final wired source consolidation · 2026-12-06

The functional wired candidate is configured as version code 16
(`1.0.4-2-okavango-dev`), retaining application ID `com.okavango.carplay.dev`
and the existing development signing-keystore configuration. The configured
keystore and signing properties are present in the local build inputs.

The Okavango app module omits iAP2 `PowerSourceUpdate`; the shared runtime
configuration still defaults `advertisePowerSourceUpdate` to `true`, preserving
the upstream behavior for other callers. Wired mode and automatic wired
connection remain enabled, while wireless and Coolray-specific integration
(including HardKey forwarding and cluster hooks) remain disabled. The API 22,
ARMv7, USB configuration 4, standard CDC-NCM/vendor-NCM fallback, USB
permission/re-enumeration, VPN, MediaTek AVC, and 1920 × 720 aspect-fit
compatibility changes remain in the uncommitted source.

No authorized authentication assets are provisioned in the current build
environment. The authentication readiness guard therefore prevents wired
session activation until approved inputs are supplied. No APK was built or
installed as part of this consolidation.

## Working upstream baseline · 2026-12-06

The original Coorlay 1.0.4 release established a wired CarPlay session on the
E01. ADB showed the iPhone's active USB configuration as 6, with a USBMUX
interface and standard CDC-NCM control/data interfaces. The Coorlay VPN was
active, MediaTek H.264 decoding was running, and an audio track was active.
The physical display was 1920 × 720, with a 1920 × 640 video surface; these
observations alone do not establish image distortion or microphone/touch
behavior.

The source now restores upstream automatic USB configuration selection and
standard CDC-NCM discovery rather than forcing configuration 4 or accepting
the vendor-only fallback. It also restores upstream decoder selection and VPN
lifecycle behavior. The 1920 × 720 E01 fallback, external authentication
provisioning, and PowerSourceUpdate omission remain. The selected E01 vehicle
integrations are now included; cluster artwork remains deferred.
The omission's acceptance in an authenticated session is not yet verified.
Commit `2151989` preserves the earlier v16 checkpoint. No APK was built or
installed for these changes.

## Wireless CarPlay on stock E01

The integrated wireless build uses Coorlay's existing iAP2 RFCOMM bootstrap,
MFi authentication, hotspot handoff, Bonjour and AirPlay session. It reuses the
head unit's configured WPA2 hotspot via Android's SoftAP settings and reads the
identity and paired devices from an available ANW transport or a working
framework adapter. The driver switches on the factory hotspot and pairs the
phone through the head-unit UI. The app does not turn radios off, rewrite
hotspot credentials, or stop other apps to free the mDNS port. It keeps one
CarPlay controller and defers automatic wireless attempts while USB is in use.
Wireless reconnect starts only after the first wireless picture appears.

### Stock Bluetooth limitation

Read-only inspection on the Okavango E01 `VF12LQJ` found
`com.neusoft.geely.btphone.nf` and the Nforetek
`com.nforetek.bt` SDK. Activity Manager showed the factory HFP, A2DP, PBAP,
AVRCP and Bluetooth services active. Android's `bluetooth_manager` reported
state 10 (off), no bound adapter service, and address `00:00:00:00:00:00`.
The ANW service used by Coorlay was absent from the installed package list.

The installed `Bluetooth-GocBtAPI.apk` declares `NfServiceSpp`. Its
`onBind` returns `GocsdkService.spp`, implemented by
`com.goodocom.gocsdkserver.CommandSppImp`. Disassembly of this exact installed
APK shows that `isSppServiceReady()`, `registerSppCallback(...)`, and
`reqSppConnect(String)` each load zero and immediately return. The connection
method also has no service-UUID argument. These APIs do not expose the iPhone's
iAP2 RFCOMM byte channel to the app. A working factory HFP or A2DP connection
alone cannot bootstrap wireless CarPlay.

MarioZero99's E01 notes at `473fdc8` independently report that the factory SPP
service returned false on a paired iPhone. Later reconnect research describes
`goc_spp` with a modified `gocsdk-spp-uuid128-v2` payload. That payload is
outside the stock application-level path.
[Stock E01 comparison](https://github.com/MarioZero99/DiPlay-Geely-E01/blob/473fdc8b78b4104a0f8ee200765ae2b599d1cc7d/docs/release-notes/v0.3.2-geely-rc.md)

The R621 has a different Barrot/IVT stack. Its wireless result uses a replacement
AOSP Bluedroid stack, whereas our E01 uses Nforetek and must keep factory phone
and media services. The useful R621 findings are to use actual radio identity,
preserve the chosen Wi-Fi mode, and keep the iPhone and head unit on the same
local network. Neither an alternate hotspot nor Wi-Fi Direct supplies the
missing Bluetooth channel.
[R621 architecture](https://github.com/SP5FWX/geely-r621-carplay/blob/main/docs/architecture.md) ·
[DiPlay patches](https://github.com/SP5FWX/geely-r621-carplay/blob/main/docs/diplay.md) ·
[Troubleshooting](https://github.com/SP5FWX/geely-r621-carplay/blob/main/docs/troubleshooting.md)

### Integrated parked test

Use the debug variant with approved private MFi build inputs and
`-PokavangoWireless=true`. It installs separately as
`com.okavango.carplay.wireless` and retains the wired path and E01 controls.

```sh
bash ./gradlew -PokavangoWireless=true :coolray43:assembleDebug
```

Keep a single CarPlay app active. With USB disconnected, select **Wireless
connection**. On the inspected stock E01, verify the RFCOMM/iAP2 limitation
message and confirm that factory Bluetooth calling, music and the hotspot
still work. Then test wired CarPlay in the same APK, including reconnect,
touch, steering-wheel controls, the cluster music card and factory audio
restoration. On firmware that exposes a usable Bluetooth transport, enable the
factory hotspot and test initial pairing, iAP2 and Wi-Fi handoff, then automatic
reconnection. Wireless session establishment remains unverified on the
stock E01.

### E01 Bluetooth transport investigation

Read-only inspection and parked testing used firmware
`SWVX11A0126H5173.00036` (API 22) and the existing integrated APK from
`e4a0561`. The installed `gocsdk` SHA-256 was
`5edf2271550e7b1ee862ecc06528d94325d18c2040994cf53476db85bee0a58f`.

| Path | Evidence on this E01 |
| --- | --- |
| Nforetek `NfServiceSpp` | The factory APK binds `INfCommandSpp` to `GocsdkService.spp` (`CommandSppImp`). Readiness, callback registration and connect return false immediately. Send returns without executing an operation. These method bodies contain no permission check, readiness branch, or delegation. |
| Neusoft `BtManagerService` | The separately exported factory phone service provides HFP and A2DP. Its `IBtPhoneManager.getSpp()` implementation returns null. Its Bluetooth setting delegates to `INfCommandBluetooth.setBtEnable`, which controls the GOC stack. |
| Goodocom serial and native SPP | `gocsdk` is a running root-owned stock daemon. The Java SDK's `libserial_goc.so` exports serial-port JNI and calls termios. `/dev/goc_serial` resolves to a PTY. The daemon contains internal SPP code, but there was no `/dev/socket/goc_spp` or matching listener visible in `/proc/net/unix`, and no supported factory API was found for opening the iPhone iAP2 service UUID. The serial interface is shared with factory Bluetooth. |
| MediaTek alternate stack | The optional `bluetooth.blueangel.so` imports `bt_session_connect`, `bt_session_write` and other `libbtsession` client functions. `libmtkbtextspp.so` exports MediaTek SPP client functions that depend on an initialized socket/peer. There was no active separate MediaTek Bluetooth service or socket visible. The library alone doesn't provide a radio connection. |
| Android framework | Factory `com.android.bluetooth` is installed under `android.uid.bluetooth`. Its ODEX contains real `AdapterService.connectSocket` and `createSocketChannel` methods that call JNI with a service UUID. With the adapter off, `bluetooth_manager` had no bound adapter service and returned an all-zero address. System `BLUETOOTH_SETTINGS` resolved to the Neusoft settings app. Accepting the separate standard Android `REQUEST_ENABLE` prompt left the adapter at state 10, unbound, across the observation window. The GOC daemon stayed running. |

The live firmware reports MT6735, Wi-Fi platform `CONSYS_MT6735` and
`persist.mtk.wcn.combo.chipid=0x0321`. Linux sysfs identifies character device
192:0 as `stpbt`, and `/proc/devices` identifies major 192 as
`mtk_stp_BT_chrdev`. This firmware exposes the node as
`/dev/goc_stpbt`, owned by `bluetooth:radio` with mode 0660.
Ordinary Android Bluetooth app permissions grant `net_bt` and
`net_bt_admin` groups rather than access to that device node. There was no
canonical `/dev/stpbt` or Linux `hci0` interface visible.
[MediaTek connectivity kernel reference](https://android.googlesource.com/kernel/mediatek/+/7a6102f048ce8f49ce86ffdb3cd291c3a3af5985%5E%21/)

The E01's active factory host stack is Goodocom/Nforetek over MediaTek STP.
The R621 reference uses Barrot/IVT and its MT6620 path. The E01 also ships
a separate Bluedroid HAL that references `libbt-vendor.so`, which was absent
from the inspected system and vendor library paths. The standard enable test
did not establish which HAL initialization step failed.

If a firmware-level effort is authorized later, the reusable parts of the
R621 approach are the Android 5.1 HAL interface, staged verification of
controller power and identity, and its backup and rollback methodology.
The E01 would need a backend that supports its CONSYS/STP device and clearly
owns the controller, plus a plan to retain factory HFP and A2DP. Extending
the existing vendor stack through a supported RFCOMM endpoint would avoid
moving factory profiles to a replacement stack. No app-accessible endpoint
was found, so privileged firmware or vendor integration is the remaining
route. Root access by itself would not supply a UUID-selectable RFCOMM channel.
[R621 architecture](https://github.com/SP5FWX/geely-r621-carplay/blob/main/docs/architecture.md) ·
[R621 Bluedroid integration](https://github.com/SP5FWX/geely-r621-carplay/blob/main/docs/bluedroid.md)

In the parked wireless test, the installed APK displayed its Nforetek
RFCOMM/iAP2 limitation and offered USB.
The same APK then enumerated the iPhone over USB, received Android VPN
consent, established the wired VPN/NCM path, and produced video through
`OMX.MTK.VIDEO.DECODER.AVC`. The owner confirmed touch input and music
playback through the head unit. The test used the existing signed APK
(SHA-256 `a17d97401b22b3855b8d20317994b601311abc04d61ff44f135ae069f6bd53bc`).
Only standard UI actions and read-only factory inspection were used.

### Goodocom native SPP on stock firmware

The daemon identified above is a 32-bit ARM ELF with build ID
`21e3b33aaff9564263feba34db8b6cccf1d09275`. Its version inquiry formats
`GOC_%s_V1.0/...` with a model-dependent tag, and the binary embeds
`Dec 29 2020` and `17:49:27`. The Nforetek Android wrapper also reports
version `1.0` (code `1`). The exact runtime model/version string was
unavailable in the captured logs. The public Goodocom catalog documents
SPP on other modules, including a CSR BC5 product. The search did not turn
up headers or an IPC specification for this E01 daemon build.
[Goodocom module catalog](https://www.goodocom.com/xunixianshi/) ·
[GOC-MD-502B specifications](https://www.goodocom.com/xunixianshi/GOC_MD_502B/2015/1112/17.html)

| Stage | Evidence from the stock daemon |
| --- | --- |
| Initialization | In the daemon identified by the hash above, the Thumb function at ELF address `0xbe0ec` consists of `movs r0, #0` and `bx lr`. Direct callers use its result to skip SPP task registration (`0x1ac24`), listener creation (`0x358de`), the socket handler (`0x35a32`) and the data thread (`0x35d3a`). The gate reads no property, flag or permission. |
| Vendor IPC | The gated path creates a filesystem UNIX socket named `goc_spp`. Read-only inspection found no `/dev/socket/goc_spp` or matching listener in `/proc/net/unix` while `gocsdk` was running. The separate `goc_hci` route has its own constant-false gate at `0xbe0fc`. Other local socket names are present in the binary. The working Java SDK path is the `/dev/goc_serial` PTY via `libserial_goc.so`, which exposes serial JNI. The native `ON_CONNECT_SPP` and `ON_DISCONNECT_SPP` command handlers at `0x16d78` and `0x16da4` log and return, matching the absence of transport in the AIDL paths above. |
| SDP and UUID selection | The gated socket's outbound connection code accepts the remote address and calls `0x46d34`, which queues an SPP connect request. The traced path supplies no caller-selected UUID. Native SPP search paths pass the Serial Port service class `0x1101`, for example at `0x47d24` and `0x47e7c`. A separate native connection-manager handler near `0x69e1c` supports UUID128 RFCOMM service search. The traced factory entry points do not dispatch the iPhone's iAP2 UUID to that handler. |
| Data and callbacks | The gated socket thread reads client data and calls the native SPP transmit routine at `0x46c90`. The profile dispatcher at `0x46fec` contains activation confirmation, connection indication, data indication and confirmation, and disconnect indication paths. Their presence establishes an internal profile implementation. The stock startup and IPC gates prevent use of that profile from an app. |

The current `WirelessBluetoothTransport` contract opens a duplex RFCOMM
stream for a specific peer and UUID. On this firmware, there is no reachable
Goodocom endpoint with that contract. The address-only internal socket path
would still need UUID-aware service discovery and connection even if its
listener were enabled. An app-side JNI wrapper around the stock libraries
has no initialized SPP back end to call.
[Bluetooth SIG Serial Port Profile test specification](https://files.bluetooth.com/wp-content/uploads/2024/10/SPP.TS_.p8.pdf)

#### MediaTek Bluedroid compatibility

The closest public source candidate is a CM12 MT6735 `libbt-vendor`
implementation. It exports `BLUETOOTH_VENDOR_LIB_INTERFACE`, opens
`libbluetoothdrv.so`, resolves `mtk_bt_enable` and `mtk_bt_disable`, and
supplies one HCI file descriptor to Bluedroid. Both driver symbols exist
in the E01's 32-bit stock library. That library loads
`libbluetooth_mtk.so`, whose stock build has `BT_InitDevice`, CONSYS HCI
initialization code, a dependency on `libnvram.so`, and a `/dev/stpbt`
device path. The inspected E01 exposes `/dev/goc_stpbt` instead. No drop-in
binary or successful initialization on this firmware was established.
[MT6735 CM12 vendor wrapper](https://github.com/rombaby/mt6735-cm12-devicetree/blob/master/hardware/libbt-vendor-mtk/libbt-vendor-mtk.c) ·
[Android Bluedroid vendor loader](https://android.googlesource.com/platform/external/bluetooth/bluedroid/+/66432dc/hci/src/vendor.c)

The CM12 wrapper brings up a second Bluetooth host stack and opens a raw
controller connection. There is no evidence of a firmware multiplexing
interface that would arbitrate controller initialization, HCI commands and
events between it and Goodocom. Giving a second process access to the
character device would address only file permissions. The R621 uses a
Barrot/IVT stack and a different MediaTek transport. Its replacement-stack
approach gives up factory Bluetooth phone and music functionality. Its
Android 5.1 vendor interface and staged validation and recovery process
are relevant to the E01.
[R621 architecture](https://github.com/SP5FWX/geely-r621-carplay/blob/main/docs/architecture.md) ·
[R621 rollback](https://github.com/SP5FWX/geely-r621-carplay/blob/main/docs/rollback.md)

#### Vendor integration requirements and rollback

The route compatible with the factory profile requirement is a supported
Goodocom firmware or SDK update that exposes UUID-aware RFCOMM through the
same daemon that owns HFP and A2DP. The 32-bit `/system/bin/gocsdk` build
would need to match the E01's MT6735 STP path, firmware and NVRAM format,
factory device identity and bond store, and existing Nforetek serial and
callback ABI. A vendor-provided Binder interface or local socket must
support authorized access, the iAP2 SDP query, bidirectional data, peer and
channel lifecycle callbacks, and closing one session without resetting the
controller. If the SDK APK or service must also change, verify its signing
identity, service permissions and compatibility with Neusoft. If a socket
is used, verify its ownership, access control and peer authentication. The
inspected image reports SELinux disabled. On enforcing variants, the
matching policy and socket labels must permit only the intended access.
An ordinary Android Bluetooth permission cannot grant access to the stock
`0660 bluetooth:radio` controller node. Once an endpoint is available, the
app can use its existing `WirelessBluetoothTransport` interface.

An AOSP fallback would additionally need a 32-bit Android 5.1 vendor ABI
matching the shipped `bluetooth.default.so` and Bluetooth JNI, the correct
STP path and driver permissions, board-specific power and NVRAM behavior,
and a supported way to preserve the factory profiles and service contract
while owning the controller. None of the reference components establish
that last requirement for the E01.

For any later authorized integration on `SWVX11A0126H5173.00036`, first
verify the exact stock recovery image and a usable OEM recovery path.
Record hashes, owners, modes, security labels where present, symlinks and
init definitions for the daemon, SDK and any affected libraries or services.
Preserve the Bluetooth NVRAM and pairing data with the OEM backup method.
Record that `libbt-vendor.so` is absent at baseline. To roll back, restore
the original files and metadata, remove only the files added by the
integration, and reboot. Use the verified stock recovery image if normal
boot cannot be restored. Verify the stock hashes, daemon status, Bluetooth
identity, pairing, factory calling and music, and wired CarPlay. During
parked validation of a vendor bridge, also test RFCOMM setup and teardown
with the same and a separate factory-paired phone, incoming calls, A2DP
resume, and wireless reconnection. Coexistence through that bridge remains
unverified.
