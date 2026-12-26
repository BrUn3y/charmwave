// CharmWave Watch — application entry (Lite Wearable, JS FA model).
//
// The watch is the face of CharmWave: avatar + push-to-talk + reply text.
// Voice capture, transcription and the assistant call happen on the Android
// bridge phone; see ../../../../research.md. Nothing in this skeleton talks
// to real hardware yet: the transport layer is a stub (common/comm.js).

export default {
    onCreate: function () {
        console.info('CharmWave Watch onCreate');
    },
    onDestroy: function () {
        console.info('CharmWave Watch onDestroy');
    }
};
