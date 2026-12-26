# Charm (Android companion app)

First Android build for [CharmWave](../README.md): talk to Muse from a
Huawei Watch GT 6 Pro, get the reply as text on the wrist. This app is the
phone-side bridge. It is a **spike/MVP build**, not the finished product —
read the validation status below before trusting any leg of the flow.

Background: [`../research.md`](../research.md) (watch side, in Spanish),
[`../docs/integration.md`](../docs/integration.md) (Muse side),
[`../docs/charmwave-investigacion.md`](../docs/charmwave-investigacion.md)
(milestones, in Spanish).

## What this version does

1. **SCO microphone spike (the decisive test).** "Probar micrófono del
   reloj" routes phone communication audio to the Bluetooth SCO device
   (`setCommunicationDevice` on API 31+, `startBluetoothSco` before that),
   records with `AudioRecord` (`VOICE_COMMUNICATION`, 16 kHz with 8 kHz
   fallback) for up to 12 s, shows the actually-routed input device and a
   live level meter, and saves a WAV you can play back.
2. **Transcription.** "Hablar" runs `SpeechRecognizer` in es-MX (on-device
   recognizer when available), trying the SCO route first if the spike
   worked, otherwise the phone microphone. The transcript is editable.
3. **Send to Muse (Muse Mail MVP).** Composes the CharmWave contract email
   (tagged subject, ULID, source footer — see `docs/integration.md` §4) and
   opens it in the system mail app via Intent.
4. **Watch output test.** "Probar notificación" posts a long `BigTextStyle`
   notification to check that Huawei Health mirrors it to the GT 6 Pro.

## Validation status — honest labels

- **[Unvalidated] Watch microphone via SCO.** Research found no public Lite
  Wearable microphone API on the GT 6 Pro; routing its mic to Android over
  Bluetooth HFP/SCO outside a call is a hypothesis. This spike exists to
  settle it on real hardware. A routed SCO device alone does **not** prove
  the audio comes from the watch — the level meter reacting while you speak
  into the watch with the phone far away/covered, plus clear playback, is
  the evidence.
- **[Unvalidated] SpeechRecognizer over SCO.** The recognizer uses the
  system default input; whether it honors the SCO route is untested.
- **[Not configured] Muse Mail.** The account has no Muse Mail mailbox yet,
  so composed emails do not reach Muse today. Automatic sending via the
  Gmail API (`gmail.send` scope) is the next step after mailbox setup.
- **[Unvalidated] Notification mirroring.** Whether Huawei Health mirrors
  this app's BigText notification to the GT 6 Pro intact is exactly what the
  test button checks.
- **Not in this version:** Wear Engine, a watch app/avatar, automatic reply
  detection (a `NotificationListenerService` is the planned next step — see
  the TODO in `AndroidManifest.xml`), Gmail API sending, history.

## How to test the SCO spike

1. Pair the GT 6 Pro with the phone and make sure Huawei Health shows it
   connected. Close anything that might hold the watch's call audio.
2. Install the APK, grant microphone + nearby-devices (Bluetooth) +
   notification permissions.
3. Tap **Probar micrófono del reloj**. Read the status line: it names the
   SCO device found and, once recording, the routed input device. If it says
   "micrófono del teléfono", SCO did not take — that is a result too.
4. Put the phone in another room or cover its microphones, speak into the
   watch for a few seconds, watch the level meter, then stop.
5. Tap **Reproducir grabación**. Clear voice recorded while speaking only
   into the watch = the watch mic works over SCO, and CharmWave's voice leg
   is real. Silence, or audio that only reacts near the phone = it doesn't,
   and we fall back to the phone mic / Wear Engine trigger route.
6. Tap **Probar notificación** and check the watch for the long text.

## Build

Kotlin Views/XML, `minSdk 26`, `targetSdk 34`, AGP 8.5.2, Kotlin 2.0.20,
Gradle 8.7, JDK 17 — same pinned versions as the sibling WristWave
`android-bridge`. Namespace/applicationId: `com.brun3y.charm`, visible name
**Charm**.

CI builds the debug APK in GitHub Actions (workflow maintained outside this
folder); locally: `./gradlew assembleDebug` with an Android SDK installed.
The debug APK installs over previous versions.

## Privacy notes

Audio stays on the phone in this version (spike WAV in app cache, deleted by
the system eventually; transcript only leaves if you send the email).
On-device speech recognition is preferred when the phone offers it; otherwise
the system recognizer may use Google's cloud — the status line says which
one ran. No secrets are stored; the Muse Mail address and a random install
tag live in SharedPreferences.
