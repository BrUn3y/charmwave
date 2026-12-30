# CharmWave — Hito 1: audio del GT 6 Pro al Android

**Proyecto:** CharmWave
**Hito:** 1 — captura de audio en el reloj y transferencia automática a Charm Android
**Dispositivo objetivo:** Huawei Watch GT 6 Pro (Lite Wearable)
**Estado:** plan de implementación con la captura como incógnita a cerrar en el dispositivo
**Fecha:** 30 de diciembre de 2026

> **Cómo leer este documento.** Mismas etiquetas que el resto del repo:
>
> - **[Confirmado]** — verificado hoy en documentación oficial de Huawei o en la
> ficha viva de un producto.
> - **[Referencia comercial]** — observado en la ficha o descripción de un
> producto de terceros; no equivale a una capacidad disponible para nosotros.
> - **[Hipótesis]** — supuesto de diseño razonable, sin validar.
> - **[Pendiente de validar]** — pregunta abierta que solo se cierra en el
> dispositivo real.
>
> Complementa [`charmwave-investigacion.md`](charmwave-investigacion.md) (hitos,
> criterios y riesgos) y [`huawei-developer-setup.md`](huawei-developer-setup.md)
> (cuenta, firma e instalación paso a paso). Este documento no repite esa guía:
> asume que ya la tienes a mano y se concentra en el orden de trabajo del hito 1.

---

## 1. Veredicto

**El hito 1 se puede construir. La salida del audio tiene una ruta oficial y
conocida; la captura en el reloj es lo que hay que confirmar en tu unidad, y el
plan está ordenado para confirmarla en la primera hora de trabajo, no al
final.**

Lo que sí está confirmado hoy:

- El GT 6 Pro es un **Lite Wearable**: sus apps propias se escriben en
  JavaScript + HML + CSS (modelo FA). La documentación oficial de Lite Wearable
  describe sus capacidades —corona giratoria, comunicación distribuida con el
  teléfono, watch faces, estado «puesto», frecuencia cardiaca, seguridad,
  pagos, salud, movilidad y **reproducción** de audio— y no incluye micrófono
  ni grabación entre ellas [Confirmado].
- El **hardware y el sistema sí graban audio en el reloj**: la app de
  **Grabadora** del sistema está soportada en la serie GT 6 y graba hasta 6
  horas, con sincronización al teléfono bajo requisitos de versión
  [Confirmado]. Es una app del sistema con privilegios propios, no un SDK.
- El canal reloj ↔ teléfono está documentado y abierto a desarrolladores
  individuales: **Wear Engine P2P**, mensajes de hasta 1 KB y archivos de menos
  de 4 MB, con la serie GT 3 y posteriores entre los dispositivos soportados
  [Confirmado].

Lo que no está confirmado:

- Que una app **de terceros** reciba el micrófono en el GT 6 Pro. La app que
  viste (Voice Recorder, Mobimax) está documentada por su propio autor para
  **WATCH 3 Series** (smart wearable con HarmonyOS) y, en relojes deportivos,
  funciona como mando que graba en el teléfono [Referencia comercial]. No es
  que la app sea falsa: es que la serie GT es otra clase de reloj. La ficha no
  lo distingue y tu unidad lo resuelve en cinco minutos (§4, paso 0c).

Por eso el plan tiene tres caminos de captura, una prueba de cinco minutos con
la app que ya tienes y una sonda de una tarde que deciden el resto (§3, §4).

---

## 2. Qué camino asume el plan

| Camino | Qué asume | Estado | Fuente |
| --- | --- | --- | --- |
| **A — Captura en el reloj por app propia** | Una app Lite llama a una API de grabación y deja el audio en su sandbox | **[Pendiente de validar]** — candidato concreto: `@system.record` de la especificación Quick App | [Quick App — Recording](https://developer.huawei.com/consumer/en/doc/quickApp-References/quickapp-api-record-0000001074751851) |
| **B — Reloj como micrófono Bluetooth del teléfono** | El teléfono abre SCO/HFP, el reloj presta su micrófono, Charm graba con `AudioRecord` | **[Hipótesis]** — ya hay base en `android/app/src/main/java/com/brun3y/charm/ScoRecorder.kt` | [Android — record audio from a communication device](https://developer.android.com/develop/xr/jetpack-xr-sdk/glasses/record-audio) |
| **C — Micrófono del teléfono** | El reloj solo dispara y muestra; el audio es del teléfono | **[Confirmado]** como piso funcional (es lo que ya hace Charm hoy) | — |
| **Transferencia** | Wear Engine P2P: mensajes ≤ 1 KB, archivos < 4 MB; GT 3 y posteriores soportados | **[Confirmado]** | [Wear Engine — servicio y dispositivos soportados](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/service-introduction-0000000000018585) · [App-to-App Message Communications](https://developer.huawei.com/consumer/en/doc/connectivity-guides/send-message-0000001052460491) |

**El plan asume el camino A** (captura en el reloj, transferencia por Wear
Engine), porque es lo que pediste y lo que sostiene la experiencia. Si tu
investigación apunta a otra API concreta, dime el nombre y cambio la sonda del
paso 2 por esa; si la sonda falla, el hito sigue vivo por el camino B sin
reescribir nada de la app del reloj (solo cambia `common/comm.js`).

### La app que viste, leída en su propia ficha

La captura que mandaste es la ficha en AppGallery de **Voice Recorder**
(Mobimax): gratis, 0.9 MB, 901 000 instalaciones, versión 1.0.7 del 19 de
diciembre de 2024, descrita como «audio recording app for Harmony OS powered
smartwatches» y marcada como instalada en tu teléfono. Es una app real de
terceros, no del sistema.

Lo que su propio desarrollador documenta, y que conviene leer junto:

- En la página del producto, Voice Recorder está «diseñada para smartwatches
  **HUAWEI WATCH 3 Series** con Harmony OS 2.0+» y «requiere un micrófono
  integrado y acceso al sistema de archivos». Para sacar el audio al teléfono
  ofrece dos vías: **Wear Engine** (Bluetooth, con el reloj emparejado por
  Health) o **MFT IP Tool** por Wi-Fi [Referencia comercial].
- En la ficha de su app compañera para Android describe dos modos: receptor de
  archivos **solo desde WATCH 3/4**, y grabadora remota en la que, en relojes
  deportivos, **la app del reloj controla la grabación que ocurre en el
  teléfono** [Referencia comercial].

Las dos cosas conviven: en los WATCH 3/4 (smart wearable con HarmonyOS) la app
graba en el reloj y exporta por Wear Engine; en los relojes deportivos (serie
GT) esa misma app usa el reloj como mando y graba con el micrófono del
teléfono. La ficha que viste no distingue entre las dos clases de reloj, y el
GT 6 Pro pertenece a la segunda.

Dicho de otro modo: la app demuestra que el **camino HarmonyOS (smart
wearable)** graba en el reloj, y de paso nos dice qué transporte eligió quien
ya resolvió la salida del audio: **Wear Engine**. Si tu unidad graba en el
reloj con esa app, el hito queda resuelto por esa vía. Eso se comprueba en
cinco minutos con la prueba del paso 0c, sin escribir código y sin trámites.

### Lo que sí prueba el sistema del reloj

1. **La grabadora del sistema.** Huawei documenta una app **Grabadora** que
   graba en el reloj, serie GT 6 incluida: hasta 6 horas, un archivo cada
   2 horas, y sincronización al teléfono si el reloj está en
   **7.0.0.108(SP8C00M07)** o superior y Huawei Health en **17.0.8.351** o
   superior; con teléfono HarmonyOS 6.1.0.120 SP8+ la sincronización es
   automática a la app Grabadora del teléfono [Confirmado]. Prueba que **el
   reloj graba**, no que una app de terceros pueda.
2. **Las notas de voz de Notas (Notepad).** Otra app del sistema, y en la
   serie GT 6 **no** se sincronizan al teléfono [Confirmado]. Es una
   limitación de esa app, no evidencia sobre captura de terceros.

Me apoyo en la página de la **Grabadora** para decir que el reloj graba, y
trato Notas como una app distinta con otra política. Cuál de las dos clases de
captura aplica a una app propia lo decide la prueba del paso 0c y la sonda del
paso 2.

---

## 3. La sonda que decide la captura

**Objetivo:** saber en una tarde si una app Lite puede grabar, y con qué
resultado exacto. Un solo `.hap`, tres botones, cero diseño.

Pantalla de la sonda:

| Botón | Qué hace | Qué imprime en pantalla |
| --- | --- | --- |
| **1. ¿Existe?** | `try { require('@system.record') } catch (e)` | `record: ok` o el mensaje de error literal |
| **2. Grabar 5 s** | `record.start({ duration: 5000, sampleRate: 16000, numberOfChannels: 1, format: 'aac' })` y `record.stop()` | código y mensaje de `success` / `fail` / `complete` |
| **3. Listar** | recorre `internal://app/` con `@system.file` | nombre y bytes de cada archivo |

**Criterios de la prueba:**

- **Pasa** si el botón 1 encuentra el módulo **y** el botón 2 termina en
  `success` **y** el botón 3 muestra un archivo con bytes > 0. Con eso el
  camino A queda abierto y seguimos al paso 3.
- **Falla** si el módulo no existe, si `start` devuelve error de permiso o de
  API no soportada, o si el archivo aparece con 0 bytes. Entonces se pasa al
  camino B (SCO) sin más vueltas, y la app del reloj se queda como mando.
- **Caso raro** (graba pero el archivo no aparece en `internal://app/`):
  repetir con `@system.storage` para ver si la ruta de destino es otra, y
  probar `format: '3gpp'` antes de declarar fallo.

Registra el resultado literal —código de error incluido— en el issue del hito.
Un «no» con código vale tanto como un «sí»: decide la arquitectura.

> **Antes de la sonda hace falta el hola mundo.** Un reporte de diciembre de
> 2026 describe un GT 6 Pro (HarmonyOS 6.1.0.118) donde incluso el proyecto
> `[Lite] Empty Ability` sin modificar instala pero abre en pantalla negra.
> Instala primero la plantilla vacía; si esa no abre, el problema es de
> versión de SDK, no de CharmWave.

---

## 4. Orden de trabajo (riesgo primero)

### Paso 0 — Trámites con plazo largo (hoy, en paralelo, no bloquean nada)

Nada de esto se puede acelerar después; el cuello de botella es la aprobación
de Wear Engine (**1–2 semanas**) [Confirmado].

- [ ] Verificación de identidad **individual**, país **México** (1–2 días
      hábiles). El país no se puede cambiar después.
- [ ] AppGallery Connect: proyecto + app HarmonyOS para **Sports watch** con
      bundle `com.brun3y.charmwave.watch`.
- [ ] UDID del GT 6 Pro vía **DevEco Assistant** + Huawei Health, y registrarlo
      como dispositivo de depuración (máximo 100 dispositivos por año).
- [ ] Certificado **debug** `.cer` desde tu CSR y perfil **debug** `.p7b`
      (app + certificado + UDID; máximo 100 perfiles por app).
- [ ] **HUAWEI ID service** para la app Android Charm: package name + huella
      SHA-256 del certificado de firma. Es prerrequisito de Wear Engine.
- [ ] Solicitud de **Wear Engine**: como individual te da **DEVICE_MANAGER**
      (mensajes y archivos P2P) y **NOTIFY**. Describe el uso con honestidad:
      app personal, un solo usuario, sin datos de terceros.

El detalle paso a paso, con capturas de dónde está cada cosa, ya está en
[`huawei-developer-setup.md`](huawei-developer-setup.md).

### Paso 0b — La grabadora del sistema, para saber dónde estás parado

Mientras la cuenta se verifica: abre la **Grabadora** en el reloj, graba diez
segundos y mira si el archivo aparece en Huawei Health en tu Android (requiere
Health 17.0.8.351+ y, en la serie GT 6, firmware 7.0.0.108(SP8C00M07)+). No es
parte del producto, es una app del sistema, pero te dice dos cosas: que el
micrófono del reloj está sano, y si tu unidad ya trae la versión que Huawei
exige para sincronizar. Si ni la grabadora del sistema sincroniza, el problema
es de versiones, y conviene actualizar el reloj antes de pelear con el código.

### Paso 0c — La prueba del teléfono apagado (decide, y no cuesta nada)

Ya tienes **Voice Recorder** instalada. Se usa así:

1. Abre Voice Recorder en el reloj y empieza a grabar.
2. Mientras graba, **apaga el teléfono por completo** (apagado, no modo avión).
3. Habla diez segundos, detén la grabación y guárdala.
4. Abre la lista de grabaciones en el reloj y **reproduce el archivo ahí mismo**.

| Resultado | Qué significa | Qué sigue |
| --- | --- | --- |
| La grabación existe, se reproduce en el reloj y pesa más de 0 KB | El reloj **graba localmente** con una app de terceros: el camino A es real y solo falta la salida | Paso 1 → paso 2 (sonda) |
| La app se niega, se queda esperando o el archivo sale vacío | En relojes deportivos esa app **graba en el teléfono** y el reloj solo manda | Camino B (SCO) o C; el plan cambia de dueño |

Vale más que cualquier ficha: la haces en tu unidad, con tu firmware, en cinco
minutos. El resultado va al issue del hito con una captura del reloj mostrando
el archivo.

### Paso 1 — Hola mundo en el reloj

- [ ] Plantilla `[Lite] Empty Ability` nueva, firmada con tu perfil debug,
      instalada con DevEco Assistant. Abre y se ve.
- [ ] Reconciliar `watch/` contra esa plantilla: `apiVersion`,
      `compatibleSdkVersion`, layout de carpetas. Hoy son valores plausibles,
      no verificados.
- **Criterio:** la plantilla abre. Si no, se itera versión de DevEco Studio y
  de SDK **antes** de tocar CharmWave.
- **Por qué primero:** todo lo demás depende de que puedas instalar algo.

### Paso 2 — Sonda de micrófono (§3)

- **Criterio:** resultado literal de los tres botones, registrado.
- **Decide:** camino A o camino B. Es el paso que cambia el resto del plan.

### Paso 3 — Canal: mensaje de ida y vuelta

- [ ] Descargar el `wearengine.js` oficial al proyecto del reloj (carpeta
      `watch/entry/src/main/js/MainAbility/wearengine/`, hoy vacía a propósito).
- [ ] En el reloj: `P2pClient.setPeerPkgName()` + `setPeerFingerPrint()`.
- [ ] En Charm: `P2pClient` de Wear Engine, recepción de mensajes, y responder.
- [ ] Prueba: el reloj manda `{"t":"ping"}` y muestra en pantalla el `pong`
      que devuelve el teléfono.
- **Criterio:** ida y vuelta en menos de 2 s con la app del reloj en primer
  plano.
- **Si falla:** revisar aprobación de Wear Engine, package y huella; el par
  package + fingerprint mal escrito es el error más común.

### Paso 4 — Archivo: un WAV del reloj al teléfono

- [ ] Reloj: empaquetar un archivo de prueba de ~300 KB y enviarlo como
      **archivo** P2P (límite 4 MB).
- [ ] Charm: guardar en `filesDir/recordings/`, mostrar tamaño y reproducirlo.
- **Criterio:** el teléfono reproduce el audio sin cortes.
- **Si falla por tamaño:** trocear en mensajes de ≤ 900 bytes con
  `{seq,total}`; sirve como plan de respaldo y hay que probarlo igual, porque
  el audio real puede crecer.

### Paso 5 — Extremo a extremo

- [ ] Reloj: pulsar, hablar 10 s, soltar. Graba, cierra el archivo, lo envía.
- [ ] Charm: recibe, guarda, reproduce, responde `{"t":"ack","bytes":N}`.
- [ ] Reloj: muestra «enviado» con el tamaño confirmado por el teléfono.
- **Criterio de aceptación del hito:** hablas al reloj y el audio se reproduce
  en el teléfono, sin tocar el teléfono.

### Paso 6 — UI real

- [ ] Sustituir el stub de `common/comm.js` por el transporte Wear Engine. La
      página no debería cambiar: `startCapture` / `stopCapture` / `onReply` /
      `onError` ya son la interfaz.
- [ ] Estados: listo, grabando, enviando, error, sin conexión. Vibración al
      terminar de enviar.

### Paso 7 — Robustez

- [ ] Timeout de envío y reintento con `id` idempotente (el teléfono descarta
      duplicados).
- [ ] Presupuesto de tamaño: HAP ≤ 10 MB; audio de 10 s a 16 kHz ≈ 20–40 KB en
      AAC, así que cabe de sobra en un solo archivo.
- [ ] Sin ejecución en segundo plano: si sales de la app, la sesión muere. El
      flujo tiene que ser pulsar → hablar → enviar en primer plano.
- [ ] Limpieza de archivos viejos en el reloj (el sandbox es pequeño).

---

## 5. Diseño técnico concreto

```
[GT 6 Pro — CharmWave Watch, JS/HML/CSS]
  botón PTT → ¿@system.record? → archivo en internal://app/audio/
        │
        │  Wear Engine P2P: archivo < 4 MB (o mensajes ≤ 1 KB troceados)
        ▼
[Android — Charm]
  servicio en primer plano → filesDir/recordings/<ULID>.aac
  → decodifica (MediaExtractor/MediaCodec) → WAV/PCM 16 kHz mono
  → ack al reloj
```

### La salida del reloj: qué rutas hay y cuál sirve

Esta es la pregunta que queda abierta, así que va con todas las opciones sobre
la mesa:

| Ruta | Cómo funciona | Límites | Costo | Veredicto |
| --- | --- | --- | --- | --- |
| **Wear Engine P2P, archivo** | La app del reloj envía un archivo a la app Android con el mismo package y huella de firma | < 4 MB por archivo | Aprobación de Wear Engine, 1–2 semanas | **La ruta recomendada** |
| **Wear Engine P2P, mensajes** | Trocear el audio en mensajes de ≤ 1 KB con `seq/total` | 1 KB por mensaje | Misma aprobación | Respaldo si el archivo falla |
| **Notificación espejada por Huawei Health** | El teléfono publica una notificación y el reloj la muestra | Solo texto, sin archivos | Ninguno | Sirve para el hito 3, no para audio |
| **Grabadora del sistema → Huawei Health** | El reloj graba, Huawei Health sincroniza, tú exportas a mano | Requiere firmware y Health concretos | Ninguno, pero es manual | No es programable: sirve como diagnóstico (paso 0b) |
| **Wi-Fi / MFT IP Tool** | El reloj manda el archivo por red local | El GT 6 Pro no tiene Wi-Fi | — | Descartada para el reloj |
| **BLE GATT propio** | Canal propio sobre Bluetooth | Protocolo propietario de Huawei | Ingeniería inversa | Solo como plan C, frágil |
| **SCO/HFP** | El reloj presta su micrófono al teléfono como si fuera un auricular | Audio en vivo, sin archivo | Ninguna aprobación | Es el camino B de captura, no una transferencia |

Dos datos que ordenan la decisión. Primero: **Wear Engine es exactamente lo que
eligió Mobimax** para exportar sus grabaciones al teléfono, así que la ruta no
es teórica, ya está recorrida por una app que hace esto mismo. Segundo: los
números caben de sobra. Diez segundos de voz a 16 kHz en AAC rondan 40–80 KB,
muy por debajo del límite de 4 MB por archivo; se manda en un solo envío, sin
trocear, y el teléfono lo recibe en uno o dos segundos por Bluetooth.

Lo que sí hay que planear: la aprobación de Wear Engine es el único plazo largo
del hito (1–2 semanas), y el emparejamiento app del reloj ↔ app del teléfono
depende de que el package name y la huella SHA-256 coincidan al carácter. Es el
error más común y el que más tiempo hace perder.

**Formato.** El reloj graba en `3gpp`, `amr` o `aac` según la API, no en WAV.
No conviertas en el reloj: envía el archivo tal cual y decodifica en Android,
donde hay decodificadores de sobra. Para STT lo que importa es que llegue
16 kHz mono, y eso se normaliza al decodificar.

**Protocolo P2P.** JSON corto, sin binario incrustado:

```json
{"t":"file","id":"01J...","name":"a1.aac","bytes":28160,"sha256":"..."}
{"t":"ack","id":"01J...","ok":true}
{"t":"err","id":"01J...","code":"BUSY"}
```

`id` es un ULID generado en el reloj (`android/.../Ulid.kt` ya tiene el
equivalente en el teléfono). El `sha256` es opcional en el primer corte; vale
la pena en cuanto el audio importe.

**Nombres y almacenamiento.** Un archivo por pulsación, nombre = ULID. El
teléfono guarda en almacenamiento privado de la app, con índice en Room o un
JSON simple; no en almacenamiento compartido, para no pelear con permisos de
Android 14+.

---

## 6. Lo que necesita tu cuenta de desarrollador (delta sobre la guía)

Ya tienes cuenta. Lo que este hito añade respecto a lo que está en
[`huawei-developer-setup.md`](huawei-developer-setup.md):

| Pieza | Para qué | Plazo |
| --- | --- | --- |
| Verificación de identidad individual | Todo lo demás | 1–2 días hábiles |
| App HarmonyOS «Sports watch» + bundle | Firmar el `.hap` | mismo día |
| Dispositivo registrado por UDID | Que el perfil autorice tu reloj | mismo día |
| Certificado debug `.cer` + perfil `.p7b` | Firma manual | mismo día |
| HUAWEI ID service (package + SHA-256 de Charm) | Prerrequisito de Wear Engine | mismo día |
| Wear Engine (DEVICE_MANAGER + NOTIFY) | Mensajes y archivos P2P | **1–2 semanas** |

No hace falta publicar en AppGallery ni pedir permisos ACL: el perfil de
depuración con tu UDID basta para uso personal. Tampoco hacen falta permisos
restringidos de sensores corporales.

---

## 7. Riesgos del hito

| Riesgo | Estado | Mitigación |
| --- | --- | --- |
| Pantalla negra al abrir la app Lite en GT 6 Pro | **[Pendiente de validar]** en tu unidad | Hola mundo con la plantilla vacía antes que nada; iterar SDK si falla |
| Sin API de micrófono para terceros | **[Pendiente de validar]** — la sonda lo decide | Camino B (SCO), que ya tiene base en `ScoRecorder.kt` |
| Aprobación de Wear Engine | **[Confirmado]** que existe y tarda | Pedirla hoy, en paralelo |
| SCO con reloj fuera de llamada | **[Hipótesis]** | Probar antes de depender de él: `availableCommunicationDevices` debe listar el reloj |
| Límite de 1 KB por mensaje | **[Confirmado]** | Archivo para el audio; mensajes solo para control |
| HAP ≤ 10 MB / sin segundo plano | **[Confirmado]** por la plataforma | Avatar liviano, sesiones cortas en primer plano |
| Firmware del reloj atrasado | **[Confirmado]** que Huawei exige 7.0.0.108+ para sincronizar la grabadora | Actualizar el reloj antes de las pruebas |

---

## 8. Criterio de aceptación del hito 1

El usuario pulsa el botón en CharmWave Watch, habla al reloj, suelta, y a los
pocos segundos el audio está en Charm Android y se reproduce correctamente.
Sin transcripción y sin Muse: eso es el hito 2.

Se considera cumplido solo si:

1. La captura ocurre **en el reloj**, no en el teléfono (si termina siendo el
   camino B, se acepta explícitamente y se anota en este documento).
2. El archivo llega **sin intervención manual** en el teléfono.
3. El audio es inteligible al reproducirlo (no un archivo vacío ni ruido).
4. La pantalla del reloj confirma el envío con el tamaño que reportó el
   teléfono.

---

## 9. Preguntas abiertas para Edgar

1. Corre la **prueba del teléfono apagado** (§4, paso 0c) con Voice Recorder y
   dime qué pasó. Es el dato que decide la arquitectura, y no cuesta nada.
2. Si tu investigación apunta a una **API concreta** para grabar en el reloj
   (nombre de módulo, enlace o captura de la documentación), pásamela: la sonda
   del paso 2 se cambia por esa y ahorramos una iteración.
3. ¿Qué versión de firmware trae tu GT 6 Pro y qué versión de Huawei Health
   tienes en el Android? Con eso sé si la sincronización de la grabadora del
   sistema siquiera aplica en tu unidad.

---

## 10. Fuentes

Documentación oficial de Huawei:

- Lite Wearable App Development (capacidades de la plataforma):
  https://developer.huawei.com/consumer/en/multidevice/wearables/lite/
- Lite Wearable — Sensors (ejemplo de la superficie de APIs Lite, con soporte
  por tipo de dispositivo):
  https://developer.huawei.com/consumer/en/doc/harmonyos-references-V3/lite-wearable-system-sensor-0000001222566847-V3
- Quick App — Recording (`@system.record`; dispositivos aplicables: teléfonos,
  tablets y telemática):
  https://developer.huawei.com/consumer/en/doc/quickApp-References/quickapp-api-record-0000001074751851
- AudioCapturer (ArkTS, **Wearable 18+** — clase smart wearable, no Lite):
  https://developer.huawei.com/consumer/en/doc/doccenter-references/api/arkts-apis-audio-audiocapturer
- Wear Engine — Service Introduction (dispositivos soportados: WATCH GT 3 y
  posteriores):
  https://developer.huawei.com/consumer/en/doc/connectivity-Guides/service-introduction-0000000000018585
- Wear Engine — Applying for the Service (permisos para desarrollador
  individual; plazos):
  https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982
- Wear Engine — App-to-App Message Communications (mensajes ≤ 1 KB, archivos
  < 4 MB):
  https://developer.huawei.com/consumer/en/doc/connectivity-guides/send-message-0000001052460491
- Wear Engine — Point-to-Point Messaging (API JS del reloj: `P2pClient`,
  `setPeerPkgName`, `setPeerFingerPrint`):
  https://developer.huawei.com/consumer/en/doc/connectivity-References/point-to-point-message-0000001052164296
- AppGallery Connect — Registering a Debugging Device:
  https://developer.huawei.com/consumer/en/doc/app/agc-help-add-device-0000001946142249
- AppGallery Connect — Requesting a Debug Profile:
  https://developer.huawei.com/consumer/en/doc/app/agc-help-debug-profile-0000002248181278
- HUAWEI Developers — Cómo probar una app en relojes Lite Wearable (HAP
  firmado + Huawei Health + DevEco Assistant):
  https://forums.developer.huawei.com/forumPortal/en/topic/0203196494245382012
- Soporte Huawei — Grabadora del reloj (serie GT 6 incluida; hasta 6 h;
  sincronización con requisitos de versión):
  https://consumer.huawei.com/cn/support/content/zh-cn16093758/
- Soporte Huawei — Notas de voz del reloj (la serie GT 6 **no** sincroniza
  notas de voz al teléfono):
  https://consumer.huawei.com/en/support/content/en-us15818713/
- Foro HUAWEI Developers — reporte de pantalla negra en GT 6 Pro con
  HarmonyOS 6.1.0.118:
  https://forums.developer.huawei.com/forumPortal/en/topic/0203233604809618055

Referencia comercial:

- Voice Recorder (Mobimax), página del producto — «diseñada para smartwatches
  HUAWEI WATCH 3 Series con Harmony OS 2.0+», requiere micrófono integrado y
  acceso al sistema de archivos; exportación al teléfono por Wear Engine o por
  MFT IP Tool:
  https://mobimax.pl/2022/03/16/voice-recorder-harmonyos/
- Voice Recorder (Mobimax), ficha en AppGallery que mandaste: gratis, 0.9 MB,
  901 000 instalaciones, v1.0.7 (19 dic 2024)
- Voice Recorder Companion (Mobimax), ficha en Google Play — en relojes
  deportivos la app del reloj controla la grabación del teléfono; recepción de
  archivos solo desde WATCH 3/4:
  https://play.google.com/store/apps/details?id=pl.mobimax.voicerecorderc&hl=en&gl=us

Documentación de Android:

- Grabar audio enrutado a un dispositivo de comunicación Bluetooth (SCO):
  https://developer.android.com/develop/xr/jetpack-xr-sdk/glasses/record-audio
