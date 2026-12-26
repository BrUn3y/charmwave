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
in [`research.md`](research.md) (in Spanish).

## Links

- Project site: coming soon
- Sibling project: [WristWave](https://brun3y.github.io/huawei-watch-realtime/)
- Author: [BrUn3y](https://brun3y.github.io/)
