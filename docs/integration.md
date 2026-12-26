# CharmWave ↔ Muse integration design

How the CharmWave bridge app talks to Muse (Meta's personal AI agent) so a
voice command spoken to the watch becomes an instruction for Muse and the
reply comes back as a text notification on the wrist.

Status labels used throughout: **[Confirmed]** documented in Muse's local
docs or verified on this account · **[Proposed]** our design, buildable by us ·
**[Unknown]** not documented; needs a test or an answer from Meta.

> Companion doc: [`../research.md`](../research.md) (in Spanish) covers the
> watch side — Lite Wearable apps, Wear Engine, Bluetooth SCO mic capture.
> This doc covers the other half: phone bridge ↔ Muse. The milestone plan
> that ties both halves together (audio capture/transfer, transcription +
> Muse integration, replies on the watch) lives in
> [`charmwave-investigacion.md`](charmwave-investigacion.md) (in Spanish);
> its Milestone 2 alternatives A/B/C map to the channels evaluated here.

## TL;DR

- **There is no public Muse API, REST endpoint, or webhook for third-party
  apps today** [Confirmed — absent from all local docs; see §1]. The Meta
  Model API exists, but that is raw model access, not Bruney's personal agent
  with memory, tools, and approvals.
- Two real channels exist for getting a message *into* Muse from outside the
  app: the **WhatsApp side chat** and **Muse Mail** (email to Muse's own
  address). Only one of them can be driven by our bridge app: **Muse Mail**.
- **MVP route:** watch mic (Bluetooth SCO, pending tomorrow's spike) or phone
  mic → bridge app transcribes on the phone → sends the transcript as an email
  from Bruney's verified address to Muse Mail → Muse acts and replies by
  email → bridge detects the reply and posts a phone notification → Huawei
  Health mirrors it to the watch. No approvals from Meta or Huawei needed,
  but latency is email-grade, not conversation-grade.
- **Ideal route:** a first-party Muse "device channel" API (proposed contract
  in §5). Until that exists, CharmWave is a clever workaround, not a
  supported integration.

## 1. What channels exist today (evidence)

Reviewed 2026-12-25 against Muse's local documentation (`~/docs/`) and the
Muse Mail connector doc (`/opt/hatch/connectors/muse_mail/CONNECTOR.md`).

### 1.1 WhatsApp side chat — real, but not app-drivable

[Confirmed] Muse can be linked to WhatsApp as a side chat
(`~/docs/chat-connections.md`, `~/docs/chat-connections/whatsapp.md`). Bruney
already has this connected. The user can send text, images, documents, and
**voice messages**; voice notes over linked channels are transcribed
(`~/docs/voice.md`). Muse replies in that chat, and scheduled tasks created
there deliver there.

The blocker for CharmWave is explicit in the doc: **"Muse does not accept
app-authored messages into this provider conversation."** Our bridge app
cannot inject a message into the WhatsApp side chat — not via an API (none is
documented), and automating the WhatsApp app itself (accessibility tricks,
unofficial clients) would violate WhatsApp's terms and risk Bruney's number.
We will not do that.

What WhatsApp *is* good for: the **output leg**. A Muse reply in WhatsApp
produces a phone notification, and Huawei Health mirrors phone notifications
to the GT 6 Pro (see research.md §2.2a). So "speak a voice note in WhatsApp on
the phone → read the reply on the wrist" already works today with zero code,
and is the cheapest way to validate the notification-mirroring leg.

### 1.2 Muse Mail — the one app-drivable channel

[Confirmed] Muse has its own mailbox at `<handle>@muse.ai`, separate from
the user's email (`~/docs/connectors.md`, Muse Mail section). Key properties:

- Available in Mexico (listed), but **not every account has it, and this
  account does not have a mailbox yet** — verified 2026-12-25:
  `muse-mail mailbox get` returned `MAILBOX_NOT_FOUND`. Setup is a one-time,
  user-approved step in the Muse app.
- The user can **verify their own email addresses** in Muse Mail settings.
  "Email from a verified address counts as a request from the user" — Muse
  acts on it. Email from anyone else is outside content, never instructions.
- Muse can reply by email; replies to the user's verified address usually
  need no approval card.
- A mail worker carries out each owner request; results can also surface in
  chat.

That makes Muse Mail the only documented surface where software acting for
Bruney (our bridge, sending from his verified address with his consent) can
deliver an instruction to Muse and get a reply back through the same medium.

Caveats [Confirmed/Unknown]:

- It is email: store-and-forward, no streaming, no delivery SLA. Latency is
  [Unknown] until measured; assume tens of seconds to a few minutes, not the
  2–6 s conversational budget from research.md.
- Whether an audio attachment would be transcribed is [Unknown] — voice-note
  transcription is documented for the app and linked channels
  (`~/docs/voice.md`), not for mail attachments. Send text; keep audio on the
  phone.
- Muse Mail is for the user's own tasks, not marketing/automation spam
  (`~/docs/connectors.md`). Personal voice commands are squarely its purpose,
  but volume should stay human-scale.

### 1.3 Everything else checked

- **Public API / webhooks / developer keys for the agent:** none documented
  anywhere in `~/docs/` [Confirmed absence]. The Meta Model API
  (`~/docs/muse.md`) sells model tokens; it does not reach Bruney's agent,
  memory, connectors, or approval system. Building CharmWave on it would mean
  building a *different* assistant, not talking to Muse.
- **Live voice conversation with Muse:** not available on this account
  (`~/docs/voice.md`). Dictation and voice notes are the voice surfaces.
- **Phone calls / SMS to Muse:** Muse has no phone number, cannot receive
  calls or texts (`~/docs/calls-texts-notifications.md`).
- **Push notifications to Muse:** no ad-hoc raw push exists in either
  direction for third parties; pushes are the app's own
  (`~/docs/calls-texts-notifications.md`).
- **Paired Android phone:** Muse can read the phone's notifications and
  incoming texts when paired (`~/docs/calls-texts-notifications.md`,
  `~/docs/client-surfaces.md`). That is Muse *observing* the phone, not a
  command channel: a notification our bridge posts is data, not a user
  instruction, and treating it as one would be a prompt-injection hole by
  design. Not used.
- **Muse Gadget SDK / Muse Charm:** Meta has an open-source Gadget SDK for
  DIY devices (ESP32, Linux) that pair with Muse and advertise commands Muse
  can invoke (`~/docs/devices/gadget.md`), plus a first-party Charm device
  (`~/docs/devices/charm.md`, on sale in the US). Direction documented is
  Muse → device. Whether a gadget can *initiate* a conversation with the
  agent is [Unknown] — worth investigating, because if it can, a phone (or
  even the watch via the phone) presenting as a gadget is the supported
  version of CharmWave. Flagged as a research task, not assumed.

### 1.4 Approvals: the constraint nobody designs for

[Confirmed] Sensitive or state-changing actions (sending messages, purchases,
sign-ins) need Bruney's approval, shown as a card in the Muse app or in the
linked WhatsApp chat (`~/docs/privacy-and-credentials.md`,
`~/docs/chat-connections/whatsapp.md`). A voice command from the wrist that
triggers such an action will therefore sometimes end with "approve on your
phone" instead of a completed action. CharmWave must surface that state
honestly on the watch ("waiting for your approval 📱") rather than pretending
silence means success. Read-only commands (questions, summaries, status)
should complete end-to-end.

## 2. MVP architecture (buildable now, no one's permission)

```mermaid
sequenceDiagram
    participant W as Watch GT 6 Pro
    participant B as Bridge app (Android)
    participant M as Muse Mail
    participant C as Muse (agent)
    W->>B: push-to-talk (notification action / Wear Engine later)
    B->>B: capture audio (watch mic via SCO, else phone mic)
    B->>B: transcribe on phone (SpeechRecognizer, es-MX)
    B->>M: email transcript from Bruney's verified address
    M->>C: owner request (mail worker)
    C->>C: act / answer (approval card if sensitive)
    C->>M: reply email
    M-->>B: reply arrives in Bruney's mailbox
    B->>B: detect reply, extract short text
    B->>W: phone notification → mirrored to watch
```

Step by step:

1. **Trigger.** MVP: a persistent bridge notification with a "🎙 Talk" action
   (mirrored to the watch if Huawei Health passes actions through — spike in
   research.md §2.2a), or a phone widget/tile. Later: Wear Engine P2P from
   the Lite app with the animated avatar.
2. **Capture.** Tomorrow's spike decides: watch microphone routed to Android
   via Bluetooth SCO/HFP, else phone microphone. Either way the bridge
   records a short clip (push-to-talk, hard cap ~60 s).
3. **Transcribe on the phone** [Proposed]. Android `SpeechRecognizer` with
   `es-MX`. Privacy: depending on device/OEM, recognition may run on-device
   or in Google's cloud — check `SpeechRecognizer.isOnDeviceRecognitionAvailable()`
   and prefer on-device; tell Bruney which one his phone uses. The audio
   itself never leaves the phone in the MVP; only text is emailed.
   Alternative: upload audio to a self-hosted STT (Whisper) — better Spanish
   and vocabulary control, but then voice leaves the phone to Bruney's own
   server. Phase 2 decision; on-phone first.
4. **Send.** Bridge sends the transcript by email to Muse's address **from
   Bruney's verified address**, subject like `🎙 CharmWave command`, body =
   transcript plus a small machine-readable footer (§4). Sending mechanics:
   Gmail API with OAuth (Bruney's account, `gmail.send` scope only) is the
   clean path — no password stored in the app. SMTP with an app password is
   the fallback and is worse (long-lived secret on device).
5. **Muse acts.** Owner-authority mail is carried out by a mail worker
   [Confirmed]. Standing instruction agreed with Bruney in advance: replies to
   CharmWave mail should start with a one-line summary fit for a watch screen
   (≤ ~140 chars), details after. This is a convention between Bruney and
   Muse, set once in chat/memory — no product change needed.
6. **Reply detection.** Bridge watches Bruney's mailbox for the reply:
   simplest reliable option is a `NotificationListenerService` catching the
   mail app's notification for Muse's address; robust option is polling
   Gmail API for the thread (battery cost, OAuth scope grows to read).
   Start with the notification listener; it needs one user-granted permission
   and no extra scopes.
7. **Output.** Bridge posts its own notification: title `Muse`, body = the
   one-line summary, `BigTextStyle` with the full reply. Huawei Health
   mirrors it to the watch; watch vibrates. Done — text on wrist, as asked.

### Latency budget (honest)

| Leg | Estimate | Basis |
|---|---|---|
| SCO open + capture | 0.5–2 s + speech | research.md §3.2 [Inferido] |
| On-phone STT | 0.5–2 s | typical `SpeechRecognizer` |
| Email send → Muse picks it up | **unknown, likely 10 s–minutes** | no SLA documented |
| Muse thinks/acts | seconds–minutes | depends on task; approvals pause it |
| Reply email → bridge detects | seconds (notification) | mail app push cadence |
| Notification → watch | ~1 s | BLE mirroring |

Total: **not conversational**. Fine for commands ("remind me…", "what's on
my calendar tomorrow", "start the briefing"), poor for chat. The avatar
states (listening → thinking → answered) and a "sent ✓ / waiting…" status on
the watch are how we make the wait legible instead of broken-feeling.

### WhatsApp vs Muse Mail for the MVP

| | WhatsApp side chat | Muse Mail |
|---|---|---|
| Bridge can send | ❌ app-authored messages refused [Confirmed] | ✅ email from verified address = user request [Confirmed] |
| Voice input | ✅ native voice notes, transcribed | ❌ send transcript text (audio attachment [Unknown]) |
| Reply reaches phone | ✅ WhatsApp notification | ✅ email notification |
| Reply mirrors to watch | ✅ via Huawei Health | ✅ via bridge re-posting (or mail app notification directly) |
| Latency | conversational | email-grade [Unknown until measured] |
| Setup needed | already connected | create mailbox + verify address (one-time, Bruney approves) |
| Risk | automating it risks Bruney's WhatsApp number — not doing it | low; documented surface used as intended |

Verdict: **Muse Mail for the bridge; WhatsApp as the zero-code output test**
and as Bruney's manual fallback.

## 3. Identity, authentication, privacy

- **Who is speaking:** the trust anchor is Bruney's verified email address.
  Anyone who can send from it can instruct Muse [Confirmed,
  `~/docs/connectors.md`] — so the bridge must protect its Gmail OAuth token
  like a key: Android Keystore-backed storage, `gmail.send` scope only, no
  read scope unless polling proves necessary. Revoking is one tap in Google
  account settings; document that in the app.
- **No secrets on the watch.** Tokens live in the bridge (Keystore) or not at
  all. The watch sends "start/stop" and receives text (research.md principle,
  kept).
- **Voice data:** MVP keeps audio on the phone and deletes the clip after
  transcription. Transcript travels by email (TLS in transit; stored in both
  mailboxes). If Bruney later wants server STT, audio goes only to his own
  server, never a third party without his explicit say-so.
- **Spoofing:** email from a *verified* address is trusted; the verification
  is the control. The bridge should also tag subjects with a per-install
  random suffix (e.g. `🎙 CharmWave · a3f9`) so replies are matchable and
  stray mail isn't mistaken for commands — matching aid, not a secret.
- **Approvals stay approvals.** CharmWave never bypasses Muse's approval
  cards; it reports "waiting for approval" (§1.4). Standing allowances exist
  for some send types (`~/docs/privacy-and-credentials.md`) but granting them
  is Bruney's explicit choice in settings, never a bridge default.

## 4. Message contract (MVP, over email)

Request email:

```
From: <Bruney's verified address>
To: <handle>@muse.ai
Subject: 🎙 CharmWave · a3f9

<transcript, plain text, es-MX>

---
charmwave: v1
id: 01J…(ULID)
sent_at: 2026-12-26T15:04:05-06:00
source: watch-sco | phone-mic
```

Reply convention (agreed with Muse, not enforced by the product): first line
is the watch summary; the bridge displays it as the notification body and
keeps the rest in `BigTextStyle`. If Muse needs approval, the reply (or the
approval push itself) is what Bruney sees; bridge shows
`⏳ Esperando tu aprobación en el teléfono` when it detects an approval
notification instead of a reply. [Proposed]

Error handling: no reply within N minutes (start N=5) → watch notification
`Sin respuesta todavía — revisa Muse en tu teléfono`, with the transcript
kept in bridge history so nothing is silently lost. Duplicate sends are
prevented by the ULID; Muse seeing the same ID twice should treat the second
as a retry. [Proposed convention]

## 5. The ideal: a first-party Muse device channel [Proposed]

What we'd ask Meta for, shaped like the Gadget SDK's pairing model
(`~/docs/devices/gadget.md`) but inbound-capable:

- **Pairing:** user pairs a device/app in Muse settings (QR/code), gets a
  scoped, revocable device token. No passwords, no email impersonation.
- **Endpoint:** `POST /v1/device/messages` (HTTPS) + optional WebSocket/SSE
  for streaming replies and proactive messages to the device.
- **Contract sketch:**

```json
// request
{
  "id": "01J…",
  "device_id": "charmwave-pixel-…",
  "type": "voice_command",
  "transcript": "recuérdame comprar flores mañana",
  "audio": { "format": "opus", "ref": "upload:…" },   // optional
  "locale": "es-MX",
  "sent_at": "2026-12-26T15:04:05-06:00"
}

// response (streamed events)
{ "id": "01J…", "event": "ack" }
{ "id": "01J…", "event": "thinking" }
{ "id": "01J…", "event": "reply", "summary": "Listo: recordatorio mañana 9:00 🌸",
  "body": "…full text…", "needs_approval": false }
{ "id": "01J…", "event": "approval_required", "action": "send_email", "deep_link": "muse://…" }
{ "id": "01J…", "event": "error", "code": "rate_limited", "retry_after_s": 30 }
```

- **Semantics:** same agent, same memory, same approval rules as chat;
  device messages appear in a visible side chat (like WhatsApp does today);
  rate limits human-scale; token revocation in settings; summary field
  designed for small screens.
- With this, latency collapses to the research.md budget (2–6 s) and the
  avatar states map 1:1 to stream events.

Until something like this exists, §2 is the honest ceiling. If the Gadget SDK
turns out to allow device-initiated messages [Unknown], §5 collapses into
"implement the gadget protocol in the bridge" — check that first.

## 6. Who can build what

**Bruney + Muse, no waiting on anyone:**

- SCO microphone spike (tomorrow) and notification-action spike
  (research.md Fase 0).
- Bridge app: capture, on-phone STT, Gmail send, reply detection,
  notification output, history.
- One-time Muse Mail setup (Bruney approves handle + verifies his address)
  and the reply-format convention with Muse.
- Lite Wearable avatar app + Wear Engine application (Huawei's timeline,
  1–2 weeks, research.md).

**Depends on Meta/Muse:**

- Any real API/webhook/device channel (§5), streaming replies, lower latency.
- Gadget SDK inbound capability — documentation/answer needed [Unknown].
- Live voice conversation availability on this account (`~/docs/voice.md`).

**Depends on Huawei:** Wear Engine approval; SCO behavior of the GT 6 Pro
firmware; notification mirroring fidelity (research.md).

## 7. Open questions to resolve by testing

1. Muse Mail round-trip latency, measured: send → reply in mailbox. (Decides
   whether MVP feels like commands or like postcards.)
2. Does a mail worker reply in-thread reliably, and does the reply keep our
   subject/ID? (Reply matching depends on it.)
3. Does Huawei Health mirror bridge notifications with BigText + actions to
   the GT 6 Pro intact? (research.md spike 4.)
4. On-device `SpeechRecognizer` availability/quality for es-MX on Bruney's
   phone, and whether SCO audio (8–16 kHz) transcribes acceptably.
5. Gadget SDK: can a paired gadget initiate a user message? (Read the SDK /
   ask Meta.) If yes, re-plan around it.
6. Approval UX: when a CharmWave command needs approval, what exactly
   arrives on the phone/watch, and can the bridge detect it reliably?

## Sources (local docs read 2026-12-25)

- `~/docs/muse.md` — product surfaces, messaging channels, Model API.
- `~/docs/chat-connections.md`, `~/docs/chat-connections/whatsapp.md` —
  WhatsApp side chat; app-authored messages refused.
- `~/docs/connectors.md` — Muse Mail availability, verified addresses.
- `/opt/hatch/connectors/muse_mail/CONNECTOR.md` — mailbox setup, owner
  authority, mail workers. Mailbox absence on this account verified by
  `muse-mail mailbox get` → `MAILBOX_NOT_FOUND`.
- `~/docs/voice.md` — no live voice on this account; voice notes transcribed.
- `~/docs/calls-texts-notifications.md` — no Muse phone number; push limits;
  paired-phone notification reading.
- `~/docs/privacy-and-credentials.md` — approvals, standing allowances.
- `~/docs/devices/gadget.md`, `~/docs/devices/charm.md` — Gadget SDK, Charm.
- `~/docs/client-surfaces.md` — paired Android capabilities (grep).
- `../research.md` — watch-side research (Lite Wearable, Wear Engine, SCO).
