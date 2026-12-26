// CharmWave Watch — communication layer (abstract transport).
//
// STATUS: STUB. This module fakes the phone bridge locally so the UI state
// machine can be exercised in the DevEco simulator. It does NOT talk to a
// phone, to Wear Engine, or to any network. There is no public microphone
// or direct-network API for Lite Wearable apps (see ../../../../research.md),
// so in the real system this layer only exchanges small JSON messages with
// the Android bridge app:
//
//   watch -> phone : { "type": "start_capture", "id": "..." }
//                    { "type": "stop_capture",  "id": "..." }
//                    { "type": "command", "id": "...", "text": "..." }
//   phone -> watch : { "type": "transcript", "id": "...", "text": "..." }
//                    { "type": "reply", "id": "...", "seq": 1, "total": 1,
//                      "text": "..." }
//                    { "type": "error", "id": "...", "message": "..." }
//
// TODO(wear-engine): real transport, once Huawei approves the Wear Engine
// service for the bridge app (basic-device permission includes P2P
// messages/files; approval takes ~1-2 weeks per official docs):
//   1. Download the official wearengine.js from Huawei's Lite Wearable
//      Wear Engine page and place it in ../wearengine/ (see its README).
//      Do not hand-write a replacement: pairing is by package name +
//      signing-certificate fingerprint of the Android companion.
//   2. Set PEER_PKG_NAME / PEER_FINGERPRINT for the Android bridge app.
//   3. Register the P2P receiver and route incoming JSON to onReply/onError.
//   4. Chunk outgoing/incoming payloads: P2P messages are capped at 1 KB,
//      so replies must be split with seq/total and reassembled here.
//   5. Handle "phone unreachable" as a first-class error state.
//
// TODO(capture): "listening" is UI-only in this skeleton. Real capture runs
// on the phone (phone mic, or the watch mic routed to the phone over
// Bluetooth HFP/SCO — unvalidated on the GT 6 Pro). The watch only sends
// start/stop_capture over the transport above.

var TRANSPORT = 'stub'; // 'stub' today; 'wear-engine' after approval.

var replyHandler = null;
var errorHandler = null;
var nextId = 1;

function makeId() {
    nextId += 1;
    return 'cmd-' + nextId;
}

// Register the callback that receives reply text from the bridge.
// In the stub, sendCommand() invokes it directly after a fake delay.
function onReply(handler) {
    replyHandler = handler;
}

function onError(handler) {
    errorHandler = handler;
}

// Ask the bridge to start capturing voice on the phone side.
// STUB: no-op beyond returning a command id.
function startCapture() {
    var id = makeId();
    console.info('[comm:stub] start_capture ' + id);
    return id;
}

// Ask the bridge to stop capturing and process the command.
// STUB: simulates transcription + assistant latency, then replies locally.
function stopCapture(id) {
    console.info('[comm:stub] stop_capture ' + id);
    simulateReply(id, '(stub) Orden de voz simulada');
}

// Send a text command to the assistant through the bridge.
// STUB: echoes a canned reply after a delay so the UI can show
// thinking -> reply. Replace with the Wear Engine P2P send (see TODOs).
function sendCommand(text) {
    var id = makeId();
    console.info('[comm:stub] command ' + id + ': ' + text);
    simulateReply(id, '(stub) Recibí: "' + text + '". La respuesta real ' +
        'llegará desde la app puente cuando exista el transporte.');
    return id;
}

function simulateReply(id, text) {
    setTimeout(function () {
        if (replyHandler) {
            replyHandler({ id: id, text: text });
        }
    }, 1600);
}

export default {
    TRANSPORT: TRANSPORT,
    onReply: onReply,
    onError: onError,
    startCapture: startCapture,
    stopCapture: stopCapture,
    sendCommand: sendCommand
};
