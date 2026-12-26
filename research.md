# Huawei Watch GT 6 Pro — aplicación personal de voz con asistente de IA en la nube y avatar animado

**Fecha de la investigación:** 25–26 de diciembre de 2026. **Fuentes:** índice web (`index`) salvo la página oficial Lite Wearable y la de mensajes P2P, abiertas directamente; no se probó hardware. Etiquetas: **[Oficial]** documentación/soporte de Huawei o Android; **[Tercero]** foros, GitHub, reseñas o apps; **[Inferido]** deducción de ingeniería que hay que validar en el dispositivo.

## Resumen ejecutivo

**Sí es construible, pero no de la forma intuitiva.** La conclusión central:

1. **El GT 6 Pro es un Lite Wearable / SportWatch, no un Smart Wearable.** Su app propia se escribe en **JavaScript + HML + CSS (modelo FA)** en DevEco Studio, no en ArkTS. Las APIs ArkTS modernas (`@ohos.multimedia.audio`, AudioCapturer, AVRecorder, Bluetooth GATT, HTTP) que aparecen en la documentación general de HarmonyOS son para la clase *Wearable* (p. ej. Watch 5) y **no corren en el GT** [Tercero, guía técnica Lite](https://github.com/Explore-In-HMOS/hmos-user-guides/blob/HEAD/lite-wearable-technical-guide/README.md).
2. **No encontré ninguna API pública Lite Wearable para grabar el micrófono del reloj** ni para hacer HTTP directo. La evidencia más fuerte es una app comercial existente: en *sport watches* (GT) su app del reloj solo **controla remotamente la grabación en el teléfono**; solo en Watch 3/4 (Smart Wearable) transfiere archivos grabados en el reloj [Tercero](https://play.google.com/store/apps/details?id=pl.mobimax.voicerecorderc&hl=en&gl=us). Un proyecto Lite reciente afirma lo mismo de la red: «el reloj no tiene internet; todo va por el companion del teléfono vía Wear Engine P2P» [Tercero](https://github.com/gentslava/home-assistant-harmonyos-next/blob/HEAD/apps/watch-lite/README.md).
3. Por tanto, la arquitectura realista es: **el reloj es la cara (avatar + texto + botón push-to-talk), el teléfono Android es el cerebro puente (captura de audio, STT, llamada HTTPS a tu API) y el servidor hace la IA.** La voz puede capturarse con el micrófono del teléfono o —la opción atractiva, **por validar**— enrutando el micrófono del reloj al teléfono por Bluetooth HFP/SCO, como un auricular manos libres.
4. **Wear Engine sí está abierto a desarrolladores individuales** para lo que necesitas: el permiso «información básica del dispositivo» incluye enviar/recibir mensajes y archivos P2P entre tu app Android y tu app del reloj, y el permiso de notificaciones permite notificaciones con plantilla. Requiere solicitud y aprobación de Huawei (1–2 semanas según la doc oficial) [Oficial](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982).
5. **El avatar animado es la parte fácil**: componente `image-animator` por frames PNG/JPG, intercambiando la secuencia según el estado (escuchando/pensando/respondiendo), o una watch face con GIF/vídeo si solo quieres presencia visual sin interacción.
6. **Riesgo inmediato a despejar antes de escribir código**: hay un reporte reciente (diciembre de 2026) de un GT 6 Pro con HarmonyOS 6.1.0.118 donde incluso el proyecto `[Lite] Empty Ability` sin modificar instala vía DevEco Assistant pero abre en pantalla negra [Tercero/foro Huawei](https://forums.developer.huawei.com/forumPortal/en/topic/0203233604809618055). Tu primer hito debe ser «hola mundo en mi reloj», no la IA.

**Ruta recomendada:** MVP en dos carriles en paralelo — (i) app Android puente + notificaciones espejadas para hablar/recibir texto sin tocar el reloj (días, sin aprobaciones), mientras (ii) tramitas cuenta de desarrollador + aprobación Wear Engine y validas el «hola mundo» Lite; después app Lite con avatar que dispara la captura en el teléfono vía P2P y muestra la respuesta troceada en mensajes de ≤1 KB.

> **Documento complementario:** [`docs/charmwave-investigacion.md`](docs/charmwave-investigacion.md) (26 dic 2026) organiza el proyecto en tres hitos (captura/transferencia de audio, transcripción + integración con Muse, respuestas en el reloj) y toma la app comercial Voice Recorder como referencia de arquitectura. Ojo: esa investigación supone captura de voz en el reloj, que aquí no se encontró vía API pública Lite; la tensión queda expuesta como pregunta abierta en su §3 y refuerza investigar qué API usa Voice Recorder en sport watches antes de asumir ese eslabón.

---

## 1. Desarrollo de apps para el GT 6 Pro (Lite Wearable)

### 1.1 Qué tipo de apps admite

- **App Lite Wearable JS (modelo FA):** plantilla `[Lite] Empty Ability` en DevEco Studio; páginas `.hml` (estructura) + `.css` (estilo) + `.js` (lógica), `config.json`, `app.js`. Es la única vía de app interactiva propia en la serie GT/Fit/D/Ultimate [Tercero](https://github.com/Explore-In-HMOS/hmos-user-guides/blob/HEAD/lite-wearable-technical-guide/README.md); Huawei la presenta como plataforma con comunicación distribuida reloj↔teléfono, corona giratoria, sensores y reproducción local de audio [Oficial](https://developer.huawei.com/consumer/en/multidevice/wearables/lite/).
- **No ArkTS / no Stage model:** eso es para Smart Wearables (Watch 3/4/5). Confundir ambas clases es el error más común: casi toda la documentación «Wearable» de developer.huawei.com con APIs ricas **no aplica** al GT [Inferido de la guía Lite y de las marcas «Wearable 18+» en la referencia ArkTS].
- **Watch faces:** con **Theme Studio (Pro)**, exportando `.hwt`; admiten fondo GIF (466×466, ≤10 MB, 5–10 s, 15–30 fps), vídeo MP4 para GT (466×466, ≤10 MB, 1–5 s, H.264, 24 fps) y secuencias de frames (≤30 frames en faces multiplataforma) [Oficial](https://developer.huawei.com/consumer/en/doc/content/production-example-pro-0000001633927109). Son declarativas: widgets de datos predefinidos (hora, pasos, clima…), sin lógica propia ni datos arbitrarios de tu servidor (ver §4, ruta D).
- **Límites duros reportados** [Tercero]: paquete HAP ≤10 MB (también confirmado en foro de Huawei: por encima, la instalación falla con errores de firma engañosos) [Foro](https://forums.developer.huawei.com/forumPortal/en/topic/0203233582690791030); sin ejecución en segundo plano; motor JS pequeño (JerryScript, subconjunto ES6, sin `async/await` según una guía; presupuestos de memoria JS muy bajos, del orden de decenas de KB por página según la fuente — las cifras varían, trátalas como «muy poco»); las imágenes se decodifican a RGBA crudo, así que un PNG grande infla el paquete [Tercero](https://github.com/gentslava/home-assistant-harmonyos-next/blob/HEAD/apps/watch-lite/README.md).

### 1.2 Cómo instalar tu app en tu reloj (sin publicar)

Flujo documentado por Huawei Developers (Medium oficial) y guías de terceros, coincidentes:

1. Cuenta de desarrollador Huawei verificada (ver §1.3).
2. En **AppGallery Connect**: crear proyecto/app HarmonyOS (dispositivo *Sports watch*), registrar el **UDID** del reloj (se obtiene con **DevEco Assistant** en el teléfono Android emparejado), crear certificado de depuración (`.cer` desde un CSR generado en DevEco Studio) y perfil de aprovisionamiento de depuración (`.p7b`) que liga app + certificado + UDID [Tercero/Huawei Developers](https://medium.com/huawei-developers/running-lite-wearable-apps-on-huawei-gt-devices-d4d26db1251c).
3. Firma **manual** en DevEco Studio (la automática no aplica a Lite), compilar el `.hap` firmado.
4. Copiar el `.hap` al teléfono (carpeta `haps/`), abrir **DevEco Assistant** (con Huawei Health en marcha y el reloj emparejado) → Apps → Install. La app aparece en la lista del reloj [Tercero/Huawei Developers](https://medium.com/huawei-developers/running-lite-wearable-apps-on-huawei-gt-devices-d4d26db1251c).
5. Depuración: simulador Lite en DevEco Studio (admite HAP firmados y sin firmar) [Oficial](https://developer.huawei.com/consumer/en/doc/HarmonyOS-Guides/ide-run-simulator); en dispositivo real, logs vía DevEco Assistant; no hay `hdc` directo al GT como en Smart Wearables [Tercero](https://github.com/gentslava/home-assistant-harmonyos-next/blob/HEAD/apps/watch-lite/README.md). La doc oficial reciente menciona que DevEco Studio ≥26.0.1 puede empujar paquetes Lite a wearables con doble modo, sin depuración y solo con firma manual [Oficial](https://developer.huawei.com/consumer/en/doc/doccenter-deveco-studio/ide-run-device) — no está claro que eso incluya al GT 6 Pro; asume el flujo DevEco Assistant.
6. **Publicar en AppGallery** es opcional para uso personal: implicaría paquete `.app` con firma de release y revisión de Huawei. Para un proyecto personal, el perfil de depuración con tu UDID basta (las guías hablan de un máximo de ~10 UDIDs por perfil [Tercero]).

**Advertencia GT 6 Pro:** el reporte de pantalla negra con el proyecto vacío en HarmonyOS 6.1.0.118 / DevEco Studio 6.1.1.280 (teléfono Android no-Huawei, firma manual correcta) no tenía respuesta visible al investigarlo [Foro Huawei](https://forums.developer.huawei.com/forumPortal/en/topic/0203233604809618055). Puede ser un problema de versión de SDK/`apiVersion` o un bug transitorio. **Valídalo el primer día**; si te pasa, prueba otras versiones de DevEco Studio y `compatibleSdkVersion` más bajos antes de diseñar nada encima.

### 1.3 Restricciones para un desarrollador individual fuera de China / en México

- **Verificación de identidad individual:** documento de identidad o pasaporte + documento bancario, revisión en 1–2 días laborables [Oficial](https://developer.huawei.com/consumer/en/doc/start/ibca-0000001062388135). No encontré una lista oficial de países excluidos ni una mención específica a México; la cuenta es global y el país elegido al verificar **no se puede cambiar** después, ni convertir cuenta individual en empresa [Oficial](https://developer.huawei.com/consumer/en/doc/help/identityverfication-0000001053292680). Elige bien: si algún día quieres permisos Wear Engine avanzados (sensores corporales, identificador de dispositivo), son solo para empresas/instituciones cualificadas [Oficial](https://developer.huawei.com/consumer/en/doc/harmonyos-guides/wearengine_apply); para este proyecto no los necesitas.
- **Wear Engine como individual:** solo dos permisos, pero son los que importan — información básica (incluye P2P mensajes/archivos y estado del wearable) y notificaciones con plantilla [Oficial](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982).
- Publicar fuera de China continental evita requisitos chinos (certificados de copyright, etc. según guías de terceros); para uso personal ni siquiera publicas.

### 1.4 APIs de una app Lite Wearable (lo que hay y lo que no)

| Capacidad | Estado | Notas |
|---|---|---|
| UI: `div/stack/list/text/image/image-animator/marquee/chart/canvas/input/slider/switch/picker-view`, animación CSS | ✅ [Tercero/oficial antiguo] | Pantalla 466×466 AMOLED 1,47″ [Tercero](https://www.notebookcheck.net/More-features-and-a-titanium-build-Huawei-Watch-GT-6-Pro-review.1120135.0.html) |
| Corona giratoria | ✅ [Oficial](https://developer.huawei.com/consumer/en/multidevice/wearables/lite/) | Útil para scroll de la respuesta |
| Vibración `@system.vibrator` | ✅ | Patrones corto/largo |
| Sensores `@system.sensor` | ✅ [Oficial](https://developer.huawei.com/consumer/en/doc/harmonyos-references-V3/lite-wearable-system-sensor-0000001222566847-V3) | Acelerómetro, giroscopio, brújula, barómetro, luz, pasos, frecuencia cardiaca, estado «puesto» (con permisos). Útil: gesto de levantar muñeca / tocar para hablar [Inferido] |
| Almacenamiento `@system.storage`, archivos `@system.file` | ✅ | Clave-valor y archivos en sandbox; guarda historial corto y ajustes |
| Brillo / mantener pantalla encendida, batería, info de dispositivo, geolocalización | ✅ | `@system.brightness` etc. |
| **Micrófono / grabación** | ❌ **sin API pública encontrada** | Ver §3. El hardware tiene micrófono (llamadas Bluetooth, notas de voz del sistema), pero no está expuesto a apps Lite de terceros según toda la evidencia reunida |
| **Red HTTP directa** | ❌ en la práctica | El GT no tiene Wi-Fi [Tercero](https://www.notebookcheck.net/Pedal-hard-Huawei-Watch-GT-6-review.1120143.0.html) y las apps Lite no tienen salida a internet propia; `@system.fetch` existe en el mundo Quick App/OpenHarmony, pero en el GT la vía soportada es el teléfono vía Wear Engine [Tercero](https://github.com/gentslava/home-assistant-harmonyos-next/blob/HEAD/apps/watch-lite/README.md) |
| Bluetooth GATT propio desde la app del reloj | ❌ | Las APIs Bluetooth ArkTS son «Wearable 18+» (Smart), no Lite. La app Lite no puede abrir su propio canal BLE; el canal es Wear Engine |
| Reproducción de audio `@system.audio` | ⚠️ existe pero con fricción | Huawei anuncia «reproducción local de audio» para Lite [Oficial](https://developer.huawei.com/consumer/en/multidevice/wearables/lite/) y hay un ejemplo SportWatch con `@system.audio` para GT 4/5/6/7 [Tercero](https://github.com/Explore-In-HMOS/sportwatch-how-to-use-audio). Pero un hilo del foro de desarrolladores afirma que el módulo está **controlado por lista blanca** (hay que registrar el package name en el servicio de música), solo MP3, desde `internal://app/music/`, sin seek [Foro, no confirmado oficialmente](https://forums.developer.huawei.com/forumPortal/en/topic/0201215174765759093). Trátalo como «quizá, tras trámite» |
| Segundo plano / servicios | ❌ | La app vive en primer plano; si sales, muere. Diseña sesiones cortas push-to-talk |
| Notificaciones propias desde la app del reloj | ❌/no documentado | Las notificaciones llegan del teléfono (espejadas o plantilla Wear Engine) |

---

## 2. Comunicación reloj ↔ teléfono Android

### 2.1 Wear Engine (la vía oficial)

- **Qué permite** [Oficial]: descubrir wearables emparejados y su estado (conexión, batería, espacio), **mensajes y archivos P2P app↔app en ambos sentidos**, notificaciones con plantilla (título, contenido y botones personalizables) sin necesidad de app en el reloj, y —con permisos restringidos— datos de sensores/estado del usuario [Oficial](https://developer.huawei.com/consumer/en/hms/huawei-wearengine).
- **Límites P2P:** mensaje ≤**1 KB**; archivos ≤**4 MB** por envío (la página oficial es la variante Java/Smart; un artículo de Huawei Developers sobre Lite confirma el tope de 1 KB y propone trocear archivos en mensajes de ~1001 bytes) [Oficial](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/send-message-0000001052540469) · [Huawei Developers](https://medium.com/huawei-developers/how-to-transfer-files-in-lite-wearables-00dc7706b218). Para texto de chat sobra: trocea la respuesta en paquetes JSON de ≤900 bytes con `seq/total`.
- **Requisitos:** cuenta verificada; registrar la app Android (package + huella SHA-256) y solicitar el servicio Huawei ID; solicitar Wear Engine declarando permisos y uso de datos; **aprobación en 1–2 semanas** según tipo de permiso y región de publicación [Oficial](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982). En el reloj, la app Lite incluye el JS de Wear Engine (`wearengine.js`) y se empareja por package name + huella de firma de la app compañera [Tercero](https://github.com/Explore-In-HMOS/sportwatch-wear-engine-lite-wearable-to-mobile/blob/HEAD/README.md).
- **Teléfono no-Huawei:** sí, es el escenario normal de los ejemplos (Android + Huawei Health + HMS Core). HMS Core puede instalarse en Android de terceros vía AppGallery [Oficial](https://consumer.huawei.com/en/support/content/en-us15841699/), y Huawei Health lo requiere para ID/servicios en teléfonos no-Huawei [Oficial](https://consumer.huawei.com/en/support/content/en-us15841704/). El codelab oficial usa un teléfono Huawei, pero los ejemplos comunitarios y el propio reporte del GT 6 Pro usan Android de terceros (p. ej. POCO) con Health + DevEco Assistant [Foro](https://forums.developer.huawei.com/forumPortal/en/topic/0203233604809618055). **Aun así, valida en tu teléfono concreto**: OEMs agresivos con batería (Xiaomi, Samsung…) pueden matar Health/tu servicio puente.
- **Sensores vía Wear Engine:** los permisos de sensores corporales están restringidos a instituciones cualificadas [Oficial](https://developer.huawei.com/consumer/en/doc/harmonyos-guides/wearengine_apply); no cuentes con FC/ECG en tu app. Los sensores de movimiento sí están en la app Lite vía `@system.sensor`.

### 2.2 Alternativas sin Wear Engine

**a) Notificaciones espejadas del teléfono.** Con Huawei Health, las notificaciones del teléfono se sincronizan al reloj y, en Android, se puede responder a SMS/WhatsApp/Messenger/Telegram con respuestas rápidas predefinidas, emoticonos o teclado [Oficial](https://consumer.huawei.com/en/support/content/en-us16066732/?channel=03&source=weknow). Lo que **no** está confirmado oficialmente: que una app Android arbitraria pueda publicar una notificación con texto largo (BigText) **y botones de acción** que el GT muestre y devuelva al teléfono. Android define ese mecanismo (`RemoteInput`/acciones) para Wear OS [Android](https://android.googlesource.com/platform/frameworks/base/+/39e7a5456836b9e54bd15965edad725448448fbe/docs/html/training/wearables/notifications/voice-input.jd), pero Huawei Health decide qué espeja; la evidencia oficial cubre apps de mensajería conocidas y respuestas rápidas configuradas en Health (frases cortas, ~36 caracteres según reseñas). **Es un spike de una tarde**: publica una notificación con `BigTextStyle` + dos acciones y mira qué llega al GT. Si las acciones llegan, tienes un canal de control gratis («🎙 Hablar», «🔁 Repetir») y la respuesta como notificación nueva. Si no, la notificación sirve al menos como salida de texto de solo lectura.

**b) Llamada Bluetooth HFP/SCO (el reloj como micrófono/altavoz del teléfono).** El GT 6 Pro tiene micrófono y altavoz y hace llamadas Bluetooth a través del teléfono [Tercero](https://www.notebookcheck.net/More-features-and-a-titanium-build-Huawei-Watch-GT-6-Pro-review.1120135.0.html). En Android, una app puede enrutar audio de comunicación a un dispositivo `TYPE_BLUETOOTH_SCO` con `AudioManager.setCommunicationDevice()` y grabar con `AudioRecord` (HFP: mono, hasta 16 kHz con mSBC) [Oficial Android](https://developer.android.com/develop/xr/jetpack-xr-sdk/glasses/record-audio). **Incierto y decisivo:** si el GT se expone a Android como dispositivo SCO utilizable *fuera de una llamada telefónica real*, si Huawei Health secuestra ese perfil, y qué muestra el reloj mientras tanto (¿pantalla de llamada?). Proyectos de terceros enrutan micrófonos Bluetooth HFP a apps de voz en Android 12+ [Tercero](https://github.com/robertojrdev/bluetooth-mic-router), pero con auriculares, no con un GT. Si funciona, es la pieza que convierte «hablarle al teléfono desde la muñeca» en «hablarle al reloj». Si no, el micrófono es el del teléfono (bolsillo/mesa) y el reloj solo dispara y muestra.

**c) BLE GATT propio.** Desde la app Lite: no (sin API). Desde fuera: el protocolo propietario de Huawei sobre BLE ha sido ingeniería inversa en **Gadgetbridge**, que ya soporta el GT 6 Pro (notificaciones, respuestas predefinidas, llamadas, control de música, instalación básica de apps) [Tercero](https://gadgetbridge.org/basics/topics/huawei-honor/), y un proyecto iOS derivado instala apps Lite firmadas y ofrece canal JSON P2P a apps propias [Tercero](https://github.com/vitorhenriquesouza8-rgb/HuaSideload). Es una vía real pero frágil (protocolo no oficial, puede romper el emparejamiento con Health, firmware 6.1 endurece watch faces). Solo como plan C si Huawei te deniega Wear Engine.

---

## 3. Voz

### 3.1 ¿Celia en el GT 6 Pro? ¿Se puede extender?

Hay **fuentes contradictorias por región**. El soporte oficial de Huawei dice que la serie GT 6 puede usar el asistente de voz emparejada con Android 9+/iOS 13+, pero solo en idiomas/regiones concretos: chino simplificado, inglés (UK), francés, italiano, alemán, **español europeo (España)**, árabe (países listados), malayo y polaco — **español de México no aparece** [Oficial](https://consumer.huawei.com/lk/support/content/en-us15784191/). Notebookcheck, probando unidades europeas, afirma que el GT 6/GT 6 Pro **no** soporta asistente de voz [Tercero](https://www.notebookcheck.net/More-features-and-a-titanium-build-Huawei-Watch-GT-6-Pro-review.1120135.0.html). En cualquier caso: **no hay API para invocar Celia desde tu app ni para extenderla** con skills propias que yo haya encontrado; es un asistente del sistema, limitado (clima, temporizador, llamadas…), no un canal hacia tu servidor. Lo mismo aplica al dictado del teclado Celia y a las notas de voz del sistema: existen (las notas de voz del GT 6 **no** se sincronizan al teléfono [Oficial](https://consumer.huawei.com/uk/wearables/watch-gt6-pro/)), pero son funciones cerradas del sistema, no reutilizables por tu app. Una actualización reciente añadió voz-a-texto en la app WeChat del reloj en mercados asiáticos [Tercero](https://www.notebookcheck.net/Huawei-smartwatch-update-brings-new-heart-health-and-messaging-features.1227830.0.html) — prueba de que el hardware y el sistema pueden, pero es una integración privilegiada, no una API pública.

### 3.2 Captura de voz para tu asistente

Orden de preferencia, todo en el teléfono:

1. **Micrófono del reloj vía HFP/SCO** (§2.2b): la experiencia soñada; **sin confirmar** en GT 6 Pro. Calidad telefónica 8–16 kHz mono: suficiente para STT.
2. **Micrófono del teléfono** disparado desde el reloj (P2P o acción de notificación): patrón ya probado por Voice Recorder en sport watches [Tercero](https://play.google.com/store/apps/details?id=pl.mobimax.voicerecorderc&hl=en&gl=us). Funciona si el teléfono está cerca y no enterrado en un bolsillo con tela.
3. **Dictado/respuesta rápida del sistema** como entrada de texto ocasional (frases predefinidas o teclado): útil como respaldo, no como conversación.

STT: en el teléfono (Android `SpeechRecognizer`, con sus límites de streaming/offline según dispositivo) o enviando el audio a tu servidor para transcribir allí (más control, español MX, vocabulario propio). Dado que ya tienes API propia, **STT en servidor** con audio Opus/FLAC corto es simple y predecible; el teléfono solo graba y sube.

**Latencia esperable** [Inferido, presupuesto de ingeniería]: apertura SCO 0,5–2 s (si aplica) + tu frase + subida/STT 0,5–2 s + LLM (primer token) 0,5–3 s + P2P al reloj despreciable para texto. Total tras terminar de hablar: **~2–6 s** típico; el avatar «pensando» y el streaming de la respuesta por trozos lo hacen tolerable. Mostrar primero la transcripción («te entendí: …») da feedback inmediato.

### 3.3 Respuesta en audio (TTS)

- **Texto en el reloj** es el requisito y es trivial por P2P/notificación.
- **TTS por el altavoz del reloj:** tres sub-vías, ninguna garantizada: (i) enviar un MP3 generado en servidor al reloj por Wear Engine (archivo ≤4 MB) y reproducirlo con `@system.audio` — sujeto a la posible lista blanca (§1.4); (ii) reproducir TTS en el teléfono enrutado por SCO al altavoz del reloj — depende del mismo spike HFP; (iii) TTS en el teléfono por su altavoz/audífonos emparejados al teléfono. Nota: los audífonos emparejados **al reloj** sirven para música del reloj, pero las llamadas salen por el altavoz del reloj [Oficial](https://consumer.huawei.com/en/support/content/en-us00754830/); si quieres TTS en audífonos, emparéjalos al teléfono.
- Recomendación: TTS como fase 3, empezando por (iii)/(ii).

---

## 4. Arquitectura propuesta y comparación de rutas

```
[Reloj GT 6 Pro — app Lite JS]          [Teléfono Android — app puente]            [Tu nube]
 avatar por estados  ──P2P ≤1KB──▶   servicio en 1er plano (FGS micrófono)
 botón push-to-talk                  captura: SCO reloj? / mic teléfono
 texto respuesta     ◀─P2P trozos──  STT (o sube audio) ──HTTPS──▶  STT + LLM + (TTS)
 vibración al llegar                 notificaciones (respaldo/salida)   API propia con token
```

Principios: el token de tu API vive solo en el teléfono/servidor, nunca en el reloj; el reloj es un terminal tonto con estado (idle/listening/thinking/speaking/error); protocolo P2P JSON troceado con `id, seq, total, tipo` y ack; la app Android asume que Android puede matarla (FGS con notificación, exención de batería, reintentos); todo degrada a notificación si P2P falla.

| Ruta | Viabilidad hoy | Esfuerzo | Limitaciones | Dependencia de Huawei |
|---|---|---|---|---|
| **A. App Lite + Wear Engine** (avatar, push-to-talk dispara captura en teléfono, respuesta en pantalla) | **Alta, condicionada** a: aprobación Wear Engine + que el «hola mundo» Lite corra en tu GT 6 Pro. La voz sigue capturándose en el teléfono (o SCO si el spike sale bien) | Medio-alto: 3 piezas (reloj JS, Android, servidor) + trámites | Sin micrófono ni red en el reloj; sin segundo plano; mensajes 1 KB; UX de instalación manual | **Alta**: cuenta verificada, aprobación 1–2 semanas, firma con UDID |
| **B. Solo notificaciones + app Android** (acción «Hablar» en notificación espejada → graba en teléfono → notificación con la respuesta) | **Media**: la salida de texto por notificación es casi segura; que las **acciones** de tu app lleguen al GT está **sin confirmar** | Bajo: solo Android + servidor | Sin avatar interactivo (a lo sumo icono/imagen de notificación), texto con formato pobre, depende de Huawei Health y sus permisos de notificación | Baja: ninguna aprobación; solo Health instalado |
| **C. «Llamada» Bluetooth al teléfono** (SCO: micrófono+altavoz del reloj como manos libres de tu app Android) | **Incierta**: Android lo permite con auriculares HFP; con el GT como manos libres fuera de llamada real, **sin confirmar** | Bajo-medio si funciona (es un módulo de la app Android); inútil si no | Calidad 8–16 kHz; posible UI de llamada en el reloj; conflictos con Health/llamadas reales; batería | Baja-media: ninguna aprobación, pero comportamiento del firmware manda |
| **D. Watch face con datos** (avatar GIF/vídeo + widgets) | **Alta para presencia visual; nula para conversación** | Bajo (Theme Studio) | Sin lógica, sin datos arbitrarios de tu servidor, sin estados reactivos reales (GIF en bucle de 5–10 s); AOD sin animación | Media: Theme Studio + instalación vía Health; publicar exige revisión |

**Lectura:** B+C es el MVP que valida voz y servidor en días; A es el producto que quieres (avatar que reacciona); D es un complemento cosmético («el compañero vive en la esfera, la conversación en la app»). A y C se combinan: si SCO funciona, A gana micrófono en la muñeca.

---

## 5. Avatar animado «charm»

- **En la app Lite (recomendado):** `image-animator` con frames PNG/JPG y duración por frame [Tercero/OpenHarmony](https://gogs.opendao.cn/ce58560e271d4e57a223f69aa2a70f6e/docs/src/a0a0c569e863547b5b4327a429ec107f507d3cc8/en/application-dev/reference/arkui-js/js-components-basic-image-animator.md); hay ejemplo SportWatch «How To Create Image Animator» en el catálogo comunitario [Tercero](https://github.com/Explore-In-HMOS/hmos-index). Cambias el array `images` según el estado recibido por P2P: *idle* (parpadeo lento), *listening* (orejas/ondas), *thinking* (puntos/ojos), *speaking* (boca), *error*. También puedes animar con CSS/`canvas` (escalar, desplazar) para ahorrar frames.
- **Presupuesto de memoria/tamaño** [Inferido]: cada frame se decodifica a RGBA: 466×466 ≈ 0,87 MB/frame; 260×260 ≈ 0,27 MB; 200×200 ≈ 0,16 MB. Con HAP ≤10 MB y RAM JS escasa, diseña el avatar a **200–280 px**, 6–12 frames por estado, 8–12 fps, paleta reducida, fondo negro (AMOLED: negro = píxel apagado = batería). Reutiliza frames entre estados (mismo cuerpo, distinta boca/ojos como capas `stack`).
- **Watch face animada:** GIF 466×466 ≤10 MB, 5–10 s, 15–30 fps o MP4 1–5 s [Oficial](https://developer.huawei.com/consumer/en/doc/content/production-example-pro-0000001633927109). Preciosa como «mascota en la esfera», pero no reacciona a la conversación.
- **GIF dentro de la app Lite:** no está documentado como formato de `image`/`image-animator` (PNG/JPG); asume frames sueltos. **Lottie:** no hay runtime Lottie para Lite Wearable que haya encontrado (sí aparece en ejemplos Smart Wearable ArkTS); exporta tu animación a secuencia PNG.
- **Batería:** animación solo con la app en primer plano y pantalla encendida; idle casi estático (1 frame + parpadeo ocasional), y apaga la animación al ocultar la página. El coste dominante será pantalla+Bluetooth, no el avatar si es pequeño.

---

## 6. Ejemplos y proyectos existentes

- **Explore-In-HMOS** — catálogo comunitario enorme: 41 apps SportWatch JS + 48 how-tos (incl. *How To Create Image Animator*, audio, corona) y los dos ejemplos Wear Engine (reloj JS y Android Kotlin/Compose) [Tercero](https://github.com/Explore-In-HMOS/hmos-index) · [reloj](https://github.com/Explore-In-HMOS/sportwatch-wear-engine-lite-wearable-to-mobile/blob/HEAD/README.md) · [Android](https://github.com/Explore-In-HMOS/wear-engine-mobile-to-watch) · [audio](https://github.com/Explore-In-HMOS/sportwatch-how-to-use-audio).
- **Guía técnica Lite Wearable** (Explore-In-HMOS) y **guía no oficial de desarrollo Lite** — firma, UDID, instalación, límites [Tercero](https://github.com/Explore-In-HMOS/hmos-user-guides/blob/HEAD/lite-wearable-technical-guide/README.md) · [Tercero](https://github.com/megaacheyounes/harmonyos-dev-guide/blob/HEAD/readme.md).
- **Voice Recorder + Companion** — la prueba de patrón «sport watch controla, teléfono graba» [Tercero](https://play.google.com/store/apps/details?id=pl.mobimax.voicerecorderc&hl=en&gl=us).
- **Home Assistant para Watch GT (Lite)** — arquitectura P2P sin internet en el reloj, límites duros documentados [Tercero](https://github.com/gentslava/home-assistant-harmonyos-next/blob/HEAD/apps/watch-lite/README.md).
- **Gadgetbridge** (soporte GT 6 Pro, protocolo inverso) y **HuaSideload** (instala apps Lite y canal JSON sin Health, desde iOS) — plan C sin aprobaciones [Tercero](https://gadgetbridge.org/basics/topics/huawei-honor/) · [Tercero](https://github.com/vitorhenriquesouza8-rgb/HuaSideload).
- **Documentación oficial clave:** [Lite Wearable](https://developer.huawei.com/consumer/en/multidevice/wearables/lite/) · [Wear Engine](https://developer.huawei.com/consumer/en/hms/huawei-wearengine) · [solicitar Wear Engine](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982) · [codelab Wear Engine](https://developer.huawei.com/consumer/en/codelab/WearEngine/index.html?lang=en&cardName=WearEngine) · [sensores Lite](https://developer.huawei.com/consumer/en/doc/harmonyos-references-V3/lite-wearable-system-sensor-0000001222566847-V3) · [Theme Studio / watch faces](https://developer.huawei.com/consumer/en/doc/content/production-example-pro-0000001633927109).
- **Apps de IA/chat para GT:** no encontré ninguna app de chat con IA para la serie GT en AppGallery ni proyectos open source equivalentes; los «ChatGPT en Huawei» que aparecen son para teléfono. Serías, hasta donde alcanza esta búsqueda, territorio poco explorado — con la ventaja de que las piezas (P2P, avatar, grabación remota) sí están probadas por separado.

---

## 7. Plan por fases, riesgos y preguntas abiertas

### Fase 0 — Spikes de validación (antes de diseñar; ~2–4 días + esperas)
1. **Cuenta y trámites el día 1** (corren en paralelo): verificación individual, app en AppGallery Connect, solicitud Huawei ID + Wear Engine (la aprobación tarda 1–2 semanas [Oficial](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982)).
2. **«Hola mundo» Lite en tu GT 6 Pro** vía DevEco Assistant. Si pantalla negra como en el foro, itera versión de DevEco Studio/`compatibleSdkVersion` y documenta la combinación que funciona [Foro](https://forums.developer.huawei.com/forumPortal/en/topic/0203233604809618055).
3. **Spike SCO:** app Android mínima que liste `availableCommunicationDevices`, intente `setCommunicationDevice(TYPE_BLUETOOTH_SCO)` con el GT emparejado y grabe 5 s. ¿Se oye tu voz hablando al reloj? ¿Qué muestra el reloj? ¿Sobrevive a Health en marcha?
4. **Spike notificaciones:** notificación Android con BigText + acciones «Hablar/Repetir». ¿Qué espeja Huawei Health al GT? ¿Vuelven las acciones?

### Fase 1 — MVP voz→texto (ruta B/C, sin esperar a Huawei)
App Android puente (FGS micrófono, grabación push-to-talk desde la notificación o un widget/tile, subida a tu API, STT+LLM en servidor) + respuesta como notificación espejada. Criterio de éxito: hablas, en <6 s lees la respuesta en la muñeca.

### Fase 2 — App Lite con avatar (ruta A)
App JS: avatar por estados, botón/corona, texto con scroll, vibración; P2P troceado con la app Android (que reutiliza todo lo de la Fase 1). Watch face GIF del personaje como extra cosmético (ruta D).

### Fase 3 — Pulido
TTS (teléfono→SCO/audífonos; probar MP3 por P2P + `@system.audio` y su posible lista blanca), historial en el reloj (`@system.storage`), gesto de muñeca con acelerómetro, modo «conversación continua» con VAD en el teléfono, publicación en AppGallery solo si quieres compartirlo.

### Riesgos principales
- **Aprobación Wear Engine denegada o lenta** → plan B (notificaciones) y plan C (Gadgetbridge/protocolo inverso).
- **Firmware/DevEco incompatibles** (pantalla negra) o cambios que rompan la instalación manual.
- **SCO no disponible** con el GT → la voz se captura en el teléfono; la experiencia sigue siendo válida si el teléfono va en bolsillo delantero/mesa, peor en mochila.
- **Android/OEM matando el puente** (batería, FGS de micrófono con restricciones de inicio en segundo plano en Android 14+): diseña el disparo siempre desde una acción visible del usuario (botón en reloj/notificación) y pide exención de optimización.
- **`@system.audio` con lista blanca** → TTS en el reloj puede requerir trámite o ser inviable; no lo pongas en el camino crítico.
- **Celia/idioma:** no cuentes con asistente del sistema en español MX ni con extenderlo.

### Preguntas que solo resuelve tu dispositivo
1. ¿Corre un `[Lite] Empty Ability` en tu GT 6 Pro con tu versión de HarmonyOS? ¿Con qué DevEco Studio/SDK?
2. ¿Expone el GT un dispositivo SCO usable por tu app Android fuera de llamada? ¿Calidad/latencia de apertura?
3. ¿Espeja Huawei Health las acciones y el BigText de tu app? ¿Longitud máxima visible?
4. ¿Aprueba Huawei tu solicitud Wear Engine como individual en México, y en cuánto tiempo?
5. ¿Resuelve `@system.audio` en tu app sin lista blanca? ¿Reproduce un MP3 recibido por P2P?
6. Latencia real P2P y fiabilidad con la pantalla del teléfono apagada y Health en segundo plano.

## No se pudo verificar
- API de micrófono Lite: ausencia de evidencia, no prueba absoluta de inexistencia (podría existir una API no pública/whitelist como se rumorea de `@system.audio`).
- Celia en GT 6 Pro para México/español MX: fuentes oficiales y reseñas se contradicen por región.
- Acciones de notificación de apps arbitrarias espejadas al GT; SCO con GT fuera de llamada; lista blanca de `@system.audio`; límites exactos de memoria JS Lite (las fuentes varían).
- Ninguna prueba en hardware real; todo es documentación y terceros a 25–26 dic 2026.

## Fuentes
Oficiales: [Lite Wearable](https://developer.huawei.com/consumer/en/multidevice/wearables/lite/) · [Wear Engine](https://developer.huawei.com/consumer/en/hms/huawei-wearengine) · [Solicitar Wear Engine](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982) · [Mensajes P2P 1 KB/4 MB](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/send-message-0000001052540469) · [Identidad individual](https://developer.huawei.com/consumer/en/doc/start/ibca-0000001062388135) · [Sensores Lite](https://developer.huawei.com/consumer/en/doc/harmonyos-references-V3/lite-wearable-system-sensor-0000001222566847-V3) · [Watch face GIF/vídeo](https://developer.huawei.com/consumer/en/doc/content/production-example-pro-0000001633927109) · [Notificaciones/respuestas](https://consumer.huawei.com/en/support/content/en-us16066732/?channel=03&source=weknow) · [Asistente de voz: idiomas](https://consumer.huawei.com/lk/support/content/en-us15784191/) · [Audífonos en el reloj](https://consumer.huawei.com/en/support/content/en-us00754830/) · [Android HFP/SCO](https://developer.android.com/develop/xr/jetpack-xr-sdk/glasses/record-audio).
Terceros: [Guía técnica Lite](https://github.com/Explore-In-HMOS/hmos-user-guides/blob/HEAD/lite-wearable-technical-guide/README.md) · [Explore-In-HMOS](https://github.com/Explore-In-HMOS/hmos-index) · [Voice Recorder Companion](https://play.google.com/store/apps/details?id=pl.mobimax.voicerecorderc&hl=en&gl=us) · [Home Assistant Lite](https://github.com/gentslava/home-assistant-harmonyos-next/blob/HEAD/apps/watch-lite/README.md) · [Gadgetbridge Huawei](https://gadgetbridge.org/basics/topics/huawei-honor/) · [HuaSideload](https://github.com/vitorhenriquesouza8-rgb/HuaSideload) · [Foro: GT 6 Pro pantalla negra](https://forums.developer.huawei.com/forumPortal/en/topic/0203233604809618055) · [Foro: @system.audio lista blanca](https://forums.developer.huawei.com/forumPortal/en/topic/0201215174765759093) · [Notebookcheck GT 6 Pro](https://www.notebookcheck.net/More-features-and-a-titanium-build-Huawei-Watch-GT-6-Pro-review.1120135.0.html).
