package com.brun3y.charm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * Charm — app compañera Android de CharmWave (primera versión).
 *
 * Alcance honesto de esta versión (ver README y docs/charmwave-investigacion.md):
 * 1. Spike SCO: probar si el micrófono del GT 6 Pro llega al teléfono por
 *    Bluetooth SCO [Pendiente de validar].
 * 2. Transcripción en el teléfono con SpeechRecognizer es-MX.
 * 3. Envío a Muse por Muse Mail componiendo el correo con un Intent
 *    (el buzón aún no está configurado; Gmail API es el paso siguiente).
 * 4. Notificación de texto largo para validar el espejo al reloj.
 *
 * Sin Wear Engine, sin app en el reloj y sin recepción automática de
 * respuestas todavía.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var btnSpike: Button
    private lateinit var tvSpikeInfo: TextView
    private lateinit var levelBar: ProgressBar
    private lateinit var tvLevel: TextView
    private lateinit var btnPlay: Button
    private lateinit var btnTalk: Button
    private lateinit var etTranscript: EditText
    private lateinit var etMuseMail: EditText

    private lateinit var scoRecorder: ScoRecorder
    private var spikeFile: File? = null

    /** true si el spike logró enrutar SCO; se usa para intentar la misma
     *  ruta al transcribir. No prueba por sí solo que el audio venga del
     *  reloj: eso lo confirma el medidor + la reproducción. */
    private var scoRouteWorked = false
    private var lastSource = "phone-mic"

    private var speechRecognizer: SpeechRecognizer? = null
    private var listening = false
    private var mediaPlayer: MediaPlayer? = null

    private val prefs by lazy { getSharedPreferences("charm", Context.MODE_PRIVATE) }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val denied = result.filterValues { !it }.keys
            if (denied.isEmpty()) {
                setStatus("Permisos concedidos. Ya puedes probar el spike SCO.")
            } else {
                setStatus(
                    "Faltan permisos: ${denied.joinToString()}. Sin micrófono " +
                        "no hay spike ni transcripción."
                )
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        btnSpike = findViewById(R.id.btnSpike)
        tvSpikeInfo = findViewById(R.id.tvSpikeInfo)
        levelBar = findViewById(R.id.levelBar)
        tvLevel = findViewById(R.id.tvLevel)
        btnPlay = findViewById(R.id.btnPlay)
        btnTalk = findViewById(R.id.btnTalk)
        etTranscript = findViewById(R.id.etTranscript)
        etMuseMail = findViewById(R.id.etMuseMail)

        scoRecorder = ScoRecorder(this)
        etMuseMail.setText(prefs.getString(KEY_MUSE_MAIL, ""))
        tvLevel.text = getString(R.string.level_format, 0)

        btnSpike.setOnClickListener { toggleSpike() }
        btnPlay.setOnClickListener { playSpike() }
        btnTalk.setOnClickListener { toggleTalk() }
        findViewById<Button>(R.id.btnSend).setOnClickListener { sendToMuse() }
        findViewById<Button>(R.id.btnNotify).setOnClickListener { testNotification() }

        requestNeededPermissions()
    }

    override fun onDestroy() {
        scoRecorder.stop()
        speechRecognizer?.destroy()
        mediaPlayer?.release()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- permisos

    private fun requestNeededPermissions() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            needed += Manifest.permission.BLUETOOTH_CONNECT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) ==
            PackageManager.PERMISSION_GRANTED

    // ---------------------------------------------------------------- spike SCO

    private fun toggleSpike() {
        if (scoRecorder.isRunning) {
            scoRecorder.stop()
            return
        }
        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
            requestNeededPermissions()
            setStatus("Concede el permiso de micrófono para correr el spike.")
            return
        }
        btnSpike.text = getString(R.string.btn_spike_stop)
        btnPlay.isEnabled = false
        tvSpikeInfo.text = "Abriendo ruta Bluetooth SCO hacia el reloj…"
        scoRecorder.start(object : ScoRecorder.Listener {
            override fun onInfo(message: String) {
                runOnUiThread { tvSpikeInfo.text = message }
            }

            override fun onLevel(level: Int) {
                runOnUiThread {
                    levelBar.progress = level
                    tvLevel.text = getString(R.string.level_format, level)
                }
            }

            override fun onDone(file: File?, summary: String) {
                runOnUiThread {
                    btnSpike.text = getString(R.string.btn_spike_start)
                    tvSpikeInfo.text = summary
                    spikeFile = file
                    btnPlay.isEnabled = file != null
                    scoRouteWorked = file != null
                    if (file != null) lastSource = "watch-sco"
                    setStatus(summary)
                }
            }
        })
    }

    private fun playSpike() {
        val file = spikeFile ?: return
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnCompletionListener { setStatus("Reproducción terminada.") }
            prepare()
            start()
        }
        setStatus("Reproduciendo la grabación del spike…")
    }

    // ---------------------------------------------------------------- transcripción

    private fun toggleTalk() {
        if (listening) {
            speechRecognizer?.stopListening()
            return
        }
        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
            requestNeededPermissions()
            setStatus("Concede el permiso de micrófono para transcribir.")
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            setStatus("Este teléfono no tiene servicio de reconocimiento de voz.")
            return
        }

        // Si el spike SCO funcionó, intentamos la misma ruta para que la voz
        // venga del reloj. SpeechRecognizer usa la entrada por defecto del
        // sistema; que respete la ruta SCO está [Pendiente de validar].
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        var scoRouted = false
        if (scoRouteWorked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sco = audioManager.availableCommunicationDevices
                .firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
            if (sco != null) {
                audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                scoRouted = audioManager.setCommunicationDevice(sco)
            }
        }
        lastSource = if (scoRouted) "watch-sco" else "phone-mic"

        val onDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
        speechRecognizer?.destroy()
        speechRecognizer = if (onDevice) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
        } else {
            SpeechRecognizer.createSpeechRecognizer(this)
        }
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                listening = true
                btnTalk.text = getString(R.string.btn_talk_stop)
                setStatus(
                    "Escuchando (${if (scoRouted) "ruta SCO del reloj" else "micrófono del teléfono"}" +
                        "${if (onDevice) ", reconocimiento en el dispositivo" else ", reconocimiento del sistema"})…"
                )
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                finishListening(audioManager, scoRouted)
                setStatus("Error de reconocimiento (${speechErrorName(error)}). Inténtalo de nuevo.")
            }

            override fun onResults(results: Bundle?) {
                finishListening(audioManager, scoRouted)
                val texts = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = texts?.firstOrNull().orEmpty()
                if (best.isBlank()) {
                    setStatus("No se entendió nada. Habla más cerca y reintenta.")
                } else {
                    etTranscript.setText(best)
                    etTranscript.setSelection(best.length)
                    setStatus("Transcripción lista. Revísala y envíala a Muse.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val texts = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                texts?.firstOrNull()?.let { etTranscript.setText(it) }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        speechRecognizer?.startListening(intent)
    }

    private fun finishListening(audioManager: AudioManager, scoRouted: Boolean) {
        listening = false
        btnTalk.text = getString(R.string.btn_talk)
        if (scoRouted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioManager.clearCommunicationDevice()
            audioManager.mode = AudioManager.MODE_NORMAL
        }
    }

    private fun speechErrorName(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "audio"
        SpeechRecognizer.ERROR_CLIENT -> "cliente"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "permisos"
        SpeechRecognizer.ERROR_NETWORK -> "red"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "timeout de red"
        SpeechRecognizer.ERROR_NO_MATCH -> "sin coincidencia"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "reconocedor ocupado"
        SpeechRecognizer.ERROR_SERVER -> "servidor"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "no se oyó voz"
        else -> "código $error"
    }

    // ---------------------------------------------------------------- envío a Muse

    /**
     * MVP Muse Mail (docs/integration.md §2/§4): compone el correo con el
     * contrato CharmWave y lo abre en la app de correo del sistema. El envío
     * automático (Gmail API, scope gmail.send) es el paso siguiente; y el
     * buzón de Muse Mail aún no está configurado en la cuenta de Bruney,
     * así que hoy esto valida el formato, no la entrega.
     */
    private fun sendToMuse() {
        val address = etMuseMail.text.toString().trim()
        val transcript = etTranscript.text.toString().trim()
        if (!address.contains("@")) {
            setStatus("Escribe primero tu dirección de Muse Mail (tu-handle@muse.ai).")
            return
        }
        if (transcript.isBlank()) {
            setStatus("No hay texto que enviar. Habla o escribe tu orden primero.")
            return
        }
        prefs.edit().putString(KEY_MUSE_MAIL, address).apply()

        val tag = prefs.getString(KEY_INSTALL_TAG, null) ?: Ulid.shortTag().also {
            prefs.edit().putString(KEY_INSTALL_TAG, it).apply()
        }
        val subject = "🎙 CharmWave · $tag"
        val sentAt = OffsetDateTime.now()
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val body = """
            $transcript

            ---
            charmwave: v1
            id: ${Ulid.new()}
            sent_at: $sentAt
            source: $lastSource
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(address))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            startActivity(intent)
            setStatus(
                "Correo compuesto para $address. Recuerda: sin buzón de Muse " +
                    "Mail configurado, Muse todavía no lo recibe."
            )
        } catch (_: Exception) {
            Toast.makeText(this, "No hay app de correo instalada", Toast.LENGTH_LONG).show()
        }
    }

    // ---------------------------------------------------------------- notificación

    private fun testNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            requestNeededPermissions()
            setStatus("Concede el permiso de notificaciones para la prueba.")
            return
        }
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        val text = getString(R.string.notif_text)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_charm)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(this)
            .notify(NOTIF_ID, notification)
        setStatus(
            "Notificación publicada. Revisa tu GT 6 Pro: si Huawei Health la " +
                "espeja, la salida de texto al reloj queda validada."
        )
    }

    private fun setStatus(message: String) {
        tvStatus.text = message
    }

    companion object {
        private const val CHANNEL_ID = "charmwave"
        private const val NOTIF_ID = 1001
        private const val KEY_MUSE_MAIL = "muse_mail_address"
        private const val KEY_INSTALL_TAG = "install_tag"
    }
}
