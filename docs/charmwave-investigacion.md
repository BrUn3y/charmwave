# CharmWave — Investigación técnica y definición de arquitectura

**Proyecto:** CharmWave
**Dispositivo objetivo:** Huawei Watch GT 6 Pro
**Aplicación compañera:** Charm para Android
**Asistente objetivo:** Muse
**Estado:** Investigación y definición de arquitectura
**Fecha:** 26 de diciembre de 2026

> **Cómo leer este documento.** Cada afirmación técnica lleva una etiqueta:
>
> - **[Confirmado]** — verificado en documentación oficial o en pruebas propias.
> - **[Referencia comercial]** — observado en la ficha o descripción de un
>   producto de terceros; no equivale a una capacidad disponible para nosotros.
> - **[Hipótesis]** — supuesto de diseño razonable, todavía sin validar.
> - **[Pendiente de validar]** — pregunta abierta que requiere investigación o
>   prueba en el dispositivo real.
>
> Este documento complementa, sin sustituir, la investigación previa del repo:
> [`../research.md`](../research.md) (lado del reloj: Lite Wearable, Wear
> Engine, micrófono Bluetooth SCO) y [`integration.md`](integration.md) (lado
> Muse: canales reales de integración). Donde esta investigación y la previa
> no coinciden, la diferencia se expone como pregunta abierta, no se resuelve
> en silencio.

## 1. Objetivo general

Desarrollar un sistema que permita interactuar por voz con Muse directamente
desde un Huawei Watch GT 6 Pro.

La experiencia deseada es:

- El usuario inicia una consulta desde el reloj.
- Habla utilizando el micrófono del reloj. **[Hipótesis]** — que una app propia
  pueda capturar audio del micrófono del GT 6 Pro no está validado; ver §3 y
  la pregunta abierta en §8.
- El audio se transmite automáticamente al teléfono Android.
  **[Pendiente de validar]**
- Charm procesa el audio y obtiene la transcripción.
- Charm envía la consulta a Muse mediante una integración compatible.
  **[Pendiente de validar]** — no hay API oficial de Muse confirmada; ver
  §5.2 y [`integration.md`](integration.md).
- La respuesta se recupera automáticamente. **[Pendiente de validar]**
- El usuario recibe y lee la respuesta en el reloj.

**Requisito fundamental:** el usuario no debe necesitar sacar el teléfono ni
hablarle directamente para realizar una consulta.

## 2. Arquitectura propuesta

```
Huawei Watch GT 6 Pro
        |
        | Captura de voz
        v
CharmWave Watch
        |
        | Transferencia de audio
        | Bluetooth / Wi-Fi
        v
Charm Android
        |
        | Recepción y transcripción
        v
Integración con Muse
        |
        | Consulta y respuesta
        v
Charm Android
        |
        | Comunicación con el reloj
        v
Huawei Watch GT 6 Pro
        |
        v
Respuesta escrita
```

**[Hipótesis]** Esta arquitectura es una propuesta de desarrollo, no una
implementación validada. En particular, el primer eslabón (captura de voz en
el reloj por una app propia) y la transferencia automática de audio son los
puntos menos seguros; ver §3 y §8.

## 3. Investigación: Voice Recorder

Durante la investigación se identificó una aplicación comercial denominada
**Voice Recorder**, acompañada por una aplicación Android llamada **Voice
Recorder Companion**, del desarrollador **Mobimax**.

- **[Referencia comercial]** La ficha examinada indicaba un precio de
  **88.79 pesos mexicanos** para la aplicación compañera.
- **[Referencia comercial]** Según la descripción observada, la solución
  permite recibir archivos de audio procedentes de un smartwatch y menciona
  transferencia mediante Bluetooth o Wi-Fi.

### Relevancia

**[Hipótesis]** Esta referencia comercial sugiere que es posible construir una
solución formada por:

- Una aplicación instalada en el reloj.
- Una aplicación compañera instalada en Android.
- Un mecanismo de transferencia de grabaciones.

### Limitaciones

**[Pendiente de validar]** No se ha confirmado:

- Su funcionamiento específico en el Huawei Watch GT 6 Pro.
- Qué APIs utiliza para capturar audio.
- Si las APIs utilizadas están disponibles públicamente.
- Si la transferencia es automática.
- Si permite transmisión continua o solamente archivos completos.

### Conclusión y tensión con la investigación previa

Voice Recorder constituye una referencia de arquitectura prometedora, pero
**no demuestra todavía** que CharmWave pueda reproducir su funcionamiento
utilizando exclusivamente APIs públicas.

Además hay una tensión explícita con [`../research.md`](../research.md): esa
investigación no encontró ninguna API pública Lite Wearable para grabar el
micrófono del reloj, y la misma app comercial es su evidencia más fuerte en
contra — según su ficha, en *sport watches* (serie GT) la app del reloj solo
**controla remotamente la grabación en el teléfono**, y solo en Watch 3/4
(Smart Wearable) transfiere archivos grabados en el reloj. Es decir, la
referencia comercial puede estar confirmando el patrón contrario al que esta
arquitectura supone.

**Pregunta abierta:** ¿qué API usa Voice Recorder en cada clase de reloj, y
existe alguna vía pública (o con lista blanca/aprobación) para capturar audio
en un GT 6 Pro? Resolverla es la prioridad 1 del §8. Mientras tanto, la
captura de voz en el reloj se trata en este documento como **[Hipótesis]**,
no como capacidad confirmada. La ruta alternativa ya documentada en
`research.md` —micrófono del teléfono o micrófono del reloj enrutado al
teléfono por Bluetooth HFP/SCO— sigue siendo el plan B.

## 4. Hito 1 — Aplicaciones de reloj y Android

### Objetivo

Desarrollar dos aplicaciones complementarias capaces de capturar audio desde el
reloj y transferirlo automáticamente al teléfono. **[Hipótesis]** — depende
de que exista una vía de captura en el reloj; ver §3.

### Aplicación A: CharmWave Watch

Funciones iniciales:

1. Mostrar una interfaz sencilla.
2. Iniciar la grabación mediante un botón.
3. Acceder al micrófono del reloj. **[Pendiente de validar]**
4. Capturar una grabación corta.
5. Detener la grabación.
6. Enviar el audio a la aplicación Android. **[Pendiente de validar]**

### Aplicación B: Charm Android

Funciones iniciales:

1. Establecer comunicación con el reloj.
2. Recibir los archivos de audio.
3. Guardar temporalmente las grabaciones.
4. Reproducir el audio recibido.
5. Mostrar el estado de la transferencia.

### Investigación necesaria

Evaluar:

- SDK compatible con Huawei Watch GT 6 Pro.
- Permisos de micrófono para aplicaciones de terceros.
- APIs públicas de grabación.
- Compatibilidad de Wear Engine.
- Transferencia de archivos mediante los mecanismos admitidos por el
  dispositivo.
- Restricciones de ejecución y comunicación en segundo plano.

**[Pendiente de validar]** No debe suponerse que Wear Engine ofrece todas
estas capacidades sin verificarlo. (Contexto previo en
[`../research.md`](../research.md): Wear Engine sí está abierto a
desarrolladores individuales para mensajes y archivos P2P entre app Android y
app del reloj, con aprobación de Huawei; eso no confirma captura de audio.)

### Criterio de aceptación

El usuario inicia una grabación desde CharmWave Watch, habla al micrófono del
reloj y el archivo llega automáticamente a Charm Android. La grabación debe
poder reproducirse correctamente en el teléfono.

No se requiere todavía integrar Muse ni transcribir el audio.

## 5. Hito 2 — Transcripción e integración con Muse

### Objetivo

Convertir la grabación recibida en texto y establecer una comunicación
automatizada con Muse.

### 5.1 Transcripción

**[Hipótesis]** Se propone realizar inicialmente el reconocimiento de voz en
Android.

Ventajas previstas:

- Mayor flexibilidad para seleccionar motores de transcripción.
- Menor complejidad de procesamiento en el reloj.
- Posibilidad de cambiar el proveedor de reconocimiento sin modificar la
  aplicación del reloj.

**[Pendiente de validar]** Se deberán evaluar soluciones locales y servicios
externos, considerando latencia, privacidad, consumo de datos y precisión.

### 5.2 Integración con Muse

**[Confirmado]** Todavía no se ha confirmado una API oficial disponible para
enviar consultas y recuperar respuestas desde Charm. La revisión de canales
reales está en [`integration.md`](integration.md): no hay API pública, REST ni
webhooks de Muse para apps de terceros hoy, y el chat de WhatsApp no acepta
mensajes inyectados por aplicaciones.

Se identifican tres alternativas de investigación:

#### Alternativa A: API oficial

**[Pendiente de validar]** Investigar si Muse dispone de una interfaz de
programación autorizada que permita enviar mensajes y recibir respuestas.
Estado actual: **no confirmada** (ver `integration.md`).

#### Alternativa B: Muse Mail

**[Pendiente de validar]** Investigar la posibilidad de enviar consultas
mediante correo electrónico a una dirección de Muse. Debe verificarse la
disponibilidad actual de esta función, su configuración, sus requisitos y,
especialmente, si permite recuperar respuestas automáticamente.

**[Confirmado]** El usuario (Bruney) todavía no tiene configurada una
dirección/buzón de Muse Mail; es un setup único pendiente de su aprobación.
Según `integration.md`, es hoy el único canal que una app puede manejar de
forma automatizada, con latencia de grado correo.

#### Alternativa C: Integración entre aplicaciones Android

**[Pendiente de validar]** Investigar si la aplicación de Muse admite
mecanismos públicos como intents, compartir texto u otras interfaces
documentadas. Compartir texto con una aplicación no garantiza que sea posible
recuperar su respuesta automáticamente.

### Criterio de aceptación

Desde Charm Android se envía una consulta escrita a Muse y se recupera su
respuesta mediante un mecanismo autorizado, reproducible y automatizado. Esta
prueba debe realizarse independientemente de la aplicación del reloj.

## 6. Hito 3 — Respuestas en el reloj

### Objetivo

Mostrar en el Huawei Watch GT 6 Pro la respuesta obtenida de Muse.

### Funciones

- Recibir la respuesta en Charm Android.
- Transferir el texto al reloj o generar una notificación compatible.
  **[Pendiente de validar]** — las rutas candidatas (notificación espejada por
  Huawei Health vs. mensajes P2P de Wear Engine a la app del reloj) están
  comparadas en [`../research.md`](../research.md).
- Mostrar la respuesta en una interfaz legible.
- Manejar respuestas largas.
- Informar cuando ocurra un error de conexión.

### Criterio de aceptación

El usuario formula una pregunta por voz desde el reloj y recibe la respuesta
escrita sin interactuar manualmente con el teléfono.

## 7. Riesgos técnicos

| Riesgo | Estado |
| --- | --- |
| Acceso al micrófono del GT 6 Pro desde aplicaciones propias | **[Pendiente de validar]** — sin validar; `research.md` no encontró API pública Lite de micrófono |
| Compatibilidad del SDK de Huawei | **[Pendiente de validar]** — sin validar (incluye el reporte de pantalla negra en GT 6 Pro citado en `research.md`) |
| Transferencia automática reloj–Android | **[Pendiente de validar]** — sin validar |
| Funcionamiento de Wear Engine para este caso | **[Pendiente de validar]** — sin validar para audio; mensajes/archivos P2P sí documentados, con aprobación |
| Transcripción de audio en Android | **[Hipótesis]** — por implementar |
| API oficial de Muse | **[Confirmado]** — no confirmada; no existe API pública hoy según `integration.md` |
| Integración automatizada mediante Muse Mail | **[Pendiente de validar]** — sin validar; buzón de Bruney aún no configurado |
| Recuperación de respuestas de Muse | **[Pendiente de validar]** — sin validar |
| Entrega de respuestas al reloj | **[Pendiente de validar]** — sin validar |

## 8. Orden de investigación recomendado

1. **Prioridad 1:** determinar si una aplicación propia puede acceder al
   micrófono del Huawei Watch GT 6 Pro. Incluye resolver la pregunta abierta
   del §3: ¿qué API usa Voice Recorder en sport watches vs. Smart Wearables?
2. **Prioridad 2:** verificar la comunicación y transferencia de archivos
   entre una aplicación propia del reloj y otra de Android.
3. **Prioridad 3:** implementar una prueba mínima de grabación y recepción.
4. **Prioridad 4:** integrar un sistema de transcripción en Android.
5. **Prioridad 5:** identificar y validar un mecanismo autorizado de
   comunicación con Muse.
6. **Prioridad 6:** implementar la devolución de respuestas al reloj.

> Nota de secuencia: la investigación previa (`research.md`) recomienda en
> paralelo un MVP sin app de reloj (app Android puente + notificaciones
> espejadas, y la prueba del micrófono del reloj vía Bluetooth SCO) mientras
> se tramitan cuenta de desarrollador y aprobación de Wear Engine. Ese carril
> no contradice este orden; lo adelanta en lo que no depende de Huawei.

## 9. Decisiones de arquitectura

Se establecen las siguientes decisiones provisionales **[Hipótesis]**:

- CharmWave utilizará dos aplicaciones complementarias.
- El reloj será el punto de entrada de voz.
- Android será inicialmente responsable de procesar las grabaciones.
- La transcripción se realizará preferentemente en Android durante las
  primeras pruebas.
- La integración con Muse se investigará como componente independiente.
- La respuesta final se mostrará en el reloj mediante texto.
- No se dependerá de Voice Recorder como componente del producto.
- No se automatizarán pulsaciones sobre la interfaz de Muse como
  arquitectura principal.

## 10. Próxima tarea técnica

Investigar la documentación oficial de Huawei para determinar:

1. Qué sistema operativo y modelo de desarrollo admite específicamente el
   GT 6 Pro.
2. Si existe una API pública compatible para capturar audio.
3. Qué permisos requiere.
4. Cómo transferir grabaciones a una aplicación Android.
5. Qué herramientas y dispositivos son necesarios para realizar una prueba
   real.

**Resultado esperado:** un informe de viabilidad que identifique las APIs
disponibles, sus restricciones y la primera prueba de concepto implementable.

> Parte de esta tarea ya está cubierta por [`../research.md`](../research.md)
> (modelo Lite Wearable JS, instalación personal con cuenta verificada, Wear
> Engine P2P). Lo que sigue abierto es el punto 2 —captura de audio en el
> reloj— y su validación en el dispositivo real de Bruney.
