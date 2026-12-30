# CharmWave Watch — Sonda de micrófono (Hito 1)

Proyecto **Lite Wearable** (modelo FA, JS + HML + CSS) listo para abrir en DevEco
Studio y responder en el reloj la única pregunta que decide el hito 1:

> ¿Puede una app propia, instalada en el Watch GT 6 Pro, grabar del micrófono y
> dejar un archivo con bytes en su propio sandbox?

Tres botones, tres comprobaciones, y el resultado **literal** (código de error
incluido) impreso en pantalla. Sin diseño, sin red, sin Wear Engine todavía.

- Bundle: `com.brun3y.charmwave.watch` — **el mismo** que la app del reloj del
  repo (`watch/`). A propósito: un solo registro en AppGallery Connect y un solo
  perfil de firma cubren la sonda y la app final.
- Pantalla: 466×466, `designWidth: 466`.
- Versiones: `compatibleSdkVersion` **5.0.0(12)**, `targetSdkVersion` **5.1.0(18)**.

---

## 1. Abrir el proyecto

1. DevEco Studio 6.x, con el SDK de **Lite Wearable** descargado.
2. **File → Open** → selecciona esta carpeta (`charmwave-watch-probe`).
3. Si DevEco ofrece **migrar o regenerar** archivos de build al importar,
   acéptalo y compara después con los de este proyecto.
4. Antes de tocar el reloj, prueba la pantalla en el **Previewer/Simulador Lite**.
   Los tres botones deben dibujarse y el botón 1 debe responder (en el simulador
   dirá que `require` no existe o que el módulo no está: eso ya es información).

**Si el proyecto no reconcilia** (DevEco se queja de versiones o de estructura):
crea un proyecto nuevo con la plantilla **`[Lite] Empty Ability`**, y copia ahí
`entry/src/main/js/MainAbility/` (la carpeta completa), `entry/src/main/config.json`
y `entry/src/main/resources/`. Confía en la plantilla que genere tu DevEco y no
en este esqueleto: es la ruta conocida cuando el SDK cambió.

## 2. Firmar (obligatorio, no hay firma automática en Lite)

Los valores de firma están en `build-profile.json5`, bloque `signingConfigs`,
marcados **`REEMPLAZA_...`**. Ninguno se sube al repo.

La vía fácil: **File → Project Structure → Signing Configs** y rellena ahí los
cuatro archivos; DevEco escribe el bloque por ti.

Si lo haces a mano, el orden es:

1. **Build → Generate Key and CSR** → obtienes `.p12` (llave, con contraseña y
   alias) y `.csr` (solicitud).
2. AppGallery Connect → **Certificates** → New → tipo **Debug** → subes el `.csr`
   → descargas el **`.cer`**.
3. AppGallery Connect → **Profiles** → New → tipo **Debug** → eliges la app
   `com.brun3y.charmwave.watch`, el certificado `.cer` y el **dispositivo**
   (tu GT 6 Pro registrado con su UDID) → descargas el **`.p7b`**.
4. En `build-profile.json5` (o en Signing Configs) apunta `storeFile` al `.p12`,
   `certpath` al `.cer`, `profile` al `.p7b`, y pon contraseñas y alias.

El UDID del reloj se obtiene con **DevEco Assistant** en el Android, con el reloj
emparejado en Huawei Health. Guía completa, paso a paso, en
[`docs/huawei-developer-setup.md`](https://github.com/BrUn3y/charmwave/blob/main/docs/huawei-developer-setup.md).

## 3. Compilar e instalar

1. **Build → Build Hap(s)**. El firmado queda en
   `entry/build/default/outputs/default/` (DevEco imprime la ruta exacta).
2. Copia el `.hap` al Android (cable, Drive, lo que sea) y ponlo en
   `/sdcard/haps/`.
3. Huawei Health abierto y el reloj conectado → **DevEco Assistant** →
   pestaña Lite Wearable → conecta → **Apps → Install** → elige el `.hap`.
4. En el reloj, abre **Sonda mic**.

> **Hola mundo primero.** Hay un reporte de diciembre de 2026 de un GT 6 Pro
> (HarmonyOS 6.1.0.118) donde incluso la plantilla `[Lite] Empty Ability` sin
> tocar se instala y abre en pantalla negra. Si esta sonda abre en negro, no es
> la sonda: instala primero la plantilla vacía y ajusta versiones antes de
> seguir.

## 4. Cómo leer el resultado

**Botón 1 — ¿Existe?** Busca cinco módulos y escribe `OK` o el error literal:
`@system.record`, `@system.media`, `@system.audio`, `@system.fetch`,
`@system.interconnect`.

**Botón 2 — Grabar 5 s.** Llama a `record.start({ duration: 5000, sampleRate:
16000, numberOfChannels: 1, format: 'aac' })` y a `record.stop()` a los 5,5 s.
Imprime `success`, `fail code=… data=…` y `complete` de cada llamada.

**Botón 3 — Listar archivos.** Escribe un `.txt` con `file.writeText` y lista
`internal://app/` y `internal://app/rawfile`, con nombre, bytes y tipo.

Criterios (los mismos del plan, sección 3):

| Resultado | Qué significa | Qué sigue |
| --- | --- | --- |
| Botón 1 con `@system.record: OK` **y** botón 2 en `success` **y** botón 3 con un archivo de **bytes > 0** | La captura en el reloj es real | Camino A: la app del reloj graba y Wear Engine saca el archivo |
| Módulo ausente, `start` con error de permiso o API no soportada, o archivo de **0 bytes** | El reloj no graba para apps propias | Camino B: el reloj manda señales, el teléfono graba (SCO o micrófono del teléfono) |
| Graba pero no aparece archivo en `internal://app/` | La ruta de destino es otra | Repite el botón 3 mirando `rawfile`; prueba `format: '3gpp'` antes de declarar fallo |

Apunta lo que salga, **con el código exacto**, en `PROBE-RESULTS.md` de esta
carpeta. Un «no» con código vale tanto como un «sí»: decide la arquitectura.

## 5. Si algo falla al instalar

- **Error 40 (configuración)** → casi siempre es la versión de API. Baja
  `compatibleSdkVersion`/`targetSdkVersion` (por ejemplo `5.1.0(18)` en ambos) y
  vuelve a compilar.
- **Error 31** → el certificado o el perfil no son de este reloj: revisa el UDID
  en el perfil.
- **Error 46** → permisos declarados sin `reason`/`usedScene`. Este proyecto no
  declara permisos, así que no aplica.
- **Se instala y no aparece** → reinicia el reloj y revisa la lista completa de
  apps; confirma que instalaste el `.hap` **firmado** de debug.

## 6. Lo que este proyecto no hace (todavía)

- No usa Wear Engine. Ese trámite va aparte y tarda 1–2 semanas; el texto para
  solicitud está en `charmwave-wear-engine-solicitud.md`.
- No declara permisos de micrófono: si el módulo de grabación existiera y pidiera
  permiso, el error lo dirá y ese será el siguiente ajuste.
- No incluye la UI de CharmWave (avatar, push-to-talk). Eso vive en `watch/` del
  repo y se monta encima cuando la sonda conteste.
