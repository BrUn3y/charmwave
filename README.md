# CharmWave 🌊

**Talk to your AI assistant from your Huawei Watch GT 6 Pro — voice in, text
out, with an animated companion living on your wrist.**

CharmWave is the sibling project of
[WristWave](https://github.com/BrUn3y/huawei-watch-realtime): WristWave streams
your heart rate to any screen; CharmWave puts your assistant on the watch
itself, like a little charm you can talk to.

## The idea

- 🎙️ **Voice in:** press and talk to the watch; your voice is captured and sent
  for transcription.
- 💬 **Text out:** the assistant's reply appears as text on the watch screen.
- 🐺 **Animated companion:** an animated avatar (Ozzy, a black dog in a spiked
  astronaut helmet and studded leather jacket) reacts on screen — listening,
  thinking, answering.
- 📱 **Android bridge:** an intermediary app on the phone relays audio and
  messages between the watch and the assistant's API.

## Status

🔬 **Research done — yes, it's buildable, with a twist.** The GT 6 Pro (Lite
Wearable) runs its own JS apps and can show the animated avatar and reply
text, but it has no public microphone or direct-network API: the watch is
the face and the push-to-talk button, the Android phone captures voice,
transcribes and talks to the assistant's API, and Wear Engine carries
messages/files between them. Full findings, route comparison and phased plan
in [`research.md`](research.md) (in Spanish). The milestone plan — (1) watch +
Android apps capturing and transferring audio, (2) on-phone transcription and
the Muse integration, (3) replies on the watch — with acceptance criteria,
technical risks and open validation questions, is in
[`docs/charmwave-investigacion.md`](docs/charmwave-investigacion.md) (in
Spanish). Nothing is implemented yet; voice capture on the watch itself is
still an unvalidated hypothesis there. To install the watch app on a real
GT 6 Pro, follow the step-by-step guide (in Spanish) in
[`docs/huawei-developer-setup.md`](docs/huawei-developer-setup.md): Huawei
developer account verification, DevEco Studio, UDID, signing, `.hap`
install, and the separate Wear Engine approval.

## Integration

How the bridge app talks to Muse is designed in
[`docs/integration.md`](docs/integration.md). Short version: Muse has no
public API or webhook for third-party apps today, and the WhatsApp side chat
refuses app-authored messages — so the MVP route is **Muse Mail**: the bridge
transcribes your voice on the phone, emails the transcript from your verified
address to Muse's mailbox, and turns Muse's reply email into a phone
notification that mirrors to the watch. Email-grade latency, zero approvals
needed from Meta or Huawei; the doc also sketches the first-party device API
we actually want.

## Links

- Project site: coming soon
- Sibling project: [WristWave](https://brun3y.github.io/huawei-watch-realtime/)
- Author: [BrUn3y](https://brun3y.github.io/)
