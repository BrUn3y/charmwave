// CharmWave Watch - SONDA DE MICROFONO (hito 1)
//
// Tres comprobaciones, resultado literal en pantalla:
//   1) ¿Existe?      busca el modulo de grabacion y otros candidatos
//   2) Grabar 5 s    record.start + record.stop, con codigo y mensaje
//   3) Listar        escribe un archivo y lista internal://app/
//
// Si `require` no existe en este runtime, la sonda lo dice en pantalla.
// Plan B: descomenta el import de abajo, borra la funcion loadModule y usa
// `record` directamente en probeRecord(). Si el proyecto NO compila con ese
// import, esa es la respuesta: el SDK Lite no trae el modulo.
//
// import record from '@system.record';

import file from '@system.file';

var CANDIDATES = [
  '@system.record',
  '@system.media',
  '@system.audio',
  '@system.fetch',
  '@system.interconnect'
];

var MAX_LINES = 80;

function errText(e) {
  if (!e) { return 'error vacio'; }
  if (e.message) { return e.message; }
  return String(e);
}

// require con nombre variable: evita que el empaquetador resuelva el modulo
// en tiempo de build y permite que la sonda conteste en tiempo de ejecucion.
function loadModule(name) {
  if (typeof require !== 'function') {
    return { mod: null, err: 'require no existe en este runtime' };
  }
  try {
    var m = require(name);
    if (m) { return { mod: m, err: null }; }
    return { mod: null, err: 'modulo nulo' };
  } catch (e) {
    return { mod: null, err: errText(e) };
  }
}

export default {
  data: {
    verdict: 'Pulsa 1, luego 2, luego 3',
    lines: [{ id: 1, text: 'Sonda de microfono del GT 6 Pro. Resultado literal abajo.' }]
  },

  push: function (text) {
    var next = this.lines.slice();
    next.push({ id: next.length + 1, text: String(text) });
    if (next.length > MAX_LINES) { next = next.slice(next.length - MAX_LINES); }
    this.lines = next;
    console.info('[sonda] ' + text);
  },

  // 1) ¿Existe?
  probeModules: function () {
    this.push('--- 1) ¿Existe? ---');
    var recordOk = false;
    for (var i = 0; i < CANDIDATES.length; i++) {
      var name = CANDIDATES[i];
      var r = loadModule(name);
      if (r.mod) {
        this.push(name + ': OK');
        if (name === '@system.record') { recordOk = true; }
      } else {
        this.push(name + ': ' + r.err);
      }
    }
    this.verdict = recordOk ? '1) record: SI' : '1) record: NO';
  },

  // 2) Grabar 5 s
  probeRecord: function () {
    var that = this;
    this.push('--- 2) Grabar 5 s ---');
    var r = loadModule('@system.record');
    if (!r.mod) {
      this.push('no se puede grabar: ' + r.err);
      this.verdict = '2) sin modulo record';
      return;
    }
    var rec = r.mod;
    this.verdict = '2) grabando 5 s...';
    try {
      rec.start({
        duration: 5000,
        sampleRate: 16000,
        numberOfChannels: 1,
        format: 'aac',
        success: function () {
          that.push('start success');
        },
        fail: function (data, code) {
          that.push('start fail code=' + code + ' data=' + data);
          that.verdict = '2) start FALLO';
        },
        complete: function () {
          that.push('start complete');
        }
      });
    } catch (e) {
      this.push('start lanzo: ' + errText(e));
      this.verdict = '2) start lanzo error';
      return;
    }
    setTimeout(function () {
      try {
        rec.stop({
          success: function () {
            that.push('stop success');
            that.verdict = '2) stop OK - pulsa 3';
          },
          fail: function (data, code) {
            that.push('stop fail code=' + code + ' data=' + data);
          },
          complete: function () {
            that.push('stop complete');
          }
        });
      } catch (e2) {
        that.push('stop lanzo: ' + errText(e2));
      }
    }, 5500);
  },

  // 3) Listar
  probeFiles: function () {
    this.push('--- 3) Listar ---');
    var stamp = 'sonda-' + new Date().getTime() + '.txt';
    try {
      file.writeText({
        uri: 'internal://app/' + stamp,
        text: 'charmwave probe',
        success: function () { },
        fail: function (data, code) {
          console.error('writeText fail ' + code + ' ' + data);
        }
      });
    } catch (e) {
      this.push('writeText lanzo: ' + errText(e));
    }
    this.listDir('internal://app/');
    this.listDir('internal://app/rawfile');
  },

  listDir: function (uri) {
    var that = this;
    try {
      file.list({
        uri: uri,
        success: function (data) {
          var list = (data && data.fileList) ? data.fileList : [];
          that.push(uri + ': ' + list.length + ' archivo(s)');
          for (var i = 0; i < list.length; i++) {
            var f = list[i];
            that.push('  ' + f.uri + ' | ' + f.length + ' B | ' + f.type);
          }
          that.verdict = '3) ' + list.length + ' archivo(s)';
        },
        fail: function (data, code) {
          that.push(uri + ': fail code=' + code + ' ' + data);
        }
      });
    } catch (e) {
      that.push(uri + ': list lanzo ' + errText(e));
    }
  }
};
