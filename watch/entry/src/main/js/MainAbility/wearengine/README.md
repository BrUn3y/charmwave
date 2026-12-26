# wearengine/ — official SDK file goes here (not included)

This directory is intentionally empty of code. The real Wear Engine
transport needs Huawei's official `wearengine.js` for Lite Wearable apps,
which must be **downloaded from Huawei's developer documentation** (Lite
Wearable app development via Wear Engine) and placed here — it is not
hand-written, and this skeleton does not fake it.

Prerequisites before that file does anything:

1. Verified Huawei developer account (individual identity verification).
2. Wear Engine service approved for the Android bridge app (the
   basic-device permission covers P2P messages/files; official docs say
   approval takes ~1–2 weeks).
3. The Android companion's package name and signing-certificate
   fingerprint configured as the peer (see `../common/comm.js` TODOs).

Until then, `../common/comm.js` runs in `stub` mode and simulates replies
locally. See `../../../../research.md` for sources and limits
(P2P messages ≤ 1 KB, files ≤ 4 MB).
