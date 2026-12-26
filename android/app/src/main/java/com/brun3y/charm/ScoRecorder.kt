package com.brun3y.charm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Spike decisivo de CharmWave [Pendiente de validar]: ¿puede Android capturar
 * el micrófono del Huawei Watch GT 6 Pro enrutándolo por Bluetooth SCO/HFP,
 * como si el reloj fuera un auricular manos libres, fuera de una llamada?
 *
 * La investigación (research.md) no encontró API pública Lite Wearable de
 * micrófono en el reloj; esta es la ruta alternativa. Nada de esto está
 * confirmado en el GT 6 Pro: por eso la UI muestra el dispositivo de entrada
 * realmente enrutado, un medidor de nivel en vivo y guarda un WAV para
 * reproducirlo y comprobar de dónde vino el audio.
 *
 * Flujo: modo MODE_IN_COMMUNICATION → seleccionar dispositivo SCO
 * (setCommunicationDevice en API 31+, startBluetoothSco antes) → AudioRecord
 * con fuente VOICE_COMMUNICATION → nivel RMS + WAV en caché → restaurar ruta.
 */
class ScoRecorder(private val context: Context) {

    interface Listener {
        /** Mensajes de estado en español para la UI. */
        fun onInfo(message: String)

        /** Nivel 0..100 para el medidor. */
        fun onLevel(level: Int)

        /** Fin de la prueba: archivo grabado (o null) y resumen honesto. */
        fun onDone(file: File?, summary: String)
    }

    @Volatile
    private var running = false
    private var thread: Thread? = null

    val isRunning: Boolean get() = running

    fun start(listener: Listener) {
        if (running) return
        running = true
        thread = Thread { runSpike(listener) }.apply {
            name = "charm-sco-spike"
            start()
        }
    }

    fun stop() {
        running = false
    }

    private fun runSpike(listener: Listener) {
        val audioManager =
            context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        var scoReceiver: BroadcastReceiver? = null
        var recorder: AudioRecord? = null
        var out: FileOutputStream? = null
        val wavFile = File(context.cacheDir, "spike-sco.wav")
        var summary: String
        var recorded = false
        try {
            // 1) Enrutar la comunicación al dispositivo Bluetooth SCO.
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            val routeError = openScoRoute(audioManager, listener) { receiver ->
                scoReceiver = receiver
            }
            if (routeError != null) {
                listener.onDone(null, routeError)
                return
            }

            // 2) Grabar. SCO suele ser 8 kHz (CVSD) o 16 kHz (mSBC);
            //    probamos 16 kHz y caemos a 8 kHz si no inicializa.
            var sampleRate = 16000
            recorder = buildRecorder(sampleRate)
            if (recorder == null) {
                sampleRate = 8000
                recorder = buildRecorder(sampleRate)
            }
            if (recorder == null) {
                listener.onDone(
                    null,
                    "No se pudo abrir el micrófono (AudioRecord no inicializó " +
                        "ni a 16 kHz ni a 8 kHz). ¿Permiso de micrófono concedido?"
                )
                return
            }

            listener.onInfo(
                "Grabando a $sampleRate Hz. Habla cerca del reloj con el " +
                    "teléfono lejos o tapado…"
            )
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                listener.onDone(null, "AudioRecord no entró en estado de grabación.")
                return
            }
            listener.onInfo("Dispositivo de entrada: ${routedDeviceName(recorder)}")

            out = FileOutputStream(wavFile)
            writeWavHeader(out, sampleRate, 0) // se parchea al cerrar

            val buffer = ShortArray(1024)
            var totalSamples = 0L
            var peakLevel = 0
            val deadline = System.currentTimeMillis() + MAX_RECORD_MS
            while (running && System.currentTimeMillis() < deadline) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read <= 0) continue
                var sumSquares = 0.0
                val bytes = ByteArray(read * 2)
                for (i in 0 until read) {
                    val s = buffer[i].toInt()
                    sumSquares += s.toDouble() * s.toDouble()
                    bytes[i * 2] = (s and 0xFF).toByte()
                    bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                }
                out.write(bytes)
                totalSamples += read
                val rms = sqrt(sumSquares / read)
                val level = rmsToLevel(rms)
                if (level > peakLevel) peakLevel = level
                listener.onLevel(level)
            }
            recorded = totalSamples > 0
            val seconds = totalSamples.toDouble() / sampleRate
            summary = if (recorded) {
                "Grabados %.1f s · nivel máximo %d%%. Reproduce la grabación: " +
                    "si tu voz se oye clara hablando al reloj, SCO funciona."
                    .format(seconds, peakLevel)
            } else {
                "No llegó audio (0 muestras). SCO conectó pero sin señal."
            }
            // Parchear tamaños del WAV.
            out.flush()
            out.close(); out = null
            patchWavSizes(wavFile, totalSamples * 2)
            listener.onDone(if (recorded) wavFile else null, summary)
        } catch (e: SecurityException) {
            listener.onDone(
                null,
                "Permiso denegado (${e.message}). Concede micrófono y " +
                    "dispositivos Bluetooth cercanos e inténtalo de nuevo."
            )
        } catch (e: Exception) {
            listener.onDone(null, "Error en el spike SCO: ${e.message}")
        } finally {
            running = false
            try { recorder?.stop() } catch (_: Exception) { }
            recorder?.release()
            try { out?.close() } catch (_: Exception) { }
            scoReceiver?.let {
                try { context.unregisterReceiver(it) } catch (_: Exception) { }
            }
            closeScoRoute(audioManager)
            audioManager.mode = AudioManager.MODE_NORMAL
            listener.onLevel(0)
        }
    }

    /**
     * Abre la ruta SCO. Devuelve null si quedó abierta o un mensaje de error
     * en español si no. [onReceiver] entrega el receiver legado para poder
     * desregistrarlo al terminar.
     */
    private fun openScoRoute(
        audioManager: AudioManager,
        listener: Listener,
        onReceiver: (BroadcastReceiver) -> Unit
    ): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scoDevices = audioManager.availableCommunicationDevices
                .filter { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
            if (scoDevices.isEmpty()) {
                return "Android no ofrece ningún dispositivo Bluetooth SCO. " +
                    "¿El reloj está emparejado y conectado? ¿Huawei Health " +
                    "mantiene la conexión de llamadas del reloj?"
            }
            val device = scoDevices.first()
            listener.onInfo("Dispositivo SCO disponible: ${device.productName}")
            val ok = audioManager.setCommunicationDevice(device)
            if (!ok) {
                return "setCommunicationDevice rechazó el dispositivo SCO " +
                    "(${device.productName}). Puede que otra app o el sistema " +
                    "tenga la ruta de comunicación ocupada."
            }
            // Pequeña espera a que la ruta se asiente antes de grabar.
            Thread.sleep(600)
            return null
        }

        // API < 31: flujo clásico con broadcast de estado SCO.
        @Suppress("DEPRECATION")
        if (!audioManager.isBluetoothScoAvailableOffCall) {
            return "Este teléfono no permite SCO fuera de llamada " +
                "(isBluetoothScoAvailableOffCall = false)."
        }
        val latch = CountDownLatch(1)
        // El latch da la relación happens-before al leer `connected`.
        var connected = false
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val state = intent.getIntExtra(
                    AudioManager.EXTRA_SCO_AUDIO_STATE,
                    AudioManager.SCO_AUDIO_STATE_ERROR
                )
                if (state == AudioManager.SCO_AUDIO_STATE_CONNECTED) {
                    connected = true
                    latch.countDown()
                } else if (state == AudioManager.SCO_AUDIO_STATE_ERROR) {
                    latch.countDown()
                }
            }
        }
        onReceiver(receiver)
        context.registerReceiver(
            receiver,
            IntentFilter(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED)
        )
        @Suppress("DEPRECATION")
        audioManager.startBluetoothSco()
        val finished = latch.await(SCO_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        if (!finished || !connected) {
            return "Timeout esperando la conexión SCO del reloj " +
                "(${SCO_TIMEOUT_MS / 1000} s). El reloj puede no aceptar " +
                "SCO fuera de llamada."
        }
        return null
    }

    private fun closeScoRoute(audioManager: AudioManager) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                audioManager.stopBluetoothSco()
            }
        } catch (_: Exception) {
            // Restaurar la ruta es best-effort; el modo se restablece igual.
        }
    }

    private fun buildRecorder(sampleRate: Int): AudioRecord? {
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) return null
        return try {
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, sampleRate) // ~1 s de buffer
            )
            if (recorder.state == AudioRecord.STATE_INITIALIZED) recorder
            else {
                recorder.release()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun routedDeviceName(recorder: AudioRecord): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return "desconocido (API < 28)"
        val device = recorder.routedDevice ?: return "sin enrutar todavía"
        val typeName = when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth SCO"
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> "micrófono del teléfono"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "audífonos con cable"
            AudioDeviceInfo.TYPE_USB_HEADSET -> "audífonos USB"
            else -> "tipo ${device.type}"
        }
        return "$typeName · ${device.productName}"
    }

    /** RMS de PCM16 → nivel 0..100 en escala dB (-60 dBFS = 0, 0 dBFS = 100). */
    private fun rmsToLevel(rms: Double): Int {
        if (rms < 1.0) return 0
        val db = 20 * log10(rms / 32768.0)
        return ((db + 60) / 60 * 100).toInt().coerceIn(0, 100)
    }

    private fun writeWavHeader(out: FileOutputStream, sampleRate: Int, dataBytes: Long) {
        val byteRate = sampleRate * 2 // mono, 16 bits
        val header = ByteArray(44)
        fun putString(offset: Int, s: String) {
            s.toByteArray(Charsets.US_ASCII).copyInto(header, offset)
        }
        fun putInt(offset: Int, value: Long) {
            for (i in 0..3) header[offset + i] = ((value shr (8 * i)) and 0xFF).toByte()
        }
        fun putShort(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = ((value shr 8) and 0xFF).toByte()
        }
        putString(0, "RIFF"); putInt(4, 36 + dataBytes)
        putString(8, "WAVE"); putString(12, "fmt ")
        putInt(16, 16); putShort(20, 1) // PCM
        putShort(22, 1) // mono
        putInt(24, sampleRate.toLong()); putInt(28, byteRate.toLong())
        putShort(32, 2); putShort(34, 16)
        putString(36, "data"); putInt(40, dataBytes)
        out.write(header)
    }

    private fun patchWavSizes(file: File, dataBytes: Long) {
        RandomAccessFile(file, "rw").use { raf ->
            val riffSize = ByteArray(4)
            val dataSize = ByteArray(4)
            for (i in 0..3) {
                riffSize[i] = (((36 + dataBytes) shr (8 * i)) and 0xFF).toByte()
                dataSize[i] = ((dataBytes shr (8 * i)) and 0xFF).toByte()
            }
            raf.seek(4); raf.write(riffSize)
            raf.seek(40); raf.write(dataSize)
        }
    }

    companion object {
        private const val MAX_RECORD_MS = 12_000L
        private const val SCO_TIMEOUT_MS = 8_000L
    }
}
