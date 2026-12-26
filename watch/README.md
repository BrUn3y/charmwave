# CharmWave Watch 🌊⌚

The watch-side app of [CharmWave](../README.md): the face of the assistant on
a **Huawei Watch GT 6 Pro** — animated companion (Ozzy), a big push-to-talk
button, and the reply as text on the 466×466 round screen.

> **Status: skeleton, not installable yet.** This is source code ready to open
> in DevEco Studio. It runs against a **stub transport** that simulates
> replies locally. Nothing here has been validated on a real GT 6 Pro, and
> installing any self-built app on the watch requires Huawei developer
> paperwork first (below). Background and sources:
> [`../research.md`](../research.md) and
> [`../docs/charmwave-investigacion.md`](../docs/charmwave-investigacion.md).

## Why the watch is "just the face"

The GT 6 Pro is a **Lite Wearable** (SportWatch): its own apps are
JavaScript + HML + CSS (FA model) in DevEco Studio — not ArkTS. Research
found **no public Lite Wearable API for the watch microphone or for direct
network access**, so voice capture, transcription and the assistant call
live in the Android bridge app; this app shows state, sends start/stop
signals and displays the reply. Whether the watch mic can be routed to the
phone over Bluetooth HFP/SCO is an open spike, not a given.

## Project structure

```
watch/
├── build-profile.json5          # app-level build profile (skeleton, see below)
├── oh-package.json5
├── hvigorfile.ts
└── entry/
    ├── build-profile.json5      # apiType: faMode
    ├── hvigorfile.ts
    └── src/main/
        ├── config.json          # bundle, liteWearable device type, pages
        ├── js/MainAbility/
        │   ├── app.js           # app lifecycle
        │   ├── pages/index/     # index.hml + index.css + index.js (main screen)
        │   ├── common/comm.js   # abstract transport — STUB today
        │   └── wearengine/      # official wearengine.js goes here (not included)
        └── resources/base/
            ├── element/string.json
            └── media/icon.png   # placeholder icon
```

Structure follows the current DevEco Studio Lite Wearable FA template as seen
in community SportWatch samples (e.g. Explore-In-HMOS
`sportwatch-wear-engine-lite-wearable-to-mobile`: `entry/src/main/config.json`,
`js/MainAbility/{app.js,pages/…}`, hvigor files at the root). Older templates
name the JS folder `default` instead of the ability name; if DevEco Studio
generates a different layout for your SDK version, trust the generated one
and move these sources into it. The same applies to the root build files and
to `apiVersion`/`compatibleSdkVersion` values: they are plausible skeleton
values, **not verified** against a GT 6 Pro — the first task is diffing them
against a fresh `[Lite] Empty Ability` project that actually runs on the
watch (see "Known risks").

## The screen

One page, dark neon (WristWave palette on true black for AMOLED):

- **Avatar placeholder**: neon ring + glyph, color and pulse speed encode the
  state — green/breathing (idle), red/fast pulse (listening),
  amber (thinking), blue (reply), gray (error). Real Ozzy artwork will use
  `image-animator` with PNG/JPG frame sequences per state (design ~200–280 px,
  6–12 frames per state; HAP budget is ≤10 MB and frames decode to raw RGBA).
  No artwork files exist yet.
- **Status pill**: Listo / Escuchando… / Pensando… / Respuesta / Sin conexión.
- **Reply area**: scrollable list with the assistant's text.
- **Push-to-talk button**: tap to "listen", tap again to send. In the stub,
  sending simulates ~1.6 s of thinking and shows a canned reply; a short
  vibration fires on reply (`@system.vibrator`, guarded, unvalidated).

State machine: `idle → listening → thinking → reply → idle…`, with `error`
reachable from the transport. All transport access goes through
`common/comm.js` (`startCapture` / `stopCapture` / `sendCommand` /
`onReply` / `onError`), so swapping the stub for Wear Engine P2P should not
touch the page.

## Requirements to build and install (none done yet)

> 📘 **Step-by-step guide (in Spanish):**
> [`../docs/huawei-developer-setup.md`](../docs/huawei-developer-setup.md) —
> developer account verification from an existing HUAWEI ID, DevEco Studio
> on Mac, UDID via DevEco Assistant, AppGallery Connect, manual signing
> (`.p12`/`.cer`/`.p7b`), `.hap` install, Wear Engine approval, common
> problems and a printable checklist.

1. **Verified Huawei developer account** (individual: ID/passport + bank
   document; ~1–2 business days per official docs). The country chosen at
   verification cannot be changed later.
2. **DevEco Studio** with the Lite Wearable SDK; open this `watch/` folder as
   the project. The built-in Lite simulator can run the UI with the stub
   transport before any paperwork.
3. **AppGallery Connect**: create the HarmonyOS app (Sports watch), register
   the watch **UDID** (obtained via **DevEco Assistant** on the paired Android
   phone), create a debug certificate (`.cer` from a CSR generated in DevEco
   Studio) and a debug provisioning profile (`.p7b`) binding app +
   certificate + UDID.
4. **Manual signing** in DevEco Studio (automatic signing does not apply to
   Lite), build the signed `.hap`.
5. **Install** by copying the `.hap` to the phone and using **DevEco
   Assistant** (with Huawei Health running and the watch paired) →
   Apps → Install.
6. **Wear Engine approval** for the Android bridge app before the real
   transport works (basic-device permission includes P2P messages/files;
   ~1–2 weeks). Then download the official `wearengine.js` into
   `entry/src/main/js/MainAbility/wearengine/` — see the README there.

Signing material (`*.p12`, `*.cer`, `*.p7b`, `*.hap`) is git-ignored; never
commit it.

## Known risks / unvalidated

- **Black-screen report**: a December 2026 forum report describes a GT 6 Pro
  (HarmonyOS 6.1.0.118) where even an unmodified `[Lite] Empty Ability`
  project installs via DevEco Assistant but opens to a black screen. First
  milestone is therefore "hello world on Bruney's watch", iterating DevEco
  Studio / SDK versions if needed — before trusting this skeleton on device.
- **Microphone**: no public Lite API found; capture is a phone-side job
  (phone mic, or watch mic via Bluetooth SCO — itself unvalidated).
- **Wear Engine P2P**: documented (messages ≤1 KB, files ≤4 MB) but not
  approved or tested for this project; replies will need chunking.
- **Avatar animation**: `image-animator` is documented for Lite, but frame
  budgets and smoothness on the GT 6 Pro are unmeasured; CSS animation of
  the placeholder ring is likewise unvalidated on device.
- **Emoji glyph** in the placeholder avatar may not render in the Lite font;
  it is a placeholder until Ozzy frames exist.
- **No background execution** on Lite Wearable: the app must stay in the
  foreground during a conversation.

## Next steps

1. Create/verify the Huawei developer account; start Wear Engine approval
   for the bridge app in parallel (longest lead time).
2. Generate a fresh `[Lite] Empty Ability` in DevEco Studio, get it running
   on the GT 6 Pro (simulator first, then device), and reconcile this
   skeleton's build files/`apiVersion` with the working template.
3. Run this UI in the simulator; replace the avatar placeholder with Ozzy
   `image-animator` frames.
4. Implement the Wear Engine transport in `common/comm.js` (chunked JSON,
   peer package/fingerprint, unreachable-phone error state).
5. Pair with the Android bridge (capture + transcription + Muse Mail route,
   see [`../docs/integration.md`](../docs/integration.md)).
