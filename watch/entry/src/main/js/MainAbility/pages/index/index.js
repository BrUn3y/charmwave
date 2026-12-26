// CharmWave Watch — main page logic.
//
// State machine: idle -> listening -> thinking -> reply -> idle...
// "Listening" is a UI state only: Lite Wearable apps have no public
// microphone API, so real capture happens on the Android bridge phone
// (see ../../../../research.md). The transport is a stub today
// (../../common/comm.js); swapping it for Wear Engine P2P must not change
// this page beyond the comm module.

import comm from '../../common/comm.js';

// @system.vibrator exists in the Lite Wearable API surface, but it has not
// been validated on Bruney's GT 6 Pro yet; every call is guarded.
import vibrator from '@system.vibrator';

var STATUS = {
    idle:      { text: 'Listo',      talk: '🎙 Hablar' },
    listening: { text: 'Escuchando…', talk: '⏹ Enviar' },
    thinking:  { text: 'Pensando…',   talk: '…' },
    reply:     { text: 'Respuesta',   talk: '🎙 Hablar' },
    error:     { text: 'Sin conexión', talk: 'Reintentar' }
};

export default {
    data: {
        state: 'idle',
        statusText: STATUS.idle.text,
        statusClass: 'status-idle',
        avatarClass: 'avatar-idle',
        talkText: STATUS.idle.talk,
        talkClass: '',
        replyText: 'Toca Hablar y dime qué necesitas.',
        currentCommandId: ''
    },

    onInit: function () {
        var self = this;
        comm.onReply(function (msg) {
            self.setState('reply');
            self.replyText = msg.text;
            self.buzz();
        });
        comm.onError(function (err) {
            self.setState('error');
            self.replyText = 'No pude conectar con el teléfono. ' +
                'Revisa que la app puente esté abierta.';
            console.error('CharmWave comm error: ' + JSON.stringify(err));
        });
    },

    setState: function (state) {
        this.state = state;
        this.statusText = STATUS[state].text;
        this.statusClass = 'status-' + state;
        this.avatarClass = 'avatar-' + state;
        this.talkText = STATUS[state].talk;
        if (state === 'listening') {
            this.talkClass = 'talk-listening';
        } else if (state === 'thinking') {
            this.talkClass = 'talk-busy';
        } else {
            this.talkClass = '';
        }
    },

    onTalkTap: function () {
        if (this.state === 'idle' || this.state === 'reply' ||
                this.state === 'error') {
            // TODO(capture): with the real transport this sends
            // start_capture to the phone, which records (phone mic or
            // watch mic via Bluetooth SCO, unvalidated). Stub: no-op.
            this.currentCommandId = comm.startCapture();
            this.replyText = 'Te escucho…';
            this.setState('listening');
        } else if (this.state === 'listening') {
            this.setState('thinking');
            this.replyText = 'Pensando…';
            comm.stopCapture(this.currentCommandId);
        }
        // thinking: ignore taps until the reply (or an error) arrives.
    },

    buzz: function () {
        try {
            vibrator.vibrate({ mode: 'short' });
        } catch (e) {
            console.info('vibrator unavailable: ' + e);
        }
    }
};
